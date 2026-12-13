package ma.dental_ops.service;

import junit.framework.TestCase;
import ma.dental_ops.common.enums.StatutOrdonnance;
import ma.dental_ops.common.enums.StatutUtilisateur;
import ma.dental_ops.common.security.Session;
import ma.dental_ops.domain.Medicament;
import ma.dental_ops.domain.Ordonnance;
import ma.dental_ops.domain.OrdonnanceMedicament;
import ma.dental_ops.repository.api.MedicamentRepository;
import ma.dental_ops.repository.api.OrdonnanceMedicamentRepository;
import ma.dental_ops.repository.api.OrdonnanceRepository;
import ma.dental_ops.service.implementation.OrdonnanceServiceImpl;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static ma.dental_ops.service.ActeServiceTest.assertInvalide;
import static ma.dental_ops.service.ActeServiceTest.assertRefuse;
import static ma.dental_ops.service.ActeServiceTest.connecter;

/** US-10 / SCRUM-150 : règles de validation et droits du service des ordonnances. Aucun accès MySQL. */
public class OrdonnanceServiceTest extends TestCase {

    private static final long AMOXICILLINE = 1L;
    private static final long INACTIF = 2L;

    private FakeOrdonnanceRepository ordonnances;
    private FakeLigneRepository lignes;
    private OrdonnanceServiceImpl service;

    @Override
    protected void setUp() {
        ordonnances = new FakeOrdonnanceRepository();
        lignes = new FakeLigneRepository();
        service = new OrdonnanceServiceImpl(ordonnances, lignes, new FakeMedicamentRepository());
        connecter(StatutUtilisateur.MEDECIN);
    }

    @Override
    protected void tearDown() {
        Session.getInstance().deconnecter();
    }

    public void testCreationEnregistreOrdonnanceEtLignes() {
        Ordonnance creee = service.creerOrdonnance(ordonnance(10L), List.of(ligne(AMOXICILLINE, 2, "1 cp matin et soir")));

        assertNotNull(creee.getId());
        List<OrdonnanceMedicament> enregistrees = service.afficherMedicaments(creee.getId());
        assertEquals(1, enregistrees.size());
        assertEquals(creee.getId(), enregistrees.get(0).getOrdonnanceId());
    }

    public void testConsultationObligatoire() {
        assertInvalide(() -> service.creerOrdonnance(ordonnance(null), List.of(ligne(AMOXICILLINE, 1, "1 cp"))),
                "Consultation obligatoire");
        assertInvalide(() -> service.creerOrdonnance(null, List.of(ligne(AMOXICILLINE, 1, "1 cp"))),
                "Consultation obligatoire");
    }

    public void testDateObligatoire() {
        Ordonnance sansDate = ordonnance(10L);
        sansDate.setDateOrdonnance(null);

        assertInvalide(() -> service.creerOrdonnance(sansDate, List.of(ligne(AMOXICILLINE, 1, "1 cp"))),
                "Date obligatoire");
    }

    public void testAuMoinsUnMedicament() {
        assertInvalide(() -> service.creerOrdonnance(ordonnance(10L), List.of()), "Ajoutez au moins un médicament");
        assertInvalide(() -> service.creerOrdonnance(ordonnance(10L), null), "Ajoutez au moins un médicament");
        assertTrue(ordonnances.findAll().isEmpty());
    }

    public void testLigneInvalideRefusee() {
        String message = "Informations du médicament invalides";
        assertInvalide(() -> service.creerOrdonnance(ordonnance(10L), List.of(ligne(null, 1, "1 cp"))), message);
        assertInvalide(() -> service.creerOrdonnance(ordonnance(10L), List.of(ligne(AMOXICILLINE, 0, "1 cp"))), message);
        assertInvalide(() -> service.creerOrdonnance(ordonnance(10L), List.of(ligne(AMOXICILLINE, 1, " "))), message);
    }

    public void testMedicamentInconnuRefuseSansRienEnregistrer() {
        assertInvalide(() -> service.creerOrdonnance(ordonnance(10L),
                        List.of(ligne(AMOXICILLINE, 1, "1 cp"), ligne(999L, 1, "1 cp"))),
                "Médicament introuvable");
        assertTrue(ordonnances.findAll().isEmpty());
        assertTrue(lignes.toutes.isEmpty());
    }

    public void testSuppressionRetireAussiLesLignes() {
        Ordonnance creee = service.creerOrdonnance(ordonnance(10L), List.of(ligne(AMOXICILLINE, 1, "1 cp")));

        service.supprimerOrdonnance(creee.getId());

        assertTrue(ordonnances.findAll().isEmpty());
        assertTrue(service.afficherMedicaments(creee.getId()).isEmpty());
    }

