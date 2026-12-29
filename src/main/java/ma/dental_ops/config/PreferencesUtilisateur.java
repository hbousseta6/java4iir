package ma.dental_ops.config;

import ma.dental_ops.ui.langue.Langue;
import ma.dental_ops.ui.view.charte.ThemeApp;

import java.util.Objects;
import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;

/**
 * Préférences d'un utilisateur (écran « Paramètres »), gardées sur ce poste par java.util.prefs :
 * rien n'est écrit dans la base, et chaque compte garde ses propres choix.
 *
 * @param theme                thème de l'application
 * @param langue               langue des écrans
 * @param ecranDemarrage       libellé du menu à ouvrir après la connexion ; vide = tableau de bord
 * @param confirmerDeconnexion demander une confirmation avant de se déconnecter
 */
public record PreferencesUtilisateur(ThemeApp theme, Langue langue, String ecranDemarrage,
                                     boolean confirmerDeconnexion) {

    public static final PreferencesUtilisateur DEFAUT =
            new PreferencesUtilisateur(ThemeApp.TURQUOISE, Langue.FRANCAIS, "", true);

    private static final String CLE_THEME = "theme";
    private static final String CLE_LANGUE = "langue";
    private static final String CLE_ECRAN = "ecranDemarrage";
    private static final String CLE_CONFIRMATION = "confirmerDeconnexion";

    public PreferencesUtilisateur {
        Objects.requireNonNull(theme, "Le thème est obligatoire.");
        Objects.requireNonNull(langue, "La langue est obligatoire.");
        ecranDemarrage = ecranDemarrage == null ? "" : ecranDemarrage;
    }

    /** Préférences du compte ; valeurs par défaut s'il n'a rien choisi ou si la lecture échoue. */
    public static PreferencesUtilisateur charger(Long utilisateurId) {
        if (utilisateurId == null) {
            return DEFAUT;
        }
        try {
            return lire(noeud(utilisateurId));
        } catch (RuntimeException e) {
            return DEFAUT;
        }
    }

    public void enregistrer(Long utilisateurId) {
        ecrire(noeud(Objects.requireNonNull(utilisateurId, "Utilisateur non connecté.")));
    }

    static PreferencesUtilisateur lire(Preferences p) {
        return new PreferencesUtilisateur(ThemeApp.depuis(p.get(CLE_THEME, null)),
                Langue.depuis(p.get(CLE_LANGUE, null)),
                p.get(CLE_ECRAN, DEFAUT.ecranDemarrage()),
                p.getBoolean(CLE_CONFIRMATION, DEFAUT.confirmerDeconnexion()));
    }

    void ecrire(Preferences p) {
        p.put(CLE_THEME, theme.name());
        p.put(CLE_LANGUE, langue.name());
        p.put(CLE_ECRAN, ecranDemarrage);
        p.putBoolean(CLE_CONFIRMATION, confirmerDeconnexion);
        try {
            p.flush();
        } catch (BackingStoreException e) {
            throw new IllegalStateException("Impossible d'enregistrer les préférences sur ce poste.", e);
        }
    }

    private static Preferences noeud(Long utilisateurId) {
        return Preferences.userRoot().node("dentalsoft/utilisateur-" + utilisateurId);
    }
}
