package ma.dental_ops.ui.view.agenda;

import ma.dental_ops.common.enums.PeriodeAgenda;
import ma.dental_ops.dto.RendezVousDuJour;
import ma.dental_ops.dto.agenda.AgendaJour;
import ma.dental_ops.dto.agenda.DeclarationIndisponibilite;
import ma.dental_ops.dto.agenda.IndisponibiliteDto;
import ma.dental_ops.service.implementation.AgendaServiceImpl;
import ma.dental_ops.ui.controller.AgendaController;
import ma.dental_ops.ui.view.charte.BoutonCharte;
import ma.dental_ops.ui.view.charte.CartePanel;
import ma.dental_ops.ui.view.charte.Charte;
import ma.dental_ops.ui.view.charte.IconeCharte;

import javax.swing.*;
import java.awt.*;
import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Écran E-08 (US-04) : agenda en vue jour, semaine ou mois, indisponibilités
 * grisées, mini-calendrier, légende et liste des indisponibilités.
 */
public class AgendaView extends JFrame {

    private final AgendaController controller;
    private PeriodeAgenda periode = PeriodeAgenda.SEMAINE;
    private LocalDate reference = LocalDate.now();

    private final JLabel libellePeriode = new JLabel("", SwingConstants.CENTER);
    private final PlanningSemaine planning = new PlanningSemaine();
    private final PlanningMois planningMois = new PlanningMois(this::ouvrirJour);
    private final CardLayout vues = new CardLayout();
    private final JPanel conteneurVues = new JPanel(vues);
    private final MiniCalendrier miniCalendrier = new MiniCalendrier(this::choisirDate);
    private final JPanel listeIndispos = new JPanel();
    private final Map<PeriodeAgenda, JToggleButton> segments = new HashMap<>();

    public AgendaView(AgendaController controller) {
        super("DentalSoft — Agenda et indisponibilités");
        this.controller = controller;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        Charte.fenetre(this);
        setLayout(new BorderLayout());

        JComponent[] actions = controller.peutDeclarer()
                ? new JComponent[]{boutonDeclarer()} : new JComponent[0];
        add(Charte.enTete(IconeCharte.Type.CALENDRIER, "Agenda",
                "Rendez-vous du cabinet et indisponibilités du médecin", actions), BorderLayout.NORTH);

        JPanel centre = new JPanel(new BorderLayout(20, 0));
        centre.setOpaque(false);
        centre.setBorder(BorderFactory.createEmptyBorder(0, 28, 28, 28));
        centre.add(construirePlanning(), BorderLayout.CENTER);
        centre.add(construireColonneDroite(), BorderLayout.EAST);
        add(centre, BorderLayout.CENTER);

        setSize(1360, 820);
        setMinimumSize(new Dimension(1100, 640));
        setLocationRelativeTo(null);
        charger();
    }

    // ----- construction -----

    private BoutonCharte boutonDeclarer() {
        BoutonCharte b = Charte.boutonPrincipal("Déclarer une indisponibilité", IconeCharte.Type.PLUS);
        b.addActionListener(e -> declarer());
        return b;
    }

