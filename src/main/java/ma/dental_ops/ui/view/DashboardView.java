package ma.dental_ops.ui.view;

import ma.dental_ops.common.security.Session;
import ma.dental_ops.domain.Utilisateur;
import ma.dental_ops.ui.controller.DashboardController;
import ma.dental_ops.ui.view.charte.CartePanel;
import ma.dental_ops.ui.view.charte.Charte;
import ma.dental_ops.ui.view.charte.IconeCharte;
import ma.dental_ops.ui.view.charte.Marque;

import javax.swing.*;
import java.awt.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Map;
import java.util.function.Supplier;

/** US-16 : tableau de bord d'activité du cabinet, aux couleurs de la charte (SCRUM-146). */
public class DashboardView extends JFrame {

    private static final DateTimeFormatter FORMAT_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final DashboardController controller;

    private final JLabel lblRendezVousJour = new JLabel("0");
    private final JLabel lblRendezVous = new JLabel("0");
    private final JLabel lblPatientsRecus = new JLabel("0");
    private final JLabel lblConsultations = new JLabel("0");
    private final JLabel lblPeriode = new JLabel(" ");

    private final JTextField txtDateDebut = Charte.champ(new JTextField(9));
    private final JTextField txtDateFin = Charte.champ(new JTextField(9));

    public DashboardView(DashboardController controller) {
        this(controller, null);
    }

    public DashboardView(DashboardController controller, Supplier<JPanel> creerFileAttente) {
        this(controller, creerFileAttente, Map.of());
    }

