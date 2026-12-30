package ma.dental_ops.ui.view;

import ma.dental_ops.common.enums.StatutConsultation;
import ma.dental_ops.domain.Consultation;
import ma.dental_ops.service.api.ConsultationService;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

public class ConsultationView extends JFrame {
    private final ConsultationService service;
    private final JTextField dossier = new JTextField(8);
    private final JTextField rdv = new JTextField(8);
    private final JTextArea observation = new JTextArea(8, 40);
    private final JLabel selection = new JLabel("Sélectionnez une consultation.");
    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"Consultation", "Dossier", "RDV", "Date", "Statut"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable table = new JTable(model);
    private final JButton charger = new JButton("Charger le dossier");
    private final JButton creer = new JButton("Créer pour ce RDV");
    private final JButton enregistrer = new JButton("Enregistrer l'observation");
    private final JButton cloturer = new JButton("Clôturer (VALIDEE)");
    private final JButton interventions = new JButton("Interventions (actes)…");
    private final ma.dental_ops.ui.controller.InterventionController interventionController;
    private List<Consultation> consultations = List.of();
    private Consultation courante;
    private boolean busy;

    public ConsultationView(ConsultationService service) {
        this(service, null);
    }

    /** US-09 : avec le contrôleur des interventions, le bouton « Interventions » est disponible. */
    public ConsultationView(ConsultationService service,
                            ma.dental_ops.ui.controller.InterventionController interventionController) {
        this.interventionController = interventionController;
        ma.dental_ops.common.security.Session.getInstance().exiger(
                ma.dental_ops.common.enums.Droit.GERER_CONSULTATIONS);
        this.service = service;
        setTitle("DentalSoft - Consultations médicales");
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        JPanel recherche = new JPanel();
        recherche.add(new JLabel("N° dossier"));
        recherche.add(dossier);
        recherche.add(charger);
        recherche.add(new JLabel("N° RDV"));
        recherche.add(rdv);
        recherche.add(creer);
        JPanel edition = new JPanel(new BorderLayout(8, 8));
        edition.add(selection, BorderLayout.NORTH);
        edition.add(new JScrollPane(observation), BorderLayout.CENTER);
        JPanel actions = new JPanel();
        actions.add(enregistrer);
        actions.add(cloturer);
        if (interventionController != null) {
            actions.add(interventions);
        }
        edition.add(actions, BorderLayout.SOUTH);
        JPanel contenu = new JPanel(new BorderLayout(10, 10));
        contenu.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        contenu.add(recherche, BorderLayout.NORTH);
        contenu.add(new JScrollPane(table), BorderLayout.CENTER);
        contenu.add(edition, BorderLayout.SOUTH);
        setContentPane(contenu);
        setSize(850, 620);
        setLocationRelativeTo(null);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!busy && !e.getValueIsAdjusting() && table.getSelectedRow() >= 0) {
                Consultation choisie = consultations.get(table.getSelectedRow());
                executer(() -> service.consulter(choisie.getDossierId(), choisie.getIdConsultation()),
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
                executer(() -> service.creer(dossierId, rdvId), c -> {
                    consultations = List.of(c);
                    remplir();
                    afficher(c);
                });
            } catch (RuntimeException ex) { erreur(ex); }
        });
        enregistrer.addActionListener(e -> {
            Consultation c = courante;
            String texte = observation.getText();
            executer(() -> {
                service.enregistrerObservation(c.getDossierId(), c.getIdConsultation(), texte);
                return service.consulter(c.getDossierId(), c.getIdConsultation());
            }, this::afficher);
        });
        cloturer.addActionListener(e -> {
            if (JOptionPane.showConfirmDialog(this,
                    "La clôture est définitive. Enregistrez d'abord vos observations. Continuer ?",
                    "Clôturer", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
            Consultation c = courante;
            executer(() -> {
                service.cloturer(c.getDossierId(), c.getIdConsultation());
                return service.consulter(c.getDossierId(), c.getIdConsultation());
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

    private void charger() {
        try {
            Long id = identifiant(dossier);
            courante = null;
            observation.setText("");
            executer(() -> service.lister(id), liste -> {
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
        executer(() -> service.lister(c.getDossierId()), liste -> {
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
                    c.getRendezVousId(), c.getDateConsultation(), c.getStatut()});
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
