package ma.dental_ops.ui.controller;

import ma.dental_ops.domain.Notification;
import ma.dental_ops.service.api.NotificationService;

import java.util.List;
import java.util.Objects;

public class NotificationController {
    private final NotificationService service;

    public NotificationController(NotificationService service) {
        this.service = Objects.requireNonNull(service);
    }

    public List<Notification> nonLues() {
        return service.nonLues();
    }

    public void marquerLue(Long notificationId) {
        service.marquerLue(notificationId);
    }
}
