package ma.dental_ops.ui.view.comptes;

import ma.dental_ops.common.enums.StatutUtilisateur;
import ma.dental_ops.dto.cabinet.CabinetDto;
import ma.dental_ops.dto.utilisateur.UtilisateurDto;
import ma.dental_ops.ui.controller.GestionComptesController;
import ma.dental_ops.ui.model.UtilisateurTableModel;
import ma.dental_ops.ui.view.charte.Badge;
import ma.dental_ops.ui.view.charte.BoutonCharte;
import ma.dental_ops.ui.view.charte.CartePanel;
import ma.dental_ops.ui.view.charte.Charte;
import ma.dental_ops.ui.view.charte.IconeCharte;
import ma.dental_ops.ui.view.component.PlaceholderTextField;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.Locale;

/**
 * Écran E-12 (administrateur) : comptes du cabinet et paramètres du cabinet,
 * dans le style des maquettes (en-tête, carte liste, badges, actions par ligne).
 */
public class ComptesView extends JFrame {

    private static final int COL_ACTIONS = 5;
    private static final String[] INFOS_ACTIONS = {"Modifier le compte", "Réinitialiser le mot de passe", "Activer / désactiver"};

    private final GestionComptesController controller;
    private final UtilisateurTableModel modele = new UtilisateurTableModel();
    private final JTable table = new JTable(modele) {
        @Override
        public String getToolTipText(MouseEvent e) {
            int col = columnAtPoint(e.getPoint());
            int row = rowAtPoint(e.getPoint());
            if (col == COL_ACTIONS && row >= 0) {
                int i = actionSous(row, e.getX());
                return i >= 0 ? INFOS_ACTIONS[i] : null;
            }
            return null;
        }
    };
    private final TableRowSorter<UtilisateurTableModel> tri = new TableRowSorter<>(modele);
    private final JTextField recherche = Charte.champ(new PlaceholderTextField("Rechercher par nom, login ou e-mail"));
    private final JLabel resume = new JLabel(" ");
    private final JPanel carteCabinet = new JPanel();
    private final JLabel statActifs = valeurStat();
    private final JLabel statAdmins = valeurStat();
    private final JLabel statMedecins = valeurStat();
    private final JLabel statSecretaires = valeurStat();

    private final boolean global = ma.dental_ops.common.security.Session.getInstance().cibleComptes()==0;
    public ComptesView(GestionComptesController controller, Runnable choisir) {
        super("DentalSoft — Comptes et paramètres du cabinet");
        this.controller = controller;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        Charte.fenetre(this);
        setLayout(new BorderLayout());

        BoutonCharte nouveau = Charte.boutonPrincipal("Nouveau compte", IconeCharte.Type.PLUS);
        nouveau.addActionListener(e -> nouveauCompte());
        var retour = Charte.boutonSecondaire("Changer", IconeCharte.Type.CHEVRON_GAUCHE);
        retour.addActionListener(e -> choisir.run());
        add(Charte.enTete(IconeCharte.Type.COMPTES, global ? "Administrateurs" : "Utilisateurs",
                global ? "Comptes globaux de la plateforme" : "Comptes du cabinet sélectionné", retour, nouveau), BorderLayout.NORTH);

        JPanel centre = new JPanel(new BorderLayout(20, 0));
        centre.setOpaque(false);
        centre.setBorder(BorderFactory.createEmptyBorder(0, 28, 28, 28));
        centre.add(construireListe(), BorderLayout.CENTER);
        centre.add(construireColonneDroite(), BorderLayout.EAST);
        add(centre, BorderLayout.CENTER);

        setSize(1240, 720);
        setMinimumSize(new Dimension(1000, 600));
        setLocationRelativeTo(null);
        charger();
    }

    // ----- construction -----

