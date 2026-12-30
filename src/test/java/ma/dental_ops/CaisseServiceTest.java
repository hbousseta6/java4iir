package ma.dental_ops;

import junit.framework.TestCase;
import ma.dental_ops.common.enums.StatutFacture;
import ma.dental_ops.dto.FiltreFacturesDTO;
import ma.dental_ops.common.enums.StatutUtilisateur;
import ma.dental_ops.common.security.Session;
import ma.dental_ops.domain.Patient;
import ma.dental_ops.domain.Utilisateur;
import ma.dental_ops.dto.CaisseJourDTO;
import ma.dental_ops.dto.FactureDTO;
import ma.dental_ops.dto.PageResult;
import ma.dental_ops.dto.PaiementDTO;
import ma.dental_ops.dto.PaiementRequestDTO;
import ma.dental_ops.dto.ResponseDTO;
import ma.dental_ops.dto.SituationFinanciereDTO;
import ma.dental_ops.repository.api.FactureRepository;
import ma.dental_ops.repository.api.PatientRepository;
import ma.dental_ops.service.implementation.CaisseServiceImpl;

import java.math.BigDecimal;
import java.sql.Connection;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class CaisseServiceTest extends TestCase {

    private final List<FactureDTO> factures = new ArrayList<>();
    private CaisseServiceImpl service;

    @Override
    protected void setUp() {
        service = new CaisseServiceImpl(new FakeFactureRepository(), new FakePatientRepository());
        connecter(StatutUtilisateur.SECRETAIRE);
    }

    @Override
    protected void tearDown() {
        Session.getInstance().deconnecter();
    }

    private static void connecter(StatutUtilisateur role) {
        Session.getInstance().connecter(Utilisateur.builder().idUtilisateur(10L).statutUtilisateur(role).build());
    }

    // CA-31 : après un paiement de 300,00 MAD sur une facture de 850,00 MAD, le reste affiche 550,00 MAD
    public void testCA31ResteApresPaiement() {
        facture(1, "850.00", "0", "EN_ATTENTE");
        assertEquals(new BigDecimal("850.00"), service.getSituationFinanciere(1L).data().getResteAPayer());

        factures.get(0).setMontantPaye(new BigDecimal("300.00")); // paiement enregistré, puis rechargement

        SituationFinanciereDTO s = service.getSituationFinanciere(1L).data();
        assertEquals(new BigDecimal("550.00"), s.getResteAPayer());
        assertEquals("550,00 MAD", CaisseServiceImpl.formaterMAD(s.getResteAPayer()));
    }

    public void testMedecinConsulteEnLecture() {
        connecter(StatutUtilisateur.MEDECIN);
        assertTrue(service.getSituationFinanciere(1L).succes());
    }

    // Il n'y a plus de rôle administrateur : un compte sans rôle n'a aucun droit
    public void testRoleAbsentRefuse() {
        connecter(null);
        ResponseDTO<SituationFinanciereDTO> reponse = service.getSituationFinanciere(1L);
        assertFalse(reponse.succes());
        assertEquals(Session.MESSAGE_DROIT_REFUSE, reponse.message());
    }

    public void testSansConnexionRefuse() {
        Session.getInstance().deconnecter();
        assertFalse(service.getSituationFinanciere(1L).succes());
    }

    public void testFormatMilliers() {
        assertEquals("1 250,50 MAD", CaisseServiceImpl.formaterMAD(new BigDecimal("1250.5")));
    }

    private void facture(long id, String total, String paye, String statut) {
        factures.add(FactureDTO.builder().id(id).dateFacture(LocalDate.of(2026, 11, 1))
                .montantTotal(new BigDecimal(total)).montantPaye(new BigDecimal(paye)).statut(statut).build());
    }

    public void testTotauxAvecFacturePayeeEtPartielle() {
        facture(1, "450.00", "450.00", "PAYEE");
        facture(2, "400.00", "200.00", "EN_ATTENTE");

        ResponseDTO<SituationFinanciereDTO> reponse = service.getSituationFinanciere(1L);

        assertTrue(reponse.succes());
        SituationFinanciereDTO s = reponse.data();
        assertEquals(new BigDecimal("850.00"), s.getTotalFacture());
        assertEquals(new BigDecimal("650.00"), s.getTotalPaye());
        assertEquals(new BigDecimal("200.00"), s.getResteAPayer());
        assertEquals(1, s.getNombreFacturesImpayees());
        assertEquals(new BigDecimal("200.00"), s.getFactures().get(1).getResteAPayer());
    }

    public void testFactureAnnuleeNeComptePas() {
        facture(1, "300.00", "0", "ANNULEE");
        facture(2, "100.00", "0", "EN_ATTENTE");

        SituationFinanciereDTO s = service.getSituationFinanciere(1L).data();

        assertEquals(new BigDecimal("100.00"), s.getTotalFacture());
        assertEquals(new BigDecimal("100.00"), s.getResteAPayer());
        assertEquals(2, s.getFactures().size());
    }

    public void testTropPayeNeDonnePasDeResteNegatif() {
        facture(1, "100.00", "120.00", "PAYEE");

        SituationFinanciereDTO s = service.getSituationFinanciere(1L).data();

        assertEquals(0, s.getResteAPayer().signum());
        assertEquals(0, s.getNombreFacturesImpayees());
    }

    public void testPatientSansFacture() {
        ResponseDTO<SituationFinanciereDTO> reponse = service.getSituationFinanciere(1L);

        assertTrue(reponse.succes());
        assertEquals(0, reponse.data().getTotalFacture().signum());
        assertEquals("Aucune facture pour ce patient.", reponse.message());
    }

    public void testPatientInconnu() {
        ResponseDTO<SituationFinanciereDTO> reponse = service.getSituationFinanciere(99L);

        assertFalse(reponse.succes());
        assertNull(reponse.data());
    }

    // ---------------------------------------------------------------
    // Encaissement (factures validées par la facturation) et caisse du jour
    // ---------------------------------------------------------------

    // CA-31 de bout en bout : facture validée de 850, paiement 300, reste 550, puis solde
    public void testEncaisserPartielPuisSolde() {
        facture(1, "850.00", "0", "VALIDEE");

        ResponseDTO<FactureDTO> r1 = service.encaisserPaiement(new PaiementRequestDTO(1L, new BigDecimal("300"), "ESPECES"));
        assertTrue(r1.message(), r1.succes());
        assertEquals(new BigDecimal("550.00"), r1.data().getResteAPayer());
        assertEquals("VALIDEE", r1.data().getStatut());
        assertEquals(new BigDecimal("550.00"), service.getSituationFinanciere(1L).data().getResteAPayer());

        ResponseDTO<FactureDTO> r2 = service.encaisserPaiement(new PaiementRequestDTO(1L, new BigDecimal("550"), "CARTE"));
        assertTrue(r2.succes());
        assertEquals(0, r2.data().getResteAPayer().signum());
        assertEquals("PAYEE", r2.data().getStatut());
    }

    public void testEncaisserFactureNonValideeRefuse() {
        facture(1, "850.00", "0", "EN_ATTENTE");
        ResponseDTO<FactureDTO> reponse = service.encaisserPaiement(new PaiementRequestDTO(1L, BigDecimal.TEN, "ESPECES"));
        assertFalse(reponse.succes());
        assertTrue(reponse.message(), reponse.message().contains("Facturation"));
        assertEquals(0, factures.get(0).getMontantPaye().signum());
    }

    public void testEncaisserPlusQueLeResteRefuse() {
        facture(1, "850.00", "300.00", "VALIDEE");
        ResponseDTO<FactureDTO> reponse = service.encaisserPaiement(new PaiementRequestDTO(1L, new BigDecimal("600"), "ESPECES"));
        assertFalse(reponse.succes());
        assertEquals(new BigDecimal("300.00"), factures.get(0).getMontantPaye());
    }

    public void testEncaisserMontantNulOuModeInvalideRefuse() {
        facture(1, "850.00", "0", "VALIDEE");
        assertFalse(service.encaisserPaiement(new PaiementRequestDTO(1L, BigDecimal.ZERO, "ESPECES")).succes());
        assertFalse(service.encaisserPaiement(new PaiementRequestDTO(1L, BigDecimal.TEN, "CHEQUE")).succes());
        assertFalse(service.encaisserPaiement(new PaiementRequestDTO(1L, new BigDecimal("1.234"), "ESPECES")).succes());
    }

    public void testEncaisserFactureAnnuleeOuPayeeRefuse() {
        facture(1, "850.00", "0", "ANNULEE");
        facture(2, "100.00", "100.00", "PAYEE");
        assertFalse(service.encaisserPaiement(new PaiementRequestDTO(1L, BigDecimal.TEN, "ESPECES")).succes());
        assertFalse(service.encaisserPaiement(new PaiementRequestDTO(2L, BigDecimal.TEN, "ESPECES")).succes());
    }

    public void testMedecinNePeutPasEncaisser() {
        facture(1, "850.00", "0", "VALIDEE");
        connecter(StatutUtilisateur.MEDECIN);
        ResponseDTO<FactureDTO> reponse = service.encaisserPaiement(new PaiementRequestDTO(1L, BigDecimal.TEN, "ESPECES"));
        assertFalse(reponse.succes());
        assertEquals(Session.MESSAGE_DROIT_REFUSE, reponse.message());
    }

    public void testCaisseDuJourParMode() {
        facture(1, "850.00", "0", "VALIDEE");
        service.encaisserPaiement(new PaiementRequestDTO(1L, new BigDecimal("300"), "ESPECES"));
        service.encaisserPaiement(new PaiementRequestDTO(1L, new BigDecimal("100"), "CARTE"));

        connecter(StatutUtilisateur.MEDECIN); // lecture seule autorisée
        ResponseDTO<CaisseJourDTO> reponse = service.getCaisseDuJour(LocalDate.now());

        assertTrue(reponse.succes());
        assertEquals(new BigDecimal("400.00"), reponse.data().getTotalEncaisse());
        assertEquals(2, reponse.data().getNombrePaiements());
        assertEquals(new BigDecimal("300.00"), reponse.data().getTotalParMode().get("ESPECES"));
        assertEquals(new BigDecimal("100.00"), reponse.data().getTotalParMode().get("CARTE"));
        assertEquals(0, reponse.data().getTotalParMode().get("VIREMENT").signum());
    }

    // ----- US-13 : anti-doublon, historique et reçu -----

    public void testUS13PaiementIdentiqueDuJourDemandeConfirmation() {
        facture(1, "500.00", "0", "VALIDEE");
        assertTrue(service.encaisserPaiement(new PaiementRequestDTO(1L, new BigDecimal("100.00"), "ESPECES")).succes());

        ResponseDTO<FactureDTO> doublon =
                service.encaisserPaiement(new PaiementRequestDTO(1L, new BigDecimal("100.00"), "ESPECES"));

        assertFalse(doublon.succes());
        assertTrue(doublon.message().startsWith(ma.dental_ops.service.api.CaisseService.DOUBLON_POSSIBLE));
        assertEquals(new BigDecimal("100.00"), factures.get(0).getMontantPaye());
    }

    public void testUS13DoublonConfirmeEstEnregistre() {
        facture(1, "500.00", "0", "VALIDEE");
        service.encaisserPaiement(new PaiementRequestDTO(1L, new BigDecimal("100.00"), "ESPECES"));

        PaiementRequestDTO confirme = new PaiementRequestDTO(1L, new BigDecimal("100.00"), "ESPECES", true);

        assertTrue(service.encaisserPaiement(confirme).succes());
        assertEquals(new BigDecimal("200.00"), factures.get(0).getMontantPaye());
    }

    public void testUS13MontantOuModeDifferentPasUnDoublon() {
        facture(1, "500.00", "0", "VALIDEE");
        service.encaisserPaiement(new PaiementRequestDTO(1L, new BigDecimal("100.00"), "ESPECES"));

        assertTrue(service.encaisserPaiement(new PaiementRequestDTO(1L, new BigDecimal("100.00"), "CARTE")).succes());
        assertTrue(service.encaisserPaiement(new PaiementRequestDTO(1L, new BigDecimal("50.00"), "ESPECES")).succes());
    }

    public void testUS13HistoriqueDesPaiementsDUneFacture() {
        facture(1, "500.00", "0", "VALIDEE");
        facture(2, "300.00", "0", "VALIDEE");
        service.encaisserPaiement(new PaiementRequestDTO(1L, new BigDecimal("200.00"), "ESPECES"));
        service.encaisserPaiement(new PaiementRequestDTO(2L, new BigDecimal("300.00"), "CARTE"));
        service.encaisserPaiement(new PaiementRequestDTO(1L, new BigDecimal("300.00"), "VIREMENT"));

        ResponseDTO<List<PaiementDTO>> historique = service.getHistoriquePaiements(1L);

        assertTrue(historique.succes());
        assertEquals(2, historique.data().size());
        assertEquals(new BigDecimal("200.00"), historique.data().get(0).getMontant());
        assertEquals("VIREMENT", historique.data().get(1).getModePaiement());
        assertEquals("PAYEE", factures.get(0).getStatut());
    }

    public void testUS13HistoriqueFactureInconnue() {
        assertFalse(service.getHistoriquePaiements(99L).succes());
        assertFalse(service.getHistoriquePaiements(null).succes());
    }

    public void testUS13HistoriqueSansConnexionRefuse() {
        facture(1, "500.00", "0", "VALIDEE");
        Session.getInstance().deconnecter();
        assertFalse(service.getHistoriquePaiements(1L).succes());
    }

    public void testRechercheFacturesParStatutAvecReste() {
        facture(1, "850.00", "300.00", "VALIDEE");
        facture(2, "200.00", "200.00", "PAYEE");

        var page = service.rechercherFactures(new FiltreFacturesDTO(null, null, StatutFacture.VALIDEE, 0, 25)).data();

        assertEquals(1, page.totalItems());
        assertEquals(new BigDecimal("550.00"), page.items().getFirst().getResteAPayer());
    }

    public void testRechercheFacturesPeriodeInverseeRefusee() {
        LocalDate jour = LocalDate.now();
        assertFalse(service.rechercherFactures(new FiltreFacturesDTO(jour, jour.minusDays(1), null, 0, 25)).succes());
        assertFalse(service.rechercherFactures(new FiltreFacturesDTO(null, null, null, -1, 25)).succes());
    }

    public void testRechercheFacturesSansConnexionRefusee() {
        Session.getInstance().deconnecter();
        assertFalse(service.rechercherFactures(new FiltreFacturesDTO(null, null, null, 0, 25)).succes());
    }

    /** Faux repository en mémoire : les factures de la liste, les paiements ajoutés à montantPaye. */
    private final class FakeFactureRepository implements FactureRepository {
        private final List<PaiementDTO> paiements = new ArrayList<>();

        @Override public List<FactureDTO> findFacturesAvecPaiements(Long patientId) { return factures; }

        @Override public FactureDTO findFactureAvecPaiements(Long factureId) {
            return factures.stream().filter(f -> f.getId().equals(factureId)).findFirst()
                    .map(f -> FactureDTO.builder().id(f.getId()).patientId(1L).dateFacture(f.getDateFacture())
                            .montantTotal(f.getMontantTotal()).montantPaye(f.getMontantPaye()).statut(f.getStatut()).build())
                    .orElse(null);
        }

        @Override public void enregistrerPaiement(Long factureId, BigDecimal montant, LocalDate date, String mode) {
            FactureDTO f = factures.stream().filter(x -> x.getId().equals(factureId)).findFirst().orElseThrow();
            if (!"VALIDEE".equals(f.getStatut())) throw new IllegalStateException("Seule une facture validée peut être encaissée.");
            f.setMontantPaye(f.getMontantPaye().add(montant));
            if (f.getMontantPaye().compareTo(f.getMontantTotal()) >= 0) f.setStatut("PAYEE");
            paiements.add(PaiementDTO.builder().id((long) paiements.size() + 1).factureId(factureId)
                    .patient("Youssef Alami").datePaiement(date).montant(montant).modePaiement(mode).build());
        }

        @Override public PageResult<FactureDTO> rechercherFactures(FiltreFacturesDTO filtre) {
            List<FactureDTO> trouvees = factures.stream()
                    .filter(f -> filtre.statut() == null || filtre.statut().name().equals(f.getStatut())).toList();
            return new PageResult<>(trouvees, filtre.page(), filtre.taille(), trouvees.size());
        }

        @Override public List<PaiementDTO> findPaiementsDuJour(LocalDate date) {
            return paiements.stream().filter(p -> p.getDatePaiement().equals(date)).toList();
        }

        @Override public List<PaiementDTO> findPaiementsParFacture(Long factureId) {
            return paiements.stream().filter(p -> p.getFactureId().equals(factureId)).toList();
        }
    }

    private static final class FakePatientRepository implements PatientRepository {
        @Override public Patient findById(Long id) {
            if (id == 2L) return Patient.builder().id(2L).nom("Archive").prenom("Patient").archive(true).build();
            return id == 1L ? Patient.builder().id(1L).nom("Alami").prenom("Youssef").build() : null;
        }
        @Override public Patient save(Patient patient) { throw new UnsupportedOperationException(); }
        @Override public Patient save(Patient patient, Connection connection) { throw new UnsupportedOperationException(); }
        @Override public List<Patient> findAll() { return List.of(); }
        @Override public void update(Patient patient) { throw new UnsupportedOperationException(); }
        @Override public void updateArchiveStatus(Long id, boolean archive) { throw new UnsupportedOperationException(); }
        @Override public List<Patient> searchByNomOrTelephone(String searchTerm) { return List.of(); }
        @Override public PageResult<Patient> searchPage(String searchTerm, int page, int pageSize) {
            return new PageResult<>(List.of(), page, pageSize, 0);
        }
    }
}
