package ma.dental_ops.ui.view;

import ma.dental_ops.domain.AntecedentMedical;
import ma.dental_ops.dto.PatientSecretariatDTO;
import ma.dental_ops.ui.controller.AntecedentController;
import ma.dental_ops.ui.view.charte.Charte;
import ma.dental_ops.ui.view.charte.IconeCharte;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

/** US-07 : saisie et consultation des antécédents médicaux d'un patient. */
public class AntecedentView extends JFrame {

    private static final DateTimeFormatter FORMAT_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final String[] TYPES = {"Médical", "Chirurgical", "Familial", "Dentaire", "Allergie", "Autre"};

    private final AntecedentController controller;
    /** Patient imposé par la page du patient ; null : choix dans la liste. */
    private final PatientSecretariatDTO patientFixe;

    private final JComboBox<PatientItem> patientCombo = Charte.liste(new JComboBox<>());
    private final JComboBox<String> typeCombo = Charte.liste(new JComboBox<>(TYPES));
    private final JTextField descriptionField = Charte.champ(new JTextField(24));
    private final JTextField dateDebutField = Charte.champ(new JTextField(10));
    private final JTextArea observationsArea = new JTextArea(3, 24);

    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"Type", "Description", "Depuis le", "Observations", "Enregistré le"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(model);
    private final List<AntecedentMedical> lignes = new ArrayList<>();

    /** Antécédent en cours de modification (null : ajout). */
    private AntecedentMedical enEdition;
    private JButton btnEnregistrer;

    public AntecedentView(AntecedentController controller) {
        this(controller, null);
    }

    /** Onglet de la page du patient : sans en-tête ni choix du patient. */
    public AntecedentView(AntecedentController controller, PatientSecretariatDTO patientFixe) {
        this.controller = controller;
        this.patientFixe = patientFixe;

        setTitle("DentalSoft - Antécédents médicaux");
        setSize(1000, 680);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        Charte.fenetre(this);

        construireInterface();
        chargerPatients();
    }

    private void construireInterface() {
        setLayout(new BorderLayout());
        if (patientFixe == null) {
            add(Charte.enTete(IconeCharte.Type.UTILISATEURS, "Antécédents médicaux",
                    "Historique médical du patient, rattaché à son dossier"), BorderLayout.NORTH);
        }

        JPanel centre = new JPanel(new BorderLayout(0, 16));
        centre.setOpaque(false);
        centre.setBorder(patientFixe == null ? BorderFactory.createEmptyBorder(0, 28, 24, 28)
                : DossierPatientView.margeOnglet());
        centre.add(construireFormulaire(), BorderLayout.NORTH);
        centre.add(construireTable(), BorderLayout.CENTER);
        add(centre, BorderLayout.CENTER);

        patientCombo.addActionListener(e -> {
            viderFormulaire();
            chargerTable();
        });
    }

    private JComponent construireFormulaire() {
        JPanel carte = Charte.carte(20);
        carte.setLayout(new BorderLayout(0, 12));

        JPanel champs = new JPanel(new GridBagLayout());
        champs.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(4, 6, 4, 6);
        c.anchor = GridBagConstraints.WEST;
        c.fill = GridBagConstraints.HORIZONTAL;

        observationsArea.setLineWrap(true);
        observationsArea.setWrapStyleWord(true);
        observationsArea.setFont(Charte.TEXTE_NORMAL);
        observationsArea.setBorder(Charte.bordureChamp());
        dateDebutField.setToolTipText("Format JJ/MM/AAAA (facultatif)");

        if (patientFixe == null) {
            ajouterChamp(champs, c, 0, 0, "Patient", patientCombo);
            ajouterChamp(champs, c, 1, 0, "Type d'antécédent", typeCombo);
            ajouterChamp(champs, c, 0, 1, "Description *", descriptionField);
            ajouterChamp(champs, c, 1, 1, "Depuis le (JJ/MM/AAAA)", dateDebutField);
        } else {
            ajouterChamp(champs, c, 0, 0, "Type d'antécédent", typeCombo);
            ajouterChamp(champs, c, 1, 0, "Depuis le (JJ/MM/AAAA)", dateDebutField);
            c.gridx = 0;
            c.gridwidth = 2;
            c.gridy = 2;
            champs.add(Charte.libelle("Description *"), c);
            c.gridy = 3;
            champs.add(descriptionField, c);
        }
        c.gridx = 0;
        c.gridy = 4;
        c.gridwidth = 2;
        champs.add(Charte.libelle("Observations"), c);
        c.gridy = 5;
        champs.add(new JScrollPane(observationsArea), c);

        btnEnregistrer = Charte.boutonPrincipal("Ajouter", IconeCharte.Type.PLUS);
        JButton btnModifier = Charte.boutonSecondaire("Modifier la sélection", IconeCharte.Type.CRAYON);
        JButton btnSupprimer = Charte.boutonDanger("Supprimer", IconeCharte.Type.CORBEILLE);
        JButton btnVider = Charte.boutonSecondaire("Annuler", null);

        btnEnregistrer.addActionListener(e -> enregistrer());
        btnModifier.addActionListener(e -> editerSelection());
        btnSupprimer.addActionListener(e -> supprimer());
        btnVider.addActionListener(e -> viderFormulaire());

        JPanel boutons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        boutons.setOpaque(false);
        boutons.add(btnVider);
        boutons.add(btnSupprimer);
        boutons.add(btnModifier);
        boutons.add(btnEnregistrer);

        carte.add(champs, BorderLayout.CENTER);
        carte.add(boutons, BorderLayout.SOUTH);
        return carte;
    }

