package ma.dental_ops.ui.view;

import ma.dental_ops.dto.PatientEnAttente;
import ma.dental_ops.dto.RendezVousDuJour;
import ma.dental_ops.service.api.FileAttenteService;
import ma.dental_ops.ui.controller.FileAttenteController;

import ma.dental_ops.ui.view.charte.Charte;
import ma.dental_ops.ui.view.charte.IconeCharte;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

public class FileAttenteView extends JPanel {
    private static final DateTimeFormatter HEURE = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final FileAttenteController controller;
    private final DefaultTableModel rdvModel = model("ID RDV", "Patient", "Heure", "Statut");
    private final DefaultTableModel queueModel = model("Position", "ID RDV", "Patient", "Heure d'arrivée");
    private final JTable rdvTable = new JTable(rdvModel);
    private final JTable queueTable = new JTable(queueModel);
    private final JButton arrive = Charte.boutonPrincipal("Enregistrer l'arrivée", IconeCharte.Type.PLUS);
    private final JButton absent = Charte.boutonSecondaire("Absent", IconeCharte.Type.UTILISATEUR);
    private final JButton enCours = Charte.boutonSecondaire("Passer en cours", IconeCharte.Type.FLECHE_DROITE);
    private final JButton refresh = Charte.boutonSecondaire("Actualiser", IconeCharte.Type.HORLOGE);

    /** Patients affichés dans la file d'attente. */
    private List<PatientEnAttente> file = List.of();

    public FileAttenteView(FileAttenteService service) {
        this(service, null);
    }

    /** @param demarrer reçoit le patient choisi dans la file (médecin) ; null : bouton masqué */
    public FileAttenteView(FileAttenteService service, Consumer<PatientEnAttente> demarrer) {
        super(new BorderLayout());
        this.controller = new FileAttenteController(service);
        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT));
        controls.add(arrive);
        controls.add(absent);
        controls.add(enCours);
        if (demarrer != null) {
            JButton consultation = Charte.boutonPrincipal("Démarrer la consultation", IconeCharte.Type.DENT);
            consultation.addActionListener(e -> {
                Long id = idSelectionne(queueTable, 1);
                file.stream().filter(p -> id != null && p.rendezVousId() == id).findFirst().ifPresent(demarrer);
            });
            controls.add(consultation);
        }
        controls.add(refresh);
        arrive.addActionListener(e -> agir(rdvTable, 0, controller::enregistrerArrivee));
        absent.addActionListener(e -> agir(rdvTable, 0, controller::marquerAbsent));
        enCours.addActionListener(e -> agir(queueTable, 1, controller::passerEnCours));
        refresh.addActionListener(e -> actualiser(() -> {}));

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Rendez-vous du jour", new JScrollPane(rdvTable));
        tabs.addTab("File d'attente", new JScrollPane(queueTable));
        setBackground(Charte.FOND);
        controls.setOpaque(false);
        Charte.styliserTable(rdvTable, 30);
        Charte.styliserTable(queueTable, 30);
        JPanel haut = new JPanel(new BorderLayout());
        haut.setOpaque(false);
        haut.add(Charte.enTete(IconeCharte.Type.HORLOGE, "File d’attente",
                "Arrivées et rendez-vous du jour"), BorderLayout.NORTH);
        haut.add(controls, BorderLayout.CENTER);
        add(haut, BorderLayout.NORTH);
        add(tabs, BorderLayout.CENTER);
        actualiser(() -> {});
    }

    private static DefaultTableModel model(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
    }

    private void agir(JTable table, int colonneId, BiConsumer<Long, LocalDate> operation) {
        Long id = idSelectionne(table, colonneId);
        if (id == null) return;
        LocalDate jour = LocalDate.now();
        actualiser(() -> operation.accept(id, jour));
    }

    private Long idSelectionne(JTable table, int colonneId) {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Sélectionnez un rendez-vous dans la liste correspondante.");
            return null;
        }
        return ((Number) table.getModel().getValueAt(table.convertRowIndexToModel(row), colonneId)).longValue();
    }

    private void actualiser(Runnable action) {
        LocalDate jour = LocalDate.now();
        activerCommandes(false);
        new SwingWorker<ListesDuJour, Void>() {
            @Override protected ListesDuJour doInBackground() {
                action.run();
                return new ListesDuJour(controller.getRendezVousDuJour(jour), controller.getFileAttente(jour));
            }

            @Override protected void done() {
                try {
                    afficher(get());
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException ex) {
                    JOptionPane.showMessageDialog(FileAttenteView.this, ex.getCause().getMessage(),
                            "Erreur", JOptionPane.ERROR_MESSAGE);
                } finally {
                    activerCommandes(true);
                }
            }
        }.execute();
    }

    private void afficher(ListesDuJour listes) {
        rdvModel.setRowCount(0);
        for (RendezVousDuJour rdv : listes.rendezVous()) {
            rdvModel.addRow(new Object[]{rdv.rendezVousId(), rdv.prenom() + " " + rdv.nom(), rdv.heure(), rdv.statut()});
        }
        queueModel.setRowCount(0);
        file = listes.file();
        int position = 1;
        for (PatientEnAttente patient : listes.file()) {
            queueModel.addRow(new Object[]{position++, patient.rendezVousId(), patient.prenom() + " " + patient.nom(),
                    patient.heureArrivee() == null ? "-" : patient.heureArrivee().format(HEURE)});
        }
    }

    private void activerCommandes(boolean active) {
        arrive.setEnabled(active);
        absent.setEnabled(active);
        enCours.setEnabled(active);
        refresh.setEnabled(active);
    }

    private record ListesDuJour(List<RendezVousDuJour> rendezVous, List<PatientEnAttente> file) {}
}
