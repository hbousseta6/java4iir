package ma.dental_ops.ui.view;

import ma.dental_ops.common.enums.Droit;
import ma.dental_ops.common.security.Session;
import ma.dental_ops.domain.Utilisateur;
import ma.dental_ops.dto.DossierMedecinDTO;
import ma.dental_ops.dto.PatientSecretariatDTO;
import ma.dental_ops.dto.ResponseDTO;
import ma.dental_ops.dto.SituationFinanciereDTO;
import ma.dental_ops.ui.controller.CaisseController;
import ma.dental_ops.ui.controller.PatientController;
import ma.dental_ops.ui.view.charte.Charte;
import ma.dental_ops.ui.view.charte.IconeCharte;

import javax.swing.*;
import java.awt.*;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

public class PatientListView extends JFrame {
    private static final int PAGE_SIZE = 25;
    private final PatientController controller;
    private final CaisseController caisseController;
    private final JTextField recherche = Charte.champ(new JTextField(24));
    private final JLabel pagination = new JLabel(" ");
    private final PatientTableModel model = new PatientTableModel();
    /** Composants désactivés pendant un appel au service (SwingWorker). */
    private final List<JComponent> actionsActives = new ArrayList<>();
    private boolean occupe;
    private final JTable table = new JTable(model);
    private final JButton precedent = Charte.boutonSecondaire("", IconeCharte.Type.CHEVRON_GAUCHE);
    private final JButton suivant = Charte.boutonSecondaire("", IconeCharte.Type.CHEVRON_DROITE);
    private int page;
    private int totalPages;

    public PatientListView(PatientController controller) {
        this(controller, null);
    }

    public PatientListView(PatientController controller, CaisseController caisseController) {
        this.controller = controller;
        this.caisseController = caisseController;
        setTitle("DentalSoft - Patients");
        setSize(1140, 660);
        setMinimumSize(new Dimension(1100, 520));
        setLocationRelativeTo(null);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        construire();
        chargerPage();
    }

    private void construire() {
        JButton btnNouveau = Charte.boutonPrincipal("Nouveau patient", IconeCharte.Type.PLUS);
        btnNouveau.addActionListener(e -> creerPatient());
        JPanel zone = ElementsVue.zoneTravail(Charte.enTete(IconeCharte.Type.UTILISATEURS, "Patients",
                "Recherche, création, modification et archivage des patients", btnNouveau));

        // --- Zone de recherche ---
        JPanel filtres = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        filtres.setOpaque(false);
        JButton chercher = Charte.boutonSecondaire("Rechercher", null);
        filtres.add(Charte.libelle("Nom, téléphone ou n° dossier"));
        filtres.add(recherche);
        filtres.add(chercher);
        chercher.addActionListener(e -> { page = 0; chargerPage(); });
        recherche.addActionListener(e -> { page = 0; chargerPage(); });

        // --- Tableau ---
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        JComponent liste = ElementsVue.tableau(table);
        ElementsVue.badgeStatut(table, 5);
        ElementsVue.largeurs(table, 60, 180, 180, 150, 260, 110);
        JPanel centre = new JPanel(new BorderLayout(0, 12));
        centre.setOpaque(false);
        centre.add(filtres, BorderLayout.NORTH);
        centre.add(liste, BorderLayout.CENTER);
        zone.add(centre, BorderLayout.CENTER);

        // --- Actions (T13 / US-02 / US-03) ---
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actions.setOpaque(false);
        JButton btnModifier = Charte.boutonSecondaire("Modifier", null);
        JButton btnArchiver = Charte.boutonSecondaire("Archiver / Désarchiver", null);
        btnModifier.addActionListener(e -> modifierPatient());
        btnArchiver.addActionListener(e -> archiverPatient());
        actions.add(btnModifier);
        actions.add(btnArchiver);
        actionsActives.addAll(List.of(btnNouveau, chercher, btnModifier, btnArchiver, recherche, table));
        // Le dossier médical est réservé au médecin (§1.4)
        if (Session.getInstance().peut(Droit.GERER_DOSSIER_MEDICAL)) {
            JButton btnDossier = Charte.boutonSecondaire("Ouvrir le dossier", null);
            btnDossier.addActionListener(e -> ouvrirDossier());
            actions.add(btnDossier);
        }
        // Caisse : situation financière (secrétaire et médecin, en lecture)
        if (caisseController != null && Session.getInstance().peut(Droit.CONSULTER_FINANCES)) {
            JButton btnFinances = Charte.boutonSecondaire("Situation financière", null);
            btnFinances.addActionListener(e -> ouvrirSituationFinanciere());
            actions.add(btnFinances);
        }

        // --- Navigation ---
        JPanel navigation = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        navigation.setOpaque(false);
        pagination.setFont(Charte.TEXTE_NORMAL);
        pagination.setForeground(Charte.TEXTE_SECONDAIRE);
        precedent.setToolTipText("Page précédente");
        suivant.setToolTipText("Page suivante");
        precedent.setDisabledIcon(new IconeCharte(IconeCharte.Type.CHEVRON_GAUCHE, 16, Charte.BORDURE));
        suivant.setDisabledIcon(new IconeCharte(IconeCharte.Type.CHEVRON_DROITE, 16, Charte.BORDURE));
        navigation.add(precedent);
        navigation.add(pagination);
        navigation.add(suivant);
        precedent.addActionListener(e -> { if (page > 0) { page--; chargerPage(); } });
        suivant.addActionListener(e -> { if (page + 1 < totalPages) { page++; chargerPage(); } });

        JPanel bas = new JPanel(new BorderLayout());
        bas.setOpaque(false);
        bas.add(actions, BorderLayout.WEST);
        bas.add(navigation, BorderLayout.EAST);
        zone.add(bas, BorderLayout.SOUTH);
        setContentPane(zone);
    }

