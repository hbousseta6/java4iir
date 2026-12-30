package ma.dental_ops.config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Fabrique JDBC unique de l'application.
 *
 * <p>La fabrique est un singleton, mais chaque appel a
 * {@link #createConnection()} retourne une nouvelle connexion que l'appelant
 * doit fermer.</p>
 */
public final class JdbcConnectionFactory {

    private static final JdbcConnectionFactory INSTANCE = new JdbcConnectionFactory();

    private final String url;
    private final String user;
    private final String password;

    private JdbcConnectionFactory() {
        // Configuration externe (à côté du JAR), voir AppConfig.
        Properties properties = AppConfig.load();
        // Puis récuperer le driver , url , user , et password
        String driver = requiredProperty(properties, "dataSource.driver");
        url = requiredProperty(properties, "dataSource.url");
        user = requiredProperty(properties, "dataSource.user");
        password = propertyAllowingEmptyValue(properties, "dataSource.pass");

        // try catch pour verifier l'existance du driver jdbc
        try {
            Class.forName(driver);
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException("Pilote JDBC introuvable : " + driver, e);
        }
    }

    public static JdbcConnectionFactory getInstance() {
        return INSTANCE;
    }
    // Contact avec my sql pour la connection
    public Connection createConnection() throws SQLException {
        Connection c = DriverManager.getConnection(url, user, password);
        var session = ma.dental_ops.common.security.Session.getInstance();
        var u = session.getUtilisateurConnecte();
        if (u == null) return c; // Authentification uniquement, vues métier fermées.
        try {
            boolean admin = u.getStatutUtilisateur() == ma.dental_ops.common.enums.StatutUtilisateur.ADMINISTRATEUR;
            try (var p = c.prepareStatement("""
                    SELECT u.cabinet_id FROM base_utilisateur u LEFT JOIN cabinet c ON c.id_cabinet=u.cabinet_id
                    WHERE u.id_utilisateur=? AND u.actif=1 AND u.statut_utilisateur=? AND u.revision=?
                    AND (u.statut_utilisateur='ADMINISTRATEUR' OR (c.actif=1 AND c.revision=? AND c.id_cabinet=?))
                    """)) {
                p.setLong(1,u.getIdUtilisateur());
                p.setString(2,u.getStatutUtilisateur().name());
                p.setLong(3,u.getRevisionCompte());
                p.setLong(4,u.getRevisionCabinet());
                p.setObject(5,u.getCabinetId());
                try (var rs = p.executeQuery()) {
                    if (!rs.next()) throw new java.sql.SQLInvalidAuthorizationSpecException("Session expirée");
                }
            }
            try (var p = c.prepareStatement("SET @acteur=?, @administration=?, @cabinet=?, @comptes=?")) {
                p.setLong(1,u.getIdUtilisateur());
                p.setBoolean(2,admin);
                p.setObject(3,admin ? null : u.getCabinetId());
                p.setLong(4,admin ? session.cibleComptes() : u.getCabinetId());
                p.execute();
            }
            return c;
        } catch (SQLException | RuntimeException e) {
            c.close();
            throw e;
        }
    }

    private static String requiredProperty(Properties properties, String key) {
        String value = AppConfig.get(properties, key);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Propriete obligatoire absente : " + key
                    + " (fichier : " + AppConfig.source() + ")");
        }
        return value.trim();
    }

    private static String propertyAllowingEmptyValue(Properties properties, String key) {
        String value = AppConfig.get(properties, key);
        if (value == null) {
            throw new IllegalStateException("Propriete obligatoire absente : " + key
                    + " (fichier : " + AppConfig.source() + ")");
        }
        return value.trim();
    }
}
