package ma.dental_ops.ui.view.accueil;

import ma.dental_ops.ui.langue.Traducteur;
import ma.dental_ops.ui.view.charte.Charte;

import javax.swing.JComponent;
import java.awt.*;

/**
 * E-01 : histogramme « Activité des 6 derniers mois » (rendez-vous et patients reçus),
 * dessiné en Java 2D aux couleurs de la charte.
 */
public class GraphiqueActivite extends JComponent {

    private String[] mois = new String[0];
    private long[] rendezVous = new long[0];
    private long[] patients = new long[0];

    public GraphiqueActivite() {
        setPreferredSize(new Dimension(420, 200));
        setMinimumSize(new Dimension(260, 160));
    }

    public void setDonnees(String[] mois, long[] rendezVous, long[] patients) {
        this.mois = mois;
        this.rendezVous = rendezVous;
        this.patients = patients;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setFont(Charte.PETIT);
        FontMetrics fm = g2.getFontMetrics();

        int gauche = 34;
        int haut = 8;
        int bas = 26;
        int largeur = getWidth() - gauche - 4;
        int hauteur = getHeight() - haut - bas;
        if (largeur <= 0 || hauteur <= 0) {
            g2.dispose();
            return;
        }

        long max = 1;
        for (int i = 0; i < mois.length; i++) {
            max = Math.max(max, Math.max(rendezVous[i], patients[i]));
        }
        long pas = pasGraduation(max);
        long plafond = ((max + pas - 1) / pas) * pas;

        // Graduations horizontales
        for (long v = 0; v <= plafond; v += pas) {
            int y = haut + hauteur - (int) Math.round((double) v / plafond * hauteur);
            g2.setColor(Charte.GRIS_CLAIR);
            g2.drawLine(gauche, y, gauche + largeur, y);
            g2.setColor(Charte.TEXTE_SECONDAIRE);
            String t = String.valueOf(v);
            g2.drawString(t, gauche - 8 - fm.stringWidth(t), y + fm.getAscent() / 2 - 1);
        }

        if (mois.length == 0) {
            g2.setColor(Charte.TEXTE_SECONDAIRE);
            String t = Traducteur.t("Chargement…");
            g2.drawString(t, gauche + (largeur - fm.stringWidth(t)) / 2, haut + hauteur / 2);
            g2.dispose();
            return;
        }

        int groupe = largeur / mois.length;
        int barre = Math.max(6, Math.min(22, groupe / 4));
        for (int i = 0; i < mois.length; i++) {
            int centre = gauche + groupe * i + groupe / 2;
            dessinerBarre(g2, centre - barre - 2, barre, rendezVous[i], plafond, haut, hauteur, Charte.PETROLE);
            dessinerBarre(g2, centre + 2, barre, patients[i], plafond, haut, hauteur, Charte.SERIE_2);
            g2.setColor(Charte.TEXTE_SECONDAIRE);
            String nom = Traducteur.t(mois[i]);
            g2.drawString(nom, centre - fm.stringWidth(nom) / 2, haut + hauteur + fm.getAscent() + 8);
        }
        g2.dispose();
    }

    private static void dessinerBarre(Graphics2D g2, int x, int l, long valeur, long plafond,
                                      int haut, int hauteur, Color couleur) {
        int h = (int) Math.round((double) valeur / plafond * hauteur);
        if (h <= 0) {
            return;
        }
        g2.setColor(couleur);
        int y = haut + hauteur - h;
        g2.fillRoundRect(x, y, l, h, 6, 6);
        g2.fillRect(x, y + Math.min(3, h), l, h - Math.min(3, h)); // bas de la barre bien droit
    }

    /** Pas de graduation « rond » pour avoir 4 à 5 lignes. */
    private static long pasGraduation(long max) {
        long[] candidats = {1, 2, 5, 10, 20, 25, 50, 100, 200, 250, 500, 1000};
        for (long c : candidats) {
            if (max / c <= 5) {
                return c;
            }
        }
        return Math.max(1, max / 5);
    }
}
