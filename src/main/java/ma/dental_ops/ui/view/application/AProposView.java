package ma.dental_ops.ui.view.application;

import ma.dental_ops.ui.view.charte.CartePanel;
import ma.dental_ops.ui.view.charte.Charte;
import ma.dental_ops.ui.view.charte.IconeCharte;
import ma.dental_ops.ui.view.charte.Marque;

import javax.swing.*;
import java.awt.*;

/** Écran « À propos » : version, équipe, encadrement et technologies. */
public class AProposView extends JFrame {

    static final String VERSION = "1.0.0";
    private static final String GROUPE = "4IIR11";
    private static final String ENCADRANT = "M. Omar El Midaoui";
    private static final String[] EQUIPE = {"Hiba Bousseta", "Ihssan Hajari", "Hiba Rachki",
            "Houda Rachki", "Taha Chibane", "Achraf Ouazzane"};
    private static final String[][] TECHNOLOGIES = {
            {"Langage", "Java 25"},
            {"Interface", "Swing et FlatLaf"},
            {"Base de données", "MySQL 8.4 avec JDBC"},
            {"Sécurité", "Mots de passe hachés (BCrypt)"},
            {"Outils", "Maven, Docker, JUnit"}};

    public AProposView() {
        super(Marque.titre("À propos"));
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        Charte.fenetre(this);
        setLayout(new BorderLayout());
        add(Charte.enTete(IconeCharte.Type.INFO, "À propos", "L'application, l'équipe et les technologies"),
                BorderLayout.NORTH);

        JPanel grille = new JPanel(new GridLayout(1, 2, 20, 0));
        grille.setOpaque(false);
        grille.add(carteListe(IconeCharte.Type.UTILISATEURS, "Équipe", equipe()));
        grille.add(carteListe(IconeCharte.Type.REGLAGES, "Technologies", TECHNOLOGIES));

        JPanel page = PageApplication.colonne();
        page.add(carteApplication());
        page.add(Box.createVerticalStrut(20));
        page.add(PageApplication.aGauche(grille));
        add(PageApplication.defilement(page), BorderLayout.CENTER);
        setSize(1000, 680);
        setLocationRelativeTo(null);
    }

    private static JComponent carteApplication() {
        CartePanel carte = Charte.carte(24);
        carte.setLayout(new BorderLayout(24, 0));

        JLabel logo = new JLabel(Marque.horizontal(56, Charte.theme().estSombre()));
        logo.setBorder(BorderFactory.createEmptyBorder(14, 8, 14, 20));
        carte.add(logo, BorderLayout.WEST);

        JLabel slogan = new JLabel(Marque.SLOGAN);
        slogan.setFont(Charte.TITRE);
        slogan.setForeground(Charte.PETROLE);
        JPanel textes = new JPanel(new GridLayout(3, 1, 0, 4));
        textes.setOpaque(false);
        textes.add(slogan);
        textes.add(PageApplication.texte("Gestion de cabinet dentaire : patients, rendez-vous, consultations, "
                + "facturation et caisse."));
        textes.add(PageApplication.texte("Version " + VERSION + "  ·  Projet Java, groupe " + GROUPE
                + "  ·  Encadré par " + ENCADRANT));
        JPanel centre = new JPanel(new GridBagLayout());
        centre.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        centre.add(textes, c);
        carte.add(centre, BorderLayout.CENTER);
        return PageApplication.aGauche(carte);
    }

    private static String[][] equipe() {
        String[][] lignes = new String[EQUIPE.length][];
        for (int i = 0; i < EQUIPE.length; i++) {
            lignes[i] = new String[]{EQUIPE[i], ""};
        }
        return lignes;
    }

    private static JComponent carteListe(IconeCharte.Type icone, String titre, String[][] lignes) {
        CartePanel carte = Charte.carte(22);
        carte.setLayout(new BorderLayout(0, 14));
        carte.add(PageApplication.titreCarte(icone, titre), BorderLayout.NORTH);
        JPanel liste = new JPanel(new GridLayout(0, 1, 0, 10));
        liste.setOpaque(false);
        for (String[] l : lignes) {
            JPanel ligne = new JPanel(new BorderLayout(16, 0));
            ligne.setOpaque(false);
            ligne.add(Charte.libelle(l[0]), BorderLayout.WEST);
            JLabel valeur = PageApplication.texte(l[1]);
            valeur.setHorizontalAlignment(SwingConstants.RIGHT);
            ligne.add(valeur, BorderLayout.CENTER);
            liste.add(ligne);
        }
        JPanel haut = new JPanel(new BorderLayout());
        haut.setOpaque(false);
        haut.add(liste, BorderLayout.NORTH);
        carte.add(haut, BorderLayout.CENTER);
        return carte;
    }
}
