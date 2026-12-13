package ma.dental_ops.ui.view.charte;

import javax.swing.*;
import javax.swing.border.AbstractBorder;
import javax.swing.border.Border;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import java.awt.*;

/**
 * Charte graphique DentalSoft (dossier, §3.2) : couleurs, polices et
 * composants communs aux écrans (en-tête, boutons, champs, tableaux, cartes, badges).
 */
public final class Charte {

    public static final Color PETROLE = new Color(0x0F5560);
    public static final Color TURQUOISE = new Color(0x0E8C97);
    public static final Color TURQUOISE_FONCE = new Color(0x0B7680);
    public static final Color TURQUOISE_CLAIR = new Color(0xE0F4F5);
    public static final Color VERT = new Color(0x2E9E6A);
    public static final Color VERT_CLAIR = new Color(0xE3F4EC);
    public static final Color ORANGE = new Color(0xF59E0B);
    public static final Color ORANGE_CLAIR = new Color(0xFEF3DC);
    public static final Color ROUGE = new Color(0xE53935);
    public static final Color ROUGE_CLAIR = new Color(0xFDE8E7);
    public static final Color BLEU = new Color(0x3B82F6);
    public static final Color BLEU_CLAIR = new Color(0xE3EEFD);
    public static final Color FOND = new Color(0xF5FAFB);
    public static final Color TEXTE = new Color(0x0B3C49);
    public static final Color TEXTE_SECONDAIRE = new Color(0x5E7A82);
    public static final Color BORDURE = new Color(0xD9E7EA);
    public static final Color GRIS_CLAIR = new Color(0xEEF2F3);
    public static final Color BLANC = new Color(0xFFFFFF);

    public static final Font TITRE = police(Font.BOLD, 24);
    public static final Font SOUS_TITRE = police(Font.PLAIN, 14);
    public static final Font TITRE_CARTE = police(Font.BOLD, 16);
    public static final Font TEXTE_NORMAL = police(Font.PLAIN, 14);
    public static final Font TEXTE_GRAS = police(Font.BOLD, 14);
    public static final Font PETIT = police(Font.PLAIN, 12);
    public static final Font PETIT_GRAS = police(Font.BOLD, 12);

    private Charte() {
    }

    public static Font police(int style, int taille) {
        return new Font("Segoe UI", style, taille);
    }

    // ----- en-tête d'écran -----

