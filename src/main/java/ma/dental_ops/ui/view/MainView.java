package ma.dental_ops.ui.view;

import ma.dental_ops.common.enums.Droit;
import ma.dental_ops.common.enums.StatutFacture;
import ma.dental_ops.common.enums.StatutUtilisateur;
import ma.dental_ops.common.security.Session;
import ma.dental_ops.config.ApplicationContext;
import ma.dental_ops.config.PreferencesUtilisateur;
import ma.dental_ops.config.ThemeConfig;
import ma.dental_ops.domain.Consultation;
import ma.dental_ops.domain.Facture;
import ma.dental_ops.domain.Utilisateur;
import ma.dental_ops.dto.CaisseJourDTO;
import ma.dental_ops.dto.DossierCompletDTO;
import ma.dental_ops.dto.PatientEnAttente;
import ma.dental_ops.dto.PatientSecretariatDTO;
import ma.dental_ops.dto.ResponseDTO;
import ma.dental_ops.dto.RendezVousDuJour;
import ma.dental_ops.service.api.*;
import ma.dental_ops.ui.controller.ConsultationController;
import ma.dental_ops.ui.controller.FactureController;
import ma.dental_ops.service.implementation.CaisseServiceImpl;
import ma.dental_ops.ui.controller.ActeController;
import ma.dental_ops.ui.controller.InterventionController;
import ma.dental_ops.ui.controller.MedicamentController;
import ma.dental_ops.ui.controller.AgendaController;
import ma.dental_ops.ui.controller.AntecedentController;
import ma.dental_ops.ui.controller.CaisseController;
import ma.dental_ops.ui.controller.CertificatMedicalController;
import ma.dental_ops.ui.controller.ChargeController;
import ma.dental_ops.ui.controller.DashboardController;
import ma.dental_ops.ui.controller.GestionComptesController;
import ma.dental_ops.ui.controller.NotificationController;
import ma.dental_ops.ui.controller.OrdonnanceController;
import ma.dental_ops.ui.controller.PatientController;
import ma.dental_ops.ui.controller.RapportController;
import ma.dental_ops.ui.controller.RendezVousController;
import ma.dental_ops.ui.controller.UtilisateurController;
import ma.dental_ops.ui.langue.Traducteur;
import ma.dental_ops.ui.view.accueil.GraphiqueActivite;
import ma.dental_ops.ui.view.agenda.AgendaView;
import ma.dental_ops.ui.view.application.AProposView;
import ma.dental_ops.ui.view.application.ContactView;
import ma.dental_ops.ui.view.application.ParametresView;
import ma.dental_ops.ui.view.charte.Badge;
import ma.dental_ops.ui.view.charte.CartePanel;
import ma.dental_ops.ui.view.charte.Charte;
import ma.dental_ops.ui.view.charte.IconeCharte;
import ma.dental_ops.ui.view.charte.Marque;
import ma.dental_ops.ui.view.comptes.ComptesView;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * E-01 : fenêtre principale selon la maquette du dossier (Fig. 3.2) :
 * barre supérieure (logo, recherche patient, réglages, utilisateur), menu latéral
 * et tableau de bord du jour (indicateurs, agenda du jour, activité sur 6 mois,
 * file d'attente à la place du stock, hors périmètre).
 * <p>
 * Les menus suivent les droits du rôle connecté (§1.4). Masquer un menu ne suffit
 * pas : chaque service vérifie aussi le droit (BNF-01).
 */
public class MainView extends JFrame {

    private static final Locale FR = Locale.FRENCH;
    private static final DateTimeFormatter FORMAT_JOUR = DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", FR);
    private static final DateTimeFormatter FORMAT_HEURE = DateTimeFormatter.ofPattern("HH:mm");
    private static final int LARGEUR_MENU = 260;

    private Utilisateur utilisateurConnecte;
    private final Runnable onLogout;
    private final ApplicationContext context;
    private final Session session = Session.getInstance();

    /** Écrans accessibles au rôle connecté, par section du menu latéral. */
    private final List<Section> sections = new ArrayList<>();

    // ----- tableau de bord du jour -----
    private final Indicateur indRendezVous = new Indicateur("Rendez-vous aujourd'hui",
            IconeCharte.Type.CALENDRIER, Charte.BLEU, Charte.BLEU_CLAIR);
    private final Indicateur indPatients = new Indicateur("Patients reçus ce mois",
            IconeCharte.Type.UTILISATEURS, Charte.TURQUOISE, Charte.TURQUOISE_CLAIR);
    private final Indicateur indFactures = new Indicateur("Factures impayées",
            IconeCharte.Type.FACTURE, Charte.ROUGE, Charte.ROUGE_CLAIR);
    private final Indicateur indRecettes = new Indicateur("Recettes du jour",
            IconeCharte.Type.PORTEFEUILLE, Charte.VERT, Charte.VERT_CLAIR);
    private final JPanel listeAgenda = colonne();
    private final JPanel listeFile = colonne();
    private final GraphiqueActivite graphique = new GraphiqueActivite();
    private final JLabel lblBonjour = new JLabel();
    private final JLabel lblDate = new JLabel();
    private final JLabel lblHeure = new JLabel();
    private SwingWorker<DonneesAccueil, Void> chargement;

    // ----- zone centrale : tableau de bord ou écran ouvert depuis le menu -----
    private static final String LIBELLE_ACCUEIL = "Tableau de bord";
    private static final String LIBELLE_PROFIL = "Mon profil";
    private static final String LIBELLE_PARAMETRES = "Paramètres";
    private static final String CARTE_ACCUEIL = "accueil";
    private static final String CARTE_ECRAN = "ecran";
    private final CardLayout cartes = new CardLayout();
    private final JPanel zoneCentrale = new JPanel(cartes);
    private final JPanel zoneEcran = new JPanel(new BorderLayout());
    private final java.util.Map<String, BoutonMenu> boutonsMenu = new java.util.LinkedHashMap<>();
    private Window fenetreEcran;

    public MainView() {
        this(null, null);
    }

    public MainView(Utilisateur utilisateurConnecte) {
        this(utilisateurConnecte, null);
    }

    public MainView(Utilisateur utilisateurConnecte, Runnable onLogout) {
        this.utilisateurConnecte = utilisateurConnecte;
        this.onLogout = onLogout;
        this.context = ApplicationContext.getInstance();
        setTitle(Marque.titre("Tableau de bord"));
        setDefaultCloseOperation(onLogout != null ? JFrame.DISPOSE_ON_CLOSE : JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1080, 640));
        Charte.tailleInitiale(this, 1366, 820);
        setIconImages(Marque.iconesFenetre());

        initialiserMenus();
        initialiserInterface();

        // Horloge de la barre de titre du tableau de bord
        mettreAJourHorloge();
        Timer horloge = new Timer(15_000, e -> {
            mettreAJourHorloge();
            verifierSession();
        });
        horloge.start();

        // Les chiffres se mettent à jour quand on revient sur la fenêtre
        // (après un rendez-vous, un encaissement… dans un autre écran).
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowActivated(WindowEvent e) {
                if (zoneEcran.getComponentCount() == 0) {
                    chargerTableauDeBord();
                }
            }

            @Override
            public void windowClosed(WindowEvent e) {
                horloge.stop();
                libererEcran();
            }
        });
    }

    // =====================================================================
    // Menus selon les droits
    // =====================================================================

    private void initialiserMenus() {
        sections.clear();

        Section accueil = new Section("Accueil et patients");
        if (session.peut(Droit.GERER_PATIENTS)) {
            accueil.ajouter("Patients", IconeCharte.Type.UTILISATEURS, () -> ouvrirPatients(null));
        }
        if (session.peut(Droit.GERER_AGENDA)) {
            accueil.ajouter("Rendez-vous", IconeCharte.Type.CALENDRIER, this::ouvrirRendezVous);
            accueil.ajouter("Agenda et indisponibilités", IconeCharte.Type.HORLOGE, this::ouvrirAgenda);
            accueil.ajouter("File d'attente du jour", IconeCharte.Type.LISTE, this::ouvrirFileAttente);
        }

        Section medical = new Section("Médical");
        // Antécédents, consultations, ordonnances et certificats : dans la page du patient (ouvrirDossierPatient)
        if (session.peut(Droit.GERER_REFERENTIELS)) {
            medical.ajouter("Référentiel des actes", IconeCharte.Type.LIVRE,
                    () -> afficher("Référentiel des actes", () -> new ActeView(context.getBean(ActeController.class))));
            medical.ajouter("Médicaments", IconeCharte.Type.LIVRE,
                    () -> afficher("Médicaments", () -> new MedicamentView(context.getBean(MedicamentController.class))));
        }

        Section finances = new Section("Finances");
        if (session.peut(Droit.CONSULTER_FINANCES)) {
            finances.ajouter("Factures", IconeCharte.Type.FACTURE, this::ouvrirFacturation);
            finances.ajouter("Caisse", IconeCharte.Type.PORTEFEUILLE, this::ouvrirCaisse);
        }
        if (session.peut(Droit.GERER_CHARGES)) {
            finances.ajouter("Charges du cabinet", IconeCharte.Type.FLECHE_BAS, this::ouvrirCharges);
        }
        if (session.peut(Droit.GERER_CHARGES) && session.peut(Droit.CONSULTER_FINANCES)) {
            finances.ajouter("Rapports financiers", IconeCharte.Type.GRAPHIQUE,
                    () -> afficher("Rapports financiers", () -> new RapportView(context.getBean(RapportController.class))));
        }

        Section cabinet = new Section(session.peut(Droit.GERER_UTILISATEURS) ? "Administration" : "Cabinet");
        if (session.peut(Droit.CONSULTER_TABLEAU_BORD)) {
            cabinet.ajouter("Statistiques d'activité", IconeCharte.Type.TENDANCE, this::ouvrirStatistiques);
        }
        if (peutOuvrirProfil() && !session.peut(Droit.GERER_UTILISATEURS)) {
            cabinet.ajouter(LIBELLE_PROFIL, IconeCharte.Type.UTILISATEUR, this::ouvrirProfil);
        }
        if (session.peut(Droit.GERER_UTILISATEURS)) {
            cabinet.ajouter("Cabinets", IconeCharte.Type.BATIMENT,
                    () -> afficher("Cabinets", () -> administration().cabinets(this::ouvrirUtilisateurs)));
            cabinet.ajouter("Utilisateurs", IconeCharte.Type.COMPTES, this::ouvrirComptes);
            cabinet.ajouter("Journal d’activité", IconeCharte.Type.HORLOGE,
                    () -> afficher("Journal d’activité", () -> administration().journal()));
        }

        Section espace = new Section("Mon espace");
        if (session.peut(Droit.GERER_UTILISATEURS) && peutOuvrirProfil()) {
            espace.ajouter(LIBELLE_PROFIL, IconeCharte.Type.UTILISATEUR, this::ouvrirProfil);
        }
        Section application = new Section("Application");
        if (utilisateurConnecte != null) {
            (session.peut(Droit.GERER_UTILISATEURS) ? espace : application).ajouter(LIBELLE_PARAMETRES, IconeCharte.Type.CURSEURS, () -> ouvrirParametres(null));
        }
        if (!session.peut(Droit.GERER_UTILISATEURS)) application.ajouter("Contact", IconeCharte.Type.ENVELOPPE, () -> afficher("Contact",
                () -> new ContactView(context.getBean(GestionComptesController.class).getParametresCabinet())));
        application.ajouter("À propos", IconeCharte.Type.INFO, () -> afficher("À propos", AProposView::new));

        for (Section s : List.of(accueil, medical, finances, cabinet, espace, application)) {
            if (!s.elements.isEmpty()) {
                sections.add(s);
            }
        }
    }

    private void initialiserInterface() {
        JPanel racine = new JPanel(new BorderLayout());
        racine.setBackground(Charte.FOND);
        racine.add(barreSuperieure(), BorderLayout.NORTH);
        racine.add(menuLateral(), BorderLayout.WEST);

        if (session.peut(Droit.GERER_UTILISATEURS)) accueilAdmin = administration();
        JScrollPane accueil = Charte.defilement(accueilAdmin == null ? tableauDeBord() : accueilAdmin);
        accueil.getViewport().setBackground(Charte.FOND);
        zoneEcran.setBackground(Charte.FOND);
        zoneCentrale.add(accueil, CARTE_ACCUEIL);
        zoneCentrale.add(zoneEcran, CARTE_ECRAN);
        racine.add(zoneCentrale, BorderLayout.CENTER);
        setContentPane(racine);
    }

    // =====================================================================
    // Barre supérieure
    // =====================================================================

    private JComponent barreSuperieure() {
        JPanel barre = new JPanel(new BorderLayout(16, 0));
        barre.setBackground(Charte.BLANC);
        barre.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Charte.BORDURE),
                BorderFactory.createEmptyBorder(10, 22, 10, 22)));

        // Logo
        JLabel logo = new JLabel(Marque.horizontal(38, Charte.theme().estSombre()));
        logo.setHorizontalAlignment(SwingConstants.LEFT);
        logo.setToolTipText(Marque.NOM);
        logo.setPreferredSize(new Dimension(LARGEUR_MENU - 22, 52));
        barre.add(logo, BorderLayout.WEST);

        // Recherche patient (Entrée : ouvre la liste des patients filtrée)
        JPanel centre = new JPanel(new GridBagLayout());
        centre.setOpaque(false);
        if (session.peut(Droit.GERER_PATIENTS)) {
            JTextField recherche = Charte.champ(new JTextField(34));
            recherche.putClientProperty("JTextField.placeholderText", "Rechercher un patient (nom, prénom, CIN, téléphone)…");
            recherche.putClientProperty("JTextField.leadingIcon",
                    new IconeCharte(IconeCharte.Type.RECHERCHE, 16, Charte.TEXTE_SECONDAIRE));
            recherche.setToolTipText("Tapez puis appuyez sur Entrée");
            recherche.addActionListener(e -> {
                ouvrirPatients(recherche.getText());
                recherche.setText("");
            });
            centre.add(recherche);
        }
        barre.add(centre, BorderLayout.CENTER);

        // Réglages et utilisateur connecté
        JPanel droite = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 6));
        droite.setOpaque(false);
        if (session.peut(Droit.GERER_UTILISATEURS)) {
            droite.add(boutonIcone(IconeCharte.Type.COMPTES, "Utilisateurs", this::ouvrirComptes));
            JSeparator sep = new JSeparator(SwingConstants.VERTICAL);
            sep.setPreferredSize(new Dimension(1, 32));
            sep.setForeground(Charte.BORDURE);
            droite.add(sep);
        }
        if (utilisateur() != null && utilisateur().getStatutUtilisateur() == StatutUtilisateur.SECRETAIRE) {
            droite.add(new ClocheNotifications(context.getBean(NotificationController.class), this::ouvrirFacturation));
        }
        droite.add(blocUtilisateur());
        barre.add(droite, BorderLayout.EAST);
        return barre;
    }

    /** Rond aux initiales, nom et rôle ; un clic ouvre « Mon profil » et « Se déconnecter ». */
    private JComponent blocUtilisateur() {
        JPanel bloc = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        bloc.setOpaque(false);
        bloc.setCursor(new Cursor(Cursor.HAND_CURSOR));

        bloc.add(new Avatar(initiales(), 40));

        JLabel nom = new JLabel(nomAffiche());
        nom.setFont(Charte.TEXTE_GRAS);
        nom.setForeground(Charte.TEXTE);
        JLabel role = new JLabel(libelleRole());
        role.setFont(Charte.PETIT);
        role.setForeground(Charte.TEXTE_SECONDAIRE);
        JPanel textes = new JPanel(new GridLayout(2, 1));
        textes.setOpaque(false);
        textes.add(nom);
        textes.add(role);
        bloc.add(textes);
        bloc.add(new JLabel(new IconeCharte(IconeCharte.Type.CHEVRON_BAS, 16, Charte.TEXTE_SECONDAIRE)));

        JPopupMenu menu = new JPopupMenu();
        if (peutOuvrirProfil()) {
            JMenuItem profil = new JMenuItem(LIBELLE_PROFIL, new IconeCharte(IconeCharte.Type.UTILISATEUR, 16, Charte.PETROLE));
            profil.addActionListener(e -> ouvrirProfil());
            menu.add(profil);
        }
        if (utilisateurConnecte != null) {
            JMenuItem parametres = new JMenuItem(LIBELLE_PARAMETRES,
                    new IconeCharte(IconeCharte.Type.CURSEURS, 16, Charte.PETROLE));
            parametres.addActionListener(e -> ouvrirParametres(null));
            menu.add(parametres);
        }
        if (onLogout != null) {
            if (menu.getComponentCount() > 0) {
                menu.addSeparator();
            }
            JMenuItem deconnexion = new JMenuItem("Se déconnecter",
                    new IconeCharte(IconeCharte.Type.ALIMENTATION, 16, Charte.ROUGE));
            deconnexion.setForeground(Charte.ROUGE);
            deconnexion.addActionListener(e -> seDeconnecter());
            menu.add(deconnexion);
        }
        if (menu.getComponentCount() > 0) {
            MouseAdapter ouvrir = new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    menu.show(bloc, 0, bloc.getHeight() + 4);
                }
            };
            bloc.addMouseListener(ouvrir);
            for (Component c : bloc.getComponents()) {
                c.addMouseListener(ouvrir);
            }
        }
        return bloc;
    }

    private static JButton boutonIcone(IconeCharte.Type type, String infobulle, Runnable action) {
        JButton b = new JButton(new IconeCharte(type, 22, Charte.PETROLE));
        b.setToolTipText(infobulle);
        b.setContentAreaFilled(false);
        b.setBorderPainted(false);
        b.setFocusPainted(false);
        b.setCursor(new Cursor(Cursor.HAND_CURSOR));
        b.setPreferredSize(new Dimension(40, 40));
        b.addActionListener(e -> action.run());
        return b;
    }

    // =====================================================================
    // Menu latéral
    // =====================================================================

    private JComponent menuLateral() {
        JPanel menu = new JPanel();
        menu.setLayout(new BoxLayout(menu, BoxLayout.Y_AXIS));
        menu.setBackground(Charte.BLANC);
        menu.setBorder(BorderFactory.createEmptyBorder(18, 12, 18, 12));

        BoutonMenu accueil = new BoutonMenu(LIBELLE_ACCUEIL, IconeCharte.Type.MAISON, true);
        accueil.addActionListener(e -> afficherAccueil());
        boutonsMenu.put(LIBELLE_ACCUEIL, accueil);
        menu.add(accueil);

        for (Section s : sections) {
            menu.add(Box.createVerticalStrut(10));
            JLabel titre = new JLabel(s.titre.toUpperCase(FR));
            titre.setFont(Charte.police(Font.BOLD, 11));
            titre.setForeground(Charte.TEXTE_SECONDAIRE);
            titre.setBorder(BorderFactory.createEmptyBorder(0, 14, 4, 0));
            titre.setAlignmentX(Component.LEFT_ALIGNMENT);
            menu.add(titre);
            for (Element el : s.elements) {
                BoutonMenu b = new BoutonMenu(el.libelle, el.icone, false);
                b.addActionListener(e -> el.action.run());
                boutonsMenu.put(el.libelle, b);
                menu.add(b);
            }
        }

        if (onLogout != null) {
            menu.add(Box.createVerticalStrut(18));
            menu.add(Box.createVerticalGlue());
            BoutonMenu deconnexion = new BoutonMenu("Se déconnecter", IconeCharte.Type.ALIMENTATION, false);
            deconnexion.addActionListener(e -> seDeconnecter());
            menu.add(deconnexion);
        }

        JScrollPane defilement = Charte.defilement(menu);
        defilement.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        defilement.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, Charte.BORDURE));
        defilement.setPreferredSize(new Dimension(LARGEUR_MENU, 0));
        return defilement;
    }

    // =====================================================================
    // Tableau de bord du jour
    // =====================================================================

    private JComponent tableauDeBord() {
        JPanel page = new PageLargeurFenetre(new GridBagLayout());
        page.setBackground(Charte.FOND);
        page.setBorder(BorderFactory.createEmptyBorder(22, 26, 24, 26));
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;

        c.gridy = 0;
        page.add(salutation(), c);

        c.gridy = 1;
        c.insets = new Insets(20, 0, 0, 0);
        JPanel indicateurs = new JPanel(new GridLayout(1, 4, 18, 0));
        indicateurs.setOpaque(false);
        indicateurs.add(indRendezVous);
        indicateurs.add(indPatients);
        indicateurs.add(indFactures);
        indicateurs.add(indRecettes);
        page.add(indicateurs, c);

        c.gridy = 2;
        if (session.peut(Droit.CONSULTER_FINANCES)) {
            page.add(new IndicateursFinanciersPanel(), c);
            c.gridy++;
        }
        c.weighty = 1;
        c.fill = GridBagConstraints.BOTH;
        page.add(blocBas(), c);
        return page;
    }

    private JComponent salutation() {
        JPanel ligne = new JPanel(new BorderLayout());
        ligne.setOpaque(false);

        lblBonjour.setText("Bonjour, " + nomSalutation());
        lblBonjour.setFont(Charte.police(Font.BOLD, 28));
        lblBonjour.setForeground(Charte.TEXTE);
        JLabel sous = new JLabel("Voici un aperçu de l'activité de votre cabinet aujourd'hui.");
        sous.setFont(Charte.SOUS_TITRE);
        sous.setForeground(Charte.TEXTE_SECONDAIRE);
        JPanel textes = new JPanel(new GridLayout(2, 1, 0, 4));
        textes.setOpaque(false);
        textes.add(lblBonjour);
        textes.add(sous);
        ligne.add(textes, BorderLayout.WEST);

        lblDate.setFont(Charte.TEXTE_GRAS);
        lblDate.setForeground(Charte.TEXTE);
        lblHeure.setFont(Charte.PETIT);
        lblHeure.setForeground(Charte.TEXTE_SECONDAIRE);
        JPanel date = new JPanel(new GridLayout(2, 1));
        date.setOpaque(false);
        date.add(lblDate);
        date.add(lblHeure);
        JPanel droite = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 4));
        droite.setOpaque(false);
        droite.add(new JLabel(new IconeCharte(IconeCharte.Type.CALENDRIER, 22, Charte.PETROLE)));
        droite.add(date);
        ligne.add(droite, BorderLayout.EAST);
        return ligne;
    }

    private JComponent blocBas() {
        JPanel bas = new JPanel(new GridBagLayout());
        bas.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.fill = GridBagConstraints.BOTH;
        c.insets = new Insets(18, 0, 0, 0);

        // Agenda du jour (à gauche, sur toute la hauteur)
        c.gridx = 0;
        c.gridy = 0;
        c.gridheight = 2;
        c.weightx = 0.48;
        c.weighty = 1;
        Runnable voirAgenda = session.peut(Droit.GERER_AGENDA) ? this::ouvrirAgenda : null;
        bas.add(carteListe(IconeCharte.Type.CALENDRIER, "Agenda du jour", "Voir tous les rendez-vous",
                voirAgenda, listeAgenda), c);

        // Activité des 6 derniers mois
        c.gridx = 1;
        c.gridheight = 1;
        c.weightx = 0.52;
        c.weighty = 0.55;
        c.insets = new Insets(18, 18, 0, 0);
        bas.add(carteGraphique(), c);

        // File d'attente (remplace « Alertes de stock », hors périmètre)
        c.gridy = 1;
        c.weighty = 0.45;
        Runnable voirFile = session.peut(Droit.GERER_AGENDA) ? this::ouvrirFileAttente : null;
        bas.add(carteListe(IconeCharte.Type.LISTE, "File d'attente", "Ouvrir la file d'attente",
                voirFile, listeFile), c);
        return bas;
    }

    private JComponent carteGraphique() {
        CartePanel carte = Charte.carte(18);
        carte.setLayout(new BorderLayout(0, 12));

        JPanel legende = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        legende.setOpaque(false);
        legende.add(puceLegende("Rendez-vous", Charte.PETROLE));
        legende.add(puceLegende("Patients reçus", Charte.SERIE_2));

        JPanel entete = new JPanel(new BorderLayout());
        entete.setOpaque(false);
        entete.add(titreCarte(IconeCharte.Type.GRAPHIQUE, "Activité des 6 derniers mois"), BorderLayout.WEST);
        entete.add(legende, BorderLayout.EAST);

        carte.add(entete, BorderLayout.NORTH);
        carte.add(graphique, BorderLayout.CENTER);
        return carte;
    }

    private static JComponent carteListe(IconeCharte.Type icone, String titre, String lien, Runnable action,
                                         JPanel liste) {
        CartePanel carte = Charte.carte(18);
        carte.setLayout(new BorderLayout(0, 10));

        JPanel entete = new JPanel(new BorderLayout());
        entete.setOpaque(false);
        entete.add(titreCarte(icone, titre), BorderLayout.WEST);
        if (action != null) {
            entete.add(lien(lien, action), BorderLayout.EAST);
        }
        carte.add(entete, BorderLayout.NORTH);

        JPanel haut = new JPanel(new BorderLayout());
        haut.setOpaque(false);
        haut.add(liste, BorderLayout.NORTH);
        JScrollPane defilement = Charte.defilement(haut);
        defilement.setPreferredSize(new Dimension(300, 160));
        carte.add(defilement, BorderLayout.CENTER);
        return carte;
    }

    private static JLabel titreCarte(IconeCharte.Type icone, String texte) {
        JLabel t = new JLabel(texte, new IconeCharte(icone, 20, Charte.PETROLE), SwingConstants.LEFT);
        t.setIconTextGap(10);
        t.setFont(Charte.TITRE_CARTE);
        t.setForeground(Charte.TEXTE);
        return t;
    }

    private static JLabel lien(String texte, Runnable action) {
        JLabel l = new JLabel(texte, new IconeCharte(IconeCharte.Type.FLECHE_DROITE, 14, Charte.TURQUOISE),
                SwingConstants.LEFT);
        l.setHorizontalTextPosition(SwingConstants.LEFT);
        l.setIconTextGap(6);
        l.setFont(Charte.PETIT_GRAS);
        l.setForeground(Charte.TURQUOISE);
        l.setCursor(new Cursor(Cursor.HAND_CURSOR));
        l.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                action.run();
            }
        });
        return l;
    }

    private static JComponent puceLegende(String texte, Color couleur) {
        JLabel l = new JLabel(texte, new Icon() {
            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(couleur);
                g2.fillOval(x, y + 1, 9, 9);
                g2.dispose();
            }

            @Override
            public int getIconWidth() {
                return 10;
            }

            @Override
            public int getIconHeight() {
                return 11;
            }
        }, SwingConstants.LEFT);
        l.setFont(Charte.PETIT);
        l.setForeground(Charte.TEXTE_SECONDAIRE);
        return l;
    }

    // =====================================================================
    // Chargement des données (en arrière-plan, BNF-04)
    // =====================================================================

    private AdministrationView accueilAdmin;

    private AdministrationView administration() {
        return new AdministrationView(context.getBean(ma.dental_ops.ui.controller.AdministrationController.class));
    }

    private void chargerTableauDeBord() {
        if (accueilAdmin != null) {
            accueilAdmin.actualiser();
            return;
        }
        if (chargement != null && !chargement.isDone()) {
            return;
        }
        chargement = new SwingWorker<>() {
            @Override
            protected DonneesAccueil doInBackground() {
                return lireDonnees();
            }

            @Override
            protected void done() {
                try {
                    afficher(get());
                } catch (Exception e) {
                    Thread.currentThread().interrupt();
                }
            }
        };
        chargement.execute();
    }

    /** Chaque bloc est lu séparément : si l'un échoue (droit, base), les autres s'affichent quand même. */
    private DonneesAccueil lireDonnees() {
        DonneesAccueil d = new DonneesAccueil();
        LocalDate aujourdHui = LocalDate.now();

        if (session.peut(Droit.CONSULTER_TABLEAU_BORD)) {
            DashboardService tdb = context.getBean(DashboardService.class);
            try {
                d.rdvJour = tdb.getNombreRendezVousDuJour();
                d.rdvHier = tdb.getNombreRendezVous(aujourdHui.minusDays(1), aujourdHui.minusDays(1));
            } catch (RuntimeException e) {
                d.erreur = e.getMessage();
            }
            try {
                LocalDate debutMois = aujourdHui.withDayOfMonth(1);
                d.patientsMois = tdb.getNombrePatientsRecus(debutMois, aujourdHui);
                LocalDate debutPrec = debutMois.minusMonths(1);
                LocalDate finPrec = debutPrec.plusDays(Math.min(aujourdHui.getDayOfMonth(),
                        debutPrec.lengthOfMonth()) - 1L);
                d.patientsMoisPrec = tdb.getNombrePatientsRecus(debutPrec, finPrec);
            } catch (RuntimeException e) {
                d.erreur = e.getMessage();
            }
            try {
                d.mois = new String[6];
                d.rdvMois = new long[6];
                d.patientsParMois = new long[6];
                for (int i = 0; i < 6; i++) {
                    LocalDate debut = aujourdHui.withDayOfMonth(1).minusMonths(5L - i);
                    LocalDate fin = debut.withDayOfMonth(debut.lengthOfMonth());
                    String m = debut.getMonth().getDisplayName(TextStyle.SHORT, FR);
                    d.mois[i] = Character.toUpperCase(m.charAt(0)) + m.substring(1) + " " + (debut.getYear() % 100);
                    d.rdvMois[i] = tdb.getNombreRendezVous(debut, fin);
                    d.patientsParMois[i] = tdb.getNombrePatientsRecus(debut, fin);
                }
            } catch (RuntimeException e) {
                d.mois = null;
                d.erreur = e.getMessage();
            }
        }

        if (session.peut(Droit.CONSULTER_FINANCES)) {
            try {
                List<Facture> factures = context.getBean(FactureController.class).lister();
                d.facturesImpayees = factures.stream().filter(f -> f.statut() == StatutFacture.VALIDEE).count();
                d.facturesBrouillon = factures.stream().filter(f -> f.statut() == StatutFacture.EN_ATTENTE).count();
            } catch (RuntimeException e) {
                d.erreur = e.getMessage();
            }
            try {
                ResponseDTO<CaisseJourDTO> caisse = context.getBean(CaisseService.class).getCaisseDuJour(aujourdHui);
                if (caisse.succes() && caisse.data() != null) {
                    d.recettesJour = caisse.data().getTotalEncaisse();
                    d.nombrePaiements = caisse.data().getNombrePaiements();
                }
            } catch (RuntimeException e) {
                d.erreur = e.getMessage();
            }
        }

        if (session.peut(Droit.GERER_AGENDA)) {
            try {
                d.agenda = context.getBean(RendezVousService.class).getAgenda(aujourdHui);
            } catch (RuntimeException e) {
                d.erreur = e.getMessage();
            }
            try {
                d.file = context.getBean(FileAttenteService.class).getFileAttente(aujourdHui);
            } catch (RuntimeException e) {
                d.erreur = e.getMessage();
            }
        }
        return d;
    }

    private void afficher(DonneesAccueil d) {
        // Rendez-vous aujourd'hui, comparés à hier
        if (d.rdvJour == null) {
            indRendezVous.afficher("—", "Indisponible", null, null);
        } else {
            long ecart = d.rdvJour - (d.rdvHier == null ? 0 : d.rdvHier);
            indRendezVous.afficher(String.valueOf(d.rdvJour), "par rapport à hier", signe(ecart), tendance(ecart));
        }

        // Patients reçus ce mois, comparés à la même période du mois dernier
        if (d.patientsMois == null) {
            indPatients.afficher("—", "Indisponible", null, null);
        } else if (d.patientsMoisPrec == null || d.patientsMoisPrec == 0) {
            indPatients.afficher(String.valueOf(d.patientsMois), "patients distincts", null, null);
        } else {
            long pourcent = Math.round((d.patientsMois - d.patientsMoisPrec) * 100.0 / d.patientsMoisPrec);
            indPatients.afficher(String.valueOf(d.patientsMois), "vs mois dernier",
                    signe(pourcent) + " %", tendance(pourcent));
        }

        // Factures validées pas encore soldées
        if (d.facturesImpayees == null) {
            indFactures.afficher("—", "Indisponible", null, null);
        } else {
            String note = d.facturesBrouillon > 0
                    ? "+ " + d.facturesBrouillon + " à valider"
                    : "validées, non soldées";
            indFactures.afficher(String.valueOf(d.facturesImpayees), note, null, null);
        }

        // Recettes du jour (encaissements de la caisse)
        if (d.recettesJour == null) {
            indRecettes.afficher("—", "Indisponible", null, null);
        } else {
            indRecettes.afficher(CaisseServiceImpl.formaterMAD(d.recettesJour),
                    d.nombrePaiements + (d.nombrePaiements > 1 ? " paiements" : " paiement"),
                    null, null);
        }

        // Agenda du jour
        listeAgenda.removeAll();
        if (d.agenda == null) {
            listeAgenda.add(messageVide("Agenda indisponible."));
        } else if (d.agenda.isEmpty()) {
            listeAgenda.add(messageVide("Aucun rendez-vous aujourd'hui."));
        } else {
            for (int i = 0; i < d.agenda.size(); i++) {
                listeAgenda.add(ligneAgenda(d.agenda.get(i), i < d.agenda.size() - 1));
            }
        }

        // File d'attente
        listeFile.removeAll();
        if (d.file == null) {
            listeFile.add(messageVide("File d'attente indisponible."));
        } else if (d.file.isEmpty()) {
            listeFile.add(messageVide("Aucun patient en salle d'attente."));
        } else {
            for (int i = 0; i < d.file.size(); i++) {
                listeFile.add(ligneFile(i + 1, d.file.get(i), i < d.file.size() - 1));
            }
        }
        listeAgenda.revalidate();
        listeAgenda.repaint();
        listeFile.revalidate();
        listeFile.repaint();

        if (d.mois != null) {
            graphique.setDonnees(d.mois, d.rdvMois, d.patientsParMois);
        }
    }

    private static JComponent ligneAgenda(RendezVousDuJour rdv, boolean separateur) {
        JPanel ligne = new JPanel(new BorderLayout(14, 0));
        ligne.setOpaque(false);
        ligne.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, separateur ? 1 : 0, 0, Charte.GRIS_CLAIR),
                BorderFactory.createEmptyBorder(9, 4, 9, 4)));

        JLabel heure = new JLabel(rdv.heure() == null ? "--:--" : rdv.heure().format(FORMAT_HEURE));
        heure.setFont(Charte.TEXTE_GRAS);
        heure.setForeground(Charte.TEXTE);
        heure.setIcon(new Pastille(couleurStatut(rdv.statut())));
        heure.setHorizontalTextPosition(SwingConstants.LEFT);
        heure.setIconTextGap(14);
        heure.setPreferredSize(new Dimension(76, 20));

        JLabel nom = new JLabel(civilite(rdv.prenom(), rdv.nom()));
        nom.setFont(Charte.TEXTE_GRAS);
        nom.setForeground(Charte.TEXTE);

        Badge badge = badgeStatut(rdv.statut());
        badge.setPreferredSize(new Dimension(110, 28));

        ligne.add(heure, BorderLayout.WEST);
        ligne.add(nom, BorderLayout.CENTER);
        ligne.add(badge, BorderLayout.EAST);
        ligne.setMaximumSize(new Dimension(Integer.MAX_VALUE, ligne.getPreferredSize().height));
        return ligne;
    }

    private static JComponent ligneFile(int rang, PatientEnAttente p, boolean separateur) {
        JPanel ligne = new JPanel(new BorderLayout(14, 0));
        ligne.setOpaque(false);
        ligne.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, separateur ? 1 : 0, 0, Charte.GRIS_CLAIR),
                BorderFactory.createEmptyBorder(8, 4, 8, 4)));

        JLabel numero = new JLabel(String.valueOf(rang), SwingConstants.CENTER);
        numero.setFont(Charte.PETIT_GRAS);
        numero.setForeground(Charte.PETROLE);
        numero.setOpaque(true);
        numero.setBackground(Charte.TURQUOISE_CLAIR);
        numero.setPreferredSize(new Dimension(26, 26));

        JLabel nom = new JLabel(civilite(p.prenom(), p.nom()));
        nom.setFont(Charte.TEXTE_GRAS);
        nom.setForeground(Charte.TEXTE);

        JLabel arrivee = new JLabel(p.heureArrivee() == null ? ""
                : "Arrivé(e) à " + p.heureArrivee().format(FORMAT_HEURE));
        arrivee.setFont(Charte.PETIT);
        arrivee.setForeground(Charte.TEXTE_SECONDAIRE);

        ligne.add(numero, BorderLayout.WEST);
        ligne.add(nom, BorderLayout.CENTER);
        ligne.add(arrivee, BorderLayout.EAST);
        ligne.setMaximumSize(new Dimension(Integer.MAX_VALUE, ligne.getPreferredSize().height));
        return ligne;
    }

    private static JComponent messageVide(String texte) {
        JLabel l = new JLabel(texte);
        l.setFont(Charte.TEXTE_NORMAL);
        l.setForeground(Charte.TEXTE_SECONDAIRE);
        l.setBorder(BorderFactory.createEmptyBorder(14, 4, 14, 4));
        return l;
    }

    /** Mêmes libellés et couleurs que l'agenda et les tableaux (ElementsVue). */
    private static Badge badgeStatut(String statut) {
        Badge b = new Badge().ligne(false, Charte.BLANC);
        return switch (statut == null ? "" : statut) {
            case "PLANIFIE" -> b.configurer("Planifié", Charte.BLEU_CLAIR, Charte.BLEU);
            case "CONFIRME" -> b.configurer("Confirmé", Charte.VERT_CLAIR, Charte.VERT);
            case "ARRIVE" -> b.configurer("Arrivé", Charte.ORANGE_CLAIR, Charte.ORANGE);
            case "EN_COURS" -> b.configurer("En cours", Charte.ORANGE_CLAIR, Charte.ORANGE);
            case "TERMINE" -> b.configurer("Terminé", Charte.GRIS_CLAIR, Charte.TEXTE_SECONDAIRE);
            case "ANNULE" -> b.configurer("Annulé", Charte.ROUGE_CLAIR, Charte.ROUGE);
            case "ABSENT" -> b.configurer("Absent", Charte.ROUGE_CLAIR, Charte.ROUGE);
            default -> b.configurer(statut, Charte.GRIS_CLAIR, Charte.TEXTE_SECONDAIRE);
        };
    }

    private static Color couleurStatut(String statut) {
        return switch (statut == null ? "" : statut) {
            case "PLANIFIE" -> Charte.BLEU;
            case "CONFIRME" -> Charte.VERT;
            case "ARRIVE", "EN_COURS" -> Charte.ORANGE;
            case "ANNULE", "ABSENT" -> Charte.ROUGE;
            default -> Charte.BORDURE;
        };
    }

    private static String civilite(String prenom, String nom) {
        return ((prenom == null ? "" : prenom) + " " + (nom == null ? "" : nom)).trim();
    }

    private static String signe(long n) {
        return (n > 0 ? "+" : "") + n;
    }

    private static Boolean tendance(long n) {
        return n == 0 ? null : n > 0;
    }

    private void mettreAJourHorloge() {
        LocalDateTime maintenant = LocalDateTime.now();
        String jour = maintenant.format(FORMAT_JOUR);
        lblDate.setText(Character.toUpperCase(jour.charAt(0)) + jour.substring(1));
        lblHeure.setText(maintenant.format(FORMAT_HEURE));
    }

    // =====================================================================
    // Utilisateur connecté
    // =====================================================================

    private Utilisateur utilisateur() {
        return utilisateurConnecte != null ? utilisateurConnecte : session.getUtilisateurConnecte();
    }

    private boolean peutOuvrirProfil() {
        return utilisateurConnecte != null && session.peut(Droit.GERER_PROFIL);
    }

    private String nomAffiche() {
        Utilisateur u = utilisateur();
        if (u == null) {
            return Marque.NOM;
        }
        String nom = civilite(u.getPrenomUtilisateur(), u.getNomUtilisateur());
        return nom.isEmpty() ? u.getLogin() : nom;
    }

    private String nomSalutation() {
        Utilisateur u = utilisateur();
        if (u == null) {
            return "bienvenue";
        }
        String prenom = u.getPrenomUtilisateur() == null || u.getPrenomUtilisateur().isBlank()
                ? nomAffiche() : u.getPrenomUtilisateur().trim();
        return u.getStatutUtilisateur() == StatutUtilisateur.MEDECIN ? "Dr. " + prenom : prenom;
    }

    private String libelleRole() {
        Utilisateur u = utilisateur();
        if (u == null || u.getStatutUtilisateur() == null) {
            return "";
        }
        return switch (u.getStatutUtilisateur()) {
            case MEDECIN -> "Médecin";
            case SECRETAIRE -> "Secrétaire";
            case ADMINISTRATEUR -> "Administrateur";
            default -> u.getStatutUtilisateur().name();
        };
    }

    private String initiales() {
        Utilisateur u = utilisateur();
        if (u == null) {
            return "DS";
        }
        String p = u.getPrenomUtilisateur() == null ? "" : u.getPrenomUtilisateur().trim();
        String n = u.getNomUtilisateur() == null ? "" : u.getNomUtilisateur().trim();
        String i = (p.isEmpty() ? "" : p.substring(0, 1)) + (n.isEmpty() ? "" : n.substring(0, 1));
        if (i.isEmpty() && u.getLogin() != null && !u.getLogin().isEmpty()) {
            i = u.getLogin().substring(0, 1);
        }
        return i.toUpperCase(FR);
    }

    // =====================================================================
    // Ouverture des écrans
    // =====================================================================

    private boolean verification;
    private void verifierSession() {
        if (verification || onLogout == null || !isShowing()) return;
        verification = true;
        new SwingWorker<Boolean, Void>() {
            @Override protected Boolean doInBackground() {
                try (var c = context.getBean(ma.dental_ops.config.JdbcConnectionFactory.class).createConnection()) {
                    return c != null;
                } catch (java.sql.SQLInvalidAuthorizationSpecException expiree) {
                    return false;
                } catch (java.sql.SQLException indisponible) {
                    return true; // Une panne transitoire ne révoque pas le compte.
                }
            }
            @Override protected void done() {
                verification = false;
                if (!isShowing()) return;
                try {
                    if (get()) return;
                } catch (Exception e) { return; }
                dispose();
                onLogout.run();
            }
        }.execute();
    }

    private void seDeconnecter() {
        if (preferences().confirmerDeconnexion() && !confirmerDeconnexion()) {
            return;
        }
        dispose();
        onLogout.run();
    }

    /** Fenêtre de confirmation aux couleurs de la charte ; true si l'utilisateur confirme. */
    private boolean confirmerDeconnexion() {
        JDialog dialogue = new JDialog(this, "Déconnexion", Dialog.ModalityType.APPLICATION_MODAL);
        boolean[] confirme = {false};

        CartePanel rond = new CartePanel(28, Charte.ROUGE_CLAIR, null);
        rond.setLayout(new BorderLayout());
        rond.setPreferredSize(new Dimension(56, 56));
        JLabel icone = new JLabel(new IconeCharte(IconeCharte.Type.ALIMENTATION, 26, Charte.ROUGE));
        icone.setHorizontalAlignment(SwingConstants.CENTER);
        rond.add(icone);
        JPanel gauche = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        gauche.setOpaque(false);
        gauche.add(rond);

        JLabel titre = new JLabel("Se déconnecter ?");
        titre.setFont(Charte.police(Font.BOLD, 20));
        titre.setForeground(Charte.TEXTE);
        JLabel texte = new JLabel("<html>Vous allez quitter votre session " + nomAffiche()
                + ".<br>Les écrans ouverts seront fermés.</html>");
        texte.setFont(Charte.TEXTE_NORMAL);
        texte.setForeground(Charte.TEXTE_SECONDAIRE);
        JPanel textes = new JPanel(new BorderLayout(0, 6));
        textes.setOpaque(false);
        textes.add(titre, BorderLayout.NORTH);
        textes.add(texte, BorderLayout.CENTER);

        JButton annuler = Charte.boutonSecondaire("Annuler", null);
        JButton confirmer = Charte.boutonDanger("Se déconnecter", IconeCharte.Type.ALIMENTATION);
        annuler.addActionListener(e -> dialogue.dispose());
        confirmer.addActionListener(e -> {
            confirme[0] = true;
            dialogue.dispose();
        });
        JPanel boutons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        boutons.setOpaque(false);
        boutons.add(annuler);
        boutons.add(confirmer);

        JPanel contenu = new JPanel(new BorderLayout(18, 22));
        contenu.setBackground(Charte.BLANC);
        contenu.setBorder(BorderFactory.createEmptyBorder(24, 24, 20, 24));
        contenu.add(gauche, BorderLayout.WEST);
        contenu.add(textes, BorderLayout.CENTER);
        contenu.add(boutons, BorderLayout.SOUTH);

        dialogue.setContentPane(contenu);
        dialogue.getRootPane().registerKeyboardAction(e -> dialogue.dispose(),
                KeyStroke.getKeyStroke("ESCAPE"), JComponent.WHEN_IN_FOCUSED_WINDOW);
        dialogue.setResizable(false);
        dialogue.pack();
        dialogue.setSize(Math.max(460, dialogue.getWidth()), dialogue.getHeight());
        dialogue.setLocationRelativeTo(this);
        SwingUtilities.invokeLater(annuler::requestFocusInWindow);
        dialogue.setVisible(true);
        return confirme[0];
    }

    private void ouvrirPatients(String recherche) {
        afficher("Patients", () -> {
            PatientListView[] liste = new PatientListView[1];
            PatientListView vue = new PatientListView(patientController(),
                    p -> ouvrirDossierPatient(p.getId(), null, liste[0].getRecherche()));
            liste[0] = vue;
            if (recherche != null && !recherche.isBlank()) {
                vue.rechercher(recherche);
            }
            return vue;
        });
    }

    private PatientController patientController() {
        return new PatientController(context.getBean(PatientService.class), context.getBean(UtilisateurService.class),
                context.getBean(AntecedentMedicalService.class), context.getBean(ConsultationService.class));
    }

    /**
     * Page d'un patient : tout ce qui le concerne, en onglets, selon les droits du rôle.
     *
     * @param aOuvrir   consultation affichée tout de suite (file d'attente), ou null
     * @param recherche texte de la liste des patients, retrouvé avec « Retour aux patients »
     */
    private void ouvrirDossierPatient(Long patientId, Consultation aOuvrir, String recherche) {
        PatientController patients = patientController();
        boolean medical = session.peut(Droit.GERER_DOSSIER_MEDICAL);
        new AppelService(this).lire(
                () -> new DossierOuvert(patients.getPatient(patientId),
                        medical ? patients.getDossierComplet(patientId) : null),
                d -> afficher("Patients", () -> creerDossierPatient(patients, d, aOuvrir, recherche)));
    }

    private DossierPatientView creerDossierPatient(PatientController patients, DossierOuvert ouvert,
                                                   Consultation aOuvrir, String recherche) {
        PatientSecretariatDTO patient = ouvert.patient();
        DossierPatientView vue = new DossierPatientView(patients, patient, ouvert.dossier(),
                () -> ouvrirPatients(recherche), () -> ouvrirDossierPatient(patient.getId(), null, recherche));
        if (ouvert.dossier() != null) {
            Long dossierId = ouvert.dossier().dossier().getDossierId();
            ConsultationController consultations = context.getBean(ConsultationController.class);
            vue.ajouterOnglet("Antécédents",
                    () -> new AntecedentView(context.getBean(AntecedentController.class), patient), null);
            if (session.peut(Droit.GERER_CONSULTATIONS)) {
                vue.ajouterOnglet(DossierPatientView.CONSULTATIONS, () -> {
                    ConsultationView v = new ConsultationView(consultations,
                            context.getBean(InterventionController.class), dossierId);
                    if (aOuvrir != null) {
                        v.ouvrir(aOuvrir);
                    } else {
                        v.charger();
                    }
                    return v;
                }, null);
            }
            if (session.peut(Droit.GERER_DOCUMENTS_MEDICAUX)) {
                vue.ajouterOnglet("Ordonnances", () -> new OrdonnanceView(context.getBean(OrdonnanceController.class),
                        new ConsultationsPatient(() -> consultations.lister(dossierId))), OrdonnanceView::actualiser);
                vue.ajouterOnglet("Certificats", () -> new CertificatMedicalView(
                        context.getBean(CertificatMedicalController.class),
                        new ConsultationsPatient(() -> consultations.lister(dossierId))), CertificatMedicalView::actualiser);
            }
        }
        if (session.peut(Droit.CONSULTER_FINANCES)) {
            CaisseController caisse = new CaisseController(context.getBean(CaisseService.class));
            vue.ajouterOnglet("Situation financière", () -> new SituationFinanciereView(vue,
                    patient.getPrenom() + " " + patient.getNom(),
                    () -> caisse.situationFinanciere(patient.getId()), true), SituationFinanciereView::charger);
        }
        if (aOuvrir != null) {
            vue.selectionner(DossierPatientView.CONSULTATIONS);
        }
        return vue;
    }

    private void ouvrirRendezVous() {
        afficher("Rendez-vous", () -> new RendezVousView(new RendezVousController(
                context.getBean(RendezVousService.class), context.getBean(PatientService.class),
                context.getBean(UtilisateurService.class))));
    }

    private void ouvrirAgenda() {
        afficher("Agenda et indisponibilités", () -> new AgendaView(context.getBean(AgendaController.class)));
    }

    private void ouvrirFacturation() {
        afficher("Factures", () -> ThemeConfig.avecThemeClair(
                () -> new FactureView(context.getBean(FactureController.class),
                        () -> context.getBean(GestionComptesController.class).getParametresCabinet())));
    }

    private void ouvrirCaisse() {
        afficher("Caisse", () -> new CaisseView(new CaisseController(
                context.getBean(CaisseService.class), context.getBean(PatientService.class)),
                this::ouvrirFacturation));
    }

    private void ouvrirFileAttente() {
        afficher("File d'attente du jour", this::creerFileAttente);
    }

    private FileAttenteView creerFileAttente() {
        return new FileAttenteView(context.getBean(FileAttenteService.class),
                session.peut(Droit.GERER_CONSULTATIONS) ? this::demarrerConsultation : null);
    }

    /** File d'attente : appelle le patient, crée sa consultation et l'affiche dans sa page. */
    private void demarrerConsultation(PatientEnAttente patient) {
        new SwingWorker<Consultation, Void>() {
            @Override
            protected Consultation doInBackground() {
                return context.getBean(ConsultationController.class).demarrer(patient.rendezVousId());
            }

            @Override
            protected void done() {
                try {
                    ouvrirDossierPatient(patient.patientId(), get(), null);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (java.util.concurrent.ExecutionException e) {
                    JOptionPane.showMessageDialog(MainView.this, e.getCause().getMessage(),
                            "Consultations", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    /** Statistiques sur une période (US-16) : l'ancien tableau de bord, sans sa barre latérale. */
    private void ouvrirStatistiques() {
        afficher("Statistiques d'activité",
                () -> new DashboardView(context.getBean(DashboardController.class), this::creerFileAttente));
    }

    private void ouvrirProfil() {
        afficher(LIBELLE_PROFIL, () -> new MonProfilView(utilisateurConnecte,
                context.getBean(UtilisateurController.class), this::profilModifie,
                session.peut(Droit.GERER_UTILISATEURS) ? this::modifierMotDePasse : null));
    }

    private void modifierMotDePasse() {
        var dialogue = new ma.dental_ops.ui.view.comptes.MotDePasseDialog(this,
                context.getBean(GestionComptesController.class),
                ma.dental_ops.dto.utilisateur.UtilisateurDto.depuis(utilisateurConnecte));
        if (dialogue.afficher() && onLogout != null) {
            JOptionPane.showMessageDialog(this,"Mot de passe modifié. Reconnectez-vous.");
            dispose();
            onLogout.run();
        }
    }

    /** Le nouveau nom apparaît tout de suite dans la barre du haut et sur le tableau de bord. */
    private void profilModifie(Utilisateur profil) {
        utilisateurConnecte = profil;
        lblBonjour.setText("Bonjour, " + nomSalutation());
        Container racine = getContentPane();
        racine.remove(((BorderLayout) racine.getLayout()).getLayoutComponent(BorderLayout.NORTH));
        racine.add(barreSuperieure(), BorderLayout.NORTH);
        racine.revalidate();
        racine.repaint();
    }

    private void ouvrirComptes() {
        afficher("Utilisateurs", () -> administration().selection(this::ouvrirUtilisateurs));
    }

    private void ouvrirUtilisateurs(long cabinetId) {
        session.choisirCabinet(cabinetId);
        afficher("Utilisateurs", () -> new ComptesView(context.getBean(GestionComptesController.class), this::ouvrirComptes));
    }

    // ----- préférences de l'utilisateur (écran « Paramètres ») -----

    private PreferencesUtilisateur preferences() {
        return PreferencesUtilisateur.charger(
                utilisateurConnecte == null ? null : utilisateurConnecte.getIdUtilisateur());
    }

    /** @param message affiché en haut de l'écran, ou null */
    private void ouvrirParametres(String message) {
        afficher(LIBELLE_PARAMETRES, () -> {
            ParametresView vue = new ParametresView(preferences(), ecransDemarrage(), this::enregistrerPreferences);
            if (message != null) {
                vue.message(message, false);
            }
            return vue;
        });
    }

    /** Tableau de bord, puis les écrans du menu accessibles au rôle. */
    private List<String> ecransDemarrage() {
        List<String> libelles = new ArrayList<>();
        libelles.add(LIBELLE_ACCUEIL);
        for (Section s : sections) {
            for (Element el : s.elements) {
                libelles.add(el.libelle);
            }
        }
        return libelles;
    }

    private void enregistrerPreferences(PreferencesUtilisateur p) {
        p.enregistrer(utilisateurConnecte.getIdUtilisateur());
        Traducteur.retenirPoste(p.langue());
        if (p.theme() != Charte.theme() || p.langue() != Traducteur.langue()) {
            // Les composants gardent leurs couleurs et leurs textes : on recrée la fenêtre à la même place.
            // Plus tard dans la file, pour laisser finir le clic en cours.
            SwingUtilities.invokeLater(() -> recreerFenetre(p));
        }
    }

    private void recreerFenetre(PreferencesUtilisateur p) {
        ThemeConfig.appliquer(p.theme());
        Traducteur.appliquer(p.langue());
        MainView nouvelle = new MainView(utilisateurConnecte, onLogout);
        nouvelle.setBounds(getBounds());
        nouvelle.setExtendedState(getExtendedState());
        nouvelle.ouvrirParametres("Paramètres enregistrés.");
        nouvelle.setVisible(true);
        dispose();
    }

    /** Ouvre l'écran choisi dans « Paramètres » ; reste sur le tableau de bord s'il n'est pas accessible. */
    public void ouvrirEcranDemarrage() {
        String choisi = preferences().ecranDemarrage();
        for (Section s : sections) {
            for (Element el : s.elements) {
                if (el.libelle.equals(choisi)) {
                    el.action.run();
                    return;
                }
            }
        }
    }

    private void ouvrirCharges() {
        afficher("Charges du cabinet", () -> new ChargeView(
                new ChargeController(context.getBean(ChargeService.class), utilisateurConnecte)));
    }

    // =====================================================================
    // Affichage des écrans dans la fenêtre principale
    // =====================================================================

    /** Revient au tableau de bord (menu « Tableau de bord »). */
    private void afficherAccueil() {
        libererEcran();
        selectionnerMenu(LIBELLE_ACCUEIL);
        setTitle(Marque.titre("Tableau de bord"));
        cartes.show(zoneCentrale, CARTE_ACCUEIL);
        chargerTableauDeBord();
    }

    /**
     * Affiche un écran à droite du menu, dans la même fenêtre. Les écrans de l'équipe
     * sont des JFrame : on construit la fenêtre sans l'afficher et on reprend son contenu.
     * Elle sert encore de parent à ses boîtes de dialogue (messages, formulaires).
     *
     * @param fabrique crée l'écran : une fenêtre (JFrame, JDialog) ou directement un panneau
     */
    private void afficher(String libelle, java.util.function.Supplier<?> fabrique) {
        Object ecran;
        try {
            ecran = fabrique.get();
        } catch (RuntimeException e) {
            JOptionPane.showMessageDialog(this, "Impossible d'ouvrir « " + libelle + " » : " + e.getMessage(),
                    Marque.NOM, JOptionPane.ERROR_MESSAGE);
            return;
        }
        Container contenu;
        Window fenetre = null;
        if (ecran instanceof RootPaneContainer conteneur) {
            contenu = conteneur.getContentPane();
            conteneur.setContentPane(new JPanel());
            if (ecran instanceof Window w) {
                fenetre = w;
                fenetre.setIconImages(getIconImages());   // ses boîtes de dialogue prennent la même icône
            }
        } else if (ecran instanceof Container c) {
            // Panneau simple (file d'attente) : on lui donne les marges d'un écran
            JPanel marges = new JPanel(new BorderLayout());
            marges.setBackground(Charte.FOND);
            marges.setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));
            marges.add(c, BorderLayout.CENTER);
            contenu = marges;
        } else {
            return;
        }

        libererEcran();
        fenetreEcran = fenetre;
        zoneEcran.add(contenu, BorderLayout.CENTER);
        zoneEcran.revalidate();
        zoneEcran.repaint();
        selectionnerMenu(libelle);
        setTitle(Marque.titre(libelle));
        cartes.show(zoneCentrale, CARTE_ECRAN);
    }

    /** Retire l'écran affiché et libère sa fenêtre cachée. */
    private void libererEcran() {
        zoneEcran.removeAll();
        if (fenetreEcran != null) {
            fenetreEcran.dispose();
            fenetreEcran = null;
        }
    }

    private void selectionnerMenu(String libelle) {
        boutonsMenu.forEach((texte, bouton) -> bouton.setActif(texte.equals(libelle)));
    }

    // =====================================================================
    // Petits composants
    // =====================================================================

    private static JPanel colonne() {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setOpaque(false);
        return p;
    }

    /** @param dossier null si le rôle n'a pas accès au dossier médical */
    private record DossierOuvert(PatientSecretariatDTO patient, DossierCompletDTO dossier) {
    }

    private record Element(String libelle, IconeCharte.Type icone, Runnable action) {
    }

    private static final class Section {
        final String titre;
        final List<Element> elements = new ArrayList<>();

        Section(String titre) {
            this.titre = titre;
        }

        void ajouter(String libelle, IconeCharte.Type icone, Runnable action) {
            elements.add(new Element(libelle, icone, action));
        }
    }

    /** Données du tableau de bord ; null = bloc non disponible (droit ou erreur). */
    private static final class DonneesAccueil {
        Long rdvJour;
        Long rdvHier;
        Long patientsMois;
        Long patientsMoisPrec;
        Long facturesImpayees;
        long facturesBrouillon;
        BigDecimal recettesJour;
        int nombrePaiements;
        List<RendezVousDuJour> agenda;
        List<PatientEnAttente> file;
        String[] mois;
        long[] rdvMois;
        long[] patientsParMois;
        String erreur;
    }

    /** Élément du menu latéral : fond turquoise si actif, turquoise clair au survol. */
    private static final class BoutonMenu extends JButton {
        private final IconeCharte.Type type;
        private boolean actif;
        private boolean survol;

        BoutonMenu(String texte, IconeCharte.Type type, boolean actif) {
            super(texte);
            this.type = type;
            this.actif = actif;
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setHorizontalAlignment(SwingConstants.LEFT);
            setIconTextGap(12);
            setBorder(BorderFactory.createEmptyBorder(8, 14, 8, 10));
            setActif(actif);
            setAlignmentX(Component.LEFT_ALIGNMENT);
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
            setCursor(new Cursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    survol = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    survol = false;
                    repaint();
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            if (actif || survol) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(actif ? Charte.TURQUOISE : Charte.TURQUOISE_CLAIR);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                g2.dispose();
            }
            super.paintComponent(g);
        }

        void setActif(boolean actif) {
            this.actif = actif;
            setFont(actif ? Charte.TEXTE_GRAS : Charte.TEXTE_NORMAL);
            setForeground(actif ? Charte.BLANC : Charte.TEXTE);
            setIcon(new IconeCharte(type, 19, actif ? Charte.BLANC : Charte.PETROLE));
            repaint();
        }

        @Override
        public String toString() {
            return getText() + " (" + type + ")";
        }
    }

    /** Carte d'indicateur de la maquette : pastille d'icône, libellé, valeur, évolution. */
    static final class Indicateur extends CartePanel {
        private final JLabel valeur = new JLabel("…");
        private final JLabel evolution = new JLabel();
        private final JLabel note = new JLabel(" ");

        Indicateur(String titre, IconeCharte.Type icone, Color couleur, Color fondClair) {
            super(16, melange(fondClair), Charte.fonce(fondClair));
            setLayout(new BorderLayout(0, 10));
            setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));

            // Ligne du haut : pastille d'icône et libellé
            CartePanel pastille = new CartePanel(20, fondClair, null);
            pastille.setLayout(new BorderLayout());
            pastille.setPreferredSize(new Dimension(40, 40));
            JLabel image = new JLabel(new IconeCharte(icone, 22, couleur));
            image.setHorizontalAlignment(SwingConstants.CENTER);
            pastille.add(image);
            JLabel lblTitre = new JLabel(titre);
            lblTitre.setFont(Charte.police(Font.BOLD, 13));
            lblTitre.setForeground(Charte.fonce(couleur));
            lblTitre.setToolTipText(titre);
            JPanel haut = new JPanel(new BorderLayout(12, 0));
            haut.setOpaque(false);
            haut.add(pastille, BorderLayout.WEST);
            haut.add(lblTitre, BorderLayout.CENTER);

            // Valeur puis évolution et note
            valeur.setFont(Charte.police(Font.BOLD, 26));
            valeur.setForeground(Charte.TEXTE);
            evolution.setFont(Charte.PETIT_GRAS);
            note.setFont(Charte.PETIT);
            note.setForeground(Charte.TEXTE_SECONDAIRE);
            JPanel bas = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
            bas.setOpaque(false);
            evolution.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 6));
            bas.add(evolution);
            bas.add(note);
            JPanel centre = new JPanel(new BorderLayout(0, 2));
            centre.setOpaque(false);
            centre.add(valeur, BorderLayout.NORTH);
            centre.add(bas, BorderLayout.CENTER);

            add(haut, BorderLayout.NORTH);
            add(centre, BorderLayout.CENTER);
        }

        /** @param hausse true : flèche verte vers le haut ; false : flèche rouge ; null : pas de flèche */
        void afficher(String v, String texteNote, String texteEvolution, Boolean hausse) {
            valeur.setText(v);
            note.setText(texteNote);
            if (texteEvolution == null) {
                evolution.setText("");
                evolution.setIcon(null);
                evolution.setVisible(false);
            } else {
                Color c = hausse == null ? Charte.TEXTE_SECONDAIRE : hausse ? Charte.VERT : Charte.ROUGE;
                evolution.setText(texteEvolution);
                evolution.setForeground(c);
                evolution.setIcon(hausse == null ? null : new IconeCharte(
                        hausse ? IconeCharte.Type.FLECHE_HAUT : IconeCharte.Type.FLECHE_BAS, 14, c));
                evolution.setVisible(true);
            }
        }

        /** Fond de la carte : couleur claire mélangée au fond des cartes du thème. */
        private static Color melange(Color c) {
            Color f = Charte.BLANC;
            return new Color((c.getRed() + f.getRed() * 2) / 3, (c.getGreen() + f.getGreen() * 2) / 3,
                    (c.getBlue() + f.getBlue() * 2) / 3);
        }
    }

    /** Contenu qui suit la largeur de la fenêtre (défilement vertical seulement si besoin). */
    static class PageLargeurFenetre extends JPanel implements Scrollable {
        PageLargeurFenetre(LayoutManager layout) {
            super(layout);
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle visible, int orientation, int direction) {
            return 16;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visible, int orientation, int direction) {
            return visible.height - 32;
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            Container parent = getParent();
            return parent instanceof JViewport && parent.getHeight() > getPreferredSize().height;
        }
    }

    /** Petit rond coloré devant l'heure d'un rendez-vous. */
    private record Pastille(Color couleur) implements Icon {
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(couleur);
            g2.fillOval(x, y, 10, 10);
            g2.dispose();
        }

        @Override
        public int getIconWidth() {
            return 10;
        }

        @Override
        public int getIconHeight() {
            return 10;
        }
    }

    /** Rond turquoise aux initiales de l'utilisateur connecté. */
    private static final class Avatar extends JComponent {
        private final String texte;

        Avatar(String texte, int taille) {
            this.texte = texte;
            setPreferredSize(new Dimension(taille, taille));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setColor(Charte.PETROLE);
            g2.fillOval(0, 0, getWidth() - 1, getHeight() - 1);
            g2.setColor(Charte.BLANC);
            g2.setFont(Charte.police(Font.BOLD, 15));
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(texte, (getWidth() - fm.stringWidth(texte)) / 2,
                    (getHeight() + fm.getAscent() - fm.getDescent()) / 2);
            g2.dispose();
        }
    }
}
