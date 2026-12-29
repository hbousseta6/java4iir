package ma.dental_ops.ui.view.agenda;

import ma.dental_ops.ui.view.charte.Charte;

import java.awt.Color;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Couleurs des statuts de rendez-vous et formats de date de l'agenda. */
final class StylesAgenda {

    static final Locale FR = Locale.FRENCH;
    static final DateTimeFormatter HEURE = DateTimeFormatter.ofPattern("HH:mm");
    static final DateTimeFormatter JOUR_COURT = DateTimeFormatter.ofPattern("EEE dd/MM", FR);
    static final DateTimeFormatter DATE_HEURE = DateTimeFormatter.ofPattern("EEE dd/MM HH:mm", FR);
    static final DateTimeFormatter MOIS_ANNEE = DateTimeFormatter.ofPattern("MMMM yyyy", FR);
    static final DateTimeFormatter JOUR_LONG = DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", FR);

    /** Fond d'une indisponibilité, selon le thème. */
    static Color grisIndispo() {
        return Charte.theme().estSombre() ? Charte.GRIS_CLAIR : new Color(0xE8EDEF);
    }

    static Color hachures() {
        return Charte.theme().estSombre() ? Charte.BORDURE : new Color(0xC9D3D7);
    }

    private StylesAgenda() {
    }

    /** {fond, accent, libellé} pour un statut. */
    static Object[] statut(String statut) {
        if (statut == null) {
            statut = "";
        }
        return switch (statut) {
            case "CONFIRME" -> new Object[]{Charte.VERT_CLAIR, Charte.VERT, "Confirmé"};
            case "ARRIVE" -> new Object[]{Charte.ORANGE_CLAIR, Charte.ORANGE, "Arrivé"};
            case "EN_COURS" -> new Object[]{Charte.ORANGE_CLAIR, Charte.ORANGE, "En cours"};
            case "TERMINE" -> new Object[]{Charte.GRIS_CLAIR, Charte.TEXTE_SECONDAIRE, "Terminé"};
            case "ANNULE" -> new Object[]{Charte.ROUGE_CLAIR, Charte.ROUGE, "Annulé"};
            case "ABSENT" -> new Object[]{Charte.ROUGE_CLAIR, Charte.ROUGE, "Absent"};
            default -> new Object[]{Charte.BLEU_CLAIR, Charte.BLEU, "Planifié"};
        };
    }

    static String majuscule(String s) {
        return s == null || s.isEmpty() ? "" : s.substring(0, 1).toUpperCase(FR) + s.substring(1);
    }
}
