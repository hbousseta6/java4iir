package ma.dental_ops.config;

import junit.framework.TestCase;
import ma.dental_ops.ui.langue.Langue;
import ma.dental_ops.ui.view.charte.Charte;
import ma.dental_ops.ui.view.charte.ThemeApp;

import java.util.prefs.Preferences;

/** Préférences de l'écran « Paramètres » et application du thème à la charte. */
public class PreferencesUtilisateurTest extends TestCase {

    private Preferences noeud;

    @Override
    protected void setUp() {
        noeud = Preferences.userRoot().node("dentalsoft-test/" + System.nanoTime());
    }

    @Override
    protected void tearDown() throws Exception {
        noeud.removeNode();
        Charte.appliquer(ThemeApp.TURQUOISE);
    }

    public void testValeursParDefautSansChoix() {
        assertEquals(PreferencesUtilisateur.DEFAUT, PreferencesUtilisateur.lire(noeud));
        assertEquals(PreferencesUtilisateur.DEFAUT, PreferencesUtilisateur.charger(null));
    }

    public void testPreferencesEnregistreesPuisRelues() {
        PreferencesUtilisateur choix = new PreferencesUtilisateur(ThemeApp.SOMBRE, Langue.ANGLAIS, "Patients", false);
        choix.ecrire(noeud);
        assertEquals(choix, PreferencesUtilisateur.lire(noeud));
    }

    public void testThemeInconnuRemplaceParCeluiDOrigine() {
        noeud.put("theme", "ROSE");
        assertEquals(ThemeApp.TURQUOISE, PreferencesUtilisateur.lire(noeud).theme());
    }

    public void testLangueInconnueRemplaceeParLeFrancais() {
        noeud.put("langue", "KLINGON");
        assertEquals(Langue.FRANCAIS, PreferencesUtilisateur.lire(noeud).langue());
    }

    public void testLeThemeChangeLesCouleursDeLaCharte() {
        java.awt.Color origine = Charte.TURQUOISE;
        Charte.appliquer(ThemeApp.BLEU);
        assertFalse(origine.equals(Charte.TURQUOISE));
        Charte.appliquer(ThemeApp.TURQUOISE);
        assertEquals(new java.awt.Color(0x0C7C88), Charte.TURQUOISE);
    }
}
