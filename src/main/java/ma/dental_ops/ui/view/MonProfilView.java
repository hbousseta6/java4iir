package ma.dental_ops.ui.view;

import ma.dental_ops.domain.Utilisateur;
import ma.dental_ops.ui.controller.UtilisateurController;
import ma.dental_ops.ui.langue.Traducteur;
import ma.dental_ops.ui.view.application.PageApplication;
import ma.dental_ops.ui.view.charte.Badge;
import ma.dental_ops.ui.view.charte.CartePanel;
import ma.dental_ops.ui.view.charte.Charte;
import ma.dental_ops.ui.view.charte.IconeCharte;
import ma.dental_ops.ui.view.charte.Marque;

import javax.swing.*;
import java.awt.*;

/**
 * E-02 : profil de l'utilisateur connecté, aux couleurs de la charte.
 * L'identifiant et le rôle restent en lecture seule (gérés par l'administrateur, US-18).
 * Comme les autres écrans, il s'affiche dans la fenêtre principale, à droite du menu.
 */
public class MonProfilView extends JFrame {
    private final UtilisateurController controller;
    private final java.util.function.Consumer<Utilisateur> apresSauvegarde;
    private Utilisateur utilisateur;

    private final JTextField nom = Charte.champ(new JTextField(18));
    private final JTextField prenom = Charte.champ(new JTextField(18));
    private final JTextField email = Charte.champ(new JTextField(18));
    private final JTextField telephone = Charte.champ(new JTextField(18));
    private final JTextField login = Charte.champ(new JTextField(18));
    private final JTextField role = Charte.champ(new JTextField(18));
    private final JButton modifier = Charte.boutonPrincipal("Modifier mon profil", IconeCharte.Type.CRAYON);
    private final JButton enregistrer = Charte.boutonPrincipal("Enregistrer", null);
    private final JButton annuler = Charte.boutonSecondaire("Annuler", null);
    private final JLabel message = PageApplication.texte(" ");

    private final JLabel lblNomComplet = new JLabel();
    private final JLabel lblEmail = PageApplication.texte(" ");
    private final Initiales initiales = new Initiales();
    private final Badge badgeRole = new Badge();

    /** @param apresSauvegarde reçoit le profil enregistré, pour mettre à jour le nom affiché ailleurs */
    public MonProfilView(Utilisateur utilisateur, UtilisateurController controller,
                         java.util.function.Consumer<Utilisateur> apresSauvegarde) {
        this(utilisateur, controller, apresSauvegarde, null);
    }

    public MonProfilView(Utilisateur utilisateur, UtilisateurController controller,
                         java.util.function.Consumer<Utilisateur> apresSauvegarde, Runnable changerMotDePasse) {
        super(Marque.titre("Mon profil"));
        this.utilisateur = utilisateur;
        this.controller = controller;
        this.apresSauvegarde = apresSauvegarde;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        Charte.fenetre(this);
        setLayout(new BorderLayout());

        add(Charte.enTete(IconeCharte.Type.UTILISATEUR, "Mon profil", "Vos informations personnelles",
                annuler, enregistrer, modifier), BorderLayout.NORTH);
        JPanel page = PageApplication.colonne();
        page.add(PageApplication.aGauche(message));
        page.add(Box.createVerticalStrut(10));
        page.add(PageApplication.aGauche(carteIdentite()));
        page.add(Box.createVerticalStrut(20));
        page.add(PageApplication.aGauche(carteFormulaire()));
        if (changerMotDePasse != null) {
            var motDePasse = Charte.boutonSecondaire("Modifier mon mot de passe", IconeCharte.Type.CLE);
            motDePasse.addActionListener(e -> changerMotDePasse.run());
            page.add(Box.createVerticalStrut(16));
            page.add(PageApplication.aGauche(motDePasse));
        }
        add(PageApplication.defilement(page), BorderLayout.CENTER);

        modifier.addActionListener(e -> {
            modeEdition(true);
            nom.requestFocusInWindow();
        });
        annuler.addActionListener(e -> {
            afficher(this.utilisateur);
            modeEdition(false);
        });
        enregistrer.addActionListener(e -> sauvegarder());
        for (JTextField champ : new JTextField[]{nom, prenom, telephone, email}) {
            champ.addActionListener(e -> sauvegarder());   // touche Entrée
        }

        afficher(utilisateur);
        modeEdition(false);
        setSize(1000, 680);
        setLocationRelativeTo(null);
    }

    /** Initiales, nom complet, rôle et e-mail. */
    private JComponent carteIdentite() {
        lblNomComplet.setFont(Charte.police(Font.BOLD, 20));
        lblNomComplet.setForeground(Charte.PETROLE);
        badgeRole.setPreferredSize(new Dimension(150, 28));
        JPanel ligneNom = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        ligneNom.setOpaque(false);
        ligneNom.add(lblNomComplet);
        ligneNom.add(badgeRole);
        JPanel textes = new JPanel(new GridLayout(2, 1, 0, 2));
        textes.setOpaque(false);
        textes.add(ligneNom);
        textes.add(lblEmail);
        JPanel centre = new JPanel(new GridBagLayout());
        centre.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        centre.add(textes, c);

        CartePanel carte = Charte.carte(22);
        carte.setLayout(new BorderLayout(18, 0));
        carte.add(initiales, BorderLayout.WEST);
        carte.add(centre, BorderLayout.CENTER);
        return carte;
    }

