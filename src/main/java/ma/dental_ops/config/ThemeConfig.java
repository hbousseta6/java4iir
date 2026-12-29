package ma.dental_ops.config;

import com.formdev.flatlaf.FlatDarkLaf;
import com.formdev.flatlaf.FlatLightLaf;
import ma.dental_ops.ui.view.charte.Charte;
import ma.dental_ops.ui.view.charte.ThemeApp;

import javax.swing.UIManager;
import java.util.function.Supplier;

/**
 * Thème global de l'application (T15 / SCRUM-153) : FlatLaf clair, angles
 * arrondis de 10 px et couleurs de la charte Dental Soft.
 * À appeler au démarrage, puis à chaque changement de thème, avant de créer les fenêtres.
 */
public final class ThemeConfig {

    private static final int ARRONDI = 10;
    private static final String[] FONDS = {"TextField.background", "FormattedTextField.background",
            "PasswordField.background", "TextArea.background", "Table.background", "List.background",
            "ComboBox.background", "Spinner.background", "PopupMenu.background", "Viewport.background"};

    private ThemeConfig() {
        // Classe utilitaire
    }

    /** Thème de départ (écran de connexion) : la charte d'origine. */
    public static void appliquer() {
        appliquer(ThemeApp.TURQUOISE);
    }

    /**
     * Crée un écran qui a ses propres couleurs claires (Factures) : dans le thème sombre,
     * ses composants sont construits avec les réglages d'origine pour rester lisibles.
     */
    public static <T> T avecThemeClair(Supplier<T> fabrique) {
        ThemeApp actuel = Charte.theme();
        if (!actuel.estSombre()) {
            return fabrique.get();
        }
        appliquer();
        try {
            return fabrique.get();
        } finally {
            appliquer(actuel);
        }
    }

    public static void appliquer(ThemeApp theme) {
        Charte.appliquer(theme);
        if (theme.estSombre()) {
            FlatDarkLaf.setup();
        } else {
            FlatLightLaf.setup();
        }
        // Thème sombre : même fond que les cartes ; null = valeur habituelle de FlatLaf
        for (String cle : FONDS) {
            UIManager.put(cle, theme.estSombre() ? Charte.BLANC : null);
        }

        UIManager.put("defaultFont", Charte.TEXTE_NORMAL);

        // Angles arrondis
        UIManager.put("Component.arc", ARRONDI);
        UIManager.put("Button.arc", ARRONDI);
        UIManager.put("TextComponent.arc", ARRONDI);
        UIManager.put("ScrollBar.thumbArc", ARRONDI);
        UIManager.put("Button.focusWidth", 0);
        UIManager.put("Component.focusWidth", 1);

        // Couleurs de la charte
        UIManager.put("Panel.background", Charte.FOND);
        UIManager.put("Label.foreground", Charte.TEXTE);
        UIManager.put("Component.accentColor", Charte.TURQUOISE);
        UIManager.put("Component.focusColor", Charte.TURQUOISE);
        UIManager.put("Component.borderColor", Charte.BORDURE);
        UIManager.put("Button.default.background", Charte.TURQUOISE);
        UIManager.put("Button.default.foreground", Charte.BLANC);
        // Bouton par défaut (OK des messages) : rester lisible quand il a le focus ou au survol
        UIManager.put("Button.default.focusedBackground", Charte.TURQUOISE);
        UIManager.put("Button.default.hoverBackground", Charte.TURQUOISE_FONCE);
        UIManager.put("Button.default.pressedBackground", Charte.PETROLE);
        UIManager.put("Button.default.borderColor", Charte.TURQUOISE);
        UIManager.put("Button.default.focusedBorderColor", Charte.TURQUOISE_FONCE);
        UIManager.put("Button.default.focusColor", Charte.TURQUOISE_CLAIR);
        UIManager.put("Button.default.boldText", true);
        UIManager.put("Table.selectionBackground", Charte.TURQUOISE_CLAIR);
        UIManager.put("Table.selectionForeground", Charte.TEXTE);
        UIManager.put("TableHeader.background", Charte.TURQUOISE_CLAIR);
        UIManager.put("TableHeader.foreground", Charte.PETROLE);
    }
}
