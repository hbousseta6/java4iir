package ma.dental_ops.ui.view.application;

import ma.dental_ops.dto.cabinet.CabinetDto;
import ma.dental_ops.ui.view.charte.BoutonCharte;
import ma.dental_ops.ui.view.charte.CartePanel;
import ma.dental_ops.ui.view.charte.Charte;
import ma.dental_ops.ui.view.charte.IconeCharte;
import ma.dental_ops.ui.view.charte.Marque;

import javax.swing.*;
import java.awt.*;
import java.awt.datatransfer.StringSelection;
import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;

/** Écran « Contact » : coordonnées du cabinet, saisies dans « Comptes et paramètres ». */
public class ContactView extends JFrame {

    private final JLabel message = PageApplication.texte(" ");

    public ContactView(CabinetDto cabinet) {
        super(Marque.titre("Contact"));
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        Charte.fenetre(this);
        setLayout(new BorderLayout());
        add(Charte.enTete(IconeCharte.Type.ENVELOPPE, "Contact", "Les coordonnées du cabinet"), BorderLayout.NORTH);

        CartePanel carte = Charte.carte(24);
        carte.setLayout(new BorderLayout(0, 20));
        carte.add(PageApplication.titreCarte(IconeCharte.Type.BATIMENT,
                vide(cabinet.nom()) ? "Cabinet dentaire" : cabinet.nom()), BorderLayout.NORTH);

        JPanel lignes = new JPanel(new GridLayout(0, 1, 0, 14));
        lignes.setOpaque(false);
        lignes.add(ligne(IconeCharte.Type.MAISON, "Adresse", cabinet.adresse()));
        lignes.add(ligne(IconeCharte.Type.TELEPHONE, "Téléphone", cabinet.telephone()));
        lignes.add(ligne(IconeCharte.Type.ENVELOPPE, "E-mail", cabinet.email()));
        carte.add(lignes, BorderLayout.CENTER);

        BoutonCharte ecrire = Charte.boutonPrincipal("Écrire un e-mail", IconeCharte.Type.ENVELOPPE);
        BoutonCharte copier = Charte.boutonSecondaire("Copier l'adresse e-mail", null);
        ecrire.setEnabled(!vide(cabinet.email()));
        copier.setEnabled(!vide(cabinet.email()));
        ecrire.addActionListener(e -> ecrire(cabinet.email()));
        copier.addActionListener(e -> {
            copier(cabinet.email());
            message.setText("Adresse copiée.");
        });
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        actions.setOpaque(false);
        actions.add(ecrire);
        actions.add(Box.createHorizontalStrut(10));
        actions.add(copier);
        actions.add(Box.createHorizontalStrut(16));
        actions.add(message);
        carte.add(actions, BorderLayout.SOUTH);

        JPanel page = PageApplication.colonne();
        page.add(PageApplication.aGauche(carte));
        page.add(Box.createVerticalStrut(12));
        page.add(PageApplication.aGauche(PageApplication.texte(
                "Mot de passe oublié ou compte bloqué : adressez-vous à l'administrateur du cabinet.")));
        add(PageApplication.defilement(page), BorderLayout.CENTER);
        setSize(900, 560);
        setLocationRelativeTo(null);
    }

    /** Ouvre la messagerie du poste ; sans messagerie, l'adresse est copiée. */
    private void ecrire(String email) {
        try {
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.MAIL)) {
                Desktop.getDesktop().mail(new URI("mailto", email.trim(), null));
                return;
            }
        } catch (IOException | URISyntaxException | RuntimeException e) {
            // Pas de messagerie configurée : on copie l'adresse.
        }
        copier(email);
        message.setText("Aucune messagerie sur ce poste : adresse copiée.");
    }

    private static void copier(String email) {
        Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(email.trim()), null);
    }

    private static JComponent ligne(IconeCharte.Type icone, String libelle, String valeur) {
        JPanel textes = new JPanel(new GridLayout(2, 1, 0, 2));
        textes.setOpaque(false);
        textes.add(PageApplication.texte(libelle));
        textes.add(Charte.libelle(vide(valeur) ? "Non renseigné" : valeur));
        JPanel ligne = new JPanel(new BorderLayout(14, 0));
        ligne.setOpaque(false);
        ligne.add(new JLabel(new IconeCharte(icone, 24, Charte.PETROLE)), BorderLayout.WEST);
        ligne.add(textes, BorderLayout.CENTER);
        return ligne;
    }

    private static boolean vide(String s) {
        return s == null || s.isBlank();
    }
}