    private static void ajouterChamp(JPanel panneau, GridBagConstraints c, int colonne, int ligne,
                                     String libelle, JComponent champ) {
        c.gridwidth = 1;
        c.weightx = 1;
        c.gridx = colonne;
        c.gridy = ligne * 2;
        panneau.add(Charte.libelle(libelle), c);
        c.gridy = ligne * 2 + 1;
        panneau.add(champ, c);
    }

    private JComponent construireTable() {
        Charte.styliserTable(table, 34);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 2) {
                    editerSelection();
                }
            }
        });
        JPanel carte = Charte.carte(0);
        carte.setLayout(new BorderLayout());
        carte.add(Charte.defilement(table), BorderLayout.CENTER);
        return carte;
    }

    // ----- données -----

    private void chargerPatients() {
        try {
            for (PatientSecretariatDTO p : patientFixe == null ? controller.getPatients() : List.of(patientFixe)) {
                patientCombo.addItem(new PatientItem(p.getId(), p.getNom() + " " + p.getPrenom()));
            }
            chargerTable();
        } catch (RuntimeException e) {
            afficherErreur(e);
        }
    }

    private void chargerTable() {
        model.setRowCount(0);
        lignes.clear();
        Long patientId = patientSelectionne();
        if (patientId == null) {
            return;
        }
        try {
            for (AntecedentMedical a : controller.getAntecedents(patientId)) {
                lignes.add(a);
                model.addRow(new Object[]{
                        a.getTypeAntecedent(),
                        a.getDescription(),
                        a.getDateDebut() == null ? "" : a.getDateDebut().format(FORMAT_DATE),
                        a.getObservations() == null ? "" : a.getObservations(),
                        a.getDateEnregistrement() == null ? "" : a.getDateEnregistrement().toLocalDate().format(FORMAT_DATE)
                });
            }
        } catch (RuntimeException e) {
            afficherErreur(e);
        }
    }

    private void enregistrer() {
        Long patientId = patientSelectionne();
        if (patientId == null) {
            JOptionPane.showMessageDialog(this, "Sélectionnez un patient.");
            return;
        }
        LocalDate dateDebut;
        try {
            dateDebut = lireDate();
        } catch (DateTimeParseException e) {
            JOptionPane.showMessageDialog(this, "Date invalide. Utilisez le format JJ/MM/AAAA.",
                    "Date", JOptionPane.WARNING_MESSAGE);
            return;
        }

        AntecedentMedical saisie = AntecedentMedical.builder()
                .id(enEdition == null ? null : enEdition.getId())
                .typeAntecedent((String) typeCombo.getSelectedItem())
                .description(descriptionField.getText())
                .dateDebut(dateDebut)
                .observations(observationsArea.getText().isBlank() ? null : observationsArea.getText().trim())
                .build();
        try {
            if (enEdition == null) {
                controller.ajouter(patientId, saisie);
                JOptionPane.showMessageDialog(this, "Antécédent ajouté.");
            } else {
                controller.modifier(saisie);
                JOptionPane.showMessageDialog(this, "Antécédent modifié.");
            }
            viderFormulaire();
            chargerTable();
        } catch (RuntimeException e) {
            afficherErreur(e);
        }
    }

    private void editerSelection() {
        AntecedentMedical a = selection();
        if (a == null) {
            return;
        }
        enEdition = a;
        typeCombo.setSelectedItem(a.getTypeAntecedent());
        descriptionField.setText(a.getDescription());
        dateDebutField.setText(a.getDateDebut() == null ? "" : a.getDateDebut().format(FORMAT_DATE));
        observationsArea.setText(a.getObservations() == null ? "" : a.getObservations());
        btnEnregistrer.setText("Enregistrer");
    }

    private void supprimer() {
        AntecedentMedical a = selection();
        if (a == null) {
            return;
        }
        int choix = JOptionPane.showConfirmDialog(this,
                "Supprimer l'antécédent « " + a.getDescription() + " » ?",
                "Confirmation", JOptionPane.YES_NO_OPTION);
        if (choix != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            controller.supprimer(a.getId());
            viderFormulaire();
            chargerTable();
        } catch (RuntimeException e) {
            afficherErreur(e);
        }
    }

    private AntecedentMedical selection() {
        int ligne = table.getSelectedRow();
        if (ligne < 0) {
            JOptionPane.showMessageDialog(this, "Sélectionnez un antécédent dans la liste.");
            return null;
        }
        return lignes.get(table.convertRowIndexToModel(ligne));
    }

    private LocalDate lireDate() {
        String texte = dateDebutField.getText().trim();
        return texte.isEmpty() ? null : LocalDate.parse(texte, FORMAT_DATE);
    }

    private void viderFormulaire() {
        enEdition = null;
        typeCombo.setSelectedIndex(0);
        descriptionField.setText("");
        dateDebutField.setText("");
        observationsArea.setText("");
        if (btnEnregistrer != null) {
            btnEnregistrer.setText("Ajouter");
        }
        table.clearSelection();
    }

    private Long patientSelectionne() {
        PatientItem item = (PatientItem) patientCombo.getSelectedItem();
        return item == null ? null : item.id();
    }

    private void afficherErreur(Exception e) {
        JOptionPane.showMessageDialog(this, e.getMessage(), "Erreur", JOptionPane.ERROR_MESSAGE);
    }

    private record PatientItem(Long id, String libelle) {
        @Override
        public String toString() {
            return libelle;
        }
    }
}
