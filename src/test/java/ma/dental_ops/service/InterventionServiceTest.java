package ma.dental_ops.service;

import junit.framework.TestCase;
import ma.dental_ops.common.enums.StatutConsultation;
import ma.dental_ops.common.enums.StatutUtilisateur;
import ma.dental_ops.common.security.Session;
import ma.dental_ops.domain.Acte;
import ma.dental_ops.domain.Intervention;
import ma.dental_ops.repository.api.ActeRepository;
import ma.dental_ops.repository.api.InterventionRepository;
import ma.dental_ops.service.implementation.ActeServiceImpl;
import ma.dental_ops.service.implementation.InterventionServiceImpl;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static ma.dental_ops.service.ActeServiceTest.assertInvalide;
import static ma.dental_ops.service.ActeServiceTest.assertRefuse;
import static ma.dental_ops.service.ActeServiceTest.connecter;

/** US-09 : interventions d'une consultation (CA-22 à CA-24). Aucun accès MySQL. */
public class InterventionServiceTest extends TestCase {

    private static final long EN_COURS = 10L;
    private static final long VALIDEE = 20L;

    private FakeActes actes;
    private FakeInterventions interventions;
    private InterventionServiceImpl service;
    private long detartrage;
    private long soinCarie;
    private long inactif;

    @Override
    protected void setUp() {
        actes = new FakeActes();
        interventions = new FakeInterventions();
        interventions.statuts.put(EN_COURS, StatutConsultation.EN_COURS);
        interventions.statuts.put(VALIDEE, StatutConsultation.VALIDEE);
        detartrage = actes.save(acte("Détartrage", "300.00", true)).getId();
        soinCarie = actes.save(acte("Soin carie", "400.00", true)).getId();
        inactif = actes.save(acte("Ancien acte", "100.00", false)).getId();
        service = new InterventionServiceImpl(interventions, actes);
        connecter(StatutUtilisateur.MEDECIN);
    }

    @Override
    protected void tearDown() {
        Session.getInstance().deconnecter();
    }

    public void testDeuxInterventionsEtTotal() {
        service.ajouterIntervention(EN_COURS, detartrage, 1, null, "Bouche entière");
        service.ajouterIntervention(EN_COURS, soinCarie, 2, 36, null);

        assertEquals(2, service.listerInterventions(EN_COURS).size());
        assertEquals(new BigDecimal("1100.00"), service.totalConsultation(EN_COURS));
    }

    public void testCA22ChangerLeTarifNeModifiePasLesInterventions() {
        Intervention i = service.ajouterIntervention(EN_COURS, soinCarie, 1, 36, null);
        Acte acte = actes.findById(soinCarie);
        acte.setPrix(new BigDecimal("999.00"));
        acte.setLibelle("Soin carie (nouveau tarif)");
        actes.update(acte);

        Intervention enregistree = interventions.findById(i.getId());
        assertEquals(new BigDecimal("400.00"), enregistree.getPrixApplique());
        assertEquals("Soin carie", enregistree.getLibelleActe());
    }

    public void testCA23QuantiteNulleOuNegativeRefusee() {
        assertInvalide(() -> service.ajouterIntervention(EN_COURS, detartrage, 0, null, null),
                "La quantité doit être supérieure à 0");
        assertInvalide(() -> service.ajouterIntervention(EN_COURS, detartrage, -2, null, null),
                "La quantité doit être supérieure à 0");
        assertTrue(interventions.donnees.isEmpty());
    }

    public void testCA24DentOuZoneConserveeEtActeGlobalSansDent() {
        Intervention dent = service.ajouterIntervention(EN_COURS, soinCarie, 1, 36, null);
        Intervention zone = service.ajouterIntervention(EN_COURS, detartrage, 1, null, "Maxillaire");
        Intervention global = service.ajouterIntervention(EN_COURS, detartrage, 1, null, "  ");

        assertEquals(Integer.valueOf(36), interventions.findById(dent.getId()).getDentFdi());
        assertEquals("Maxillaire", interventions.findById(zone.getId()).getZone());
        assertNull(global.getDentFdi());
        assertNull(global.getZone());
        assertEquals("Acte global", global.getLocalisation());
    }

    public void testMemeActeSurDeuxDentsAccepte() {
        service.ajouterIntervention(EN_COURS, soinCarie, 1, 36, null);
        service.ajouterIntervention(EN_COURS, soinCarie, 1, 46, null);

        assertEquals(2, service.listerInterventions(EN_COURS).size());
    }

    public void testDentFdiInvalideRefusee() {
        for (int dent : new int[]{0, 10, 19, 49, 56, 90}) {
            assertInvalide(() -> service.ajouterIntervention(EN_COURS, soinCarie, 1, dent, null),
                    InterventionServiceImpl.MESSAGE_DENT_INVALIDE);
        }
        assertTrue(InterventionServiceImpl.dentFdiValide(11));
        assertTrue(InterventionServiceImpl.dentFdiValide(48));
        assertTrue(InterventionServiceImpl.dentFdiValide(85));
    }