    public void testSuppressionSansIdRefusee() {
        assertInvalide(() -> service.supprimerOrdonnance(null), "ID obligatoire");
    }

    public void testSecretaireNeGerePasLesOrdonnances() {
        connecter(StatutUtilisateur.SECRETAIRE);

        assertRefuse(() -> service.creerOrdonnance(ordonnance(10L), List.of(ligne(AMOXICILLINE, 1, "1 cp"))));
        assertRefuse(() -> service.afficherOrdonnances());
        assertRefuse(() -> service.supprimerOrdonnance(1L));
        assertTrue(ordonnances.findAll().isEmpty());
    }

    // ----- règle : ordonnance émise non modifiable -----

    public void testNouvelleOrdonnanceEnBrouillon() {
        Ordonnance creee = service.creerOrdonnance(ordonnance(10L), List.of(ligne(AMOXICILLINE, 1, "1 cp")));

        assertEquals(StatutOrdonnance.BROUILLON, creee.getStatut());
    }

    public void testBrouillonModifiable() {
        Ordonnance creee = service.creerOrdonnance(ordonnance(10L), List.of(ligne(AMOXICILLINE, 1, "1 cp")));
        creee.setInstructions("Après les repas");

        service.modifierOrdonnance(creee, List.of(ligne(AMOXICILLINE, 3, "2 cp le soir")));

        assertEquals("Après les repas", ordonnances.findById(creee.getId()).getInstructions());
        List<OrdonnanceMedicament> enregistrees = service.afficherMedicaments(creee.getId());
        assertEquals(1, enregistrees.size());
        assertEquals(Integer.valueOf(3), enregistrees.get(0).getQuantite());
    }

    public void testOrdonnanceEmiseNonModifiable() {
        Ordonnance creee = service.creerOrdonnance(ordonnance(10L), List.of(ligne(AMOXICILLINE, 1, "1 cp")));
        service.emettreOrdonnance(creee.getId());

        Ordonnance modification = ordonnance(10L);
        modification.setId(creee.getId());
        modification.setInstructions("Changement");

        assertEmise(() -> service.modifierOrdonnance(modification, List.of(ligne(AMOXICILLINE, 5, "3 cp"))));
        assertEquals(StatutOrdonnance.EMISE, ordonnances.findById(creee.getId()).getStatut());
        assertNull(ordonnances.findById(creee.getId()).getInstructions());
        assertEquals(Integer.valueOf(1), service.afficherMedicaments(creee.getId()).get(0).getQuantite());
    }

    public void testOrdonnanceEmiseNonSupprimable() {
        Ordonnance creee = service.creerOrdonnance(ordonnance(10L), List.of(ligne(AMOXICILLINE, 1, "1 cp")));
        service.emettreOrdonnance(creee.getId());

        assertEmise(() -> service.supprimerOrdonnance(creee.getId()));
        assertNotNull(ordonnances.findById(creee.getId()));
        assertEquals(1, service.afficherMedicaments(creee.getId()).size());
    }

    public void testOrdonnanceNeSEmetQuUneFois() {
        Ordonnance creee = service.creerOrdonnance(ordonnance(10L), List.of(ligne(AMOXICILLINE, 1, "1 cp")));
        service.emettreOrdonnance(creee.getId());

        assertEmise(() -> service.emettreOrdonnance(creee.getId()));
    }

    public void testStatutEmisDuFormulaireIgnoreALaCreation() {
        Ordonnance o = ordonnance(10L);
        o.setStatut(StatutOrdonnance.EMISE);

        assertEquals(StatutOrdonnance.BROUILLON,
                service.creerOrdonnance(o, List.of(ligne(AMOXICILLINE, 1, "1 cp"))).getStatut());
    }

    public void testModificationOuEmissionOrdonnanceIntrouvable() {
        Ordonnance inconnue = ordonnance(10L);
        inconnue.setId(42L);

        assertInvalide(() -> service.modifierOrdonnance(inconnue, List.of(ligne(AMOXICILLINE, 1, "1 cp"))),
                "Ordonnance introuvable");
        assertInvalide(() -> service.emettreOrdonnance(42L), "Ordonnance introuvable");
    }

    // ----- US-10 : CA-25 médicament actif, nom figé, date d'émission -----

    public void testMedicamentInactifNePeutPasEtrePrescrit() {
        assertInvalide(() -> service.creerOrdonnance(ordonnance(10L), List.of(ligne(INACTIF, 1, "1 cuillère"))),
                OrdonnanceServiceImpl.MESSAGE_MEDICAMENT_INACTIF);
        assertTrue(ordonnances.findAll().isEmpty());
    }

