package ma.dental_ops.ui.view;

import ma.dental_ops.common.enums.StatutConsultation;
import ma.dental_ops.domain.Consultation;
import ma.dental_ops.ui.controller.ConsultationController;
import ma.dental_ops.ui.controller.InterventionController;
import ma.dental_ops.ui.view.charte.Charte;
import ma.dental_ops.ui.view.charte.IconeCharte;
import java.util.Objects;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

public class ConsultationView extends JFrame {
    private final ConsultationController controller;
    private final JTextField dossier = Charte.champ(new JTextField(8));
    private final JTextField rdv = Charte.champ(new JTextField(8));
    private final JTextArea observation = new JTextArea(8, 40);
    private final JLabel selection = new JLabel("Sélectionnez une consultation.");
    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"Consultation", "Dossier", "RDV", "Date", "Statut"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable table = new JTable(model);
    private final JButton charger = Charte.boutonSecondaire("Charger le dossier", IconeCharte.Type.RECHERCHE);
    private final JButton creer = Charte.boutonPrincipal("Créer pour ce RDV", IconeCharte.Type.PLUS);
    private final JButton enregistrer = Charte.boutonPrincipal("Enregistrer l'observation", null);
    private final JButton cloturer = Charte.boutonSecondaire("Clôturer (VALIDEE)", null);
    private final JButton interventions = Charte.boutonSecondaire("Interventions (actes)…", IconeCharte.Type.DENT);
    private final InterventionController interventionController;
    private List<Consultation> consultations = List.of();
    private Consultation courante;
    private boolean busy;

    public ConsultationView(ConsultationController controller) {
        this(controller, null);
    }

    /** US-09 : avec le contrôleur des interventions, le bouton « Interventions » est disponible. */
    public ConsultationView(ConsultationController controller,
                            InterventionController interventionController) {
        this(controller, interventionController, null);
    }

