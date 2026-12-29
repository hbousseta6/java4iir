package ma.dental_ops.ui.view.charte;

import javax.swing.text.StyleContext;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.io.InputStream;

/**
 * Polices de la marque, livrées avec l'application (dossier {@code /fonts}, licence libre OFL) :
 * Manrope pour les titres, Inter pour le texte, les menus et les tableaux.
 * Les chiffres d'Inter ont tous la même largeur : les montants restent alignés.
 */
public final class Typographie {

    private static final String FAMILLE_TEXTE = "Inter DS";
    private static final String FAMILLE_TITRE = "Manrope DS";
    /** Utilisée si un fichier de police manque. */
    private static final String FAMILLE_SECOURS = "Segoe UI";

    private static final boolean TEXTE_CHARGE = charger("InterDS-Regular.ttf") & charger("InterDS-Bold.ttf");
    private static final boolean TITRE_CHARGE = charger("ManropeDS-Bold.ttf");

    private static final Font NORMAL = police(TEXTE_CHARGE ? FAMILLE_TEXTE : FAMILLE_SECOURS, Font.PLAIN);
    private static final Font GRAS = police(TEXTE_CHARGE ? FAMILLE_TEXTE : FAMILLE_SECOURS, Font.BOLD);
    private static final Font TITRE = police(TITRE_CHARGE ? FAMILLE_TITRE : FAMILLE_SECOURS, Font.BOLD);

    private Typographie() {
    }

    /** Texte courant, menus, tableaux, informations secondaires. */
    public static Font texte(int style, int taille) {
        return ((style & Font.BOLD) != 0 ? GRAS : NORMAL).deriveFont((float) taille);
    }

    /** Titres d'écran et de carte, grands chiffres. */
    public static Font titre(int taille) {
        return TITRE.deriveFont((float) taille);
    }

    private static Font police(String famille, int style) {
        // Police composée : les caractères absents (l'arabe par exemple) viennent d'une police du système
        return StyleContext.getDefaultStyleContext().getFont(famille, style, 14);
    }

    private static boolean charger(String fichier) {
        try (InputStream in = Typographie.class.getResourceAsStream("/fonts/" + fichier)) {
            if (in == null) {
                return false;
            }
            // false si la police est déjà installée sur le poste : elle est alors utilisable telle quelle
            GraphicsEnvironment.getLocalGraphicsEnvironment().registerFont(Font.createFont(Font.TRUETYPE_FONT, in));
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