    public void testNomDuMedicamentFigeSurLaLigne() {
        Ordonnance creee = service.creerOrdonnance(ordonnance(10L), List.of(ligne(AMOXICILLINE, 2, "1 cp")));

        assertEquals("Amoxicilline 500 mg", lignes.findByOrdonnanceId(creee.getId()).get(0).getNomMedicament());
    }

    public void testEmissionRenseigneLaDateEmission() {
        Ordonnance creee = service.creerOrdonnance(ordonnance(10L), List.of(ligne(AMOXICILLINE, 2, "1 cp")));
        assertNull(creee.getDateEmission());

        Ordonnance emise = service.emettreOrdonnance(creee.getId());

        assertEquals(StatutOrdonnance.EMISE, emise.getStatut());
        assertEquals(LocalDate.now(), emise.getDateEmission());
    }

    public void testOrdonnanceSansLigneNePeutPasEtreEmise() {
        Ordonnance vide = ordonnances.save(ordonnance(10L));

        try {
            service.emettreOrdonnance(vide.getId());
            fail("Une ordonnance sans ligne ne doit pas être émise.");
        } catch (IllegalStateException attendu) {
            assertEquals(StatutOrdonnance.BROUILLON, ordonnances.findById(vide.getId()).getStatut());
        }
    }

    public void testRechercheOrdonnanceInexistanteRefusee() {
        assertInvalide(() -> service.rechercherOrdonnance(99L), "Ordonnance introuvable");
    }

    private static void assertEmise(Runnable action) {
        try {
            action.run();
            fail("Une ordonnance émise doit être refusée.");
        } catch (IllegalStateException attendu) {
            assertEquals(OrdonnanceServiceImpl.MESSAGE_ORDONNANCE_EMISE, attendu.getMessage());
        }
    }

    // ----- outils -----

    private static Ordonnance ordonnance(Long consultationId) {
        return Ordonnance.builder().consultationId(consultationId).dateOrdonnance(LocalDate.of(2026, 12, 7)).build();
    }

    private static OrdonnanceMedicament ligne(Long medicamentId, Integer quantite, String posologie) {
        return OrdonnanceMedicament.builder().medicamentId(medicamentId).quantite(quantite)
                .posologie(posologie).duree("7 jours").build();
    }

    private static class FakeOrdonnanceRepository implements OrdonnanceRepository {
        private final Map<Long, Ordonnance> donnees = new LinkedHashMap<>();
        private long prochainId = 1;

        @Override
        public Ordonnance save(Ordonnance o) {
            o.setId(prochainId++);
            donnees.put(o.getId(), o);
            return o;
        }

        @Override
        public Ordonnance findById(Long id) {
            return donnees.get(id);
        }

        @Override
        public List<Ordonnance> findAll() {
            return new ArrayList<>(donnees.values());
        }

        @Override
        public Ordonnance update(Ordonnance o) {
            donnees.put(o.getId(), o);
            return o;
        }

        @Override
        public void deleteById(Long id) {
            donnees.remove(id);
        }
    }

    private static class FakeLigneRepository implements OrdonnanceMedicamentRepository {
        private final List<OrdonnanceMedicament> toutes = new ArrayList<>();

        @Override
        public OrdonnanceMedicament save(OrdonnanceMedicament ligne) {
            toutes.add(ligne);
            return ligne;
        }

        @Override
        public List<OrdonnanceMedicament> findByOrdonnanceId(Long ordonnanceId) {
            return toutes.stream().filter(l -> ordonnanceId.equals(l.getOrdonnanceId())).toList();
        }

        @Override
        public void deleteByOrdonnanceId(Long ordonnanceId) {
            toutes.removeIf(l -> ordonnanceId.equals(l.getOrdonnanceId()));
        }
    }

    private static class FakeMedicamentRepository implements MedicamentRepository {
        @Override
        public Medicament save(Medicament medicament) {
            return medicament;
        }

        @Override
        public Medicament findById(Long id) {
            if (id == AMOXICILLINE) {
                return Medicament.builder().id(id).nom("Amoxicilline").dosage("500 mg").build();
            }
            if (id == INACTIF) {
                return Medicament.builder().id(id).nom("Ancien sirop").actif(false).build();
            }
            return null;
        }

        @Override
        public List<Medicament> findAll() {
            return List.of(findById(AMOXICILLINE), findById(INACTIF));
        }

        @Override
        public void updateStock(Long id, Integer stock) {
        }

        @Override
        public Medicament update(Medicament medicament) {
            return medicament;
        }
    }
}
