package ma.dental_ops;

import junit.framework.TestCase;
import ma.dental_ops.common.enums.StatutUtilisateur;
import ma.dental_ops.common.security.AccesRefuseException;
import ma.dental_ops.common.security.AuthenticationException;
import ma.dental_ops.common.security.Session;
import ma.dental_ops.domain.Cabinet;
import ma.dental_ops.domain.Utilisateur;
import ma.dental_ops.dto.cabinet.CabinetDto;
import ma.dental_ops.dto.utilisateur.UtilisateurCreateRequest;
import ma.dental_ops.dto.utilisateur.UtilisateurDto;
import ma.dental_ops.dto.utilisateur.UtilisateurUpdateRequest;
import ma.dental_ops.repository.api.CabinetRepository;
import ma.dental_ops.repository.api.UtilisateurRepository;
import ma.dental_ops.service.api.UtilisateurFormValidator;
import ma.dental_ops.service.implementation.AuthServiceImpl;
import ma.dental_ops.service.implementation.BCryptPasswordEncoder;
import ma.dental_ops.service.implementation.GestionComptesServiceImpl;
import ma.dental_ops.service.implementation.UtilisateurFormValidatorImpl;
import ma.dental_ops.service.shared.exception.ValidationException;
import ma.dental_ops.service.shared.transaction.TransactionCallback;
import ma.dental_ops.service.shared.transaction.TransactionManager;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** US-18 : CA-04, CA-05, CA-06, CA-07, mot de passe haché, accès réservé à l'administrateur. */
public class GestionComptesServiceTest extends TestCase {

    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(4);
    private MemoireRepository repository;
    private GestionComptesServiceImpl service;
    private Utilisateur medecin;
    private Utilisateur admin;
    private Cabinet cabinetEnregistre;
    private final CabinetRepository cabinetRepository = new CabinetRepository() {
        @Override public Cabinet find() { return cabinetEnregistre; }
        @Override public void save(Cabinet cabinet) { cabinetEnregistre = cabinet; }
    };

    @Override
    protected void setUp() {
        repository = new MemoireRepository();
        medecin = repository.ajouter("medecin", "medecin@dentalsoft.ma", StatutUtilisateur.MEDECIN, "Medecin123!");
        repository.ajouter("secretaire", "secretaire@dentalsoft.ma", StatutUtilisateur.SECRETAIRE, "Secretaire123!");
        admin = repository.ajouter("admin", "admin@dentalsoft.ma", StatutUtilisateur.ADMINISTRATEUR, "Admin123!");
        TransactionManager transactions = new TransactionManager() {
            @Override
            public <T> T executeInTransaction(TransactionCallback<T> callback) {
                try {
                    return callback.execute(null);
                } catch (RuntimeException e) {
                    throw e;
                } catch (Exception e) {
                    throw new IllegalStateException(e);
                }
            }
        };
        service = new GestionComptesServiceImpl(repository, encoder, new UtilisateurFormValidatorImpl(), transactions,
                cabinetRepository);
        Session.getInstance().connecter(admin);
    }

    @Override
    protected void tearDown() {
        Session.getInstance().deconnecter();
    }

    private UtilisateurCreateRequest demande(String login, String email, StatutUtilisateur role) {
        return new UtilisateurCreateRequest("Alaoui", "Sara", login, email, "0611223344",
                "Bonjour2026", "Bonjour2026", role, "Orthodontie", "ORDRE-002");
    }

    public void testCreerCompteApparaitDansLaListeEtMotDePasseHache() {
        UtilisateurDto cree = service.creerCompte(demande("sara", "Sara@DentalSoft.ma", StatutUtilisateur.MEDECIN));

        assertEquals("sara", cree.login());
        assertEquals("sara@dentalsoft.ma", cree.email());
        assertTrue(cree.actif());
        assertTrue(service.listerComptes().stream().anyMatch(c -> c.login().equals("sara")));

        Utilisateur enBase = repository.findByLogin("sara");
        assertFalse("Le mot de passe ne doit jamais être stocké en clair", "Bonjour2026".equals(enBase.getMotDePasse()));
        assertTrue(encoder.matches("Bonjour2026", enBase.getMotDePasse()));
        assertEquals(List.of("medecin:" + enBase.getIdUtilisateur() + ":ORDRE-002"), repository.fiches);
    }

