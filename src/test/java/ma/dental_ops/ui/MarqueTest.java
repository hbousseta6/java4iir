package ma.dental_ops.ui;

import junit.framework.TestCase;
import ma.dental_ops.ui.view.charte.Charte;
import ma.dental_ops.ui.view.charte.LogoSvg;
import ma.dental_ops.ui.view.charte.Marque;
import ma.dental_ops.ui.view.charte.ThemeApp;
import ma.dental_ops.ui.view.charte.Typographie;

import java.awt.Color;
import java.awt.Font;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.util.List;

/** Identité de marque : logos lisibles, bonnes couleurs, icônes et polices livrées avec l'application. */
public class MarqueTest extends TestCase {

    private static final String[] LOGOS = {
            "logo-horizontal.svg", "logo-horizontal-blanc.svg", "logo-horizontal-monochrome.svg",
            "logo-horizontal-slogan.svg", "logo-horizontal-slogan-blanc.svg",
            "logo-vertical.svg", "logo-vertical-blanc.svg", "logo-vertical-monochrome.svg",
            "logo-vertical-slogan.svg", "logo-vertical-slogan-blanc.svg",
            "symbole.svg", "symbole-blanc.svg", "symbole-monochrome.svg", "symbole-filigrane.svg",
            "icone-app.svg", "icone-app-petite.svg"};

    public void testChaqueLogoSeDessine() {
        for (String fichier : LOGOS) {
            BufferedImage image = new LogoSvg(fichier, 64).image();
            assertEquals(fichier, 64, image.getHeight());
            assertTrue(fichier + " est vide", contient(image, null));
        }
    }

    public void testSymboleAuxCouleursDeLaMarque() {
        BufferedImage clair = Marque.symbole(96, false).image();
        assertTrue(contient(clair, Marque.NUIT));
        assertTrue(contient(clair, Marque.CUIVRE));
        BufferedImage blanc = Marque.symbole(96, true).image();
        assertTrue(contient(blanc, Color.WHITE));
        assertFalse(contient(blanc, Marque.NUIT));
    }

    public void testIconesDeFenetreDansToutesLesTailles() {
        List<Image> icones = Marque.iconesFenetre();
        assertEquals(16, icones.get(0).getWidth(null));
        assertEquals(256, icones.get(icones.size() - 1).getWidth(null));
        for (Image icone : icones) {
            assertEquals(icone.getWidth(null), icone.getHeight(null));
            assertTrue(contient((BufferedImage) icone, Marque.NUIT));
        }
    }

    public void testLogoInconnuSignale() {
        try {
            new LogoSvg("inconnu.svg", 10);
            fail("Un logo absent doit être signalé");
        } catch (IllegalStateException e) {
            assertTrue(e.getMessage().contains("inconnu.svg"));
        }
    }

    public void testNomEtSlogan() {
        assertEquals("Dental Soft", Marque.NOM);
        assertEquals("Smarter Dental Care.", Marque.SLOGAN);
        assertEquals("Dental Soft - Patients", Marque.titre("Patients"));
    }

    public void testPolicesLivreesAvecLApplication() {
        assertEquals("Inter DS", Typographie.texte(Font.PLAIN, 14).getFamily());
        assertEquals("Inter DS", Typographie.texte(Font.BOLD, 14).getFamily());
        assertEquals("Manrope DS", Typographie.titre(24).getFamily());
        for (char c : "éèàçùœÉÀ€…’«»→".toCharArray()) {
            assertTrue("" + c, Typographie.texte(Font.PLAIN, 14).canDisplay(c));
        }
    }

    /** Texte blanc sur un bouton principal : contraste d'au moins 4,5 (norme WCAG AA). */
    public void testBoutonPrincipalLisible() {
        for (ThemeApp theme : ThemeApp.values()) {
            Charte.appliquer(theme);
            try {
                double contraste = contraste(Charte.BLANC, Charte.TURQUOISE);
                assertTrue(theme + " : " + contraste, contraste >= 4.5);
            } finally {
                Charte.appliquer(ThemeApp.TURQUOISE);
            }
        }
    }

    private static boolean contient(BufferedImage image, Color couleur) {
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                int argb = image.getRGB(x, y);
                if ((argb >>> 24) == 255 && (couleur == null || argb == couleur.getRGB())) {
                    return true;
                }
            }
        }
        return false;
    }

    private static double contraste(Color a, Color b) {
        double la = luminance(a);
        double lb = luminance(b);
        return (Math.max(la, lb) + 0.05) / (Math.min(la, lb) + 0.05);
    }

    private static double luminance(Color c) {
        return 0.2126 * canal(c.getRed()) + 0.7152 * canal(c.getGreen()) + 0.0722 * canal(c.getBlue());
    }

    private static double canal(int valeur) {
        double v = valeur / 255.0;
        return v <= 0.03928 ? v / 12.92 : Math.pow((v + 0.055) / 1.055, 2.4);
    }
}
