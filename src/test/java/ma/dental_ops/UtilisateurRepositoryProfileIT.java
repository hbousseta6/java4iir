package ma.dental_ops;

import junit.framework.TestCase;
import ma.dental_ops.common.security.Session;
import ma.dental_ops.service.implementation.UtilisateurServiceImpl;
import ma.dental_ops.common.enums.StatutUtilisateur;
import ma.dental_ops.domain.Utilisateur;
import ma.dental_ops.repository.jdbcMySql.UtilisateurRepositoryImplt;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;

/** JDBC integration test using an isolated in-memory database; no local MySQL is required. */
public class UtilisateurRepositoryProfileIT extends TestCase {
    private static final String URL = "jdbc:h2:mem:dental_profile_test;MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE";

    @Override
    protected void setUp() throws Exception {
        try (Connection connection = DriverManager.getConnection(URL, "sa", "");
             Statement statement = connection.createStatement()) {
            statement.execute("DROP TABLE IF EXISTS utilisateur");
            statement.execute("CREATE TABLE utilisateur ("
                    + "id_utilisateur BIGINT PRIMARY KEY, nom_utilisateur VARCHAR(100) NOT NULL, "
                    + "prenom_utilisateur VARCHAR(100) NOT NULL, email VARCHAR(150) NOT NULL UNIQUE, "
                    + "login VARCHAR(150) NOT NULL, actif BOOLEAN NOT NULL, telephone VARCHAR(20), mot_de_passe VARCHAR(255) NOT NULL, "
                    + "statut_utilisateur VARCHAR(30) NOT NULL)");
            statement.execute("INSERT INTO utilisateur VALUES "
                    + "(7, 'Avant', 'Test', 'login@example.com', 'personnel', TRUE, '0600000000', 'hash', 'SECRETAIRE')");
        }
    }

    public void testProfileEmail() throws Exception {
        try (Connection c = DriverManager.getConnection(URL, "sa", "");
             Statement s = c.createStatement()) {
            s.execute("INSERT INTO utilisateur VALUES "
                    + "(8, 'Autre', 'Test', 'autre@example.com', 'autre', TRUE, NULL, 'hash', 'MEDECIN')");
        }
        var repo = new UtilisateurRepositoryImplt();
        var service = new UtilisateurServiceImpl(repo);
        Session.getInstance().connecter(repo.findUtilisateurById(7L));
        try {
            for (String email : new String[]{"", "invalide", "autre@example.com"}) {
                try {
                    service.updateProfile(7L, "Refus", "Test", null, email);
                    fail("Adresse acceptée à tort");
                } catch (IllegalArgumentException attendu) {
                    assertEquals("Avant", repo.findUtilisateurById(7L).getNomUtilisateur());
                }
            }
            try {
                service.updateProfile(8L, "Refus", "Test", null, "test@example.com");
                fail("Modification du profil d’un tiers");
            } catch (SecurityException attendu) {
                assertEquals("Autre", repo.findUtilisateurById(8L).getNomUtilisateur());
            }
            service.updateProfile(7L, "Après", "Test", "0612345678", " nouveau@example.com ");
            var profil = repo.findUtilisateurById(7L);
            assertEquals("nouveau@example.com", profil.getEmail());
            assertEquals("personnel", profil.getLogin());
            assertEquals("hash", profil.getMotDePasse());
            assertEquals(StatutUtilisateur.SECRETAIRE, profil.getStatutUtilisateur());
        } finally {
            Session.getInstance().deconnecter();
        }
    }

    public void testProfileCoordinatesPersistAfterReloadWithoutChangingLoginOrRole() {
        UtilisateurRepositoryImplt repository = new UtilisateurRepositoryImplt();
        repository.updateProfile(7L, "Nouveau", "Nom", "0612345678");

        Utilisateur reloaded = repository.findUtilisateurById(7L);
        assertEquals("Nouveau", reloaded.getNomUtilisateur());
        assertEquals("Nom", reloaded.getPrenomUtilisateur());
        assertEquals("0612345678", reloaded.getTelephone());
        assertEquals("login@example.com", reloaded.getEmail());
        assertEquals("personnel", reloaded.getLogin());
        assertEquals("hash", reloaded.getMotDePasse());
        assertEquals(StatutUtilisateur.SECRETAIRE, reloaded.getStatutUtilisateur());
    }
}