    public void testLeCompteCreePeutSeConnecter() {
        service.creerCompte(demande("sara", "sara@dentalsoft.ma", StatutUtilisateur.SECRETAIRE));

        Utilisateur connecte = new AuthServiceImpl(repository, encoder).login("sara", "Bonjour2026");

        assertEquals(StatutUtilisateur.SECRETAIRE, connecte.getStatutUtilisateur());
        assertTrue(repository.fiches.get(0).startsWith("secretaire:"));
    }

    public void testLoginOuEmailDejaUtiliseRefuse() {
        ValidationException erreur = assertValidation(
                () -> service.creerCompte(demande("secretaire", "secretaire@dentalsoft.ma", StatutUtilisateur.SECRETAIRE)));

        assertEquals("Ce login est déjà utilisé.", erreur.getErreurs().get(UtilisateurFormValidator.CHAMP_LOGIN));
        assertEquals("Cette adresse e-mail est déjà utilisée.", erreur.getErreurs().get(UtilisateurFormValidator.CHAMP_EMAIL));
        assertEquals(3, repository.comptes.size());
    }

    public void testLoginEgalALEmailDUnAutreCompteRefuse() {
        ValidationException erreur = assertValidation(
                () -> service.creerCompte(demande("medecin@dentalsoft.ma", "autre@dentalsoft.ma", StatutUtilisateur.SECRETAIRE)));
        assertTrue(erreur.getErreurs().containsKey(UtilisateurFormValidator.CHAMP_LOGIN));
    }

    public void testErreursParChamp() {
        ValidationException erreur = assertValidation(() -> service.creerCompte(new UtilisateurCreateRequest(
                "", "Sara", "s", "pas-un-email", "abc", "court", "autre", null, null, null)));

        Map<String, String> champs = erreur.getErreurs();
        assertTrue(champs.containsKey(UtilisateurFormValidator.CHAMP_NOM));
        assertTrue(champs.containsKey(UtilisateurFormValidator.CHAMP_LOGIN));
        assertTrue(champs.containsKey(UtilisateurFormValidator.CHAMP_EMAIL));
        assertTrue(champs.containsKey(UtilisateurFormValidator.CHAMP_TELEPHONE));
        assertTrue(champs.containsKey(UtilisateurFormValidator.CHAMP_ROLE));
        assertTrue(champs.containsKey(UtilisateurFormValidator.CHAMP_MOT_DE_PASSE));
        assertFalse(champs.containsKey(UtilisateurFormValidator.CHAMP_PRENOM));
    }

    public void testCompteDesactiveNePeutPlusSeConnecter() {
        Utilisateur secretaire = repository.findByLogin("secretaire");

        service.desactiverCompte(secretaire.getIdUtilisateur());

        assertFalse(repository.findByLogin("secretaire").isActif());
        try {
            new AuthServiceImpl(repository, encoder).login("secretaire", "Secretaire123!");
            fail("Un compte désactivé ne doit plus pouvoir se connecter");
        } catch (AuthenticationException attendue) {
            // CA-05
        }

        service.activerCompte(secretaire.getIdUtilisateur());
        assertNotNull(new AuthServiceImpl(repository, encoder).login("secretaire", "Secretaire123!"));
    }

    public void testDernierMedecinProtege() {
        // medecin est le seul médecin actif : il ne peut pas perdre son rôle (CA-05 / CA-06).
        ValidationException role = assertValidation(() -> service.modifierCompte(new UtilisateurUpdateRequest(
                medecin.getIdUtilisateur(), "Rachki", "Hiba", "medecin@dentalsoft.ma", null, StatutUtilisateur.SECRETAIRE)));
        assertEquals("Le dernier médecin actif doit garder ce rôle.",
                role.getErreurs().get(UtilisateurFormValidator.CHAMP_ROLE));

        // Deux médecins : l'un peut désactiver l'autre...
        Utilisateur medecin2 = repository.ajouter("medecin2", "medecin2@dentalsoft.ma", StatutUtilisateur.MEDECIN, "Medecin2026");
        service.desactiverCompte(medecin2.getIdUtilisateur());
        assertFalse(repository.findByLogin("medecin2").isActif());

        // ...mais pas le dernier actif.
        service.activerCompte(medecin2.getIdUtilisateur());
        repository.updateActif(medecin.getIdUtilisateur(), false);
        ValidationException erreur = assertValidation(() -> service.desactiverCompte(medecin2.getIdUtilisateur()));
        assertEquals("Le dernier médecin actif ne peut pas être désactivé.", erreur.getMessage());
        assertTrue(repository.findByLogin("medecin2").isActif());
    }

