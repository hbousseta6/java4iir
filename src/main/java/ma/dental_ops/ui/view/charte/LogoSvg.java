package ma.dental_ops.ui.view.charte;

import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import javax.swing.Icon;
import javax.xml.parsers.DocumentBuilderFactory;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Dessine un logo de {@code /images/marque} en vectoriel : il reste net à toutes les tailles,
 * sur tous les écrans et à l'impression, sans bibliothèque supplémentaire.
 * Les fichiers SVG de la marque ne contiennent que des tracés remplis, avec les commandes
 * absolues M, L, C et Z : c'est tout ce que cette classe sait lire.
 */
public final class LogoSvg implements Icon {

    private static final String DOSSIER = "/images/marque/";
    private static final Pattern JETON = Pattern.compile("[MLCZ]|-?\\d*\\.?\\d+");
    private static final Map<String, Dessin> DESSINS = new ConcurrentHashMap<>();

    private record Forme(Path2D trace, Color couleur) {
    }

    private record Dessin(double largeur, double hauteur, List<Forme> formes) {
    }

    private final Dessin dessin;
    private final int hauteur;

    /**
     * @param fichier nom du fichier dans {@code /images/marque}, ex. « symbole.svg »
     * @param hauteur hauteur voulue ; la largeur suit les proportions du logo
     */
    public LogoSvg(String fichier, int hauteur) {
        this.dessin = DESSINS.computeIfAbsent(fichier, LogoSvg::lire);
        this.hauteur = hauteur;
    }

    /** Dessine le logo à l'endroit donné (écran, image ou imprimante). */
    public void dessiner(Graphics2D g, double x, double y) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        double echelle = hauteur / dessin.hauteur();
        g2.translate(x, y);
        g2.scale(echelle, echelle);
        for (Forme f : dessin.formes()) {
            g2.setColor(f.couleur());
            g2.fill(f.trace());
        }
        g2.dispose();
    }

    /** Le logo dans une image à fond transparent (icônes de fenêtre). */
    public BufferedImage image() {
        BufferedImage image = new BufferedImage(getIconWidth(), getIconHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        dessiner(g, 0, 0);
        g.dispose();
        return image;
    }

    @Override
    public void paintIcon(Component c, Graphics g, int x, int y) {
        dessiner((Graphics2D) g, x, y);
    }

    @Override
    public int getIconWidth() {
        return (int) Math.ceil(dessin.largeur() * hauteur / dessin.hauteur());
    }

    @Override
    public int getIconHeight() {
        return hauteur;
    }

    private static Dessin lire(String fichier) {
        try (InputStream in = LogoSvg.class.getResourceAsStream(DOSSIER + fichier)) {
            if (in == null) {
                throw new IllegalStateException("Logo introuvable : " + DOSSIER + fichier);
            }
            DocumentBuilderFactory fabrique = DocumentBuilderFactory.newInstance();
            fabrique.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            Element svg = fabrique.newDocumentBuilder().parse(in).getDocumentElement();
            String[] cadre = svg.getAttribute("viewBox").trim().split("\\s+");
            NodeList traces = svg.getElementsByTagName("path");
            List<Forme> formes = new ArrayList<>();
            for (int i = 0; i < traces.getLength(); i++) {
                Element trace = (Element) traces.item(i);
                formes.add(new Forme(chemin(trace.getAttribute("d")), Color.decode(trace.getAttribute("fill"))));
            }
            return new Dessin(Double.parseDouble(cadre[2]), Double.parseDouble(cadre[3]), List.copyOf(formes));
        } catch (IllegalStateException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalStateException("Logo illisible : " + DOSSIER + fichier, e);
        }
    }

    private static Path2D chemin(String d) {
        Path2D p = new Path2D.Double(Path2D.WIND_NON_ZERO);
        Matcher m = JETON.matcher(d);
        char commande = 'M';
        double[] v = new double[6];
        int n = 0;
        while (m.find()) {
            String jeton = m.group();
            if (Character.isLetter(jeton.charAt(0))) {
                commande = jeton.charAt(0);
                if (commande == 'Z') {
                    p.closePath();
                }
                continue;
            }
            v[n++] = Double.parseDouble(jeton);
            if (n == (commande == 'C' ? 6 : 2)) {
                switch (commande) {
                    case 'M' -> p.moveTo(v[0], v[1]);
                    case 'L' -> p.lineTo(v[0], v[1]);
                    case 'C' -> p.curveTo(v[0], v[1], v[2], v[3], v[4], v[5]);
                    default -> throw new IllegalStateException("Commande SVG non prévue : " + commande);
                }
                n = 0;
            }
        }
        return p;
    }
}
