package ma.dental_ops.service.shared.exception;

import java.sql.SQLException;

/**
 * La base de données ne répond pas (MySQL arrêté, réseau coupé). Ce n'est pas un refus
 * métier : l'écran garde la saisie et propose « Réessayer ».
 */
public class BaseIndisponibleException extends ServiceException {

    public static final String MESSAGE = "La base de données est indisponible. Vérifiez que MySQL est démarré.";

    public BaseIndisponibleException(Throwable cause) {
        super(MESSAGE, cause);
    }

    /** Relance l'erreur sous ce type si elle vient d'une panne de connexion ; sinon ne fait rien. */
    public static void siPanne(RuntimeException erreur) {
        if (estPanne(erreur)) {
            throw new BaseIndisponibleException(erreur);
        }
    }

    /** Vrai si une erreur SQL de connexion (SQLState 08xxx) est à l'origine de l'erreur. */
    public static boolean estPanne(Throwable erreur) {
        for (Throwable t = erreur; t != null; t = t.getCause()) {
            if (t instanceof BaseIndisponibleException) return true;
            if (t instanceof SQLException sql && sql.getSQLState() != null && sql.getSQLState().startsWith("08")) {
                return true;
            }
        }
        return false;
    }
}