    public void testOnNePeutPasDesactiverSonPropreCompte() {
        repository.ajouter("admin2", "admin2@dentalsoft.ma", StatutUtilisateur.ADMINISTRATEUR, "Admin2026");
        ValidationException erreur = assertValidation(() -> service.desactiverCompte(admin.getIdUtilisateur()));
        assertEquals("Vous ne pouvez pas désactiver votre propre compte.", erreur.getMessage());
    }

    public void testModifierLeRoleSAppliqueALaProchaineConnexion() {
        Utilisateur secretaire = repository.findByLogin("secretaire");

        service.modifierCompte(new UtilisateurUpdateRequest(secretaire.getIdUtilisateur(), "Hajari", "Ihssan",
                "secretaire@dentalsoft.ma", "0600000001", StatutUtilisateur.MEDECIN));

        Utilisateur reconnecte = new AuthServiceImpl(repository, encoder).login("secretaire", "Secretaire123!");
        assertEquals(StatutUtilisateur.MEDECIN, reconnecte.getStatutUtilisateur());
        assertTrue(repository.fiches.get(0).startsWith("medecin:"));
    }

    public void testReinitialiserLeMotDePasse() {
        Utilisateur secretaire = repository.findByLogin("secretaire");

        service.reinitialiserMotDePasse(secretaire.getIdUtilisateur(), "Nouveau2026", "Nouveau2026");

        assertNotNull(new AuthServiceImpl(repository, encoder).login("secretaire", "Nouveau2026"));
        Session.getInstance().connecter(admin); // login() a ouvert la session de la secrétaire
        ValidationException erreur = assertValidation(
                () -> service.reinitialiserMotDePasse(secretaire.getIdUtilisateur(), "Nouveau2026", "Different1"));
        assertTrue(erreur.getErreurs().containsKey(UtilisateurFormValidator.CHAMP_CONFIRMATION));
    }

    public void testReserveALAdministrateur() {
        Session.getInstance().connecter(repository.findByLogin("secretaire"));
        try {
            service.listerComptes();
            fail("Une secrétaire ne doit pas gérer les comptes");
        } catch (AccesRefuseException attendue) {
            // BNF-01
        }
        Session.getInstance().deconnecter();
        try {
            service.creerCompte(demande("x", "x@dentalsoft.ma", StatutUtilisateur.SECRETAIRE));
            fail("Aucune action sans session");
        } catch (AccesRefuseException attendue) {
            assertEquals(3, repository.comptes.size());
        }
    }

    public void testLeMedecinNeGerePlusLesComptes() {
        Session.getInstance().connecter(medecin);
        try {
            service.listerComptes();
            fail("Seul l'administrateur gère les comptes");
        } catch (AccesRefuseException attendue) {
            // BNF-01
        }
        try {
            service.enregistrerParametresCabinet(new CabinetDto("Cabinet", null, null, null, null));
            fail("Seul l'administrateur modifie les paramètres du cabinet");
        } catch (AccesRefuseException attendue) {
            assertNull(cabinetEnregistre);
        }
    }

    public void testDernierAdministrateurProtege() {
        ValidationException role = assertValidation(() -> service.modifierCompte(new UtilisateurUpdateRequest(
                admin.getIdUtilisateur(), "Admin", "DentalSoft", "admin@dentalsoft.ma", null, StatutUtilisateur.MEDECIN)));
        assertEquals("Le dernier administrateur actif doit garder ce rôle.",
                role.getErreurs().get(UtilisateurFormValidator.CHAMP_ROLE));

        // Le compte global reste distinct même en présence de deux administrateurs.
        repository.ajouter("admin2", "admin2@dentalsoft.ma", StatutUtilisateur.ADMINISTRATEUR, "Admin2026");
        assertValidation(() -> service.modifierCompte(new UtilisateurUpdateRequest(
                admin.getIdUtilisateur(), "Admin", "DentalSoft", "admin@dentalsoft.ma", null, StatutUtilisateur.MEDECIN)));
        assertEquals(2, repository.countAdministrateursActifs());
    }

    public void testUnAdministrateurPeutEtreCreeSansFiche() {
        UtilisateurDto cree = service.creerCompte(demande("chef", "chef@dentalsoft.ma", StatutUtilisateur.ADMINISTRATEUR));
        assertEquals(StatutUtilisateur.ADMINISTRATEUR, cree.role());
        assertTrue(repository.fiches.isEmpty());
    }

    public void testLaListeNExposeJamaisLeMotDePasse() {
        for (java.lang.reflect.RecordComponent composant : UtilisateurDto.class.getRecordComponents()) {
            assertFalse(composant.getName().toLowerCase().contains("passe"));
        }
    }

