package ma.dental_ops;

import junit.framework.TestCase;
import ma.dental_ops.common.enums.StatutConsultation;
import ma.dental_ops.common.security.AccesRefuseException;
import ma.dental_ops.common.security.Session;
import ma.dental_ops.config.ApplicationContext;
import ma.dental_ops.config.JdbcConnectionFactory;
import ma.dental_ops.domain.Acte;
import ma.dental_ops.domain.Consultation;
import ma.dental_ops.domain.Facture;
import ma.dental_ops.dto.*;
import ma.dental_ops.service.api.*;
import ma.dental_ops.ui.controller.*;
import ma.dental_ops.ui.view.FactureDocument;

import java.awt.image.BufferedImage;
import java.awt.print.Printable;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;

/** Recette réelle contrôleurs/services/MySQL, exclusivement dans dentalsoft_recette_test sur 3309.
 * Chaque test ajoute ses propres données ; aucune purge de la base de démonstration.
 */
public class RecetteConsultationFactureIT extends TestCase {
    private ApplicationContext context;
    private JdbcConnectionFactory factory;
    private ConsultationController consultations;
    private FactureController factures;
    private InterventionController interventions;
    private CaisseController caisse;
    private Consultation consultation;
    private long patientId, dossierId, rdvId, acte400, acte450, consultationsAvant;
    private LocalDate jourRdv;

    @Override protected void setUp() throws Exception {
        factory = JdbcConnectionFactory.getInstance();
        try (var cn = factory.createConnection()) {
            if (!"dentalsoft_recette_test".equals(cn.getCatalog())
                    || !cn.getMetaData().getURL().startsWith("jdbc:mysql://127.0.0.1:3309/")) {
                throw new IllegalStateException("Recette réservée à dentalsoft_recette_test sur 127.0.0.1:3309.");
            }
        }
        context = ApplicationContext.getInstance();
        consultations = context.getBean(ConsultationController.class);
        factures = context.getBean(FactureController.class);
        interventions = context.getBean(InterventionController.class);
        caisse = new CaisseController(context.getBean(CaisseService.class), context.getBean(PatientService.class));
        secretaire();
        var patients = context.getBean(PatientController.class);
        long medecinId = patients.listerMedecins().getFirst().getIdUtilisateur();
        var patient = patients.creer(PatientRequestDTO.builder().nom("RECETTE" + System.nanoTime())
                .prenom("Fictif").telephone("0600000000").medecinId(medecinId).build());
        assertTrue(patient.message(), patient.succes());
        patientId = patient.data().getId();
        dossierId = scalaire("SELECT id_dossier FROM dossier_medical WHERE patient_id=" + patientId);
        var agenda = context.getBean(RendezVousService.class);
        jourRdv = LocalDate.now().plusDays(30);
        while (!agenda.getAgenda(jourRdv).isEmpty()) jourRdv = jourRdv.plusDays(1);
        var rdv = agenda.planifierRdv(new RendezVousRequestDTO(patientId, jourRdv, LocalTime.of(10, 0)));
        assertTrue(rdv.message(), rdv.succes());
        rdvId = scalaire("SELECT id_rendez_vous FROM rendez_vous WHERE patient_id=" + patientId);
        assertTrue(agenda.confirmerRdv(rdvId).succes());
        var file = context.getBean(FileAttenteService.class);
        file.enregistrerArrivee(rdvId, jourRdv);
        assertEquals(1, file.getFileAttente(jourRdv).size());
        file.passerEnCours(rdvId, jourRdv);
        assertTrue(file.getFileAttente(jourRdv).isEmpty());
        medecin();
        consultationsAvant = context.getBean(DashboardController.class)
                .afficherNombreConsultations(LocalDate.now(), LocalDate.now());
        consultation = consultations.creer(dossierId, rdvId);
        consultations.enregistrerObservation(dossierId, consultation.getIdConsultation(), "Observation fictive de recette");
        ActeService catalogue = context.getBean(ActeService.class);
        acte400 = catalogue.ajouterActe(Acte.builder().libelle("RECETTE Soin " + patientId)
                .prix(new BigDecimal("400.00")).build()).getId();
        acte450 = catalogue.ajouterActe(Acte.builder().libelle("RECETTE Extraction " + patientId)
                .prix(new BigDecimal("450.00")).build()).getId();
    }

    @Override protected void tearDown() { Session.getInstance().deconnecter(); }

