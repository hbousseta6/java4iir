package ma.dental_ops.ui.view.application;

import ma.dental_ops.ui.view.charte.Charte;
import ma.dental_ops.ui.view.charte.IconeCharte;

import javax.swing.*;
import java.awt.*;

/** Éléments communs aux écrans « Paramètres », « Mon profil », « Contact » et « À propos ». */
public final class PageApplication {

    private PageApplication() {
    }

    public static JPanel colonne() {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setOpaque(false);
        p.setBorder(BorderFactory.createEmptyBorder(0, 28, 28, 28));
        return p;
    }

    /** Bloc de la colonne : toute la largeur, hauteur de son contenu. */
    public static JComponent aGauche(JComponent c) {
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
        c.setMaximumSize(new Dimension(Integer.MAX_VALUE, c.getPreferredSize().height));
        return c;
    }

    /** Page qui défile verticalement si la fenêtre est petite, sur le fond de l'application. */
    public static JScrollPane defilement(JPanel page) {
        JPanel haut = new JPanel(new BorderLayout());
        haut.setBackground(Charte.FOND);
        haut.add(page, BorderLayout.NORTH);
        JScrollPane s = Charte.defilement(haut);
        s.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        s.getViewport().setBackground(Charte.FOND);
        return s;
    }

    public static JLabel titreCarte(IconeCharte.Type icone, String texte) {
        JLabel l = new JLabel(texte, new IconeCharte(icone, 20, Charte.TURQUOISE), SwingConstants.LEFT);
        l.setIconTextGap(10);
        l.setFont(Charte.TITRE_CARTE);
        l.setForeground(Charte.PETROLE);
        return l;
    }

    public static JLabel texte(String texte) {
        JLabel l = new JLabel(texte);
        l.setFont(Charte.TEXTE_NORMAL);
        l.setForeground(Charte.TEXTE_SECONDAIRE);
        return l;
    }
}
