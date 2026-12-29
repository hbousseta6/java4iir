package ma.dental_ops.ui.view.application;

import ma.dental_ops.config.PreferencesUtilisateur;
import ma.dental_ops.ui.langue.Langue;
import ma.dental_ops.ui.view.charte.BoutonCharte;
import ma.dental_ops.ui.view.charte.CartePanel;
import ma.dental_ops.ui.view.charte.Charte;
import ma.dental_ops.ui.view.charte.IconeCharte;
import ma.dental_ops.ui.view.charte.Marque;
import ma.dental_ops.ui.view.charte.ThemeApp;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/** Écran « Paramètres » : préférences de l'utilisateur connecté, gardées sur ce poste. */
public class ParametresView extends JFrame {

    private final Map<ThemeApp, JRadioButton> themes = new EnumMap<>(ThemeApp.class);
    private final Map<Langue, JRadioButton> langues = new EnumMap<>(Langue.class);
    private final JComboBox<String> ecran = new JComboBox<>();
    private final JCheckBox confirmation = new JCheckBox("Demander une confirmation avant de se déconnecter");
    private final JLabel message = PageApplication.texte(" ");

    /**
     * @param ecrans      écrans proposés au démarrage ; le premier est le tableau de bord
     * @param enregistrer reçoit les préférences choisies ; une exception est affichée dans l'écran
     */
    public ParametresView(PreferencesUtilisateur actuelles, List<String> ecrans,
                          Consumer<PreferencesUtilisateur> enregistrer) {
        super(Marque.titre("Paramètres"));
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        Charte.fenetre(this);
        setLayout(new BorderLayout());
        ecrans.forEach(ecran::addItem);

        BoutonCharte defaut = Charte.boutonSecondaire("Valeurs par défaut", null);
        BoutonCharte valider = Charte.boutonPrincipal("Enregistrer", null);
        defaut.addActionListener(e -> {
            afficher(PreferencesUtilisateur.DEFAUT);
            message("Cliquez sur « Enregistrer » pour appliquer.", false);
        });
        valider.addActionListener(e -> {
            try {
                enregistrer.accept(saisie());
                message("Paramètres enregistrés.", false);
            } catch (RuntimeException erreur) {
                message(erreur.getMessage(), true);
            }
        });
        add(Charte.enTete(IconeCharte.Type.CURSEURS, "Paramètres",
                "Vos préférences, gardées pour votre compte sur ce poste", defaut, valider), BorderLayout.NORTH);

        JPanel page = PageApplication.colonne();
        page.add(PageApplication.aGauche(message));
        page.add(Box.createVerticalStrut(10));
        page.add(PageApplication.aGauche(carteTheme()));
        page.add(Box.createVerticalStrut(20));
        page.add(PageApplication.aGauche(carteLangue()));
        page.add(Box.createVerticalStrut(20));
        page.add(PageApplication.aGauche(carteDemarrage()));
        page.add(Box.createVerticalStrut(20));
        page.add(PageApplication.aGauche(carteDeconnexion()));
        add(PageApplication.defilement(page), BorderLayout.CENTER);

        afficher(actuelles);
        setSize(1000, 680);
        setLocationRelativeTo(null);
    }

