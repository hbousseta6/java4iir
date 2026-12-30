package ma.dental_ops.domain;

import java.time.LocalDateTime;

/** Message adressé à un utilisateur, affiché par la cloche de la fenêtre principale. */
public record Notification(Long id, String titre, String message, LocalDateTime date) { }
