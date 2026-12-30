package ma.dental_ops.ui.view.charte;

import javax.swing.*;
import java.awt.*;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/** Bouton arrondi de la charte : principal (turquoise), secondaire (contour) ou danger (rouge). */
public class BoutonCharte extends JButton {

    public enum Style { PRINCIPAL, SECONDAIRE, DANGER }

    private final Style style;
    private boolean survol;
    private boolean focusClavier;

    public BoutonCharte(String texte, IconeCharte.Type icone, Style style) {
        super(texte);
        this.style = style;
        setFont(Charte.TEXTE_GRAS);
        setFocusPainted(false);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setOpaque(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setBorder(BorderFactory.createEmptyBorder(10, 18, 10, 18));
        setIconTextGap(8);
        if (icone != null) {
            setIcon(new IconeCharte(icone, 16, style == Style.SECONDAIRE ? Charte.PETROLE : Charte.BLANC));
        }
        setForeground(style == Style.SECONDAIRE ? Charte.PETROLE : Charte.BLANC);
        // Repère visible seulement quand on arrive sur le bouton avec la touche Tab
        addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                focusClavier = e.getCause() == FocusEvent.Cause.TRAVERSAL_FORWARD
                        || e.getCause() == FocusEvent.Cause.TRAVERSAL_BACKWARD;
                repaint();
            }

            @Override
            public void focusLost(FocusEvent e) {
                focusClavier = false;
                repaint();
            }
        });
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
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = getWidth(), h = getHeight();
        Color fond;
        Color contour = null;
        switch (style) {
            case PRINCIPAL -> fond = !isEnabled() ? Charte.BORDURE : survol ? Charte.TURQUOISE_FONCE : Charte.TURQUOISE;
            case DANGER -> fond = !isEnabled() ? Charte.BORDURE : survol ? Charte.ROUGE.darker() : Charte.ROUGE;
            default -> {
                fond = survol && isEnabled() ? Charte.TURQUOISE_CLAIR : Charte.BLANC;
                contour = Charte.BORDURE;
            }
        }
        g2.setColor(fond);
        g2.fillRoundRect(0, 0, w - 1, h - 1, 12, 12);
        if (contour != null) {
            g2.setColor(contour);
            g2.drawRoundRect(0, 0, w - 1, h - 1, 12, 12);
        }
        if (focusClavier) {
            g2.setColor(style == Style.SECONDAIRE ? Charte.TURQUOISE : Charte.BLANC);
            g2.setStroke(new BasicStroke(1.6f));
            int retrait = style == Style.SECONDAIRE ? 1 : 3;
            g2.drawRoundRect(retrait, retrait, w - 1 - 2 * retrait, h - 1 - 2 * retrait, 12 - retrait, 12 - retrait);
        }
        g2.dispose();
        setForeground(!isEnabled() && style == Style.SECONDAIRE ? Charte.BORDURE
                : style == Style.SECONDAIRE ? Charte.PETROLE : Charte.BLANC);
        super.paintComponent(g);
    }
}