    private JComponent construirePlanning() {
        CartePanel carte = Charte.carte(0);
        carte.setLayout(new BorderLayout());

        // Navigation : < période >
        CartePanel nav = new CartePanel(12, Charte.BLANC, Charte.BORDURE);
        nav.setLayout(new BorderLayout());
        JButton precedent = flecheNav(IconeCharte.Type.CHEVRON_GAUCHE);
        JButton suivant = flecheNav(IconeCharte.Type.CHEVRON_DROITE);
        precedent.addActionListener(e -> decaler(-1));
        suivant.addActionListener(e -> decaler(1));
        libellePeriode.setFont(Charte.TEXTE_GRAS);
        libellePeriode.setForeground(Charte.TEXTE);
        libellePeriode.setPreferredSize(new Dimension(220, 38));
        nav.add(precedent, BorderLayout.WEST);
        nav.add(libellePeriode, BorderLayout.CENTER);
        nav.add(suivant, BorderLayout.EAST);

        BoutonCharte aujourdhui = Charte.boutonSecondaire("Aujourd'hui", null);
        aujourdhui.addActionListener(e -> choisirDate(LocalDate.now()));

        JPanel gauche = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        gauche.setOpaque(false);
        gauche.add(nav);
        gauche.add(aujourdhui);

        CartePanel segment = new CartePanel(12, Charte.BLANC, Charte.BORDURE);
        segment.setLayout(new FlowLayout(FlowLayout.CENTER, 4, 4));
        ButtonGroup groupe = new ButtonGroup();
        for (PeriodeAgenda p : PeriodeAgenda.values()) {
            JToggleButton b = new BoutonSegment(p.toString());
            b.addActionListener(e -> {
                periode = p;
                charger();
            });
            groupe.add(b);
            segment.add(b);
            segments.put(p, b);
        }

        JPanel barre = new JPanel(new BorderLayout());
        barre.setOpaque(false);
        barre.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        barre.add(gauche, BorderLayout.WEST);
        barre.add(segment, BorderLayout.EAST);

        JScrollPane defilement = Charte.defilement(planning);
        defilement.setColumnHeaderView(planning.entete());
        defilement.getVerticalScrollBar().setUnitIncrement(24);
        conteneurVues.setOpaque(false);
        conteneurVues.add(defilement, "grille");
        conteneurVues.add(planningMois, "mois");

        carte.add(barre, BorderLayout.NORTH);
        carte.add(conteneurVues, BorderLayout.CENTER);
        SwingUtilities.invokeLater(() -> defilement.getVerticalScrollBar().setValue(0));
        return carte;
    }

    private JComponent construireColonneDroite() {
        JPanel colonne = new JPanel();
        colonne.setOpaque(false);
        colonne.setLayout(new BoxLayout(colonne, BoxLayout.Y_AXIS));
        colonne.setPreferredSize(new Dimension(300, 0));

        CartePanel calendrier = Charte.carte(16);
        calendrier.setLayout(new BorderLayout());
        calendrier.add(miniCalendrier);
        limiter(calendrier, 310);

        CartePanel legende = Charte.carte(16);
        legende.setLayout(new BorderLayout(0, 10));
        legende.add(titreCarte("Légende"), BorderLayout.NORTH);
        JPanel lignes = new JPanel(new GridLayout(0, 2, 8, 8));
        lignes.setOpaque(false);
        for (String s : new String[]{"PLANIFIE", "CONFIRME", "ARRIVE", "TERMINE", "ANNULE"}) {
            Object[] st = StylesAgenda.statut(s);
            lignes.add(pastille((Color) st[1], (String) st[2]));
        }
        lignes.add(pastille(StylesAgenda.hachures(), "Indisponible"));
        legende.add(lignes, BorderLayout.CENTER);
        limiter(legende, 150);

        CartePanel indispos = Charte.carte(16);
        indispos.setLayout(new BorderLayout(0, 10));
        indispos.add(titreCarte("Indisponibilités"), BorderLayout.NORTH);
        listeIndispos.setOpaque(false);
        listeIndispos.setLayout(new BoxLayout(listeIndispos, BoxLayout.Y_AXIS));
        JScrollPane defil = new JScrollPane(listeIndispos);
        defil.setBorder(BorderFactory.createEmptyBorder());
        defil.setOpaque(false);
        defil.getViewport().setOpaque(false);
        indispos.add(defil, BorderLayout.CENTER);
        indispos.setAlignmentX(Component.LEFT_ALIGNMENT);

        colonne.add(calendrier);
        colonne.add(Box.createVerticalStrut(16));
        colonne.add(legende);
        colonne.add(Box.createVerticalStrut(16));
        colonne.add(indispos);
        return colonne;
    }

    // ----- données -----