    // ----- CA-07 : paramètres du cabinet -----

    public void testParametresCabinetVidesAvantPremiereSaisie() {
        assertEquals("", service.getParametresCabinet().nom());
    }

    public void testParametresCabinetEnregistresPuisRelus() {
        service.enregistrerParametresCabinet(new CabinetDto("  Cabinet Al Amal ", "Rabat", "0537000000",
                "contact@alamal.ma", ""));

        CabinetDto relu = service.getParametresCabinet();
        assertEquals("Cabinet Al Amal", relu.nom());
        assertEquals("contact@alamal.ma", relu.email());
        assertNull(relu.logoChemin());
    }

    public void testParametresCabinetErreursParChamp() {
        ValidationException erreur = assertValidation(() -> service.enregistrerParametresCabinet(
                new CabinetDto("Cabinet", null, "abc", "pas-un-email", null)));
        assertTrue(erreur.getErreurs().containsKey(UtilisateurFormValidator.CHAMP_TELEPHONE));
        assertTrue(erreur.getErreurs().containsKey(UtilisateurFormValidator.CHAMP_EMAIL));

        ValidationException sansNom = assertValidation(() -> service.enregistrerParametresCabinet(
                new CabinetDto("", null, null, null, null)));
        assertTrue(sansNom.getErreurs().containsKey(UtilisateurFormValidator.CHAMP_NOM));
        assertNull(cabinetEnregistre);
    }

    public void testParametresCabinetReservesALAdministrateur() {
        Session.getInstance().connecter(repository.findByLogin("secretaire"));
        try {
            service.enregistrerParametresCabinet(new CabinetDto("Cabinet", null, null, null, null));
            fail("Une secrétaire ne doit pas modifier les paramètres du cabinet");
        } catch (AccesRefuseException attendue) {
            assertNull(cabinetEnregistre);
        }
    }

    private static ValidationException assertValidation(Runnable action) {
        try {
            action.run();
        } catch (ValidationException attendue) {
            return attendue;
        }
        fail("Une ValidationException était attendue");
        return null;
    }

    /** Dépôt en mémoire qui imite UtilisateurRepositoryImplt. */
    private final class MemoireRepository implements UtilisateurRepository {
        private final Map<Long, Utilisateur> comptes = new LinkedHashMap<>();
        private final List<String> fiches = new ArrayList<>();
        private long sequence = 1;

        Utilisateur ajouter(String login, String email, StatutUtilisateur role, String motDePasse) {
            Utilisateur u = Utilisateur.builder().nomUtilisateur(login).prenomUtilisateur("Test")
                    .login(login).email(email).motDePasse(encoder.encode(motDePasse))
                    .statutUtilisateur(role).actif(true).build();
            return save(u);
        }

        @Override public List<Utilisateur> findAllUtilisateurs() { return new ArrayList<>(comptes.values()); }
        @Override public Utilisateur findUtilisateurById(Long id) { return comptes.get(id); }
        @Override public Utilisateur findByLogin(String login) {
            return comptes.values().stream().filter(u -> Objects.equals(u.getLogin(), login)).findFirst().orElse(null);
        }
        @Override public Utilisateur findByEmail(String email) {
            return comptes.values().stream().filter(u -> Objects.equals(u.getEmail(), email)).findFirst().orElse(null);
        }
        @Override public Utilisateur save(Utilisateur u) {
            u.setIdUtilisateur(sequence++);
            comptes.put(u.getIdUtilisateur(), u);
            return u;
        }
        @Override public void updateProfile(Long id, String nom, String prenom, String telephone) { }
        @Override public Utilisateur save(Utilisateur u, Connection c) { return save(u); }
        @Override public void update(Utilisateur u, Connection c) { comptes.put(u.getIdUtilisateur(), u); }
        @Override public void updateActif(Long id, boolean actif) { comptes.get(id).setActif(actif); }
        @Override public void updateMotDePasse(Long id, String hash) { comptes.get(id).setMotDePasse(hash); }
        @Override public long countMedecinsActifs() {
            return comptes.values().stream()
                    .filter(u -> u.isActif() && u.getStatutUtilisateur() == StatutUtilisateur.MEDECIN).count();
        }
        @Override public void creerProfilMedecin(Long id, String specialite, String numeroOrdre, Connection c) {
            fiches.add("medecin:" + id + ":" + numeroOrdre);
        }
        @Override public void creerProfilSecretaire(Long id, String telephone, Connection c) {
            fiches.add("secretaire:" + id);
        }
    }
}
