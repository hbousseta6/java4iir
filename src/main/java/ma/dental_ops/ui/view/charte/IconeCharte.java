package ma.dental_ops.ui.view.charte;

import javax.swing.Icon;
import java.awt.*;
import java.awt.geom.Arc2D;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;

/** Petites icônes vectorielles au trait, dessinées à la taille voulue. */
public class IconeCharte implements Icon {

    public enum Type { CALENDRIER, UTILISATEURS, PLUS, CRAYON, CLE, ALIMENTATION, REGLAGES, RECHERCHE, CHEVRON_GAUCHE, CHEVRON_DROITE, CORBEILLE, BATIMENT, HORLOGE,
        MAISON, DENT, DOCUMENT, PRESSE_PAPIERS, LISTE, FACTURE, PORTEFEUILLE, GRAPHIQUE, TENDANCE, UTILISATEUR, LIVRE,
        FLECHE_DROITE, FLECHE_HAUT, FLECHE_BAS, CHEVRON_BAS,
        CURSEURS, INFO, ENVELOPPE, TELEPHONE, COMPTES, GLOBE, CLOCHE }

    private final Type type;
    private final int taille;
    private final Color couleur;

    public IconeCharte(Type type, int taille, Color couleur) {
        this.type = type;
        this.taille = taille;
        this.couleur = couleur;
    }

    @Override
    public int getIconWidth() {
        return taille;
    }

    @Override
    public int getIconHeight() {
        return taille;
    }

