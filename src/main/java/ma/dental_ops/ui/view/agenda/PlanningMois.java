package ma.dental_ops.ui.view.agenda;

import ma.dental_ops.dto.RendezVousDuJour;
import ma.dental_ops.dto.agenda.IndisponibiliteDto;
import ma.dental_ops.ui.langue.Traducteur;
import ma.dental_ops.ui.view.charte.Charte;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.TextStyle;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/** Vue mois : une case par jour, les premiers rendez-vous et les jours d'indisponibilité. */
class PlanningMois extends JPanel {

    private static final int ENTETE = 36;
    private static final int MAX_LIGNES = 3;

    private LocalDate mois = LocalDate.now().withDayOfMonth(1);
    private Map<LocalDate, List<RendezVousDuJour>> rendezVous = Map.of();
    private List<IndisponibiliteDto> indisponibilites = List.of();

    PlanningMois(Consumer<LocalDate> ouvrirJour) {
        setBackground(Charte.BLANC);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                LocalDate jour = jourSous(e.getPoint());
                if (jour != null) {
                    ouvrirJour.accept(jour);
                }
            }
        });
    }

    void afficher(LocalDate mois, Map<LocalDate, List<RendezVousDuJour>> rdv, List<IndisponibiliteDto> indispos) {
        this.mois = mois.withDayOfMonth(1);
        this.rendezVous = rdv;
        this.indisponibilites = indispos;
        repaint();
    }

    private LocalDate premiereCase() {
        return mois.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    }

    private LocalDate jourSous(Point p) {
        if (p.y < ENTETE) {
            return null;
        }
        double lc = getWidth() / 7.0, hc = (getHeight() - ENTETE) / 6.0;
        int col = (int) (p.x / lc), lig = (int) ((p.y - ENTETE) / hc);
        return premiereCase().plusDays(lig * 7L + col);
    }

    private boolean indisponible(LocalDate jour) {
        for (IndisponibiliteDto i : indisponibilites) {
            if (i.debut().isBefore(jour.plusDays(1).atStartOfDay()) && i.fin().isAfter(jour.atStartOfDay())) {
                return true;
            }
        }
        return false;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        double lc = getWidth() / 7.0, hc = (getHeight() - ENTETE) / 6.0;

        g2.setFont(Charte.PETIT_GRAS);
        for (int c = 0; c < 7; c++) {
            String nom = Traducteur.t(StylesAgenda.majuscule(
                    DayOfWeek.of(c + 1).getDisplayName(TextStyle.FULL, StylesAgenda.FR)));
            FontMetrics fm = g2.getFontMetrics();
            g2.setColor(Charte.PETROLE);
            g2.drawString(nom, (int) (c * lc + (lc - fm.stringWidth(nom)) / 2), 23);
        }
        LocalDate jour = premiereCase();
        for (int l = 0; l < 6; l++) {
            for (int c = 0; c < 7; c++, jour = jour.plusDays(1)) {
                int x = (int) (c * lc), y = (int) (ENTETE + l * hc);
                boolean ceMois = jour.getMonth() == mois.getMonth();
                if (indisponible(jour)) {
                    g2.setColor(StylesAgenda.grisIndispo());
                    g2.fillRect(x, y, (int) Math.ceil(lc), (int) Math.ceil(hc));
                }
                g2.setColor(Charte.GRIS_CLAIR);
                g2.drawRect(x, y, (int) lc, (int) hc);

                String num = String.valueOf(jour.getDayOfMonth());
                g2.setFont(Charte.PETIT_GRAS);
                if (jour.equals(LocalDate.now())) {
                    g2.setColor(Charte.TURQUOISE);
                    g2.fillOval(x + 6, y + 6, 24, 24);
                    g2.setColor(Charte.BLANC);
                } else {
                    g2.setColor(ceMois ? Charte.TEXTE : Charte.BORDURE);
                }
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(num, x + 18 - fm.stringWidth(num) / 2, y + 23);
                if (!ceMois) {
                    continue;
                }
                if (indisponible(jour)) {
                    g2.setFont(Charte.PETIT);
                    g2.setColor(Charte.TEXTE_SECONDAIRE);
                    g2.drawString(Traducteur.t("Indisponible"), x + 38, y + 23);
                }
                List<RendezVousDuJour> liste = rendezVous.getOrDefault(jour, List.of());
                g2.setFont(Charte.PETIT);
                for (int i = 0; i < Math.min(MAX_LIGNES, liste.size()); i++) {
                    RendezVousDuJour r = liste.get(i);
                    Object[] st = StylesAgenda.statut(r.statut());
                    int yy = y + 38 + i * 18;
                    if (yy + 6 > y + hc) {
                        break;
                    }
                    g2.setColor((Color) st[1]);
                    g2.fillOval(x + 8, yy - 8, 7, 7);
                    g2.setColor(Charte.TEXTE);
                    g2.drawString(PlanningSemaine.couper(g2, r.heure().format(StylesAgenda.HEURE) + " " + r.nom(),
                            (int) lc - 24), x + 20, yy);
                }
                if (liste.size() > MAX_LIGNES) {
                    g2.setColor(Charte.TURQUOISE);
                    int reste = liste.size() - MAX_LIGNES;
                    g2.drawString(Traducteur.t("+ " + reste + (reste > 1 ? " autres" : " autre")), x + 20, y + 38 + MAX_LIGNES * 18);
                }
            }
        }
        g2.dispose();
    }
}
