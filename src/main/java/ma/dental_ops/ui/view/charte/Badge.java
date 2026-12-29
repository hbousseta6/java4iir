package ma.dental_ops.ui.view.charte;

import ma.dental_ops.ui.langue.Traducteur;

import javax.swing.*;
import java.awt.*;

/** Pastille de statut : un texte sur fond coloré (la couleur ne porte jamais seule l'information). */
public class Badge extends JComponent {

    private String texte = "";
    private Color fond = Charte.GRIS_CLAIR;
    private Color couleurTexte = Charte.TEXTE_SECONDAIRE;
    private boolean selection;
    private Color fondLigne = Charte.BLANC;

    public Badge configurer(String texte, Color fond, Color couleurTexte) {
        this.texte = texte == null ? "" : Traducteur.t(texte);
        this.fond = fond;
        this.couleurTexte = couleurTexte;
        return this;
    }

    public Badge ligne(boolean selection, Color fondLigne) {
        this.selection = selection;
        this.fondLigne = fondLigne;
        return this;
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setColor(selection ? Charte.TURQUOISE_CLAIR : fondLigne);
        g2.fillRect(0, 0, getWidth(), getHeight());
        g2.setFont(Charte.PETIT_GRAS);
        FontMetrics fm = g2.getFontMetrics();
        int w = fm.stringWidth(texte) + 22;
        int h = 24;
        int x = 14;
        int y = (getHeight() - h) / 2;
        g2.setColor(fond);
        g2.fillRoundRect(x, y, w, h, h, h);
        g2.setColor(couleurTexte);
        g2.drawString(texte, x + 11, y + (h + fm.getAscent() - fm.getDescent()) / 2);
        g2.dispose();
    }
}
