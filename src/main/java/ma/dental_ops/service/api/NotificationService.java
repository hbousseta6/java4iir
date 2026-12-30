package ma.dental_ops.service.api;

import ma.dental_ops.domain.Notification;

import java.util.List;

/** Notifications de l'utilisateur connecté : chacun ne voit que les siennes. */
public interface NotificationService {
    List<Notification> nonLues();

    void marquerLue(Long notificationId);
}
