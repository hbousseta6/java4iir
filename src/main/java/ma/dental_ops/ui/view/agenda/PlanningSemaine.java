package ma.dental_ops.ui.view.agenda;

import ma.dental_ops.dto.RendezVousDuJour;
import ma.dental_ops.dto.agenda.IndisponibiliteDto;
import ma.dental_ops.service.implementation.RendezVousServiceImpl;
import ma.dental_ops.ui.langue.Traducteur;
import ma.dental_ops.ui.view.charte.Charte;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Grille horaire (vue jour ou semaine) : rendez-vous en cartes, indisponibilités grisées. */
class PlanningSemaine extends JPanel {

    static final int HEURE_DEBUT = 8;
    static final int HEURE_FIN = 20;
    static final int PX_HEURE = 84;
    static final int GOUTTIERE = 64;

    private List<LocalDate> jours = List.of();
    private Map<LocalDate, List<RendezVousDuJour>> rendezVous = Map.of();
    private List<IndisponibiliteDto> indisponibilites = List.of();
    private final List<Object[]> zones = new ArrayList<>();
    private final JComponent entete = new Entete();

    PlanningSemaine() {
        setBackground(Charte.BLANC);
        setToolTipText("");
    }

    void afficher(List<LocalDate> jours, Map<LocalDate, List<RendezVousDuJour>> rdv, List<IndisponibiliteDto> indispos) {
        this.jours = jours;
        this.rendezVous = rdv;
        this.indisponibilites = indispos;
        revalidate();
        repaint();
        entete.repaint();
    }

    JComponent entete() {
        return entete;
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(600, (HEURE_FIN - HEURE_DEBUT) * PX_HEURE + 16);
    }

    private double largeurColonne() {
        return jours.isEmpty() ? 0 : (getWidth() - GOUTTIERE) / (double) jours.size();
    }

    private int y(LocalTime t) {
        return 8 + (int) Math.round((t.toSecondOfDay() / 60.0 - HEURE_DEBUT * 60) * PX_HEURE / 60.0);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        zones.clear();
        double lc = largeurColonne();
        LocalDate aujourdhui = LocalDate.now();

        for (int i = 0; i < jours.size(); i++) {
            if (jours.get(i).equals(aujourdhui)) {
                g2.setColor(Charte.FOND);
                g2.fillRect((int) (GOUTTIERE + i * lc), 0, (int) Math.ceil(lc), getHeight());
            }
        }
        // Lignes des heures et des demi-heures
        g2.setFont(Charte.PETIT);
        for (int h = HEURE_DEBUT; h <= HEURE_FIN; h++) {
            int yy = y(LocalTime.of(h == 24 ? 0 : h, 0));
            g2.setColor(Charte.GRIS_CLAIR);
            g2.drawLine(GOUTTIERE, yy, getWidth(), yy);
            g2.setColor(Charte.TEXTE_SECONDAIRE);
            g2.drawString(String.format("%02d:00", h), 12, yy + 4);
            if (h < HEURE_FIN) {
                g2.setColor(Charte.GRIS_CLAIR);
                int demi = yy + PX_HEURE / 2;
                g2.drawLine(GOUTTIERE, demi, getWidth(), demi);
            }
        }
        for (int i = 0; i <= jours.size(); i++) {
            g2.setColor(Charte.GRIS_CLAIR);
            int x = (int) (GOUTTIERE + i * lc);
            g2.drawLine(x, 0, x, getHeight());
        }

        // Indisponibilités : zones grisées et hachurées
        for (int i = 0; i < jours.size(); i++) {
            LocalDate jour = jours.get(i);
            LocalDateTime ouverture = jour.atTime(HEURE_DEBUT, 0);
            LocalDateTime fermeture = jour.atTime(HEURE_FIN - 1, 59, 59);
            for (IndisponibiliteDto ind : indisponibilites) {
                if (!ind.debut().isBefore(fermeture) || !ind.fin().isAfter(ouverture)) {
                    continue;
                }
                LocalTime debut = ind.debut().isBefore(ouverture) ? ouverture.toLocalTime() : ind.debut().toLocalTime();
                LocalTime fin = ind.fin().isAfter(fermeture) ? LocalTime.of(HEURE_FIN - 1, 59, 59) : ind.fin().toLocalTime();
                int x = (int) (GOUTTIERE + i * lc) + 4;
                int w = (int) lc - 8;
                int y1 = y(debut), y2 = Math.max(y(fin), y1 + 24);
                Shape forme = new RoundRectangle2D.Double(x, y1 + 1, w, y2 - y1 - 2, 10, 10);
                g2.setColor(StylesAgenda.grisIndispo());
                g2.fill(forme);
                Shape clip = g2.getClip();
                g2.clip(forme);
                g2.setColor(StylesAgenda.hachures());
                for (int d = -y2; d < w + (y2 - y1); d += 12) {
                    g2.drawLine(x + d, y2, x + d + (y2 - y1), y1);
                }
                g2.setClip(clip);
                g2.setColor(Charte.TEXTE_SECONDAIRE);
                g2.setFont(Charte.PETIT_GRAS);
                g2.drawString(Traducteur.t("Indisponible"), x + 10, y1 + 18);
                if (ind.motif() != null && y2 - y1 > 40) {
                    g2.setFont(Charte.PETIT);
                    g2.drawString(couper(g2, ind.motif(), w - 20), x + 10, y1 + 34);
                }
                zones.add(new Object[]{new Rectangle(x, y1, w, y2 - y1), "Indisponible de "
                        + ind.debut().format(StylesAgenda.DATE_HEURE) + " à " + ind.fin().format(StylesAgenda.DATE_HEURE)
                        + (ind.motif() == null ? "" : " · " + ind.motif())});
            }
        }

        // Rendez-vous : cartes colorées selon le statut
        for (int i = 0; i < jours.size(); i++) {
            for (RendezVousDuJour rdv : rendezVous.getOrDefault(jours.get(i), List.of())) {
                if (rdv.heure().getHour() < HEURE_DEBUT || rdv.heure().getHour() >= HEURE_FIN) {
                    continue;
                }
                Object[] st = StylesAgenda.statut(rdv.statut());
                LocalTime fin = rdv.heure().plusMinutes(RendezVousServiceImpl.DUREE_MINUTES);
                int x = (int) (GOUTTIERE + i * lc) + 6;
                int w = (int) lc - 12;
                int y1 = y(rdv.heure()) + 2, h = y(fin) - y(rdv.heure()) - 4;
                g2.setColor((Color) st[0]);
                g2.fillRoundRect(x, y1, w, h, 10, 10);
                g2.setColor((Color) st[1]);
                g2.fillRoundRect(x, y1, 5, h, 5, 5);
                g2.setColor(Charte.TEXTE_SECONDAIRE);
                g2.setFont(Charte.PETIT);
                g2.drawString(rdv.heure().format(StylesAgenda.HEURE) + " – " + fin.format(StylesAgenda.HEURE), x + 12, y1 + 15);
                g2.setColor(Charte.TEXTE);
                g2.setFont(Charte.PETIT_GRAS);
                g2.drawString(couper(g2, rdv.nom() + " " + rdv.prenom(), w - 18), x + 12, y1 + 31);
                zones.add(new Object[]{new Rectangle(x, y1, w, h), rdv.heure().format(StylesAgenda.HEURE) + " – "
                        + fin.format(StylesAgenda.HEURE) + " · " + rdv.nom() + " " + rdv.prenom() + " · " + st[2]});
            }
        }

        // Ligne de l'heure actuelle
        int idx = jours.indexOf(aujourdhui);
        LocalTime maintenant = LocalTime.now();
        if (idx >= 0 && maintenant.getHour() >= HEURE_DEBUT && maintenant.getHour() < HEURE_FIN) {
            int yy = y(maintenant);
            int x = (int) (GOUTTIERE + idx * lc);
            g2.setColor(Charte.ROUGE);
            g2.fillOval(x - 4, yy - 4, 8, 8);
            g2.drawLine(x, yy, (int) (x + lc), yy);
        }
        g2.dispose();
    }