    /** Lance une recherche depuis la barre supérieure du menu principal (E-01). */
    public void rechercher(String texte) {
        recherche.setText(texte == null ? "" : texte.trim());
        page = 0;
        chargerPage();
    }

    private void chargerPage() {
        String texte = recherche.getText();
        int pageDemandee = page;
        executer(() -> controller.rechercher(texte, pageDemandee, PAGE_SIZE), result -> {
            model.remplacer(result.items());
            totalPages = result.totalPages();
            pagination.setText(result.totalItems() + " patient(s) · page " + (totalPages == 0 ? 0 : page + 1) + " / " + totalPages);
        });
    }

    /**
     * T06 : appel au service hors de l'EDT ; la fenêtre ne se bloque pas et les boutons
     * sont désactivés pendant l'appel (pas de double clic).
     */
    private <T> void executer(Callable<T> action, Consumer<T> resultat) {
        if (occupe) return;
        occupe = true;
        actionsActives.forEach(c -> c.setEnabled(false));
        precedent.setEnabled(false);
        suivant.setEnabled(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        new SwingWorker<T, Void>() {
            @Override protected T doInBackground() throws Exception { return action.call(); }
            @Override protected void done() {
                occupe = false;
                actionsActives.forEach(c -> c.setEnabled(true));
                precedent.setEnabled(page > 0);
                suivant.setEnabled(page + 1 < totalPages);
                setCursor(Cursor.getDefaultCursor());
                try {
                    resultat.accept(get());
                    precedent.setEnabled(page > 0);
                    suivant.setEnabled(page + 1 < totalPages);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException ex) {
                    erreur(ex.getCause() instanceof RuntimeException r ? r : new RuntimeException(ex.getCause()));
                }
            }
        }.execute();
    }

    // --- US-02 : création du patient et de son dossier médical ---
    private void creerPatient() {
        try {
            List<Utilisateur> medecins = controller.listerMedecins();
            Utilisateur connecte = Session.getInstance().getUtilisateurConnecte();
            Long parDefaut = connecte == null ? null : connecte.getIdUtilisateur();
            PatientFormDialog dialog = new PatientFormDialog(this, medecins, parDefaut);
            dialog.setVisible(true);
            if (!dialog.estValide()) return;

            var demande = dialog.getDemande();
            executer(() -> controller.creer(demande), reponse -> {
                if (!afficher(reponse)) return;
                recherche.setText(reponse.data().getNom());
                page = 0;
                chargerPage();
            });
        } catch (RuntimeException ex) {
            erreur(ex);
        }
    }

    // --- T13 : modification ---
    private void modifierPatient() {
        Long id = idSelectionne();
        if (id == null) return;
        try {
            PatientSecretariatDTO patient = controller.getPatient(id);
            if (patient.isArchive()) {
                JOptionPane.showMessageDialog(this, "Ce patient est archivé. Désarchivez-le avant de le modifier.");
                return;
            }
            PatientFormDialog dialog = new PatientFormDialog(this, patient);
            dialog.setVisible(true);
            if (!dialog.estValide()) return;

            var demande = dialog.getDemande();
            executer(() -> controller.modifier(demande), reponse -> {
                if (afficher(reponse)) chargerPage();
            });
        } catch (RuntimeException ex) {
            erreur(ex);
        }
    }

    // --- US-03 : archivage ---
    private void archiverPatient() {
        Long id = idSelectionne();
        if (id == null) return;
        try {
            PatientSecretariatDTO patient = controller.getPatient(id);
            boolean archiver = !patient.isArchive();
            String question = (archiver ? "Archiver" : "Désarchiver") + " le patient "
                    + patient.getPrenom() + " " + patient.getNom() + " ?";
            if (JOptionPane.showConfirmDialog(this, question, "Confirmation",
                    JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
                return;
            }
            executer(() -> controller.archiver(id, archiver), reponse -> {
                if (afficher(reponse)) chargerPage();
            });
        } catch (RuntimeException ex) {
            erreur(ex);
        }
    }

    private void ouvrirDossier() {
        Long id = idSelectionne();
        if (id == null) return;
        try {
            DossierMedecinDTO d = controller.getDossier(id);
            DateTimeFormatter format = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
            String texte = "Patient : " + d.getPrenom() + " " + d.getNom()
                    + "\nDossier n° : " + d.getDossierId()
                    + "\nCréé le : " + (d.getDateCreationDossier() == null ? "-" : d.getDateCreationDossier().format(format))
                    + "\nMédecin référent (id) : " + d.getMedecinReferentId();
            JOptionPane.showMessageDialog(this, texte, "Dossier médical", JOptionPane.INFORMATION_MESSAGE);
        } catch (RuntimeException ex) {
            erreur(ex);
        }
    }

    private void ouvrirSituationFinanciere() {
        Long id = idSelectionne();
        if (id == null) return;
        try {
            ResponseDTO<SituationFinanciereDTO> reponse = caisseController.situationFinanciere(id);
            if (!reponse.succes()) {
                afficher(reponse);
                return;
            }
            String patient = reponse.data().getPrenom() + " " + reponse.data().getNom();
            new SituationFinanciereView(this, patient, () -> caisseController.situationFinanciere(id))
                    .setVisible(true);
        } catch (RuntimeException ex) {
            erreur(ex);
        }
    }

    private Long idSelectionne() {
        int row = table.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(this, "Veuillez sélectionner un patient.");
            return null;
        }
        return model.getPatient(table.convertRowIndexToModel(row)).getId();
    }

    /** Affiche le message de la réponse du service ; renvoie true en cas de succès. */
    private boolean afficher(ResponseDTO<?> reponse) {
        JOptionPane.showMessageDialog(this, reponse.message(),
                reponse.succes() ? "Succès" : "Échec",
                reponse.succes() ? JOptionPane.INFORMATION_MESSAGE : JOptionPane.ERROR_MESSAGE);
        return reponse.succes();
    }

    private void erreur(RuntimeException ex) {
        String message = ex.getMessage();
        if (ex.getCause() != null && ex.getCause().getMessage() != null) {
            message += "\n" + ex.getCause().getMessage();
        }
        JOptionPane.showMessageDialog(this, message, "Erreur", JOptionPane.ERROR_MESSAGE);
    }
}