    /**
     * @param menu écrans à proposer dans la barre latérale (libellé -> ouverture) ;
     *             vide : pas de barre latérale
     */
    public DashboardView(DashboardController controller, Supplier<JPanel> creerFileAttente,
                         Map<String, Runnable> menu) {
        this.controller = controller;

        setTitle(Marque.titre("Tableau de bord d'activité"));
        setIconImages(Marque.iconesFenetre());
        setSize(menu.isEmpty() ? 1000 : 1240, 680);
        setMinimumSize(new Dimension(menu.isEmpty() ? 820 : 1060, 580));
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setLocationRelativeTo(null);

        JPanel zone = ElementsVue.zoneTravail(Charte.enTete(IconeCharte.Type.CALENDRIER,
                "Tableau de bord", "Vue générale de l'activité du cabinet - " + nomConnecte()));

        if (creerFileAttente == null) {
            zone.add(ongletActivite(), BorderLayout.CENTER);
        } else {
            JTabbedPane onglets = ElementsVue.onglets();
            JPanel file = new JPanel(new BorderLayout());
            file.setBackground(Charte.FOND);
            onglets.addTab("Activité", ongletActivite());
            onglets.addTab("File d'attente du jour", file);
            onglets.addChangeListener(e -> {
                if (onglets.getSelectedComponent() == file && file.getComponentCount() == 0) {
                    file.add(creerFileAttente.get(), BorderLayout.CENTER);
                    file.revalidate();
                }
            });
            zone.add(onglets, BorderLayout.CENTER);
        }
        if (menu.isEmpty()) {
            setContentPane(zone);
        } else {
            JPanel racine = new JPanel(new BorderLayout());
            racine.add(barreLaterale(menu), BorderLayout.WEST);
            racine.add(zone, BorderLayout.CENTER);
            setContentPane(racine);
        }

        actualiserStatistiques();

        // Les chiffres se mettent à jour quand on revient sur le tableau de bord
        // (après avoir ajouté un rendez-vous ou une consultation dans un autre écran).
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowActivated(java.awt.event.WindowEvent e) {
                try {
                    LocalDate debut = LocalDate.parse(txtDateDebut.getText().trim(), FORMAT_DATE);
                    LocalDate fin = LocalDate.parse(txtDateFin.getText().trim(), FORMAT_DATE);
                    if (!debut.isAfter(fin)) afficherStatistiques(debut, fin);
                } catch (DateTimeParseException ignore) {
                    // période en cours de saisie : on garde les chiffres affichés
                }
            }
        });
    }

    /** Barre latérale aux couleurs de la charte : chaque bouton ouvre l'écran correspondant. */
    private JComponent barreLaterale(Map<String, Runnable> menu) {
        JPanel barre = new JPanel();
        barre.setLayout(new BoxLayout(barre, BoxLayout.Y_AXIS));
        barre.setBackground(Charte.PETROLE);
        barre.setBorder(BorderFactory.createEmptyBorder(24, 14, 20, 14));

        JLabel logo = new JLabel(Marque.horizontal(30, !Charte.theme().estSombre()));
        logo.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel sousTitre = new JLabel("Gestion du cabinet dentaire");
        sousTitre.setFont(Charte.PETIT);
        sousTitre.setForeground(Charte.TURQUOISE_CLAIR);
        sousTitre.setAlignmentX(Component.LEFT_ALIGNMENT);
        barre.add(logo);
        barre.add(Box.createVerticalStrut(2));
        barre.add(sousTitre);
        barre.add(Box.createVerticalStrut(28));

        JButton actif = boutonLateral("Tableau de bord", true);
        actif.addActionListener(e -> actualiserStatistiques());
        barre.add(actif);
        menu.forEach((libelle, action) -> {
            barre.add(Box.createVerticalStrut(4));
            JButton bouton = boutonLateral(libelle, false);
            bouton.addActionListener(e -> action.run());
            barre.add(bouton);
        });
        barre.add(Box.createVerticalGlue());

        JScrollPane defilement = new JScrollPane(barre,
                ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED, ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        defilement.setBorder(null);
        defilement.getVerticalScrollBar().setUnitIncrement(16);
        defilement.setPreferredSize(new Dimension(240, 0));
        return defilement;
    }

    private static JButton boutonLateral(String texte, boolean actif) {
        Color fond = actif ? Charte.TURQUOISE : Charte.PETROLE;
        Color survol = Charte.TURQUOISE_FONCE;
        JButton bouton = new JButton(texte);
        bouton.setFont(actif ? Charte.TEXTE_GRAS : Charte.TEXTE_NORMAL);
        bouton.setForeground(Charte.BLANC);
        bouton.setBackground(fond);
        bouton.setOpaque(true);
        bouton.setContentAreaFilled(true);
        bouton.setBorderPainted(false);
        bouton.setFocusPainted(false);
        bouton.setHorizontalAlignment(SwingConstants.LEFT);
        bouton.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 10));
        bouton.setAlignmentX(Component.LEFT_ALIGNMENT);
        bouton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        bouton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        if (!actif) {
            bouton.addMouseListener(new java.awt.event.MouseAdapter() {
                @Override public void mouseEntered(java.awt.event.MouseEvent e) { bouton.setBackground(survol); }
                @Override public void mouseExited(java.awt.event.MouseEvent e) { bouton.setBackground(fond); }
            });
        }
        return bouton;
    }

    private JComponent ongletActivite() {
        JPanel panneau = new JPanel(new BorderLayout(0, 16));
        panneau.setOpaque(false);
        panneau.setBorder(BorderFactory.createEmptyBorder(14, 0, 0, 0));

        JPanel statistiques = new JPanel(new GridLayout(2, 2, 16, 16));
        statistiques.setOpaque(false);
        statistiques.add(carte("Rendez-vous aujourd'hui", lblRendezVousJour, IconeCharte.Type.HORLOGE,
                Charte.VERT, Charte.VERT_CLAIR, "Hors rendez-vous annulés"));
        statistiques.add(carte("Rendez-vous sur la période", lblRendezVous, IconeCharte.Type.CALENDRIER,
                Charte.BLEU, Charte.BLEU_CLAIR, "Hors rendez-vous annulés"));
        statistiques.add(carte("Patients reçus", lblPatientsRecus, IconeCharte.Type.UTILISATEURS,
                Charte.ORANGE, Charte.ORANGE_CLAIR, "Rendez-vous terminés, patients distincts"));
        statistiques.add(carte("Consultations", lblConsultations, IconeCharte.Type.CRAYON,
                Charte.PETROLE, Charte.TURQUOISE_CLAIR, "Consultations enregistrées sur la période"));

        panneau.add(statistiques, BorderLayout.CENTER);
        panneau.add(barreFiltre(), BorderLayout.SOUTH);
        return panneau;
    }

    private JComponent barreFiltre() {
        CartePanel barre = Charte.carte(12);
        barre.setLayout(new BorderLayout(12, 0));

        JPanel champs = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        champs.setOpaque(false);
        txtDateDebut.setToolTipText("JJ/MM/AAAA");
        txtDateFin.setToolTipText("JJ/MM/AAAA");
        champs.add(Charte.libelle("Du"));
        champs.add(txtDateDebut);
        champs.add(Charte.libelle("au"));
        champs.add(txtDateFin);

        JButton btnFiltrer = Charte.boutonPrincipal("Filtrer", IconeCharte.Type.RECHERCHE);
        btnFiltrer.addActionListener(e -> filtrerStatistiques());
        txtDateFin.addActionListener(e -> filtrerStatistiques());
        JButton btnActualiser = Charte.boutonSecondaire("Aujourd'hui", null);
        btnActualiser.addActionListener(e -> actualiserStatistiques());
        champs.add(btnFiltrer);
        champs.add(btnActualiser);

        lblPeriode.setFont(Charte.PETIT);
        lblPeriode.setForeground(Charte.TEXTE_SECONDAIRE);

        barre.add(champs, BorderLayout.WEST);
        barre.add(lblPeriode, BorderLayout.EAST);
        return barre;
    }

    /** Carte d'indicateur : pastille d'icône, libellé, grande valeur et note explicative. */
    private static JComponent carte(String titre, JLabel valeur, IconeCharte.Type icone,
                                    Color couleur, Color fondPastille, String note) {
        CartePanel carte = Charte.carte(20);
        carte.setLayout(new BorderLayout(16, 0));

        CartePanel pastille = new CartePanel(24, fondPastille, null);
        pastille.setLayout(new BorderLayout());
        pastille.setPreferredSize(new Dimension(48, 48));
        JLabel image = new JLabel(new IconeCharte(icone, 24, couleur));
        image.setHorizontalAlignment(SwingConstants.CENTER);
        pastille.add(image);
        JPanel gauche = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        gauche.setOpaque(false);
        gauche.add(pastille);

        JLabel lblTitre = new JLabel(titre);
        lblTitre.setFont(Charte.TEXTE_GRAS);
        lblTitre.setForeground(Charte.TEXTE_SECONDAIRE);
        valeur.setFont(Charte.police(Font.BOLD, 36));
        valeur.setForeground(couleur);
        JLabel lblNote = new JLabel(note);
        lblNote.setFont(Charte.PETIT);
        lblNote.setForeground(Charte.TEXTE_SECONDAIRE);

        JPanel textes = new JPanel();
        textes.setOpaque(false);
        textes.setLayout(new BoxLayout(textes, BoxLayout.Y_AXIS));
        textes.add(lblTitre);
        textes.add(Box.createVerticalStrut(4));
        textes.add(valeur);
        textes.add(Box.createVerticalStrut(4));
        textes.add(lblNote);

        carte.add(gauche, BorderLayout.WEST);
        carte.add(textes, BorderLayout.CENTER);
        return carte;
    }

    private void actualiserStatistiques() {
        LocalDate aujourdHui = LocalDate.now();
        txtDateDebut.setText(aujourdHui.format(FORMAT_DATE));
        txtDateFin.setText(aujourdHui.format(FORMAT_DATE));
        afficherStatistiques(aujourdHui, aujourdHui);
    }

    private void filtrerStatistiques() {
        LocalDate debut;
        LocalDate fin;
        try {
            debut = LocalDate.parse(txtDateDebut.getText().trim(), FORMAT_DATE);
            fin = LocalDate.parse(txtDateFin.getText().trim(), FORMAT_DATE);
        } catch (DateTimeParseException e) {
            JOptionPane.showMessageDialog(this, "Format invalide. Utilisez le format JJ/MM/AAAA.",
                    "Erreur de date", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (debut.isAfter(fin)) {
            JOptionPane.showMessageDialog(this, "La date de début doit être antérieure à la date de fin.",
                    "Erreur de date", JOptionPane.WARNING_MESSAGE);
            return;
        }
        afficherStatistiques(debut, fin);
    }

    private void afficherStatistiques(LocalDate debut, LocalDate fin) {
        try {
            lblRendezVousJour.setText(String.valueOf(controller.afficherNombreRendezVousDuJour()));
            lblRendezVous.setText(String.valueOf(controller.afficherNombreRendezVous(debut, fin)));
            lblPatientsRecus.setText(String.valueOf(controller.afficherNombrePatientsRecus(debut, fin)));
            lblConsultations.setText(String.valueOf(controller.afficherNombreConsultations(debut, fin)));
            lblPeriode.setText(debut.equals(fin)
                    ? "Période : " + debut.format(FORMAT_DATE)
                    : "Période : du " + debut.format(FORMAT_DATE) + " au " + fin.format(FORMAT_DATE));
        } catch (RuntimeException e) {
            JOptionPane.showMessageDialog(this, "Erreur lors du chargement des statistiques : " + e.getMessage(),
                    "Erreur", JOptionPane.ERROR_MESSAGE);
        }
    }

    private static String nomConnecte() {
        Utilisateur u = Session.getInstance().getUtilisateurConnecte();
        if (u == null) {
            return Marque.NOM;
        }
        String nom = ((u.getPrenomUtilisateur() == null ? "" : u.getPrenomUtilisateur()) + " "
                + (u.getNomUtilisateur() == null ? "" : u.getNomUtilisateur())).trim();
        return nom.isEmpty() ? Marque.NOM : nom;
    }
}