    @Override
    public String getToolTipText(MouseEvent e) {
        for (int i = zones.size() - 1; i >= 0; i--) {
            if (((Rectangle) zones.get(i)[0]).contains(e.getPoint())) {
                return (String) zones.get(i)[1];
            }
        }
        return null;
    }

    static String couper(Graphics2D g2, String texte, int largeur) {
        FontMetrics fm = g2.getFontMetrics();
        if (fm.stringWidth(texte) <= largeur) {
            return texte;
        }
        String t = texte;
        while (t.length() > 1 && fm.stringWidth(t + "…") > largeur) {
            t = t.substring(0, t.length() - 1);
        }
        return t + "…";
    }

    /** En-tête des colonnes : jour et date, aujourd'hui en turquoise. */
    private final class Entete extends JComponent {
        @Override
        public Dimension getPreferredSize() {
            return new Dimension(600, 56);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setColor(Charte.BLANC);
            g2.fillRect(0, 0, getWidth(), getHeight());
            double lc = jours.isEmpty() ? 0 : (getWidth() - GOUTTIERE) / (double) jours.size();
            for (int i = 0; i < jours.size(); i++) {
                LocalDate jour = jours.get(i);
                boolean aujourdhui = jour.equals(LocalDate.now());
                int x = (int) (GOUTTIERE + i * lc);
                String nom = Traducteur.t(StylesAgenda.majuscule(
                        jour.getDayOfWeek().getDisplayName(TextStyle.FULL, StylesAgenda.FR)));
                String date = Traducteur.t(jour.getDayOfMonth() + " "
                        + jour.getMonth().getDisplayName(TextStyle.SHORT, StylesAgenda.FR));
                g2.setFont(Charte.PETIT_GRAS);
                FontMetrics fm = g2.getFontMetrics();
                g2.setColor(aujourdhui ? Charte.TURQUOISE : Charte.TEXTE);
                g2.drawString(nom, (int) (x + (lc - fm.stringWidth(nom)) / 2), 24);
                g2.setFont(Charte.PETIT);
                fm = g2.getFontMetrics();
                g2.setColor(aujourdhui ? Charte.TURQUOISE : Charte.TEXTE_SECONDAIRE);
                g2.drawString(date, (int) (x + (lc - fm.stringWidth(date)) / 2), 42);
                g2.setColor(Charte.GRIS_CLAIR);
                g2.drawLine(x, 0, x, getHeight());
            }
            g2.setColor(Charte.BORDURE);
            g2.drawLine(0, getHeight() - 1, getWidth(), getHeight() - 1);
            g2.dispose();
        }
    }
}