    /** Libellé au-dessus de chaque champ, sur deux colonnes. */
    private JComponent carteFormulaire() {
        JPanel champs = new JPanel(new GridBagLayout());
        champs.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 0.5;
        c.anchor = GridBagConstraints.NORTHWEST;
        ajouterChamp(champs, c, 0, 0, "Nom *", nom);
        ajouterChamp(champs, c, 1, 0, "Prénom *", prenom);
        ajouterChamp(champs, c, 0, 2, "Téléphone", telephone);
        ajouterChamp(champs, c, 1, 2, "Identifiant", login);
        ajouterChamp(champs, c, 0, 4, "Rôle", role);
        ajouterChamp(champs, c, 1, 4, "E-mail *", email);

        login.setEditable(false);
        role.setEditable(false);
        lectureSeule(login);
        lectureSeule(role);

        JLabel note = new JLabel("L'identifiant et le rôle sont gérés par l'administrateur (Comptes et paramètres).");
        note.setFont(Charte.PETIT);
        note.setForeground(Charte.TEXTE_SECONDAIRE);

        CartePanel carte = Charte.carte(22);
        carte.setLayout(new BorderLayout(0, 16));
        carte.add(PageApplication.titreCarte(IconeCharte.Type.INFO, "Informations"), BorderLayout.NORTH);
        carte.add(champs, BorderLayout.CENTER);
        carte.add(note, BorderLayout.SOUTH);
        return carte;
    }

    private static void ajouterChamp(JPanel carte, GridBagConstraints c, int x, int y, String libelle, JTextField champ) {
        c.gridx = x;
        c.gridy = y;
        c.gridwidth = 1;
        c.weighty = 0;
        c.insets = new Insets(y == 0 ? 0 : 12, x == 0 ? 0 : 8, 6, x == 0 ? 8 : 0);
        carte.add(Charte.libelle(libelle), c);
        c.gridy = y + 1;
        c.insets = new Insets(0, x == 0 ? 0 : 8, 0, x == 0 ? 8 : 0);
        carte.add(champ, c);
    }

    /** Champ grisé : on voit tout de suite qu'il ne se modifie pas. */
    private static void lectureSeule(JTextField champ) {
        champ.setBackground(Charte.GRIS_CLAIR);
        champ.setForeground(Charte.TEXTE_SECONDAIRE);
        champ.setFocusable(false);
    }

    private void afficher(Utilisateur u) {
        nom.setText(u.getNomUtilisateur());
        prenom.setText(u.getPrenomUtilisateur());
        email.setText(u.getEmail());
        telephone.setText(u.getTelephone() == null ? "" : u.getTelephone());
        login.setText(u.getLogin());
        String libelleRole = u.getStatutUtilisateur() == null ? "" : switch (u.getStatutUtilisateur()) {
            case MEDECIN -> "Médecin";
            case SECRETAIRE -> "Secrétaire";
            case ADMINISTRATEUR -> "Administrateur";
        };
        role.setText(Traducteur.t(libelleRole));
        String complet = ((u.getPrenomUtilisateur() == null ? "" : u.getPrenomUtilisateur()) + " "
                + (u.getNomUtilisateur() == null ? "" : u.getNomUtilisateur())).trim();
        lblNomComplet.setText(complet.isEmpty() ? u.getLogin() : complet);
        lblEmail.setText(u.getEmail() == null || u.getEmail().isBlank() ? " " : u.getEmail());
        initiales.setTexte(initiales(u));
        badgeRole.configurer(libelleRole, Charte.TURQUOISE_CLAIR, Charte.PETROLE).ligne(false, Charte.BLANC);
        badgeRole.repaint();
    }

    private static String initiales(Utilisateur u) {
        String p = u.getPrenomUtilisateur() == null ? "" : u.getPrenomUtilisateur().trim();
        String n = u.getNomUtilisateur() == null ? "" : u.getNomUtilisateur().trim();
        String i = (p.isEmpty() ? "" : p.substring(0, 1)) + (n.isEmpty() ? "" : n.substring(0, 1));
        return i.isEmpty() && u.getLogin() != null && !u.getLogin().isEmpty()
                ? u.getLogin().substring(0, 1).toUpperCase() : i.toUpperCase();
    }

    private void modeEdition(boolean edition) {
        for (JTextField champ : new JTextField[]{nom, prenom, telephone, email}) {
            champ.setEditable(edition);
            champ.setFocusable(edition);
            champ.setBackground(edition ? Charte.BLANC : Charte.FOND);
        }
        modifier.setVisible(!edition);
        enregistrer.setVisible(edition);
        annuler.setVisible(edition);
        message(" ", false);
    }

    private void message(String texte, boolean erreur) {
        message.setText(texte);
        message.setForeground(erreur ? Charte.ROUGE : Charte.VERT);
    }

    private void sauvegarder() {
        if (nom.getText().isBlank() || prenom.getText().isBlank()) {
            message("Le nom et le prénom sont obligatoires.", true);
            return;
        }
        try {
            utilisateur = controller.enregistrerProfil(utilisateur.getIdUtilisateur(),
                    nom.getText(), prenom.getText(), telephone.getText(), email.getText());
            apresSauvegarde.accept(utilisateur);
            afficher(utilisateur);
            modeEdition(false);
            message("Profil enregistré.", false);
        } catch (RuntimeException ex) {
            message(ex.getMessage(), true);
        }
    }

    /** Grand rond pétrole avec les initiales. */
    private static final class Initiales extends JComponent {
        private String texte = "";

        Initiales() {
            setPreferredSize(new Dimension(72, 72));
        }

        void setTexte(String texte) {
            this.texte = texte;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int d = Math.min(getWidth(), getHeight()) - 1;
            g2.setColor(Charte.PETROLE);
            g2.fillOval(0, (getHeight() - d) / 2, d, d);
            g2.setColor(Charte.BLANC);
            g2.setFont(Charte.police(Font.BOLD, 24));
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(texte, (d - fm.stringWidth(texte)) / 2,
                    (getHeight() + fm.getAscent() - fm.getDescent()) / 2);
            g2.dispose();
        }
    }
}
