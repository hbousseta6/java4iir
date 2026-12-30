package ma.dental_ops.ui.view;

import ma.dental_ops.ui.view.charte.Typographie;

import java.awt.Color;
import java.awt.Font;

/** Couleurs et polices de la marque pour l'écran de connexion et les factures. */
public final class Theme {

    public static final Color BG_TOP = new Color(0xE1F2F4);
    public static final Color BG_BOTTOM = new Color(0xD3EAED);

    /** Fond des écrans (même valeur que la charte claire). */
    public static final Color PAGE_BG = new Color(0xF5F8F9);
    public static final Color CARD_BG = Color.WHITE;

    public static final Color TEAL_DARK = new Color(0x0F3D44);
    public static final Color TEAL_ICON = new Color(0x16A3AE);
    public static final Color TEAL_ACCENT = new Color(0x0C7C88);
    public static final Color TEAL_BUTTON = new Color(0x0C7C88);
    public static final Color TEAL_BUTTON_HOVER = new Color(0x095F6A);

    public static final Color TEXT_LABEL = new Color(0x0B2E38);
    public static final Color TEXT_SUBTITLE = new Color(0x56707A);
    public static final Color TEXT_MUTED = new Color(0x5F7780);
    public static final Color TEXT_PLACEHOLDER = new Color(0x8197A0);

    public static final Color BORDER = new Color(0xD3DFE3);
    public static final Color BORDER_FOCUS = TEAL_ACCENT;
    public static final Color CARD_BORDER = new Color(0xE3EBED);
    public static final Color SEPARATOR = new Color(0xE3EBED);

    public static final Color ERROR = new Color(0xC0, 0x3B, 0x2B);

    public static final Color LOGIN_BUTTON = new Color(0x0C7C88);
    public static final Color LOGIN_BUTTON_HOVER = new Color(0x095F6A);

    public static final Font FONT_TITLE = Typographie.titre(30);
    public static final Font FONT_SUBTITLE = Typographie.texte(Font.PLAIN, 16);
    public static final Font FONT_LABEL = Typographie.texte(Font.PLAIN, 15);
    public static final Font FONT_FIELD = Typographie.texte(Font.PLAIN, 15);
    public static final Font FONT_CHECK = Typographie.texte(Font.PLAIN, 13);
    public static final Font FONT_LINK = Typographie.texte(Font.PLAIN, 13);
    public static final Font FONT_BUTTON = Typographie.texte(Font.BOLD, 16);
    public static final Font FONT_FOOTER = Typographie.texte(Font.PLAIN, 12);

    private Theme() {
    }
}
