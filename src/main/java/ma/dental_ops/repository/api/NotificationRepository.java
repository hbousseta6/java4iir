package ma.dental_ops.repository.api;

import ma.dental_ops.domain.Notification;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

public interface NotificationRepository {
    /** Une notification par secrétaire active, dans la transaction de l'appelant. */
    void notifierSecretaires(Connection connection, String titre, String message) throws SQLException;

    /** Notifications non lues de l'utilisateur, la plus récente d'abord. */
    List<Notification> findNonLues(Long utilisateurId);

    /** Ne modifie rien si la notification appartient à un autre utilisateur. */
    void marquerLue(Long notificationId, Long utilisateurId);
}