    @Override
    public void paintIcon(Component c, Graphics g, int x, int y) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.translate(x, y);
        double s = taille / 24.0;
        g2.scale(s, s);
        g2.setColor(couleur);
        g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        switch (type) {
            case CLOCHE -> {
                Path2D p = new Path2D.Double();
                p.moveTo(4, 17);
                p.curveTo(6, 15, 6, 13, 6, 10);
                p.curveTo(6, 2, 18, 2, 18, 10);
                p.curveTo(18, 13, 18, 15, 20, 17);
                p.closePath();
                g2.draw(p);
                g2.draw(new Arc2D.Double(9.5, 17, 5, 4, 180, 180, Arc2D.OPEN));
            }
            case CALENDRIER -> {
                g2.draw(new RoundRectangle2D.Double(3, 5, 18, 16, 4, 4));
                g2.drawLine(3, 10, 21, 10);
                g2.drawLine(8, 3, 8, 7);
                g2.drawLine(16, 3, 16, 7);
                g2.fillRect(7, 13, 3, 3);
                g2.fillRect(14, 13, 3, 3);
            }
            case UTILISATEURS -> {
                g2.draw(new Ellipse2D.Double(5, 4, 7, 7));
                g2.draw(new Arc2D.Double(2, 13, 13, 12, 0, 180, Arc2D.OPEN));
                g2.draw(new Ellipse2D.Double(14, 6, 5, 5));
                g2.draw(new Arc2D.Double(13, 14, 9, 9, 0, 180, Arc2D.OPEN));
            }
            case PLUS -> {
                g2.drawLine(12, 5, 12, 19);
                g2.drawLine(5, 12, 19, 12);
            }
            case CRAYON -> {
                Path2D p = new Path2D.Double();
                p.moveTo(4, 20);
                p.lineTo(5, 15);
                p.lineTo(16, 4);
                p.lineTo(20, 8);
                p.lineTo(9, 19);
                p.closePath();
                g2.draw(p);
                g2.drawLine(14, 6, 18, 10);
            }
            case CLE -> {
                g2.draw(new Ellipse2D.Double(3, 9, 8, 8));
                g2.drawLine(11, 13, 21, 13);
                g2.drawLine(17, 13, 17, 17);
                g2.drawLine(20, 13, 20, 16);
            }
            case ALIMENTATION -> {
                g2.draw(new Arc2D.Double(4, 5, 16, 16, 125, 290, Arc2D.OPEN));
                g2.drawLine(12, 3, 12, 12);
            }
            case REGLAGES -> {
                g2.draw(engrenage(12, 12, 9.6, 7.1, 8));
                g2.draw(new Ellipse2D.Double(9, 9, 6, 6));
            }
            case COMPTES -> {
                // Un utilisateur et un engrenage : les comptes et leurs réglages
                g2.draw(new Ellipse2D.Double(5, 3, 7.6, 7.6));
                Path2D epaules = new Path2D.Double();
                epaules.moveTo(2, 20.5);
                epaules.curveTo(2, 16.5, 4.6, 14.2, 9, 14.2);
                g2.draw(epaules);
                Area roue = new Area(engrenage(17, 16.5, 6.3, 4.6, 8));
                roue.subtract(new Area(new Ellipse2D.Double(14.9, 14.4, 4.2, 4.2)));
                g2.fill(roue);
            }
            case RECHERCHE -> {
                g2.draw(new Ellipse2D.Double(4, 4, 12, 12));
                g2.drawLine(15, 15, 20, 20);
            }
            case CHEVRON_GAUCHE -> {
                g2.drawLine(15, 5, 8, 12);
                g2.drawLine(8, 12, 15, 19);
            }
            case CHEVRON_DROITE -> {
                g2.drawLine(9, 5, 16, 12);
                g2.drawLine(16, 12, 9, 19);
            }
            case CORBEILLE -> {
                g2.drawLine(4, 7, 20, 7);
                g2.drawLine(9, 7, 10, 4);
                g2.drawLine(10, 4, 14, 4);
                g2.drawLine(14, 4, 15, 7);
                g2.draw(new RoundRectangle2D.Double(6, 7, 12, 14, 3, 3));
                g2.drawLine(10, 11, 10, 17);
                g2.drawLine(14, 11, 14, 17);
            }
            case BATIMENT -> {
                g2.draw(new RoundRectangle2D.Double(4, 4, 16, 17, 3, 3));
                g2.drawLine(9, 21, 9, 16);
                g2.drawLine(15, 21, 15, 16);
                g2.drawLine(9, 16, 15, 16);
                g2.fillRect(8, 8, 2, 2);
                g2.fillRect(14, 8, 2, 2);
                g2.fillRect(8, 12, 2, 2);
                g2.fillRect(14, 12, 2, 2);
            }
            case MAISON -> {
                Path2D p = new Path2D.Double();
                p.moveTo(3, 11);
                p.lineTo(12, 3.5);
                p.lineTo(21, 11);
                g2.draw(p);
                Path2D m = new Path2D.Double();
                m.moveTo(5.5, 9.5);
                m.lineTo(5.5, 20.5);
                m.lineTo(18.5, 20.5);
                m.lineTo(18.5, 9.5);
                g2.draw(m);
                g2.drawLine(10, 20, 10, 14);
                g2.drawLine(10, 14, 14, 14);
                g2.drawLine(14, 14, 14, 20);
            }
            case DENT -> {
                Path2D p = new Path2D.Double();
                p.moveTo(12, 6);
                p.curveTo(9, 3, 3.5, 3.5, 4, 9);
                p.curveTo(4.3, 12, 6, 13, 6.5, 16);
                p.curveTo(7, 19, 7.5, 21, 9, 21);
                p.curveTo(10.5, 21, 10.5, 15.5, 12, 15.5);
                p.curveTo(13.5, 15.5, 13.5, 21, 15, 21);
                p.curveTo(16.5, 21, 17, 19, 17.5, 16);
                p.curveTo(18, 13, 19.7, 12, 20, 9);
                p.curveTo(20.5, 3.5, 15, 3, 12, 6);
                g2.draw(p);
            }
            case DOCUMENT -> {
                Path2D p = new Path2D.Double();
                p.moveTo(6, 3);
                p.lineTo(14, 3);
                p.lineTo(19, 8);
                p.lineTo(19, 21);
                p.lineTo(6, 21);
                p.closePath();
                g2.draw(p);
                g2.drawLine(14, 3, 14, 8);
                g2.drawLine(14, 8, 19, 8);
                g2.drawLine(9, 13, 16, 13);
                g2.drawLine(9, 17, 16, 17);
            }
            case PRESSE_PAPIERS -> {
                g2.draw(new RoundRectangle2D.Double(5, 5, 14, 16, 3, 3));
                g2.draw(new RoundRectangle2D.Double(9, 3, 6, 4, 2, 2));
                g2.drawLine(9, 12, 15, 12);
                g2.drawLine(9, 16, 13, 16);
            }
            case LISTE -> {
                g2.drawLine(9, 6, 20, 6);
                g2.drawLine(9, 12, 20, 12);
                g2.drawLine(9, 18, 20, 18);
                g2.fill(new Ellipse2D.Double(3.5, 4.5, 3, 3));
                g2.fill(new Ellipse2D.Double(3.5, 10.5, 3, 3));
                g2.fill(new Ellipse2D.Double(3.5, 16.5, 3, 3));
            }
            case FACTURE -> {
                Path2D p = new Path2D.Double();
                p.moveTo(5, 3);
                p.lineTo(19, 3);
                p.lineTo(19, 21);
                p.lineTo(16.5, 19.5);
                p.lineTo(14, 21);
                p.lineTo(12, 19.5);
                p.lineTo(10, 21);
                p.lineTo(7.5, 19.5);
                p.lineTo(5, 21);
                p.closePath();
                g2.draw(p);
                g2.drawLine(9, 8, 15, 8);
                g2.drawLine(9, 12, 15, 12);
                g2.drawLine(9, 16, 12, 16);
            }
            case PORTEFEUILLE -> {
                g2.draw(new RoundRectangle2D.Double(3, 6, 18, 14, 4, 4));
                g2.drawLine(6, 6, 16, 3);
                g2.draw(new RoundRectangle2D.Double(14, 11, 7, 5, 2, 2));
            }
            case GRAPHIQUE -> {
                g2.drawLine(6, 20, 6, 12);
                g2.drawLine(12, 20, 12, 5);
                g2.drawLine(18, 20, 18, 9);
            }
            case TENDANCE -> {
                g2.drawLine(3, 21, 21, 21);
                Path2D p = new Path2D.Double();
                p.moveTo(4, 16);
                p.lineTo(9, 11);
                p.lineTo(13, 14);
                p.lineTo(20, 6);
                g2.draw(p);
                g2.drawLine(15, 6, 20, 6);
                g2.drawLine(20, 6, 20, 11);
            }
            case UTILISATEUR -> {
                g2.draw(new Ellipse2D.Double(8, 3.5, 8, 8));
                g2.draw(new Arc2D.Double(4, 14, 16, 14, 0, 180, Arc2D.OPEN));
            }
            case LIVRE -> {
                Path2D p = new Path2D.Double();
                p.moveTo(12, 6);
                p.curveTo(9, 4, 6, 4, 3, 5);
                p.lineTo(3, 19);
                p.curveTo(6, 18, 9, 18, 12, 20);
                p.curveTo(15, 18, 18, 18, 21, 19);
                p.lineTo(21, 5);
                p.curveTo(18, 4, 15, 4, 12, 6);
                g2.draw(p);
                g2.drawLine(12, 6, 12, 20);
            }
            case FLECHE_DROITE -> {
                g2.drawLine(4, 12, 20, 12);
                g2.drawLine(14, 6, 20, 12);
                g2.drawLine(20, 12, 14, 18);
            }
            case FLECHE_HAUT -> {
                g2.drawLine(12, 20, 12, 4);
                g2.drawLine(6, 10, 12, 4);
                g2.drawLine(12, 4, 18, 10);
            }
            case FLECHE_BAS -> {
                g2.drawLine(12, 4, 12, 20);
                g2.drawLine(6, 14, 12, 20);
                g2.drawLine(12, 20, 18, 14);
            }
            case CHEVRON_BAS -> {
                g2.drawLine(6, 9, 12, 15);
                g2.drawLine(12, 15, 18, 9);
            }
            case CURSEURS -> {
                int[] boutons = {15, 8, 13};
                for (int i = 0; i < 3; i++) {
                    int yl = 6 + i * 6;
                    g2.drawLine(3, yl, boutons[i] - 3, yl);
                    g2.drawLine(boutons[i] + 3, yl, 21, yl);
                    g2.draw(new Ellipse2D.Double(boutons[i] - 2.5, yl - 2.5, 5, 5));
                }
            }
            case INFO -> {
                g2.draw(new Ellipse2D.Double(3, 3, 18, 18));
                g2.drawLine(12, 11, 12, 16);
                g2.fill(new Ellipse2D.Double(10.7, 6.7, 2.6, 2.6));
            }
            case ENVELOPPE -> {
                g2.draw(new RoundRectangle2D.Double(3, 5, 18, 14, 3, 3));
                g2.drawLine(4, 7, 12, 13);
                g2.drawLine(12, 13, 20, 7);
            }
            case TELEPHONE -> {
                g2.draw(new RoundRectangle2D.Double(7, 2.5, 10, 19, 3, 3));
                g2.drawLine(11, 18, 13, 18);
            }
            case GLOBE -> {
                g2.draw(new Ellipse2D.Double(3, 3, 18, 18));
                g2.draw(new Ellipse2D.Double(8, 3, 8, 18));
                g2.drawLine(3, 12, 21, 12);
            }
            case HORLOGE -> {
                g2.draw(new Ellipse2D.Double(3, 3, 18, 18));
                g2.drawLine(12, 7, 12, 12);
                g2.drawLine(12, 12, 16, 14);
            }
        }
        g2.dispose();
    }

    /** Contour d'une roue dentée : {@code dents} dents entre le rayon {@code creux} et le rayon {@code sommet}. */
    private static Path2D engrenage(double cx, double cy, double sommet, double creux, int dents) {
        Path2D p = new Path2D.Double();
        double pas = 2 * Math.PI / dents;
        double[][] profil = {{-0.30, creux}, {-0.17, sommet}, {0.17, sommet}, {0.30, creux}};
        for (int i = 0; i < dents; i++) {
            for (double[] point : profil) {
                double a = (i + point[0]) * pas;
                double px = cx + Math.cos(a) * point[1];
                double py = cy + Math.sin(a) * point[1];
                if (p.getCurrentPoint() == null) {
                    p.moveTo(px, py);
                } else {
                    p.lineTo(px, py);
                }
            }
        }
        p.closePath();
        return p;
    }
}