    /** Icône dans un rond turquoise clair, titre, sous-titre, et actions à droite. */
    public static JPanel enTete(IconeCharte.Type icone, String titre, String sousTitre, JComponent... actions) {
        JPanel entete = new JPanel(new BorderLayout(16, 0));
        entete.setOpaque(false);
        entete.setBorder(BorderFactory.createEmptyBorder(24, 28, 16, 28));

        JLabel pastille = new JLabel(new IconeCharte(icone, 26, PETROLE));
        pastille.setPreferredSize(new Dimension(52, 52));
        pastille.setHorizontalAlignment(SwingConstants.CENTER);
        JPanel rond = new CartePanel(26, TURQUOISE_CLAIR, null);
        rond.setLayout(new BorderLayout());
        rond.add(pastille);

        JLabel t = new JLabel(titre);
        t.setFont(TITRE);
        t.setForeground(PETROLE);
        JLabel st = new JLabel(sousTitre);
        st.setFont(SOUS_TITRE);
        st.setForeground(TEXTE_SECONDAIRE);
        JPanel textes = new JPanel(new GridLayout(2, 1, 0, 2));
        textes.setOpaque(false);
        textes.add(t);
        textes.add(st);

        JPanel gauche = new JPanel(new FlowLayout(FlowLayout.LEFT, 14, 0));
        gauche.setOpaque(false);
        gauche.add(rond);
        gauche.add(textes);

        JPanel droite = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 8));
        droite.setOpaque(false);
        for (JComponent a : actions) {
            droite.add(a);
        }
        entete.add(gauche, BorderLayout.WEST);
        entete.add(droite, BorderLayout.EAST);
        return entete;
    }

    // ----- boutons -----

    public static BoutonCharte boutonPrincipal(String texte, IconeCharte.Type icone) {
        return new BoutonCharte(texte, icone, BoutonCharte.Style.PRINCIPAL);
    }

    public static BoutonCharte boutonSecondaire(String texte, IconeCharte.Type icone) {
        return new BoutonCharte(texte, icone, BoutonCharte.Style.SECONDAIRE);
    }

    public static BoutonCharte boutonDanger(String texte, IconeCharte.Type icone) {
        return new BoutonCharte(texte, icone, BoutonCharte.Style.DANGER);
    }

    // ----- champs -----

    public static Border bordureChamp() {
        return BorderFactory.createCompoundBorder(new BordureArrondie(BORDURE, 10),
                BorderFactory.createEmptyBorder(8, 12, 8, 12));
    }

    public static <T extends JTextField> T champ(T champ) {
        champ.setFont(TEXTE_NORMAL);
        champ.setForeground(TEXTE);
        champ.setBackground(BLANC);
        champ.setCaretColor(PETROLE);
        champ.setBorder(bordureChamp());
        champ.addFocusListener(new java.awt.event.FocusAdapter() {
            @Override
            public void focusGained(java.awt.event.FocusEvent e) {
                champ.setBorder(BorderFactory.createCompoundBorder(new BordureArrondie(TURQUOISE, 10),
                        BorderFactory.createEmptyBorder(8, 12, 8, 12)));
            }

            @Override
            public void focusLost(java.awt.event.FocusEvent e) {
                champ.setBorder(bordureChamp());
            }
        });
        return champ;
    }

    public static <T> JComboBox<T> liste(JComboBox<T> liste) {
        liste.setFont(TEXTE_NORMAL);
        liste.setForeground(TEXTE);
        liste.setBackground(BLANC);
        liste.setBorder(BorderFactory.createCompoundBorder(new BordureArrondie(BORDURE, 10),
                BorderFactory.createEmptyBorder(4, 6, 4, 4)));
        liste.setUI(new javax.swing.plaf.basic.BasicComboBoxUI() {
            @Override
            protected JButton createArrowButton() {
                JButton b = new JButton(new IconeCharte(IconeCharte.Type.CHEVRON_DROITE, 14, PETROLE) {
                    @Override
                    public void paintIcon(Component c, Graphics g, int x, int y) {
                        Graphics2D g2 = (Graphics2D) g.create();
                        g2.rotate(Math.PI / 2, x + 7, y + 7);
                        super.paintIcon(c, g2, x, y);
                        g2.dispose();
                    }
                });
                b.setBorderPainted(false);
                b.setContentAreaFilled(false);
                b.setFocusPainted(false);
                return b;
            }

            @Override
            public void paintCurrentValueBackground(Graphics g, Rectangle bounds, boolean hasFocus) {
                g.setColor(BLANC);
                g.fillRect(bounds.x, bounds.y, bounds.width, bounds.height);
            }
        });
        liste.setPreferredSize(new Dimension(liste.getPreferredSize().width, 38));
        return liste;
    }

    public static JLabel libelle(String texte) {
        JLabel l = new JLabel(texte);
        l.setFont(TEXTE_GRAS);
        l.setForeground(TEXTE);
        return l;
    }

    public static JLabel erreur() {
        JLabel l = new JLabel(" ");
        l.setFont(PETIT);
        l.setForeground(ROUGE);
        return l;
    }

    // ----- tableaux -----

    public static void styliserTable(JTable table, int hauteurLigne) {
        table.setRowHeight(hauteurLigne);
        table.setFont(TEXTE_NORMAL);
        table.setForeground(TEXTE);
        table.setBackground(BLANC);
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setGridColor(GRIS_CLAIR);
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setSelectionBackground(TURQUOISE_CLAIR);
        table.setSelectionForeground(TEXTE);
        table.setFillsViewportHeight(true);
        table.setFocusable(false);

        JTableHeader entete = table.getTableHeader();
        entete.setReorderingAllowed(false);
        entete.setPreferredSize(new Dimension(0, 42));
        entete.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int r, int c) {
                JLabel l = (JLabel) super.getTableCellRendererComponent(t, v, false, false, r, c);
                l.setFont(PETIT_GRAS);
                l.setForeground(PETROLE);
                l.setBackground(TURQUOISE_CLAIR);
                l.setBorder(BorderFactory.createEmptyBorder(0, 14, 0, 14));
                return l;
            }
        });
        DefaultTableCellRenderer texte = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int r, int c) {
                JLabel l = (JLabel) super.getTableCellRendererComponent(t, v, s, false, r, c);
                l.setBorder(BorderFactory.createEmptyBorder(0, 14, 0, 14));
                l.setForeground(TEXTE);
                l.setBackground(s ? TURQUOISE_CLAIR : BLANC);
                return l;
            }
        };
        table.setDefaultRenderer(Object.class, texte);
    }

    public static JScrollPane defilement(JComponent contenu) {
        JScrollPane s = new JScrollPane(contenu);
        s.setBorder(BorderFactory.createEmptyBorder());
        s.getViewport().setBackground(BLANC);
        s.getVerticalScrollBar().setUnitIncrement(16);
        s.getVerticalScrollBar().setUI(new BarreDefilement());
        s.getHorizontalScrollBar().setUI(new BarreDefilement());
        s.getVerticalScrollBar().setPreferredSize(new Dimension(10, 0));
        s.getHorizontalScrollBar().setPreferredSize(new Dimension(0, 10));
        s.setCorner(ScrollPaneConstants.UPPER_RIGHT_CORNER, coin());
        return s;
    }

    private static JComponent coin() {
        JPanel p = new JPanel();
        p.setBackground(BLANC);
        return p;
    }

    /** Barre de défilement fine et arrondie. */
    private static final class BarreDefilement extends javax.swing.plaf.basic.BasicScrollBarUI {
        @Override
        protected void configureScrollBarColors() {
            thumbColor = BORDURE;
            trackColor = BLANC;
        }

        @Override
        protected JButton createDecreaseButton(int orientation) {
            return boutonVide();
        }

        @Override
        protected JButton createIncreaseButton(int orientation) {
            return boutonVide();
        }

        private static JButton boutonVide() {
            JButton b = new JButton();
            b.setPreferredSize(new Dimension(0, 0));
            b.setMinimumSize(new Dimension(0, 0));
            b.setMaximumSize(new Dimension(0, 0));
            return b;
        }

        @Override
        protected void paintTrack(Graphics g, JComponent c, Rectangle r) {
            g.setColor(BLANC);
            g.fillRect(r.x, r.y, r.width, r.height);
        }

        @Override
        protected void paintThumb(Graphics g, JComponent c, Rectangle r) {
            if (r.isEmpty()) {
                return;
            }
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(isDragging ? TEXTE_SECONDAIRE : BORDURE);
            g2.fillRoundRect(r.x + 2, r.y + 2, r.width - 4, r.height - 4, 8, 8);
            g2.dispose();
        }
    }

    /** Carte blanche arrondie avec une marge intérieure. */
    public static CartePanel carte(int marge) {
        CartePanel c = new CartePanel(16, BLANC, BORDURE);
        c.setBorder(BorderFactory.createEmptyBorder(marge, marge, marge, marge));
        return c;
    }

    /**
     * Taille de départ d'une fenêtre (non maximisée), réduite si l'écran est plus petit,
     * puis centrée.
     */
    public static void tailleInitiale(Window f, int largeur, int hauteur) {
        Rectangle ecran = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        f.setSize(Math.min(largeur, ecran.width), Math.min(hauteur, ecran.height));
        f.setLocationRelativeTo(null);
    }

    private static final java.time.format.DateTimeFormatter FORMAT_DATE =
            java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy");

    /** T15 : montant au format de la charte, ex. « 1 230,00 MAD » (null = 0,00 MAD). */
    public static String montant(java.math.BigDecimal valeur) {
        java.math.BigDecimal v = (valeur == null ? java.math.BigDecimal.ZERO : valeur)
                .setScale(2, java.math.RoundingMode.HALF_UP);
        // espace normale comme séparateur de milliers, quelle que soit la version du JDK
        return String.format(java.util.Locale.FRANCE, "%,.2f MAD", v)
                .replace('\u202F', ' ').replace('\u00A0', ' ');
    }

    /** T15 : date au format de la charte, ex. « 05/03/2026 » (null = chaîne vide). */
    public static String date(java.time.LocalDate valeur) {
        return valeur == null ? "" : valeur.format(FORMAT_DATE);
    }

    /** Applique le fond de la zone de travail à une fenêtre. */
    public static void fenetre(RootPaneContainer f) {
        f.getContentPane().setBackground(FOND);
        if (f.getContentPane() instanceof JComponent jc) {
            jc.setOpaque(true);
        }
    }

    /** Bordure arrondie d'un pixel. */
    public static final class BordureArrondie extends AbstractBorder {
        private final Color couleur;
        private final int arc;

        public BordureArrondie(Color couleur, int arc) {
            this.couleur = couleur;
            this.arc = arc;
        }

        @Override
        public void paintBorder(Component c, Graphics g, int x, int y, int w, int h) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(couleur);
            g2.drawRoundRect(x, y, w - 1, h - 1, arc, arc);
            g2.dispose();
        }

        @Override
        public Insets getBorderInsets(Component c) {
            return new Insets(1, 1, 1, 1);
        }
    }
}
