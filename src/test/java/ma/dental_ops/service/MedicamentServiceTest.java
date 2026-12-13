package ma.dental_ops.service;

import junit.framework.TestCase;
import ma.dental_ops.common.enums.StatutUtilisateur;
import ma.dental_ops.common.security.Session;
import ma.dental_ops.domain.Medicament;
import ma.dental_ops.repository.api.MedicamentRepository;
import ma.dental_ops.service.implementation.MedicamentServiceImpl;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static ma.dental_ops.service.ActeServiceTest.assertInvalide;
import static ma.dental_ops.service.ActeServiceTest.assertRefuse;
import static ma.dental_ops.service.ActeServiceTest.connecter;

/** US-10 / CA-25 : liste des médicaments ; seuls les actifs sont prescriptibles. Aucun accès MySQL. */
public class MedicamentServiceTest extends TestCase {

    private FakeMedicaments repository;
    private MedicamentServiceImpl service;

    @Override
    protected void setUp() {
        repository = new FakeMedicaments();
        service = new MedicamentServiceImpl(repository);
        connecter(StatutUtilisateur.MEDECIN);
    }

    @Override
    protected void tearDown() {
        Session.getInstance().deconnecter();
    }

    public void testAjoutActifParDefaut() {
        Medicament m = service.ajouterMedicament(Medicament.builder().nom("Paracétamol").actif(null).build());

        assertNotNull(m.getId());
        assertEquals(Boolean.TRUE, m.getActif());
    }

    public void testNomObligatoireEtStockPositif() {
        assertInvalide(() -> service.ajouterMedicament(Medicament.builder().nom(" ").build()), "Nom obligatoire");
        assertInvalide(() -> service.ajouterMedicament(Medicament.builder().nom("X").stock(-1).build()),
                "Stock invalide");
    }

    public void testDesactivationRetireDesMedicamentsProposes() {
        Medicament m = service.ajouterMedicament(Medicament.builder().nom("Ibuprofène").build());
        service.ajouterMedicament(Medicament.builder().nom("Amoxicilline").build());

        m.setActif(false);
        service.modifierMedicament(m);

        List<Medicament> proposes = service.afficherMedicamentsActifs();
        assertEquals(1, proposes.size());
        assertEquals("Amoxicilline", proposes.get(0).getNom());
        assertEquals(2, service.afficherTousLesMedicaments().size());
    }

    public void testModificationSansIdOuInconnueRefusee() {
        assertInvalide(() -> service.modifierMedicament(Medicament.builder().nom("X").build()), "ID obligatoire");
        assertInvalide(() -> service.modifierMedicament(Medicament.builder().id(9L).nom("X").build()),
                "Médicament introuvable");
    }

    public void testSecretaireNeGerePasLeReferentiel() {
        connecter(StatutUtilisateur.SECRETAIRE);

        assertRefuse(() -> service.ajouterMedicament(Medicament.builder().nom("X").build()));
        assertRefuse(() -> service.afficherTousLesMedicaments());
    }

    private static class FakeMedicaments implements MedicamentRepository {
        private final Map<Long, Medicament> donnees = new LinkedHashMap<>();
        private long prochainId = 1;

        @Override
        public Medicament save(Medicament m) {
            m.setId(prochainId++);
            donnees.put(m.getId(), m);
            return m;
        }

        @Override
        public Medicament findById(Long id) {
            return donnees.get(id);
        }

        @Override
        public List<Medicament> findAll() {
            return new ArrayList<>(donnees.values());
        }

        @Override
        public void updateStock(Long id, Integer stock) {
            donnees.get(id).setStock(stock);
        }

        @Override
        public Medicament update(Medicament m) {
            donnees.put(m.getId(), m);
            return m;
        }
    }
}
