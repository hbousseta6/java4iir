package ma.dental_ops.ui.view;

import ma.dental_ops.ui.view.charte.LogoSvg;
import ma.dental_ops.ui.view.charte.Marque;

import javax.swing.JPanel;
import java.awt.Graphics;
import java.awt.Graphics2D;

/**
 * Fond aux couleurs de la marque. Écran de connexion : bleu nuit avec le symbole
 * agrandi en filigrane. Factures : fond clair uni, comme les autres écrans.
 */
public class LoginBackgroundPanel extends JPanel {

    private final boolean connexion;

    /** Fond clair uni. */
    public LoginBackgroundPanel() {
        this(false);
    }

    public LoginBackgroundPanel(boolean connexion) {
        this.connexion = connexion;
        setOpaque(true);
        setBackground(connexion ? Marque.NUIT : Theme.PAGE_BG);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (connexion) {
            // La dent entoure la carte de connexion : on la reconnaît à toutes les tailles de fenêtre
            int hauteur = (int) (getHeight() * 0.96);
            LogoSvg filigrane = new LogoSvg("symbole-filigrane.svg", hauteur);
            filigrane.dessiner((Graphics2D) g, (getWidth() - filigrane.getIconWidth()) / 2.0,
                    (getHeight() - hauteur) / 2.0);
        }
    }
}
