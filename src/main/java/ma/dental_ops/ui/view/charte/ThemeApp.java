package ma.dental_ops.ui.view.charte;

import java.awt.Color;

/**
 * Thèmes proposés dans « Paramètres ». Chaque thème donne ses couleurs à la charte ;
 * TURQUOISE est la palette officielle de la marque (docs/identite-visuelle).
 */
public enum ThemeApp {

    TURQUOISE("Turquoise", false,
            0x0F3D44, 0x0C7C88, 0x095F6A, 0xE1F2F4, 0x6CC9D0,
            0xF5F8F9, 0x0B2E38, 0x56707A, 0xDAE4E7, 0xEDF1F3, 0xFFFFFF),
    BLEU("Bleu", false,
            0x1E3A6E, 0x2563C9, 0x1D52AB, 0xE3ECFB, 0x8DB4F2,
            0xF6F9FE, 0x14284B, 0x5C6C87, 0xDAE3F1, 0xEEF2F8, 0xFFFFFF),
    VERT("Vert", false,
            0x1D5238, 0x26804F, 0x1F6B42, 0xE1F3E9, 0x8CCFA8,
            0xF6FBF8, 0x163A29, 0x5B7567, 0xD8E8DF, 0xEDF3F0, 0xFFFFFF),
    SOMBRE("Sombre", true,
            0x7FD6DE, 0x2BB3BF, 0x49C6D1, 0x1F4248, 0x4C8F98,
            0x101D21, 0xE2EEF0, 0x9DB4BA, 0x2F464D, 0x24363C, 0x18282D);

    private final String libelle;
    private final boolean sombre;
    final Color petrole;
    final Color accent;
    final Color accentFonce;
    final Color accentClair;
    final Color serie2;
    final Color fond;
    final Color texte;
    final Color texteSecondaire;
    final Color bordure;
    final Color grisClair;
    final Color surface;

    ThemeApp(String libelle, boolean sombre, int petrole, int accent, int accentFonce, int accentClair, int serie2,
             int fond, int texte, int texteSecondaire, int bordure, int grisClair, int surface) {
        this.libelle = libelle;
        this.sombre = sombre;
        this.petrole = new Color(petrole);
        this.accent = new Color(accent);
        this.accentFonce = new Color(accentFonce);
        this.accentClair = new Color(accentClair);
        this.serie2 = new Color(serie2);
        this.fond = new Color(fond);
        this.texte = new Color(texte);
        this.texteSecondaire = new Color(texteSecondaire);
        this.bordure = new Color(bordure);
        this.grisClair = new Color(grisClair);
        this.surface = new Color(surface);
    }

    public String libelle() {
        return libelle;
    }

    public boolean estSombre() {
        return sombre;
    }

    // Couleurs lues par la miniature de l'écran « Paramètres »
    public Color couleurFond() {
        return fond;
    }

    public Color couleurSurface() {
        return surface;
    }

    public Color couleurAccent() {
        return accent;
    }

    public Color couleurAccentClair() {
        return accentClair;
    }

    public Color couleurTitre() {
        return petrole;
    }

    /** Thème enregistré sous ce nom ; TURQUOISE si le nom est absent ou inconnu. */
    public static ThemeApp depuis(String nom) {
        for (ThemeApp t : values()) {
            if (t.name().equals(nom)) {
                return t;
            }
        }
        return TURQUOISE;
    }
}
