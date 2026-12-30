package ma.dental_ops.ui.view;

import ma.dental_ops.domain.Notification;
import ma.dental_ops.ui.controller.NotificationController;
import ma.dental_ops.ui.view.charte.Charte;
import ma.dental_ops.ui.view.charte.IconeCharte;

import javax.swing.JButton;
import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import javax.swing.SwingWorker;
import javax.swing.Timer;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ExecutionException;

/**
 * Cloche de la barre supérieure : nombre de notifications non lues, relu toutes les 5 secondes.
 * Un clic affiche les messages ; un clic sur un message le marque comme lu et ouvre l'écran concerné.
 */
class ClocheNotifications extends JButton {
    private static final int DELAI_MS = 5_000;

    private final transient NotificationController controller;
    private final transient Runnable ouvrirEcran;
    private final Timer minuterie = new Timer(DELAI_MS, e -> actualiser());
    private transient List<Notification> nonLues = List.of();
    private boolean chargement;

    ClocheNotifications(NotificationController controller, Runnable ouvrirEcran) {
        super(new IconeCharte(IconeCharte.Type.CLOCHE, 22, Charte.PETROLE));
        this.controller = Objects.requireNonNull(controller);
        this.ouvrirEcran = Objects.requireNonNull(ouvrirEcran);
        setToolTipText("Notifications");
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setCursor(new Cursor(Cursor.HAND_CURSOR));
        setPreferredSize(new Dimension(44, 40));
        addActionListener(e -> afficherMessages());
    }

    /** La minuterie ne tourne que tant que la cloche est dans une fenêtre ouverte. */
    @Override
    public void addNotify() {
        super.addNotify();
        actualiser();
        minuterie.start();
    }

    @Override
    public void removeNotify() {
        minuterie.stop();
        super.removeNotify();
    }

    private void actualiser() {
        if (chargement) return;
        chargement = true;
        new SwingWorker<List<Notification>, Void>() {
            @Override protected List<Notification> doInBackground() { return controller.nonLues(); }

            @Override protected void done() {
                chargement = false;
                try {
                    nonLues = get();
                    repaint();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    // Base arrêtée ou session fermée : on garde le dernier compte, nouvel essai au prochain passage.
                }
            }
        }.execute();
    }

    private void afficherMessages() {
        JPopupMenu menu = new JPopupMenu();
        if (nonLues.isEmpty()) {
            JMenuItem vide = new JMenuItem("Aucune nouvelle notification.");
            vide.setEnabled(false);
            menu.add(vide);
        }
        for (Notification n : nonLues) {
            JMenuItem ligne = new JMenuItem(n.message(), new IconeCharte(IconeCharte.Type.FACTURE, 18, Charte.PETROLE));
            ligne.setToolTipText(n.titre());
            ligne.addActionListener(e -> ouvrir(n));
            menu.add(ligne);
        }
        menu.show(this, getWidth() - menu.getPreferredSize().width, getHeight());
    }

    private void ouvrir(Notification n) {
        new SwingWorker<Void, Void>() {
            @Override protected Void doInBackground() {
                controller.marquerLue(n.id());
                return null;
            }

            @Override protected void done() { actualiser(); }
        }.execute();
        ouvrirEcran.run();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (nonLues.isEmpty()) return;
        String texte = nonLues.size() > 9 ? "9+" : String.valueOf(nonLues.size());
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setFont(Charte.police(java.awt.Font.BOLD, 11));
        FontMetrics fm = g2.getFontMetrics();
        int x = getWidth() - 20;
        g2.setColor(Charte.ROUGE);
        g2.fillOval(x, 1, 18, 18);
        g2.setColor(java.awt.Color.WHITE);
        g2.drawString(texte, x + (18 - fm.stringWidth(texte)) / 2, 1 + (18 + fm.getAscent() - fm.getDescent()) / 2);
        g2.dispose();
    }
}
