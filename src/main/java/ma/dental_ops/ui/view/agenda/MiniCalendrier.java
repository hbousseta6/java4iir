package ma.dental_ops.ui.view.agenda;

import ma.dental_ops.ui.langue.Traducteur;
import ma.dental_ops.ui.view.charte.Charte;
import ma.dental_ops.ui.view.charte.IconeCharte;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.function.Consumer;

/** Petit calendrier du mois : un clic sur un jour change la date de l'agenda. */
class MiniCalendrier extends JPanel {

    private static final String[] JOURS = {"Lundi", "Mardi", "Mercredi", "Jeudi", "Vendredi",
            "Samedi", "Dimanche"};
    private static final int CASE = 34;

    private LocalDate moisAffiche = LocalDate.now().withDayOfMonth(1);
    private LocalDate selection = LocalDate.now();
    private final JLabel titre = new JLabel();
    private final Grille grille = new Grille();

    MiniCalendrier(Consumer<LocalDate> choix) {
        super(new BorderLayout(0, 8));
        setOpaque(false);
        titre.setFont(Charte.TITRE_CARTE);
        titre.setForeground(Charte.PETROLE);
        JButton precedent = fleche(IconeCharte.Type.CHEVRON_GAUCHE);
        JButton suivant = fleche(IconeCharte.Type.CHEVRON_DROITE);
        precedent.addActionListener(e -> changerMois(-1));
        suivant.addActionListener(e -> changerMois(1));
        JPanel fleches = new JPanel(new FlowLayout(FlowLayout.RIGHT, 2, 0));
        fleches.setOpaque(false);
        fleches.add(precedent);
        fleches.add(suivant);
        JPanel haut = new JPanel(new BorderLayout());
        haut.setOpaque(false);
        haut.add(titre, BorderLayout.WEST);
        haut.add(fleches, BorderLayout.EAST);
        add(haut, BorderLayout.NORTH);
        add(grille, BorderLayout.CENTER);
        grille.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int col = e.getX() / CASE, lig = (e.getY() - CASE) / CASE;
                if (e.getY() < CASE || col > 6 || lig > 5) {
                    return;
                }
                choix.accept(premiereCase().plusDays(lig * 7L + col));
            }
        });
        majTitre();
    }

    void selectionner(LocalDate date) {
        selection = date;
        moisAffiche = date.withDayOfMonth(1);
        majTitre();
        grille.repaint();
    }

    private void changerMois(int sens) {
        moisAffiche = moisAffiche.plusMonths(sens);
        majTitre();
        grille.repaint();
    }

    private void majTitre() {
        titre.setText(StylesAgenda.majuscule(moisAffiche.format(StylesAgenda.MOIS_ANNEE)));
    }

    private LocalDate premiereCase() {
        return moisAffiche.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    }

    private static JButton fleche(IconeCharte.Type type) {
        JButton b = new JButton(new IconeCharte(type, 16, Charte.PETROLE));
        b.setBorderPainted(false);
        b.setContentAreaFilled(false);
        b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setPreferredSize(new Dimension(28, 28));
        return b;
    }

    private final class Grille extends JComponent {
        Grille() {
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        @Override
        public Dimension getPreferredSize() {
            return new Dimension(CASE * 7, CASE * 7);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setFont(Charte.PETIT_GRAS);
            FontMetrics fm = g2.getFontMetrics();
            for (int c = 0; c < 7; c++) {
                g2.setColor(Charte.TEXTE_SECONDAIRE);
                String nom = Traducteur.t(JOURS[c]).substring(0, 2); // Lu, Ma… ou Mo, Tu…
                g2.drawString(nom, c * CASE + (CASE - fm.stringWidth(nom)) / 2, 22);
            }
            LocalDate jour = premiereCase();
            LocalDate lundiSelection = selection.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
            g2.setFont(Charte.PETIT);
            fm = g2.getFontMetrics();
            for (int l = 0; l < 6; l++) {
                for (int c = 0; c < 7; c++, jour = jour.plusDays(1)) {
                    int x = c * CASE, y = CASE + l * CASE;
                    if (!jour.isBefore(lundiSelection) && jour.isBefore(lundiSelection.plusDays(7))) {
                        g2.setColor(Charte.TURQUOISE_CLAIR);
                        g2.fillRect(x, y + 3, CASE, CASE - 6);
                    }
                    if (jour.equals(selection)) {
                        g2.setColor(Charte.PETROLE);
                        g2.fillOval(x + 3, y + 3, CASE - 6, CASE - 6);
                        g2.setColor(Charte.BLANC);
                    } else if (jour.equals(LocalDate.now())) {
                        g2.setColor(Charte.TURQUOISE);
                        g2.drawOval(x + 3, y + 3, CASE - 6, CASE - 6);
                        g2.setColor(Charte.TURQUOISE);
                    } else {
                        g2.setColor(jour.getMonth() == moisAffiche.getMonth() ? Charte.TEXTE : Charte.BORDURE);
                    }
                    String n = String.valueOf(jour.getDayOfMonth());
                    g2.drawString(n, x + (CASE - fm.stringWidth(n)) / 2, y + CASE / 2 + 5);
                }
            }
            g2.dispose();
        }
    }
}