    private JComponent construireListe() {
        CartePanel carte = Charte.carte(0);
        carte.setLayout(new BorderLayout());

        recherche.setToolTipText("Rechercher par nom, login ou e-mail");
        recherche.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { filtrer(); }
            @Override public void removeUpdate(DocumentEvent e) { filtrer(); }
            @Override public void changedUpdate(DocumentEvent e) { filtrer(); }
        });
        JLabel loupe = new JLabel(new IconeCharte(IconeCharte.Type.RECHERCHE, 18, Charte.TEXTE_SECONDAIRE));
        resume.setFont(Charte.PETIT);
        resume.setForeground(Charte.TEXTE_SECONDAIRE);
        JPanel barre = new JPanel(new BorderLayout(10, 0));
        barre.setOpaque(false);
        barre.setBorder(BorderFactory.createEmptyBorder(18, 18, 14, 18));
        barre.add(loupe, BorderLayout.WEST);
        barre.add(recherche, BorderLayout.CENTER);
        barre.add(resume, BorderLayout.EAST);

        Charte.styliserTable(table, 58);
        table.setRowSorter(tri);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getColumnModel().getColumn(0).setCellRenderer(new RenduUtilisateur());
        table.getColumnModel().getColumn(3).setCellRenderer(new RenduBadge(true));
        table.getColumnModel().getColumn(4).setCellRenderer(new RenduBadge(false));
        table.getColumnModel().getColumn(COL_ACTIONS).setCellRenderer(new RenduActions());
        int[] largeurs = {250, 210, 120, 150, 120, 140};
        for (int i = 0; i < largeurs.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(largeurs[i]);
        }
        // Le nom, le rôle, le statut et les trois actions restent entiers dans une fenêtre étroite
        table.getColumnModel().getColumn(0).setMinWidth(172);
        table.getColumnModel().getColumn(3).setMinWidth(138);
        table.getColumnModel().getColumn(4).setMinWidth(108);
        table.getColumnModel().getColumn(COL_ACTIONS).setMinWidth(134);
        tri.setSortable(COL_ACTIONS, false);
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int row = table.rowAtPoint(e.getPoint());
                if (row < 0) {
                    return;
                }
                UtilisateurDto compte = modele.getCompte(table.convertRowIndexToModel(row));
                if (table.columnAtPoint(e.getPoint()) == COL_ACTIONS) {
                    switch (actionSous(row, e.getX())) {
                        case 0 -> modifierCompte(compte);
                        case 1 -> reinitialiserMotDePasse(compte);
                        case 2 -> changerEtat(compte);
                        default -> { }
                    }
                } else if (e.getClickCount() == 2) {
                    modifierCompte(compte);
                }
            }
        });

        carte.add(barre, BorderLayout.NORTH);
        carte.add(Charte.defilement(table), BorderLayout.CENTER);
        return carte;
    }

    private JComponent construireColonneDroite() {
        JPanel colonne = new JPanel();
        colonne.setOpaque(false);
        colonne.setLayout(new BoxLayout(colonne, BoxLayout.Y_AXIS));
        colonne.setPreferredSize(new Dimension(264, 0));

        CartePanel cabinet = Charte.carte(20);
        cabinet.setLayout(new BorderLayout(0, 14));
        cabinet.add(titreCarte(IconeCharte.Type.BATIMENT, "Cabinet"), BorderLayout.NORTH);
        carteCabinet.setOpaque(false);
        carteCabinet.setLayout(new BoxLayout(carteCabinet, BoxLayout.Y_AXIS));
        cabinet.add(carteCabinet, BorderLayout.CENTER);
        cabinet.setAlignmentX(Component.LEFT_ALIGNMENT);
        cabinet.setMaximumSize(new Dimension(Integer.MAX_VALUE, 330));

        CartePanel stats = Charte.carte(20);
        stats.setLayout(new BorderLayout(0, 12));
        stats.add(titreCarte(IconeCharte.Type.UTILISATEURS, "Répartition"), BorderLayout.NORTH);
        JPanel lignes = new JPanel(new GridLayout(4, 2, 0, 10));
        lignes.setOpaque(false);
        lignes.add(etiquetteStat("Comptes actifs"));
        lignes.add(statActifs);
        lignes.add(etiquetteStat("Administrateurs"));
        lignes.add(statAdmins);
        lignes.add(etiquetteStat("Médecins"));
        lignes.add(statMedecins);
        lignes.add(etiquetteStat("Secrétaires"));
        lignes.add(statSecretaires);
        stats.add(lignes, BorderLayout.CENTER);
        JLabel note = new JLabel("<html>Le dernier administrateur et le dernier médecin actifs ne peuvent pas être désactivés. Les mots de passe sont hachés (BCrypt).</html>");
        note.setFont(Charte.PETIT);
        note.setForeground(Charte.TEXTE_SECONDAIRE);
        stats.add(note, BorderLayout.SOUTH);
        stats.setAlignmentX(Component.LEFT_ALIGNMENT);
        stats.setMaximumSize(new Dimension(Integer.MAX_VALUE, 280));

        if (!global) colonne.add(cabinet);
        colonne.add(Box.createVerticalStrut(18));
        colonne.add(stats);
        colonne.add(Box.createVerticalGlue());
        return colonne;
    }

    // ----- données -----

    private void charger() {
        try {
            modele.setComptes(controller.listerComptes());
            int actifs = 0, admins = 0, medecins = 0, secretaires = 0;
            for (int i = 0; i < modele.getRowCount(); i++) {
                UtilisateurDto c = modele.getCompte(i);
                if (c.actif()) {
                    actifs++;
                }
                if (c.role() == StatutUtilisateur.MEDECIN) {
                    medecins++;
                } else if (c.role() == StatutUtilisateur.SECRETAIRE) {
                    secretaires++;
                } else if (c.role() == StatutUtilisateur.ADMINISTRATEUR) {
                    admins++;
                }
            }
            resume.setText(modele.getRowCount() + " comptes · " + actifs + " actifs");
            statActifs.setText(actifs + " / " + modele.getRowCount());
            statAdmins.setText(String.valueOf(admins));
            statMedecins.setText(String.valueOf(medecins));
            statSecretaires.setText(String.valueOf(secretaires));
        } catch (RuntimeException erreur) {
            ChampsFormulaire.message(this, erreur);
        }
        if (!global) chargerCabinet();
    }

    private void chargerCabinet() {
        carteCabinet.removeAll();
        try {
            CabinetDto c = controller.getParametresCabinet();
            carteCabinet.add(ligneCabinet(vide(c.nom()) ? "Nom non renseigné" : c.nom(), Charte.TEXTE_GRAS, Charte.TEXTE));
            carteCabinet.add(Box.createVerticalStrut(8));
            carteCabinet.add(ligneCabinet(vide(c.adresse()) ? "Adresse non renseignée" : c.adresse(), Charte.TEXTE_NORMAL, Charte.TEXTE_SECONDAIRE));
            carteCabinet.add(ligneCabinet(vide(c.telephone()) ? "Téléphone non renseigné" : c.telephone(), Charte.TEXTE_NORMAL, Charte.TEXTE_SECONDAIRE));
            carteCabinet.add(ligneCabinet(vide(c.email()) ? "E-mail non renseigné" : c.email(), Charte.TEXTE_NORMAL, Charte.TEXTE_SECONDAIRE));
        } catch (RuntimeException erreur) {
            carteCabinet.add(ligneCabinet("Paramètres indisponibles", Charte.TEXTE_NORMAL, Charte.ROUGE));
        }
        carteCabinet.revalidate();
        carteCabinet.repaint();
    }

    private void filtrer() {
        String texte = recherche.getText().trim().toLowerCase(Locale.ROOT);
        tri.setRowFilter(texte.isEmpty() ? null : new RowFilter<>() {
            @Override
            public boolean include(Entry<? extends UtilisateurTableModel, ? extends Integer> e) {
                UtilisateurDto c = modele.getCompte(e.getIdentifier());
                return (c.nomComplet() + " " + c.login() + " " + c.email()).toLowerCase(Locale.ROOT).contains(texte);
            }
        });
    }

    // ----- actions -----

    private void nouveauCompte() {
        if (new CompteFormDialog(this, controller, null).afficher()) {
            charger();
        }
    }

    private void modifierCompte(UtilisateurDto compte) {
        if (compte != null && new CompteFormDialog(this, controller, compte).afficher()) {
            charger();
        }
    }

    private void changerEtat(UtilisateurDto compte) {
        String action = compte.actif() ? "désactiver" : "activer";
        int choix = JOptionPane.showConfirmDialog(this,
                "Voulez-vous " + action + " le compte de " + compte.nomComplet() + " (" + compte.login() + ") ?"
                        + (compte.actif() ? "\nCette personne ne pourra plus se connecter." : ""),
                "Confirmer", JOptionPane.YES_NO_OPTION);
        if (choix != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            controller.changerEtat(compte);
            charger();
        } catch (RuntimeException erreur) {
            ChampsFormulaire.message(this, erreur);
        }
    }

    private void reinitialiserMotDePasse(UtilisateurDto compte) {
        if (new MotDePasseDialog(this, controller, compte).afficher()) {
            JOptionPane.showMessageDialog(this, "Le mot de passe de " + compte.login() + " a été modifié.",
                    "Mot de passe", JOptionPane.INFORMATION_MESSAGE);
        }
    }

    /** Indice de l'icône d'action sous l'abscisse x (0, 1, 2), ou -1. */
    private int actionSous(int row, int x) {
        Rectangle cellule = table.getCellRect(row, COL_ACTIONS, false);
        int relatif = x - cellule.x - RenduActions.MARGE;
        if (relatif < 0) {
            return -1;
        }
        int i = relatif / RenduActions.PAS;
        return i < 3 && relatif % RenduActions.PAS < RenduActions.TAILLE ? i : -1;
    }

    // ----- petits composants -----

    private static boolean vide(String s) {
        return s == null || s.isBlank();
    }

    private static JLabel ligneCabinet(String texte, Font police, Color couleur) {
        JLabel l = new JLabel("<html>" + texte.replace("<", "&lt;") + "</html>");
        l.setFont(police);
        l.setForeground(couleur);
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        return l;
    }

    private static JLabel titreCarte(IconeCharte.Type icone, String texte) {
        JLabel l = new JLabel(texte, new IconeCharte(icone, 18, Charte.TURQUOISE), SwingConstants.LEFT);
        l.setIconTextGap(8);
        l.setFont(Charte.TITRE_CARTE);
        l.setForeground(Charte.PETROLE);
        return l;
    }

    private static JLabel etiquetteStat(String texte) {
        JLabel l = new JLabel(texte);
        l.setFont(Charte.TEXTE_NORMAL);
        l.setForeground(Charte.TEXTE_SECONDAIRE);
        return l;
    }

    private static JLabel valeurStat() {
        JLabel l = new JLabel("-", SwingConstants.RIGHT);
        l.setFont(Charte.TEXTE_GRAS);
        l.setForeground(Charte.PETROLE);
        return l;
    }

    /** Initiales dans un rond, nom en gras et login en dessous. */
    private final class RenduUtilisateur extends JComponent implements TableCellRenderer {
        private UtilisateurDto compte;
        private boolean selection;

        @Override
        public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int row, int col) {
            compte = modele.getCompte(t.convertRowIndexToModel(row));
            selection = s;
            return this;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setColor(selection ? Charte.TURQUOISE_CLAIR : Charte.BLANC);
            g2.fillRect(0, 0, getWidth(), getHeight());
            if (compte == null) {
                g2.dispose();
                return;
            }
            int d = 36, x = 14, y = (getHeight() - d) / 2;
            boolean actif = compte.actif();
            g2.setColor(actif ? Charte.TURQUOISE_CLAIR : Charte.GRIS_CLAIR);
            g2.fillOval(x, y, d, d);
            g2.setColor(actif ? Charte.PETROLE : Charte.TEXTE_SECONDAIRE);
            g2.setFont(Charte.PETIT_GRAS);
            String ini = initiales(compte);
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(ini, x + (d - fm.stringWidth(ini)) / 2, y + (d + fm.getAscent() - fm.getDescent()) / 2);
            g2.setFont(Charte.TEXTE_GRAS);
            g2.setColor(Charte.TEXTE);
            g2.drawString(compte.nomComplet(), x + d + 12, getHeight() / 2 - 3);
            g2.setFont(Charte.PETIT);
            g2.setColor(Charte.TEXTE_SECONDAIRE);
            g2.drawString("@" + compte.login(), x + d + 12, getHeight() / 2 + 14);
            g2.dispose();
        }

        private static String initiales(UtilisateurDto c) {
            String n = c.nom() == null || c.nom().isBlank() ? "" : c.nom().substring(0, 1);
            String p = c.prenom() == null || c.prenom().isBlank() ? "" : c.prenom().substring(0, 1);
            return (p + n).toUpperCase(Locale.ROOT);
        }
    }

    /** Badge du rôle ou du statut. */
    private final class RenduBadge implements TableCellRenderer {
        private final boolean role;
        private final Badge badge = new Badge();

        RenduBadge(boolean role) {
            this.role = role;
        }

        @Override
        public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int row, int col) {
            UtilisateurDto c = modele.getCompte(t.convertRowIndexToModel(row));
            if (role) {
                String libelle = UtilisateurTableModel.libelle(c.role());
                if (c.role() == StatutUtilisateur.ADMINISTRATEUR) {
                    badge.configurer(libelle, Charte.ORANGE_CLAIR, Charte.fonce(Charte.ORANGE));
                } else if (c.role() == StatutUtilisateur.MEDECIN) {
                    badge.configurer(libelle, Charte.TURQUOISE_CLAIR, Charte.PETROLE);
                } else {
                    badge.configurer(libelle, Charte.BLEU_CLAIR, Charte.fonce(Charte.BLEU));
                }
            } else if (c.actif()) {
                badge.configurer("Actif", Charte.VERT_CLAIR, Charte.fonce(Charte.VERT));
            } else {
                badge.configurer("Désactivé", Charte.GRIS_CLAIR, Charte.TEXTE_SECONDAIRE);
            }
            return badge.ligne(s, Charte.BLANC);
        }
    }

    /** Trois boutons-icônes : modifier, mot de passe, activer / désactiver. */
    private final class RenduActions extends JComponent implements TableCellRenderer {
        static final int MARGE = 12;
        static final int TAILLE = 32;
        static final int PAS = 40;
        private UtilisateurDto compte;
        private boolean selection;

        @Override
        public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int row, int col) {
            compte = modele.getCompte(t.convertRowIndexToModel(row));
            selection = s;
            return this;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(selection ? Charte.TURQUOISE_CLAIR : Charte.BLANC);
            g2.fillRect(0, 0, getWidth(), getHeight());
            IconeCharte.Type[] icones = {IconeCharte.Type.CRAYON, IconeCharte.Type.CLE, IconeCharte.Type.ALIMENTATION};
            int y = (getHeight() - TAILLE) / 2;
            for (int i = 0; i < 3; i++) {
                int x = MARGE + i * PAS;
                g2.setColor(Charte.BLANC);
                g2.fillRoundRect(x, y, TAILLE, TAILLE, 10, 10);
                g2.setColor(Charte.BORDURE);
                g2.drawRoundRect(x, y, TAILLE, TAILLE, 10, 10);
                Color couleur = Charte.PETROLE;
                if (i == 2 && compte != null) {
                    couleur = compte.actif() ? Charte.ROUGE : Charte.VERT;
                }
                new IconeCharte(icones[i], 16, couleur).paintIcon(this, g2, x + 8, y + 8);
            }
            g2.dispose();
        }
    }
}