    public void testDentEtZoneEnsembleRefusees() {
        assertInvalide(() -> service.ajouterIntervention(EN_COURS, soinCarie, 1, 36, "Mandibule"),
                "Indiquez soit une dent, soit une zone, pas les deux");
    }

    public void testActeInactifRefuse() {
        try {
            service.ajouterIntervention(EN_COURS, inactif, 1, null, null);
            fail("Un acte inactif doit être refusé.");
        } catch (IllegalStateException attendu) {
            assertEquals(ActeServiceImpl.MESSAGE_ACTE_INACTIF, attendu.getMessage());
        }
    }

    public void testActeOuConsultationIntrouvable() {
        assertInvalide(() -> service.ajouterIntervention(EN_COURS, 99L, 1, null, null), "Acte introuvable");
        assertInvalide(() -> service.ajouterIntervention(99L, detartrage, 1, null, null), "Consultation introuvable");
    }

    public void testConsultationValideeNonModifiable() {
        try {
            service.ajouterIntervention(VALIDEE, detartrage, 1, null, null);
            fail("Une consultation validée doit être refusée.");
        } catch (IllegalStateException attendu) {
            assertEquals(InterventionServiceImpl.MESSAGE_CONSULTATION_VALIDEE, attendu.getMessage());
        }
    }

    public void testSuppressionRefuseeApresValidation() {
        Intervention i = service.ajouterIntervention(EN_COURS, detartrage, 1, null, null);
        interventions.statuts.put(EN_COURS, StatutConsultation.VALIDEE);

        try {
            service.supprimerIntervention(i.getId());
            fail("Une consultation validée doit être refusée.");
        } catch (IllegalStateException attendu) {
            assertNotNull(interventions.findById(i.getId()));
        }
    }

    public void testSuppressionPendantLaConsultation() {
        Intervention i = service.ajouterIntervention(EN_COURS, detartrage, 1, null, null);

        service.supprimerIntervention(i.getId());

        assertTrue(service.listerInterventions(EN_COURS).isEmpty());
        assertEquals(new BigDecimal("0.00"), service.totalConsultation(EN_COURS));
    }

    public void testSecretaireNAPasAcces() {
        connecter(StatutUtilisateur.SECRETAIRE);

        assertRefuse(() -> service.ajouterIntervention(EN_COURS, detartrage, 1, null, null));
        assertRefuse(() -> service.listerInterventions(EN_COURS));
    }

    // ----- outils -----

    private static Acte acte(String libelle, String prix, boolean actif) {
        return Acte.builder().libelle(libelle).prix(new BigDecimal(prix)).actif(actif).build();
    }

    private static class FakeActes implements ActeRepository {
        private final Map<Long, Acte> donnees = new LinkedHashMap<>();
        private long prochainId = 1;

        @Override
        public Acte save(Acte acte) {
            acte.setId(prochainId++);
            donnees.put(acte.getId(), copie(acte));
            return acte;
        }

        @Override
        public Acte findById(Long id) {
            Acte a = donnees.get(id);
            return a == null ? null : copie(a);
        }

        @Override
        public List<Acte> findAll() {
            return new ArrayList<>(donnees.values());
        }

        @Override
        public Acte update(Acte acte) {
            donnees.put(acte.getId(), copie(acte));
            return acte;
        }

        @Override
        public void deleteById(Long id) {
            donnees.remove(id);
        }

        private static Acte copie(Acte a) {
            return Acte.builder().id(a.getId()).libelle(a.getLibelle()).prix(a.getPrix()).actif(a.getActif()).build();
        }
    }

    private static class FakeInterventions implements InterventionRepository {
        private final Map<Long, Intervention> donnees = new LinkedHashMap<>();
        private final Map<Long, StatutConsultation> statuts = new HashMap<>();
        private long prochainId = 1;

        @Override
        public Intervention save(Intervention i) {
            i.setId(prochainId++);
            donnees.put(i.getId(), Intervention.builder().id(i.getId()).consultationId(i.getConsultationId()).acteId(i.getActeId()).libelleActe(i.getLibelleActe()).quantite(i.getQuantite()).prixApplique(i.getPrixApplique()).dentFdi(i.getDentFdi()).zone(i.getZone()).build());
            return i;
        }

        @Override
        public Intervention findById(Long id) {
            return donnees.get(id);
        }

        @Override
        public List<Intervention> findByConsultationId(Long consultationId) {
            return donnees.values().stream().filter(i -> consultationId.equals(i.getConsultationId())).toList();
        }

        @Override
        public void deleteById(Long id) {
            donnees.remove(id);
        }

        @Override
        public StatutConsultation statutConsultation(Long consultationId) {
            return statuts.get(consultationId);
        }
    }
}