    public void testParcours850PaiementIntegralRecuEtIndicateurs() throws Exception {
        Facture f = factureValidee();
        assertTrue(f.numero().matches("FAC-[0-9]{4}-[0-9]{5}"));
        assertEquals(2, f.lignes().size());
        montant("850.00", f.total());
        long nombreFactures = scalaire("SELECT COUNT(*) FROM facture");
        var image = new BufferedImage(595, 842, BufferedImage.TYPE_INT_RGB);
        var graphique = image.createGraphics();
        try {
            var document = new FactureDocument(f);
            assertEquals(Printable.PAGE_EXISTS, document.print(graphique, FactureDocument.formatA4(), 0));
            assertEquals(Printable.PAGE_EXISTS, document.print(graphique, FactureDocument.formatA4(), 0));
        } finally { graphique.dispose(); }
        assertEquals(nombreFactures, scalaire("SELECT COUNT(*) FROM facture"));
        var avant = caisse.caisseDuJour(LocalDate.now());
        assertTrue(avant.message(), avant.succes());
        var paiement = caisse.encaisser(new PaiementRequestDTO(f.id(), new BigDecimal("850"), "ESPECES"));
        assertTrue(paiement.message(), paiement.succes());
        montant("850", paiement.data().getMontantPaye());
        montant("0", paiement.data().getResteAPayer());
        var apres = caisse.caisseDuJour(LocalDate.now());
        montant("850", apres.data().getTotalEncaisse().subtract(avant.data().getTotalEncaisse()));
        assertEquals(1, caisse.historiquePaiements(f.id()).data().size());
        montant("0", caisse.situationFinanciere(patientId).data().getResteAPayer());
        medecin();
        assertEquals(consultationsAvant + 1, context.getBean(DashboardController.class)
                .afficherNombreConsultations(LocalDate.now(), LocalDate.now()));
        var rapport = context.getBean(RapportService.class).genererRapport(LocalDate.now(), LocalDate.now());
        assertTrue(rapport.message(), rapport.succes());
        montant(apres.data().getTotalEncaisse().toPlainString(), rapport.data().getTotalRecettes());
    }

    public void testClotureBloqueObservationEtInterventions() {
        var ligne = interventions.ajouter(consultation.getIdConsultation(), acte400, 1, 36, null);
        consultations.cloturer(dossierId, consultation.getIdConsultation());
        refuse(IllegalStateException.class, () -> consultations.enregistrerObservation(dossierId, consultation.getIdConsultation(), "interdit"));
        refuse(IllegalStateException.class, () -> interventions.ajouter(consultation.getIdConsultation(), acte450, 1, null, null));
        refuse(IllegalStateException.class, () -> interventions.supprimer(ligne.getId()));
        var relue = consultations.consulter(dossierId, consultation.getIdConsultation());
        assertEquals(StatutConsultation.VALIDEE, relue.getStatut());
        assertEquals("Observation fictive de recette", relue.getObservations());
        assertEquals(1, interventions.lister(consultation.getIdConsultation()).size());
    }

    public void testUnRdvNeProduitPasDeuxConsultations() throws Exception {
        refuse(IllegalStateException.class, () -> consultations.creer(dossierId, rdvId));
        assertEquals(1L, scalaire("SELECT COUNT(*) FROM consultation WHERE rendez_vous_id=" + rdvId));
        refuse(IllegalArgumentException.class, () -> consultations.consulter(Long.MAX_VALUE, consultation.getIdConsultation()));
    }

    public void testGenerationRepeteeConserveFactureEtSequence() throws Exception {
        Facture f = factureValidee();
        long sequence = scalaire("SELECT dernier_numero FROM facture_sequence WHERE annee=YEAR(CURRENT_DATE)");
        Facture deuxieme = factures.generer(consultation.getIdConsultation());
        assertEquals(f.id(), deuxieme.id());
        assertEquals(f.numero(), deuxieme.numero());
        assertEquals(1L, scalaire("SELECT COUNT(*) FROM facture WHERE consultation_id=" + consultation.getIdConsultation()));
        assertEquals(sequence, scalaire("SELECT dernier_numero FROM facture_sequence WHERE annee=YEAR(CURRENT_DATE)"));
    }

    public void testFactureSoldeeRefuseToutEncaissementSupplementaire() throws Exception {
        Facture f = factureValidee();
        assertTrue(caisse.encaisser(new PaiementRequestDTO(f.id(), new BigDecimal("850"), "ESPECES")).succes());
        var refus = caisse.encaisser(new PaiementRequestDTO(f.id(), BigDecimal.ONE, "ESPECES"));
        assertFalse(refus.succes());
        assertEquals(1L, scalaire("SELECT COUNT(*) FROM paiement WHERE facture_id=" + f.id()));
        montant("850", caisse.situationFinanciere(patientId).data().getTotalPaye());
        montant("0", caisse.situationFinanciere(patientId).data().getResteAPayer());
    }

    public void testSecretaireNeLitNiNeModifieObservation() {
        secretaire();
        refuse(AccesRefuseException.class, () -> consultations.consulter(dossierId, consultation.getIdConsultation()));
        refuse(AccesRefuseException.class, () -> consultations.lister(dossierId));
        refuse(AccesRefuseException.class, () -> consultations.enregistrerObservation(dossierId, consultation.getIdConsultation(), "interdit"));
        refuse(AccesRefuseException.class, () -> consultations.cloturer(dossierId, consultation.getIdConsultation()));
        medecin();
        assertEquals("Observation fictive de recette", consultations.consulter(dossierId, consultation.getIdConsultation()).getObservations());
    }

