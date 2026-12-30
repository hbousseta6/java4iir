package ma.dental_ops.service.implementation;

import ma.dental_ops.common.security.Session;
import ma.dental_ops.domain.Notification;
import ma.dental_ops.repository.api.NotificationRepository;
import ma.dental_ops.service.api.NotificationService;

import java.util.List;
import java.util.Objects;

public class NotificationServiceImpl implements NotificationService {

    private final NotificationRepository repository;

    public NotificationServiceImpl(NotificationRepository repository) {
        this.repository = Objects.requireNonNull(repository);
    }

    @Override
    public List<Notification> nonLues() {
        return List.copyOf(repository.findNonLues(utilisateurConnecte()));
    }

    @Override
    public void marquerLue(Long notificationId) {
        Long utilisateurId = utilisateurConnecte();
        if (notificationId == null || notificationId <= 0) {
            throw new IllegalArgumentException("Notification invalide.");
        }
        repository.marquerLue(notificationId, utilisateurId);
    }

    private static Long utilisateurConnecte() {
        return Session.getInstance().exigerConnexion().getIdUtilisateur();
    }
}