    private void charger() {
        segments.get(periode).setSelected(true);
        miniCalendrier.selectionner(reference);
        libellePeriode.setText(libelle());
        try {
            List<AgendaJour> agenda = controller.getAgenda(periode, reference);
            List<IndisponibiliteDto> indispos = controller.listerIndisponibilites(periode, reference);
            Map<LocalDate, List<RendezVousDuJour>> parJour = new HashMap<>();
            for (AgendaJour j : agenda) {
                parJour.put(j.date(), j.rendezVous());
            }
            if (periode == PeriodeAgenda.MOIS) {
                planningMois.afficher(reference, parJour, indispos);
                vues.show(conteneurVues, "mois");
            } else {
                List<LocalDate> jours = new ArrayList<>();
                LocalDate debut = AgendaServiceImpl.debutPeriode(periode, reference);
                LocalDate fin = AgendaServiceImpl.finPeriode(periode, reference);
                for (LocalDate d = debut; !d.isAfter(fin); d = d.plusDays(1)) {
                    jours.add(d);
                }
                planning.afficher(jours, parJour, indispos);
                vues.show(conteneurVues, "grille");
            }
            remplirIndisponibilites(indispos);
        } catch (RuntimeException e) {
            JOptionPane.showMessageDialog(this, e.getMessage() == null
                            ? "Agenda indisponible. Vérifiez que la base de données est démarrée." : e.getMessage(),
                    "Agenda", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void remplirIndisponibilites(List<IndisponibiliteDto> indispos) {
        listeIndispos.removeAll();
        if (indispos.isEmpty()) {
            JLabel vide = new JLabel("Aucune indisponibilité sur la période.");
            vide.setFont(Charte.PETIT);
            vide.setForeground(Charte.TEXTE_SECONDAIRE);
            listeIndispos.add(vide);
        }
        boolean peutSupprimer = controller.peutDeclarer();
        for (IndisponibiliteDto i : indispos) {
            JPanel ligne = new JPanel(new BorderLayout(8, 0));
            ligne.setOpaque(false);
            ligne.setBorder(BorderFactory.createEmptyBorder(6, 0, 6, 0));
            ligne.setAlignmentX(Component.LEFT_ALIGNMENT);
            JLabel quand = new JLabel("<html><b>" + StylesAgenda.majuscule(i.debut().format(StylesAgenda.DATE_HEURE))
                    + "</b><br>→ " + i.fin().format(StylesAgenda.DATE_HEURE)
                    + (i.motif() == null ? "" : "<br><span style='color:#5E7A82'>" + i.motif().replace("<", "&lt;") + "</span>")
                    + "</html>");
            quand.setFont(Charte.PETIT);
            quand.setForeground(Charte.TEXTE);
            ligne.add(quand, BorderLayout.CENTER);
            if (peutSupprimer) {
                JButton suppr = new JButton(new IconeCharte(IconeCharte.Type.CORBEILLE, 16, Charte.ROUGE));
                suppr.setToolTipText("Supprimer cette indisponibilité");
                suppr.setBorderPainted(false);
                suppr.setContentAreaFilled(false);
                suppr.setFocusPainted(false);
                suppr.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                suppr.addActionListener(e -> supprimer(i));
                ligne.add(suppr, BorderLayout.EAST);
            }
            listeIndispos.add(ligne);
        }
        listeIndispos.revalidate();
        listeIndispos.repaint();
    }

    private String libelle() {
        LocalDate debut = AgendaServiceImpl.debutPeriode(periode, reference);
        LocalDate fin = AgendaServiceImpl.finPeriode(periode, reference);
        return switch (periode) {
            case JOUR -> StylesAgenda.majuscule(reference.format(StylesAgenda.JOUR_LONG));
            case MOIS -> StylesAgenda.majuscule(reference.format(StylesAgenda.MOIS_ANNEE));
            case SEMAINE -> debut.getMonth() == fin.getMonth()
                    ? debut.getDayOfMonth() + " – " + fin.getDayOfMonth() + " " + fin.format(StylesAgenda.MOIS_ANNEE)
                    : debut.getDayOfMonth() + " " + debut.getMonth().getDisplayName(TextStyle.SHORT, StylesAgenda.FR)
                    + " – " + fin.getDayOfMonth() + " " + fin.getMonth().getDisplayName(TextStyle.SHORT, StylesAgenda.FR)
                    + " " + fin.getYear();
        };
    }

    // ----- actions -----

    private void decaler(int sens) {
        reference = switch (periode) {
            case JOUR -> reference.plusDays(sens);
            case SEMAINE -> reference.plusWeeks(sens);
            case MOIS -> reference.plusMonths(sens);
        };
        charger();
    }

    private void choisirDate(LocalDate date) {
        reference = date;
        charger();
    }

    private void ouvrirJour(LocalDate date) {
        reference = date;
        periode = PeriodeAgenda.JOUR;
        charger();
    }

    private void declarer() {
        DeclarationIndisponibilite resultat = new IndisponibiliteDialog(this, controller).afficher();
        if (resultat == null) {
            return;
        }
        reference = resultat.indisponibilite().debut().toLocalDate();
        charger();
        if (resultat.nombreADeplacer() == 0) {
            JOptionPane.showMessageDialog(this, "Indisponibilité enregistrée. Aucun rendez-vous à déplacer.",
                    "Indisponibilité", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        StringBuilder texte = new StringBuilder("<html><b>Indisponibilité enregistrée.</b><br>")
                .append(resultat.nombreADeplacer()).append(" rendez-vous à déplacer :<br>");
        for (AgendaJour jour : resultat.rendezVousADeplacer()) {
            for (RendezVousDuJour rdv : jour.rendezVous()) {
                texte.append("• ").append(StylesAgenda.majuscule(jour.date().format(StylesAgenda.JOUR_COURT)))
                        .append(" à ").append(rdv.heure().format(StylesAgenda.HEURE)).append(" : ")
                        .append(rdv.nom()).append(' ').append(rdv.prenom()).append("<br>");
            }
        }
        JOptionPane.showMessageDialog(this, texte.append("</html>").toString(), "Rendez-vous à déplacer",
                JOptionPane.WARNING_MESSAGE);
    }

    private void supprimer(IndisponibiliteDto i) {
        int ok = JOptionPane.showConfirmDialog(this, "Supprimer l'indisponibilité du "
                + i.debut().format(StylesAgenda.DATE_HEURE) + " ?", "Confirmation", JOptionPane.YES_NO_OPTION);
        if (ok != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            controller.supprimerIndisponibilite(i.id());
            charger();
        } catch (RuntimeException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Action refusée", JOptionPane.WARNING_MESSAGE);
        }
    }

    // ----- petits composants -----

    private static void limiter(JComponent c, int hauteur) {
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
        c.setMaximumSize(new Dimension(Integer.MAX_VALUE, hauteur));
    }

    private static JLabel titreCarte(String texte) {
        JLabel l = new JLabel(texte);
        l.setFont(Charte.TITRE_CARTE);
        l.setForeground(Charte.PETROLE);
        return l;
    }

    private static JLabel pastille(Color couleur, String texte) {
        JLabel l = new JLabel(texte, new Icon() {
            @Override public int getIconWidth() { return 12; }
            @Override public int getIconHeight() { return 12; }
            @Override public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(couleur);
                g2.fillOval(x, y, 12, 12);
                g2.dispose();
            }
        }, SwingConstants.LEFT);
        l.setIconTextGap(8);
        l.setFont(Charte.PETIT);
        l.setForeground(Charte.TEXTE);
        return l;
    }

    private static JButton flecheNav(IconeCharte.Type type) {
        JButton b = new JButton(new IconeCharte(type, 18, Charte.PETROLE));
        b.setBorderPainted(false);
        b.setContentAreaFilled(false);
        b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setPreferredSize(new Dimension(40, 38));
        return b;
    }

    /** Bouton du sélecteur Jour / Semaine / Mois : plein bleu pétrole quand il est choisi. */
    private static final class BoutonSegment extends JToggleButton {
        BoutonSegment(String texte) {
            super(texte);
            setFont(Charte.TEXTE_GRAS);
            setFocusPainted(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setMargin(new Insets(0, 4, 0, 4));
            setPreferredSize(new Dimension(80, 32));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (isSelected()) {
                g2.setColor(Charte.PETROLE);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
            }
            g2.dispose();
            setForeground(isSelected() ? Charte.BLANC : Charte.PETROLE);
            super.paintComponent(g);
        }
    }
}