    public void testCatalogueChangeSansModifierInterventionsEtFacture() throws Exception {
        Facture f = factureValidee();
        medecin();
        var catalogue = context.getBean(ActeService.class);
        Acte acte = catalogue.rechercherActe(acte400);
        acte.setPrix(new BigDecimal("999.00"));
        catalogue.modifierActe(acte);
        montant("999", catalogue.rechercherActe(acte400).getPrix());
        montant("850", interventions.total(consultation.getIdConsultation()));
        secretaire();
        Facture relue = factures.consulter(f.id());
        montant("850", relue.total());
        assertEquals(f.lignes(), relue.lignes());
        refuseSql("UPDATE facture SET montant_total=999 WHERE id_facture=" + f.id());
        refuseSql("UPDATE detail_facture SET prix_unitaire=999 WHERE facture_id=" + f.id());
        montant("850", factures.consulter(f.id()).total());
    }

    public void testFacturationRefuseConsultationEnCoursOuSansActe() throws Exception {
        secretaire();
        refuse(IllegalStateException.class, () -> factures.generer(consultation.getIdConsultation()));
        medecin();
        consultations.cloturer(dossierId, consultation.getIdConsultation());
        secretaire();
        refuse(IllegalArgumentException.class, () -> factures.generer(consultation.getIdConsultation()));
        assertEquals(0L, scalaire("SELECT COUNT(*) FROM facture WHERE consultation_id=" + consultation.getIdConsultation()));
    }

    public void testPaiementPartielPuisSoldeEtAnnulationRefusee() {
        Facture f = factureValidee();
        assertTrue(caisse.encaisser(new PaiementRequestDTO(f.id(), new BigDecimal("300"), "ESPECES")).succes());
        montant("550", caisse.situationFinanciere(patientId).data().getResteAPayer());
        refuse(IllegalStateException.class, () -> factures.annuler(f.id(), "Paiement déjà présent"));
        assertFalse(caisse.encaisser(new PaiementRequestDTO(f.id(), new BigDecimal("300"), "ESPECES")).succes());
        assertFalse(caisse.encaisser(new PaiementRequestDTO(f.id(), new BigDecimal("551"), "ESPECES")).succes());
        assertTrue(caisse.encaisser(new PaiementRequestDTO(f.id(), new BigDecimal("550"), "CARTE")).succes());
        montant("0", caisse.situationFinanciere(patientId).data().getResteAPayer());
        assertEquals(2, caisse.historiquePaiements(f.id()).data().size());
    }

    public void testMedecinLectureFinanciereSansGestion() {
        Facture f = factureValidee();
        medecin();
        assertEquals(f.numero(), factures.consulter(f.id()).numero());
        refuse(AccesRefuseException.class, () -> factures.generer(consultation.getIdConsultation()));
        refuse(AccesRefuseException.class, () -> factures.valider(f.id()));
        refuse(AccesRefuseException.class, () -> factures.annuler(f.id(), "interdit"));
        assertFalse(caisse.encaisser(new PaiementRequestDTO(f.id(), BigDecimal.ONE, "ESPECES")).succes());
        montant("0", caisse.situationFinanciere(patientId).data().getTotalPaye());
    }

    private Facture factureValidee() {
        interventions.ajouter(consultation.getIdConsultation(), acte400, 1, 36, null);
        interventions.ajouter(consultation.getIdConsultation(), acte450, 1, 37, null);
        consultations.cloturer(dossierId, consultation.getIdConsultation());
        secretaire();
        return factures.valider(factures.generer(consultation.getIdConsultation()).id());
    }
    private void secretaire() { context.getBean(AuthService.class).login("secretaire", "Secretaire123!"); }
    private void medecin() { context.getBean(AuthService.class).login("medecin", "Medecin123!"); }
    private long scalaire(String sql) throws SQLException {
        try (var cn = factory.createConnection(); var s = cn.createStatement(); var rs = s.executeQuery(sql)) {
            assertTrue(rs.next()); return rs.getLong(1);
        }
    }
    private void refuseSql(String sql) throws SQLException {
        try (var cn = factory.createConnection(); var s = cn.createStatement()) {
            s.executeUpdate(sql); fail("Modification SQL refusée attendue");
        } catch (SQLException attendu) { assertEquals("45000", attendu.getSQLState()); }
    }
    private static void montant(String attendu, BigDecimal obtenu) {
        assertEquals(0, new BigDecimal(attendu).compareTo(obtenu));
    }
    private static void refuse(Class<? extends RuntimeException> type, Runnable action) {
        try { action.run(); fail("Refus attendu : " + type.getSimpleName()); }
        catch (RuntimeException attendu) {
            if (!type.isInstance(attendu)) throw attendu;
        }
    }
}