    /** Onglet de la page du patient : le dossier est imposé, sans en-tête ni numéro à saisir. */
    public ConsultationView(ConsultationController controller,
                            InterventionController interventionController, Long dossierFixe) {
        this.interventionController = interventionController;
        ma.dental_ops.common.security.Session.getInstance().exiger(
                ma.dental_ops.common.enums.Droit.GERER_CONSULTATIONS);
        this.controller = Objects.requireNonNull(controller, "controller");
        setTitle("DentalSoft - Consultations médicales");
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        JPanel recherche = Charte.carte(16);
        recherche.setLayout(new GridBagLayout());
        GridBagConstraints contraintes = new GridBagConstraints();
        contraintes.insets = new Insets(4, 0, 4, 12);
        contraintes.anchor = GridBagConstraints.WEST;
        contraintes.gridy = 0;
        if (dossierFixe == null) {
            recherche.add(Charte.libelle("N° dossier"), contraintes);
            contraintes.gridx = 1;
            recherche.add(dossier, contraintes);
            contraintes.gridx = 2;
            contraintes.weightx = 1;
            recherche.add(charger, contraintes);
        } else {
            dossier.setText(String.valueOf(dossierFixe));
        }
        contraintes.gridy = 1;
        contraintes.gridx = 0;
        contraintes.weightx = 0;
        recherche.add(Charte.libelle("N° RDV"), contraintes);
        contraintes.gridx = 1;
        recherche.add(rdv, contraintes);
        contraintes.gridx = 2;
        contraintes.weightx = 1;
        recherche.add(creer, contraintes);

        Charte.styliserTable(table, 36);
        table.setPreferredScrollableViewportSize(new Dimension(850, 170));
        observation.setFont(Charte.TEXTE_NORMAL);
        observation.setForeground(Charte.TEXTE);
        observation.setBackground(Charte.BLANC);
        observation.setCaretColor(Charte.PETROLE);
        observation.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        observation.setLineWrap(true);
        observation.setWrapStyleWord(true);
        selection.setFont(Charte.TEXTE_GRAS);
        selection.setForeground(Charte.PETROLE);

        JPanel edition = Charte.carte(16);
        edition.setLayout(new BorderLayout(8, 10));
        edition.add(selection, BorderLayout.NORTH);
        JScrollPane zoneObservation = new JScrollPane(observation);
        zoneObservation.setBorder(BorderFactory.createLineBorder(Charte.BORDURE));
        edition.add(zoneObservation, BorderLayout.CENTER);
        JPanel actions = ElementsVue.barreBoutons(enregistrer, cloturer);
        if (interventionController != null) actions.add(interventions);
        edition.add(actions, BorderLayout.SOUTH);

        JPanel contenu = ElementsVue.zoneTravail(Charte.enTete(IconeCharte.Type.DENT,
                "Consultations médicales", "Dossier, observation et interventions du patient"));
        JPanel corps = new JPanel(new BorderLayout(0, 14));
        corps.setOpaque(false);
        corps.add(recherche, BorderLayout.NORTH);
        corps.add(ElementsVue.tableau(table), BorderLayout.CENTER);
        corps.add(edition, BorderLayout.SOUTH);
        if (dossierFixe == null) {
            contenu.add(corps, BorderLayout.CENTER);
            setContentPane(contenu);
        } else {
            corps.setBorder(DossierPatientView.margeOnglet());
            setContentPane(corps);
        }
        Charte.tailleInitiale(this, 1080, 800);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!busy && !e.getValueIsAdjusting() && table.getSelectedRow() >= 0) {
                Consultation choisie = consultations.get(table.getSelectedRow());
                executer(() -> controller.consulter(choisie.getDossierId(), choisie.getIdConsultation()),
                        this::afficher);
            }
        });
        charger.addActionListener(e -> charger());
        interventions.addActionListener(e -> {
            Consultation c = courante;
            if (c == null) return;
            new InterventionsDialog(this, interventionController, c.getIdConsultation(),
                    c.getStatut() == StatutConsultation.EN_COURS).setVisible(true);
        });
        creer.addActionListener(e -> {
            try {
                Long dossierId = identifiant(dossier);
                Long rdvId = identifiant(rdv);
                executer(() -> controller.creer(dossierId, rdvId), c -> {
                    consultations = List.of(c);
                    remplir();
                    table.setRowSelectionInterval(0, 0);
                    afficher(c);
                });
            } catch (RuntimeException ex) { erreur(ex); }
        });
        enregistrer.addActionListener(e -> {
            Consultation c = courante;
            String texte = observation.getText();
            executer(() -> {
                controller.enregistrerObservation(c.getDossierId(), c.getIdConsultation(), texte);
                return controller.consulter(c.getDossierId(), c.getIdConsultation());
            }, this::afficher);
        });
        cloturer.addActionListener(e -> {
            if (JOptionPane.showConfirmDialog(this,
                    "La clôture est définitive. Enregistrez d'abord vos observations. Continuer ?",
                    "Clôturer", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
            Consultation c = courante;
            executer(() -> {
                controller.cloturer(c.getDossierId(), c.getIdConsultation());
                return controller.consulter(c.getDossierId(), c.getIdConsultation());
            }, validee -> {
                int row = table.getSelectedRow();
                if (row >= 0) model.setValueAt(validee.getStatut(), row, 4);
                afficher(validee);
                JOptionPane.showMessageDialog(this,
                        "Consultation clôturée. Le secrétariat est prévenu pour la facturation.",
                        "Consultations", JOptionPane.INFORMATION_MESSAGE);
            });
        });
        activer();
    }

    /** Relit les consultations du dossier affiché. */
    void charger() {
        try {
            Long id = identifiant(dossier);
            courante = null;
            observation.setText("");
            executer(() -> controller.lister(id), liste -> {
                consultations = liste;
                remplir();
                selection.setText(liste.isEmpty() ? "Aucune consultation." : "Sélectionnez une consultation.");
            });
        } catch (RuntimeException ex) { erreur(ex); }
    }

    /** Affiche la consultation démarrée depuis la file d'attente, sans numéro à saisir. */
    public void ouvrir(Consultation c) {
        dossier.setText(String.valueOf(c.getDossierId()));
        rdv.setText(String.valueOf(c.getRendezVousId()));
        executer(() -> controller.lister(c.getDossierId()), liste -> {
            consultations = liste;
            remplir();
            for (int i = 0; i < liste.size(); i++) {
                if (liste.get(i).getIdConsultation().equals(c.getIdConsultation())) {
                    table.setRowSelectionInterval(i, i);
                    afficher(liste.get(i));
                }
            }
        });
    }

    private void remplir() {
        model.setRowCount(0);
        for (Consultation c : consultations) {
            model.addRow(new Object[]{c.getIdConsultation(), c.getDossierId(),
                    c.getRendezVousId(), Charte.date(c.getDateConsultation()), c.getStatut()});
        }
    }

    private void afficher(Consultation c) {
        courante = c;
        observation.setText(c.getObservations());
        selection.setText("Consultation " + c.getIdConsultation() + " — Dossier "
                + c.getDossierId() + " — " + c.getStatut());
    }

    private <T> void executer(Callable<T> action, Consumer<T> resultat) {
        busy = true;
        activer();
        new SwingWorker<T, Void>() {
            @Override protected T doInBackground() throws Exception { return action.call(); }
            @Override protected void done() {
                try { resultat.accept(get()); }
                catch (InterruptedException ex) { Thread.currentThread().interrupt(); erreur(ex); }
                catch (ExecutionException ex) {
                    courante = null;
                    observation.setText("");
                    selection.setText("Rechargez le dossier.");
                    erreur(ex.getCause());
                } finally { busy = false; activer(); }
            }
        }.execute();
    }

    private void activer() {
        charger.setEnabled(!busy);
        creer.setEnabled(!busy);
        table.setEnabled(!busy);
        dossier.setEnabled(!busy);
        rdv.setEnabled(!busy);
        boolean editable = !busy && courante != null && courante.getStatut() == StatutConsultation.EN_COURS;
        observation.setEditable(editable);
        enregistrer.setEnabled(editable);
        cloturer.setEnabled(editable);
        interventions.setEnabled(!busy && courante != null);
    }

    private Long identifiant(JTextField champ) {
        try {
            long id = Long.parseLong(champ.getText().trim());
            if (id > 0) return id;
        } catch (NumberFormatException ignored) { }
        throw new IllegalArgumentException("Saisissez un numéro de dossier ou RDV strictement positif.");
    }

    private void erreur(Throwable ex) {
        JOptionPane.showMessageDialog(this, ex.getMessage(), "Consultations", JOptionPane.ERROR_MESSAGE);
    }
}