    private JComponent carteTheme() {
        CartePanel carte = Charte.carte(22);
        carte.setLayout(new BorderLayout(0, 14));
        carte.add(PageApplication.titreCarte(IconeCharte.Type.CURSEURS, "Thème"), BorderLayout.NORTH);
        JPanel choix = new JPanel(new GridLayout(1, 0, 14, 0));
        choix.setOpaque(false);
        ButtonGroup groupe = new ButtonGroup();
        for (ThemeApp t : ThemeApp.values()) {
            JRadioButton bouton = choix(t.libelle(), groupe);
            themes.put(t, bouton);

            Apercu apercu = new Apercu(t);
            apercu.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    bouton.setSelected(true);
                }
            });
            JPanel option = new JPanel(new BorderLayout(0, 8));
            option.setOpaque(false);
            option.add(apercu, BorderLayout.CENTER);
            option.add(bouton, BorderLayout.SOUTH);
            choix.add(option);
        }
        carte.add(choix, BorderLayout.CENTER);
        return carte;
    }

    private JComponent carteLangue() {
        CartePanel carte = Charte.carte(22);
        carte.setLayout(new BorderLayout(0, 14));
        carte.add(PageApplication.titreCarte(IconeCharte.Type.GLOBE, "Langue"), BorderLayout.NORTH);
        JPanel ligne = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        ligne.setOpaque(false);
        ButtonGroup groupe = new ButtonGroup();
        for (Langue l : Langue.values()) {
            JRadioButton bouton = choix(l.libelle(), groupe);
            langues.put(l, bouton);
            ligne.add(bouton);
            ligne.add(Box.createHorizontalStrut(28));
        }
        carte.add(ligne, BorderLayout.CENTER);
        carte.add(PageApplication.texte("Les documents imprimés restent en français."), BorderLayout.SOUTH);
        return carte;
    }

    private static JRadioButton choix(String libelle, ButtonGroup groupe) {
        JRadioButton bouton = new JRadioButton(libelle);
        bouton.setFont(Charte.TEXTE_GRAS);
        bouton.setForeground(Charte.TEXTE);
        bouton.setOpaque(false);
        groupe.add(bouton);
        return bouton;
    }

    private JComponent carteDemarrage() {
        CartePanel carte = Charte.carte(22);
        carte.setLayout(new BorderLayout(0, 14));
        carte.add(PageApplication.titreCarte(IconeCharte.Type.MAISON, "Démarrage"), BorderLayout.NORTH);
        Charte.liste(ecran);
        ecran.setPreferredSize(new Dimension(300, 38));
        JPanel ligne = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        ligne.setOpaque(false);
        ligne.add(Charte.libelle("Écran ouvert après la connexion"));
        ligne.add(Box.createHorizontalStrut(16));
        ligne.add(ecran);
        carte.add(ligne, BorderLayout.CENTER);
        return carte;
    }

    private JComponent carteDeconnexion() {
        CartePanel carte = Charte.carte(22);
        carte.setLayout(new BorderLayout(0, 14));
        carte.add(PageApplication.titreCarte(IconeCharte.Type.ALIMENTATION, "Déconnexion"), BorderLayout.NORTH);
        confirmation.setFont(Charte.TEXTE_NORMAL);
        confirmation.setForeground(Charte.TEXTE);
        confirmation.setOpaque(false);
        carte.add(confirmation, BorderLayout.CENTER);
        return carte;
    }

    private void afficher(PreferencesUtilisateur p) {
        themes.get(p.theme()).setSelected(true);
        langues.get(p.langue()).setSelected(true);
        ecran.setSelectedIndex(0);
        ecran.setSelectedItem(p.ecranDemarrage()); // sans effet si l'écran n'est plus accessible
        confirmation.setSelected(p.confirmerDeconnexion());
    }

    private PreferencesUtilisateur saisie() {
        ThemeApp theme = choisi(themes, ThemeApp.TURQUOISE);
        Langue langue = choisi(langues, Langue.FRANCAIS);
        String demarrage = ecran.getSelectedIndex() <= 0 ? "" : (String) ecran.getSelectedItem();
        return new PreferencesUtilisateur(theme, langue, demarrage, confirmation.isSelected());
    }

    private static <T> T choisi(Map<T, JRadioButton> boutons, T defaut) {
        return boutons.entrySet().stream().filter(e -> e.getValue().isSelected())
                .map(Map.Entry::getKey).findFirst().orElse(defaut);
    }

    /** Message affiché en haut de l'écran. */
    public void message(String texte, boolean erreur) {
        message.setText(texte == null || texte.isBlank() ? " " : texte);
        message.setForeground(erreur ? Charte.ROUGE : Charte.VERT);
    }

    /** Miniature de l'application aux couleurs d'un thème. */
    private static final class Apercu extends JComponent {
        private final ThemeApp theme;

        Apercu(ThemeApp theme) {
            this.theme = theme;
            setPreferredSize(new Dimension(150, 92));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setToolTipText("Thème " + theme.libelle());
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth() - 1;
            int h = getHeight() - 1;
            g2.setColor(theme.couleurFond());
            g2.fillRoundRect(0, 0, w, h, 14, 14);
            // Menu à gauche, avec l'élément actif
            int menu = w / 4;
            g2.setColor(theme.couleurSurface());
            g2.fillRoundRect(6, 6, menu, h - 12, 8, 8);
            g2.setColor(theme.couleurAccent());
            g2.fillRoundRect(10, 14, menu - 8, 10, 6, 6);
            g2.setColor(theme.couleurAccentClair());
            g2.fillRoundRect(10, 30, menu - 8, 8, 6, 6);
            g2.fillRoundRect(10, 44, menu - 8, 8, 6, 6);
            // Titre et carte
            int x = menu + 16;
            g2.setColor(theme.couleurTitre());
            g2.fillRoundRect(x, 12, (w - x) / 2, 8, 6, 6);
            g2.setColor(theme.couleurSurface());
            g2.fillRoundRect(x, 28, w - x - 10, h - 36, 8, 8);
            g2.setColor(theme.couleurAccent());
            g2.fillRoundRect(w - 48, h - 24, 30, 10, 6, 6);
            g2.setColor(Charte.BORDURE);
            g2.drawRoundRect(0, 0, w, h, 14, 14);
            g2.dispose();
        }
    }
}
