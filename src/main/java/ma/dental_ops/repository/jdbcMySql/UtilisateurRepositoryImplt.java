package ma.dental_ops.repository.jdbcMySql;

import ma.dental_ops.common.enums.StatutUtilisateur;
import ma.dental_ops.config.JdbcConnectionFactory;
import ma.dental_ops.domain.Utilisateur;
import ma.dental_ops.repository.api.UtilisateurRepository;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class UtilisateurRepositoryImplt implements UtilisateurRepository {

    private final JdbcConnectionFactory connectionFactory;

    public UtilisateurRepositoryImplt() {
        this(JdbcConnectionFactory.getInstance());
    }

    public UtilisateurRepositoryImplt(JdbcConnectionFactory connectionFactory) {
        this.connectionFactory = java.util.Objects.requireNonNull(connectionFactory);
    }

    private static final String SELECT_COLUMNS =
            "id_utilisateur, nom_utilisateur, prenom_utilisateur, " +
                    "login, email, telephone, mot_de_passe, statut_utilisateur, actif";

    @Override
    public List<Utilisateur> findAllUtilisateurs() {
        String sql = "SELECT " + SELECT_COLUMNS + " FROM utilisateur ORDER BY nom_utilisateur, prenom_utilisateur";
        List<Utilisateur> utilisateurs = new ArrayList<>();

        try (Connection connection = connectionFactory.createConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                utilisateurs.add(mapRow(resultSet));
            }
            return utilisateurs;

        } catch (SQLException e) {
            throw new RuntimeException(
                    "Erreur lors de la récupération des utilisateurs", e);
        }
    }

    @Override
    public Utilisateur findUtilisateurById(Long idUtilisateur) {
        if (idUtilisateur == null) {
            return null;
        }
        return rechercher(
                "SELECT " + SELECT_COLUMNS +
                        " FROM base_utilisateur WHERE id_utilisateur = ? AND (id_utilisateur = @acteur OR cabinet_id = @comptes OR (@comptes=0 AND cabinet_id IS NULL))",
                idUtilisateur
        );
    }

    @Override
    public Utilisateur findByLogin(String login) {
        if (login == null) {
            return null;
        }
        return rechercher(
                "SELECT " + SELECT_COLUMNS +
                        " FROM base_utilisateur WHERE login = ? AND (@administration=1 OR cabinet_id=@cabinet)",
                login
        );
    }

    @Override
    public Utilisateur findByEmail(String email) {
        if (email == null) {
            return null;
        }
        return rechercher(
                "SELECT " + SELECT_COLUMNS +
                        " FROM base_utilisateur WHERE email = ? AND (@administration=1 OR cabinet_id=@cabinet)",
                email
        );
    }

    @Override
    public Utilisateur authentifierParIdentifiant(String identifiant) {
        if (identifiant == null || identifiant.isBlank()) return null;
        String sql = """
                SELECT u.*, COALESCE(c.revision,0) AS revision_cabinet
                FROM base_utilisateur u LEFT JOIN cabinet c ON c.id_cabinet=u.cabinet_id
                WHERE (u.login=? OR u.email=?) AND (u.statut_utilisateur='ADMINISTRATEUR' OR c.actif=1)
                ORDER BY (u.login=?) DESC LIMIT 1
                """;
        try (var c = connectionFactory.createConnection(); var p = c.prepareStatement(sql)) {
            for (int i=1; i<=3; i++) p.setString(i, identifiant.trim());
            try (var rs = p.executeQuery()) {
                if (!rs.next()) return null;
                var u = mapRow(rs);
                u.setCabinetId(rs.getObject("cabinet_id",Long.class));
                u.setRevisionCompte(rs.getLong("revision"));
                u.setRevisionCabinet(rs.getLong("revision_cabinet"));
                return u;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Lecture impossible. Vérifiez la migration V13.", e);
        }
    }

    private Utilisateur rechercher(String sql, Object valeur) {
        try (Connection connection = connectionFactory.createConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setObject(1, valeur);

            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? mapRow(resultSet) : null;
            }

        } catch (SQLException e) {
            throw new RuntimeException(
                    "Erreur lors de la recherche de l'utilisateur", e);
        }
    }

    @Override
    public Utilisateur save(Utilisateur utilisateur) {
        try (Connection connection = connectionFactory.createConnection()) {
            return save(utilisateur, connection);
        } catch (SQLException e) {
            throw new RuntimeException(
                    "Erreur lors de l'enregistrement de l'utilisateur", e);
        }
    }

    @Override
    public Utilisateur save(Utilisateur utilisateur, Connection connection) {
        String sql =
                "INSERT INTO utilisateur " +
                        "(nom_utilisateur, prenom_utilisateur, login, email, " +
                        "telephone, mot_de_passe, statut_utilisateur, actif) " +
                        "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";

        try (PreparedStatement statement = connection.prepareStatement(
                sql, Statement.RETURN_GENERATED_KEYS)) {

            statement.setString(1, utilisateur.getNomUtilisateur());
            statement.setString(2, utilisateur.getPrenomUtilisateur());
            statement.setString(3, utilisateur.getLogin());
            statement.setString(4, utilisateur.getEmail());
            statement.setString(5, utilisateur.getTelephone());
            statement.setString(6, utilisateur.getMotDePasse());
            statement.setString(7, utilisateur.getStatutUtilisateur().name());
            statement.setBoolean(8, utilisateur.isActif());

            statement.executeUpdate();

            try (ResultSet generatedKeys = statement.getGeneratedKeys()) {
                if (generatedKeys.next()) {
                    utilisateur.setIdUtilisateur(generatedKeys.getLong(1));
                }
            }
            return utilisateur;

        } catch (SQLIntegrityConstraintViolationException e) {
            throw new IllegalArgumentException("Ce login ou cette adresse e-mail est déjà utilisé.", e);
        } catch (SQLException e) {
            throw new RuntimeException(
                    "Erreur lors de l'enregistrement de l'utilisateur", e);
        }
    }

    @Override
    public void updateProfile(
            Long utilisateurId,
            String nom,
            String prenom,
            String telephone) {

        updateProfile(utilisateurId, nom, prenom, telephone, null);
    }

    @Override
    public void updateProfile(Long utilisateurId, String nom, String prenom, String telephone, String email) {
        String sql =
                "UPDATE base_utilisateur " +
                        "SET nom_utilisateur = ?, prenom_utilisateur = ?, telephone = ?, email = COALESCE(?, email) " +
                        "WHERE id_utilisateur = ? AND id_utilisateur = @acteur";

        try (Connection connection = connectionFactory.createConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, nom);
            statement.setString(2, prenom);
            statement.setString(3, telephone);
            statement.setString(4, email);
            statement.setObject(5, utilisateurId);

            if (statement.executeUpdate() != 1) {
                throw new IllegalArgumentException("Utilisateur introuvable");
            }

        } catch (SQLException e) {
            if (e.getErrorCode() == 1062 || "23505".equals(e.getSQLState())) {
                throw new IllegalArgumentException("Adresse e-mail déjà utilisée", e);
            }
            throw new RuntimeException(
                    "Erreur lors de la mise à jour du profil", e);
        }
    }

    @Override
    public void update(Utilisateur utilisateur, Connection connection) {
        String sql = "UPDATE utilisateur SET nom_utilisateur = ?, prenom_utilisateur = ?, "
                + "email = ?, telephone = ?, statut_utilisateur = ? WHERE id_utilisateur = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, utilisateur.getNomUtilisateur());
            statement.setString(2, utilisateur.getPrenomUtilisateur());
            statement.setString(3, utilisateur.getEmail());
            statement.setString(4, utilisateur.getTelephone());
            statement.setString(5, utilisateur.getStatutUtilisateur().name());
            statement.setLong(6, utilisateur.getIdUtilisateur());
            if (statement.executeUpdate() != 1) {
                throw new IllegalArgumentException("Utilisateur introuvable");
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            throw new IllegalArgumentException("Cette adresse e-mail est déjà utilisée.", e);
        } catch (SQLException e) {
            throw new RuntimeException("Erreur lors de la modification du compte", e);
        }
    }

    @Override
    public void updateActif(Long utilisateurId, boolean actif) {
        executerMiseAJour("UPDATE utilisateur SET actif = ? WHERE id_utilisateur = ?",
                "Erreur lors du changement d'état du compte", actif, utilisateurId);
    }

    @Override
    public void updateMotDePasse(Long utilisateurId, String motDePasseHache) {
        executerMiseAJour("UPDATE base_utilisateur SET mot_de_passe = ? WHERE id_utilisateur = ? AND (id_utilisateur=@acteur OR (@administration=1 AND (cabinet_id=@comptes OR (@comptes=0 AND cabinet_id IS NULL))))",
                "Erreur lors du changement de mot de passe", motDePasseHache, utilisateurId);
    }

    @Override
    public long countMedecinsActifs() {
        String sql = "SELECT COUNT(*) FROM utilisateur "
                + "WHERE statut_utilisateur = 'MEDECIN' AND actif = TRUE";
        try (Connection connection = connectionFactory.createConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            return resultSet.next() ? resultSet.getLong(1) : 0;
        } catch (SQLException e) {
            throw new RuntimeException("Erreur lors du comptage des médecins", e);
        }
    }

    @Override
    public void creerProfilMedecin(Long utilisateurId, String specialite, String numeroOrdre,
                                   Connection connection) {
        String sql = "INSERT INTO medecin (utilisateur_id, specialite, numero_ordre) "
                + "SELECT ?, ?, ? FROM DUAL "
                + "WHERE NOT EXISTS (SELECT 1 FROM medecin WHERE utilisateur_id = ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, utilisateurId);
            statement.setString(2, specialite);
            statement.setString(3, numeroOrdre);
            statement.setLong(4, utilisateurId);
            statement.executeUpdate();
        } catch (SQLIntegrityConstraintViolationException e) {
            throw new IllegalArgumentException("Ce numéro d'ordre est déjà utilisé.", e);
        } catch (SQLException e) {
            throw new RuntimeException("Erreur lors de la création de la fiche médecin", e);
        }
    }

    @Override
    public void creerProfilSecretaire(Long utilisateurId, String telephone, Connection connection) {
        String sql = "INSERT INTO secretaire (utilisateur_id, telephone) "
                + "SELECT ?, ? FROM DUAL "
                + "WHERE NOT EXISTS (SELECT 1 FROM secretaire WHERE utilisateur_id = ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, utilisateurId);
            statement.setString(2, telephone);
            statement.setLong(3, utilisateurId);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Erreur lors de la création de la fiche secrétaire", e);
        }
    }

    private void executerMiseAJour(String sql, String messageErreur, Object valeur, Long utilisateurId) {
        try (Connection connection = connectionFactory.createConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setObject(1, valeur);
            statement.setObject(2, utilisateurId);
            if (statement.executeUpdate() != 1) {
                throw new IllegalArgumentException("Utilisateur introuvable");
            }
        } catch (SQLException e) {
            throw new RuntimeException(messageErreur, e);
        }
    }

    private Utilisateur mapRow(ResultSet resultSet) throws SQLException {
        return Utilisateur.builder()
                .idUtilisateur(resultSet.getLong("id_utilisateur"))
                .nomUtilisateur(resultSet.getString("nom_utilisateur"))
                .prenomUtilisateur(resultSet.getString("prenom_utilisateur"))
                .login(resultSet.getString("login"))
                .email(resultSet.getString("email"))
                .telephone(resultSet.getString("telephone"))
                .motDePasse(resultSet.getString("mot_de_passe"))
                .statutUtilisateur(StatutUtilisateur.valueOf(
                        resultSet.getString("statut_utilisateur")))
                .actif(resultSet.getBoolean("actif"))
                .build();
    }
}
