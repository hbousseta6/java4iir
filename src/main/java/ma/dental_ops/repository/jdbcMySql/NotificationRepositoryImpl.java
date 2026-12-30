package ma.dental_ops.repository.jdbcMySql;

import ma.dental_ops.config.JdbcConnectionFactory;
import ma.dental_ops.domain.Notification;
import ma.dental_ops.repository.api.NotificationRepository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class NotificationRepositoryImpl implements NotificationRepository {

    private final JdbcConnectionFactory connectionFactory;

    public NotificationRepositoryImpl(JdbcConnectionFactory connectionFactory) {
        this.connectionFactory = Objects.requireNonNull(connectionFactory);
    }

    @Override
    public void notifierSecretaires(Connection connection, String titre, String message) throws SQLException {
        String sql = """
                INSERT INTO notification (utilisateur_id, titre, message)
                SELECT id_utilisateur, ?, ? FROM utilisateur
                WHERE statut_utilisateur = 'SECRETAIRE' AND actif = TRUE
                """;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, titre);
            ps.setString(2, message);
            ps.executeUpdate();
        }
    }

    @Override
    public List<Notification> findNonLues(Long utilisateurId) {
        String sql = """
                SELECT id_notification, titre, message, date_creation FROM notification
                WHERE utilisateur_id = ? AND lu = FALSE ORDER BY id_notification DESC
                """;
        List<Notification> notifications = new ArrayList<>();
        try (Connection cn = connectionFactory.createConnection();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setLong(1, utilisateurId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    notifications.add(new Notification(rs.getLong("id_notification"), rs.getString("titre"),
                            rs.getString("message"), rs.getTimestamp("date_creation").toLocalDateTime()));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erreur lors du chargement des notifications", e);
        }
        return notifications;
    }

    @Override
    public void marquerLue(Long notificationId, Long utilisateurId) {
        String sql = "UPDATE notification SET lu = TRUE WHERE id_notification = ? AND utilisateur_id = ?";
        try (Connection cn = connectionFactory.createConnection();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setLong(1, notificationId);
            ps.setLong(2, utilisateurId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Erreur lors de la mise à jour de la notification", e);
        }
    }
}
