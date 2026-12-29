package ma.dental_ops.ui.view.charte;

import java.awt.Color;
import java.awt.Image;
import java.util.ArrayList;
import java.util.List;

/**
 * Identité de marque : nom, slogan, couleurs et logos de l'application.
 * Les règles d'utilisation sont dans docs/identite-visuelle/README.md.
 */
public final class Marque {

    public static final String NOM = "Dental Soft";
    public static final String SLOGAN = "Smarter Dental Care.";

    /** Couleur principale : la dent du symbole, les titres. */
    public static final Color NUIT = new Color(0x0F3D44);
    /** Couleur d'accent : la courbe du symbole. Pour les filets, pas pour du texte. */
    public static final Color CUIVRE = new Color(0xB9785A);

    private static final int[] TAILLES_ICONE = {16, 20, 24, 32, 40, 48, 64, 128, 256};
    /** Jusqu'à cette taille, une version plus simple et plus grasse reste lisible. */
    private static final int TAILLE_PETITE = 32;

    private static List<Image> icones;

    private Marque() {
    }

    /** Titre d'une fenêtre, ex. « Dental Soft - Patients ». */
    public static String titre(String ecran) {
        return NOM + " - " + ecran;
    }

    /** Symbole et nom, l'un à côté de l'autre. Choisir {@code blanc} sur un fond foncé. */
    public static LogoSvg horizontal(int hauteur, boolean blanc) {
        return new LogoSvg(blanc ? "logo-horizontal-blanc.svg" : "logo-horizontal.svg", hauteur);
    }

    /** Symbole, nom et slogan, l'un sous l'autre (écran de connexion). */
    public static LogoSvg verticalSlogan(int hauteur, boolean blanc) {
        return new LogoSvg(blanc ? "logo-vertical-slogan-blanc.svg" : "logo-vertical-slogan.svg", hauteur);
    }

    /** Symbole seul. */
    public static LogoSvg symbole(int hauteur, boolean blanc) {
        return new LogoSvg(blanc ? "symbole-blanc.svg" : "symbole.svg", hauteur);
    }

    /** Icône de l'application, dans toutes les tailles demandées par Windows, macOS et Linux. */
    public static synchronized List<Image> iconesFenetre() {
        if (icones == null) {
            List<Image> liste = new ArrayList<>();
            for (int taille : TAILLES_ICONE) {
                liste.add(new LogoSvg(taille <= TAILLE_PETITE ? "icone-app-petite.svg" : "icone-app.svg", taille).image());
            }
            icones = List.copyOf(liste);
        }
        return icones;
    }
}
