
package ma.dental_ops.ui.view;

import ma.dental_ops.common.enums.StatutOrdonnance;
import ma.dental_ops.domain.*;
import ma.dental_ops.ui.controller.OrdonnanceController;
import ma.dental_ops.ui.view.charte.BoutonCharte;
import ma.dental_ops.ui.view.charte.CartePanel;
import ma.dental_ops.ui.view.charte.Charte;
import ma.dental_ops.ui.view.charte.IconeCharte;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class OrdonnanceView extends JFrame {

    private final OrdonnanceController controller;

    private JTextField txtConsultation;
    private JTextField txtDate;
    private JTextArea txtInstructions;

    private JComboBox<Medicament> cmbMedicament;
    private JTextField txtPosologie;
    private JTextField txtDuree;
    private JTextField txtQuantite;

    private DefaultTableModel lignesModel;
    private DefaultTableModel ordonnancesModel;

    private final List<OrdonnanceMedicament> lignes = new ArrayList<>();

    /** Consultations du patient quand l'écran est un onglet de sa page ; null : tous les patients. */
    private final ConsultationsPatient consultationsPatient;

    public OrdonnanceView(OrdonnanceController controller) {
        this(controller, null);
    }

    /** Onglet de la page du patient : seulement ses documents, et ses consultations dans une liste. */
    OrdonnanceView(OrdonnanceController controller, ConsultationsPatient consultationsPatient) {
        this.controller = controller;
        this.consultationsPatient = consultationsPatient;

        setTitle("Gestion des ordonnances");
        setMinimumSize(new Dimension(900, 650));
        Charte.tailleInitiale(this, 1100, 860);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);

        initComponents();
        chargerMedicaments();
        if (consultationsPatient == null) {
            chargerOrdonnances(); // un onglet se charge à chaque affichage
        }
    }

    /** Relit les consultations du patient, puis la liste ; la saisie en cours est gardée. */
    void actualiser() {
        if (consultationsPatient != null) {
            try {
                consultationsPatient.recharger();
            } catch (RuntimeException e) {
                JOptionPane.showMessageDialog(this, "Erreur de chargement : " + e.getMessage());
                return;
            }
        }
        chargerOrdonnances();
    }

    private void initComponents() {
        Charte.fenetre(this);
        setLayout(new BorderLayout());

        if (consultationsPatient == null) {
            add(Charte.enTete(IconeCharte.Type.CRAYON, "Gestion des ordonnances",
                    "Prescriptions rattachées aux consultations"), BorderLayout.NORTH);
        }

        JPanel contenu = new JPanel(new BorderLayout(0, 16));
        contenu.setOpaque(false);
        contenu.setBorder(consultationsPatient == null ? BorderFactory.createEmptyBorder(0, 28, 24, 28)
                : DossierPatientView.margeOnglet());

        if (consultationsPatient == null) {
            contenu.add(creerFormulaire(), BorderLayout.NORTH);
            contenu.add(creerListeOrdonnances(), BorderLayout.CENTER);
            add(contenu, BorderLayout.CENTER);
        } else {
            // Page du patient : ses documents d'abord, puis le formulaire
            contenu.add(creerListeOrdonnances(), BorderLayout.CENTER);
            contenu.add(creerFormulaire(), BorderLayout.SOUTH);
            add(DossierPatientView.defilant(contenu), BorderLayout.CENTER);
        }
    }

    private JPanel creerFormulaire() {
        CartePanel panel = Charte.carte(20);
        panel.setLayout(new BorderLayout(0, 12));
        panel.add(titreCarte("Nouvelle ordonnance"), BorderLayout.NORTH);

        JPanel formulaire = new JPanel(new GridBagLayout());
        formulaire.setOpaque(false);

        txtConsultation = Charte.champ(new JTextField());
        txtDate = Charte.champ(new JTextField(LocalDate.now().toString()));
        txtInstructions = new JTextArea(2, 20);
        txtInstructions.setLineWrap(true);
        txtInstructions.setWrapStyleWord(true);
        txtInstructions.setFont(Charte.TEXTE_NORMAL);
        txtInstructions.setForeground(Charte.TEXTE);
        txtInstructions.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));

        cmbMedicament = Charte.liste(new JComboBox<>());

        txtPosologie = Charte.champ(new JTextField());
        txtDuree = Charte.champ(new JTextField());
        txtQuantite = Charte.champ(new JTextField(6));

        JScrollPane zoneInstructions = Charte.defilement(txtInstructions);
        zoneInstructions.setBorder(Charte.bordureChamp());

        if (consultationsPatient == null) {
            ajouterChamp(formulaire, 0, 0, "ID Consultation", txtConsultation);
        } else {
            ajouterChamp(formulaire, 0, 0, "Consultation", consultationsPatient.liste());
        }
        ajouterChamp(formulaire, 1, 0, "Date", txtDate);
        ajouterChamp(formulaire, 0, 1, "Instructions", zoneInstructions);
        ajouterChamp(formulaire, 1, 1, "Médicament", cmbMedicament);
        ajouterChamp(formulaire, 0, 2, "Posologie", txtPosologie);
        ajouterChamp(formulaire, 1, 2, "Durée", txtDuree);

        JPanel bas = new JPanel(new BorderLayout(0, 10));
        bas.setOpaque(false);

        JPanel quantitePanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        quantitePanel.setOpaque(false);
        quantitePanel.add(Charte.libelle("Quantité"));
        quantitePanel.add(txtQuantite);

        BoutonCharte btnAjouterLigne = Charte.boutonSecondaire("Ajouter médicament", IconeCharte.Type.PLUS);
        btnAjouterLigne.addActionListener(e -> ajouterLigne());

        quantitePanel.add(btnAjouterLigne);
        bas.add(quantitePanel, BorderLayout.NORTH);

        lignesModel = new DefaultTableModel(
                new String[]{"Médicament", "Posologie", "Durée", "Quantité"}, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        JTable tableLignes = new JTable(lignesModel);
        Charte.styliserTable(tableLignes, 36);
        JScrollPane zoneLignes = Charte.defilement(tableLignes);
        zoneLignes.setPreferredSize(new Dimension(0, 100));
        bas.add(zoneLignes, BorderLayout.CENTER);

        BoutonCharte btnEnregistrer = Charte.boutonPrincipal("Enregistrer ordonnance", null);
        btnEnregistrer.addActionListener(e -> enregistrerOrdonnance());

        BoutonCharte btnVider = Charte.boutonSecondaire("Vider", null);
        btnVider.addActionListener(e -> viderFormulaire());

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actions.setOpaque(false);
        actions.add(btnVider);
        actions.add(btnEnregistrer);

        bas.add(actions, BorderLayout.SOUTH);

        JPanel corps = new JPanel(new BorderLayout(0, 12));
        corps.setOpaque(false);
        corps.add(formulaire, BorderLayout.NORTH);
        corps.add(bas, BorderLayout.CENTER);
        panel.add(corps, BorderLayout.CENTER);

        return panel;
    }

    private JPanel creerListeOrdonnances() {
        CartePanel panel = Charte.carte(20);
        panel.setLayout(new BorderLayout(0, 12));
        panel.add(titreCarte("Liste des ordonnances"), BorderLayout.NORTH);

        ordonnancesModel = new DefaultTableModel(
                new String[]{"ID", "Consultation", "Date", "Instructions", "Statut", "Émise le"}, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        JTable table = new JTable(ordonnancesModel);
        Charte.styliserTable(table, 40);
        if (consultationsPatient != null) {
            table.setPreferredScrollableViewportSize(new Dimension(450, 130));
        }
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        BoutonCharte btnSupprimer = Charte.boutonDanger("Supprimer ordonnance", IconeCharte.Type.CORBEILLE);
        btnSupprimer.addActionListener(e -> supprimerOrdonnance(table));

        BoutonCharte btnActualiser = Charte.boutonSecondaire("Actualiser", null);
        btnActualiser.addActionListener(e -> actualiser());

        BoutonCharte btnEmettre = Charte.boutonPrincipal("Émettre", null);
        btnEmettre.addActionListener(e -> emettreOrdonnance(table));

        BoutonCharte btnImprimer = Charte.boutonSecondaire("Aperçu / Imprimer", IconeCharte.Type.DOCUMENT);
        btnImprimer.addActionListener(e -> imprimerOrdonnance(table));

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actions.setOpaque(false);
        actions.add(btnActualiser);
        actions.add(btnSupprimer);
        actions.add(btnImprimer);
        actions.add(btnEmettre);

        panel.add(Charte.defilement(table), BorderLayout.CENTER);
        panel.add(actions, BorderLayout.SOUTH);

        return panel;
    }

    private static void ajouterChamp(JPanel panel, int colonne, int ligne, String libelle, JComponent champ) {
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 8, 5, 8);
        gbc.gridy = ligne;
        gbc.gridx = colonne * 2;
        gbc.anchor = GridBagConstraints.WEST;
        panel.add(Charte.libelle(libelle), gbc);

        gbc.gridx = colonne * 2 + 1;
        gbc.weightx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        panel.add(champ, gbc);
    }

    private static JLabel titreCarte(String texte) {
        JLabel titre = new JLabel(texte);
        titre.setFont(Charte.TITRE_CARTE);
        titre.setForeground(Charte.PETROLE);
        return titre;
    }

    private void chargerMedicaments() {
        try {
            cmbMedicament.removeAllItems();

            for (Medicament medicament : controller.afficherMedicamentsDisponibles()) {
                cmbMedicament.addItem(medicament);
            }

            cmbMedicament.setRenderer(new DefaultListCellRenderer() {
                @Override
                public Component getListCellRendererComponent(
                        JList<?> list, Object value, int index,
                        boolean isSelected, boolean cellHasFocus) {

                    super.getListCellRendererComponent(
                            list, value, index, isSelected, cellHasFocus);

                    if (value instanceof Medicament) {
                        setText(value.toString());
                    }
                    return this;
                }
            });

        } catch (Exception e) {
            JOptionPane.showMessageDialog(this,
                    "Erreur de chargement des médicaments : " + e.getMessage());
        }
    }

    private void ajouterLigne() {
        try {
            Medicament medicament =
                    (Medicament) cmbMedicament.getSelectedItem();

            if (medicament == null) {
                throw new IllegalArgumentException("Sélectionnez un médicament");
            }

            String posologie = txtPosologie.getText().trim();
            String duree = txtDuree.getText().trim();
            int quantite = Integer.parseInt(txtQuantite.getText().trim());

            if (posologie.isEmpty() || quantite <= 0) {
                throw new IllegalArgumentException(
                        "Veuillez saisir une posologie et une quantité valide");
            }

            OrdonnanceMedicament ligne = OrdonnanceMedicament.builder()
                    .medicamentId(medicament.getId())
                    .posologie(posologie)
                    .duree(duree.isEmpty() ? null : duree)
                    .quantite(quantite)
                    .build();

            lignes.add(ligne);

            lignesModel.addRow(new Object[]{
                    medicament.toString(),
                    posologie,
                    duree,
                    quantite
            });

            txtPosologie.setText("");
            txtDuree.setText("");
            txtQuantite.setText("");

        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "Quantité invalide");
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, e.getMessage());
        }
    }

    private void enregistrerOrdonnance() {
        try {
            Long consultationId = consultationsPatient != null ? consultationsPatient.choisie()
                    : Long.valueOf(txtConsultation.getText().trim());

            LocalDate date = LocalDate.parse(txtDate.getText().trim());

            Ordonnance ordonnance = Ordonnance.builder()
                    .consultationId(consultationId)
                    .dateOrdonnance(date)
                    .instructions(txtInstructions.getText().trim())
                    .build();

            controller.creerOrdonnance(ordonnance, lignes);

            JOptionPane.showMessageDialog(this,
                    "Ordonnance enregistrée avec succès !");

            viderFormulaire();
            chargerOrdonnances();

        } catch (Exception e) {
            JOptionPane.showMessageDialog(this,
                    "Erreur : " + e.getMessage());
        }
    }

    private void chargerOrdonnances() {
        try {
            ordonnancesModel.setRowCount(0);

            for (Ordonnance ordonnance : controller.afficherOrdonnances()) {
                if (consultationsPatient != null && !consultationsPatient.contient(ordonnance.getConsultationId())) {
                    continue;
                }
                ordonnancesModel.addRow(new Object[]{
                        ordonnance.getId(),
                        ordonnance.getConsultationId(),
                        ordonnance.getDateOrdonnance(),
                        ordonnance.getInstructions(),
                        ordonnance.getStatut() == StatutOrdonnance.EMISE ? "Émise" : "Brouillon",
                        Charte.date(ordonnance.getDateEmission())
                });
            }

        } catch (Exception e) {
            JOptionPane.showMessageDialog(this,
                    "Erreur de chargement : " + e.getMessage());
        }
    }

    private void emettreOrdonnance(JTable table) {
        int selectedRow = table.getSelectedRow();

        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(this,
                    "Sélectionnez une ordonnance");
            return;
        }

        int confirmation = JOptionPane.showConfirmDialog(
                this,
                "Une fois émise, l'ordonnance ne pourra plus être modifiée ni supprimée. Continuer ?",
                "Émettre l'ordonnance",
                JOptionPane.YES_NO_OPTION
        );

        if (confirmation == JOptionPane.YES_OPTION) {
            try {
                Long id = Long.parseLong(
                        ordonnancesModel.getValueAt(selectedRow, 0).toString());

                controller.emettreOrdonnance(id);
                chargerOrdonnances();

                JOptionPane.showMessageDialog(this,
                        "Ordonnance émise");

            } catch (Exception e) {
                JOptionPane.showMessageDialog(this,
                        "Erreur : " + e.getMessage());
            }
        }
    }

    /** US-10 / CA-35 : aperçu puis impression ; rien n'est enregistré, une réimpression ne crée rien. */
    private void imprimerOrdonnance(JTable table) {
        int selectedRow = table.getSelectedRow();
        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(this, "Sélectionnez une ordonnance");
            return;
        }
        Long id = Long.parseLong(ordonnancesModel.getValueAt(selectedRow, 0).toString());
        if (!"Émise".equals(ordonnancesModel.getValueAt(selectedRow, 4))
                && JOptionPane.showConfirmDialog(this,
                "Cette ordonnance est encore un brouillon. Imprimer quand même un aperçu ?",
                "Ordonnance non émise", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            controller.preparerImpression(id).apercu(this);
        } catch (RuntimeException e) {
            JOptionPane.showMessageDialog(this, "Erreur : " + e.getMessage());
        }
    }

    private void supprimerOrdonnance(JTable table) {
        int selectedRow = table.getSelectedRow();

        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(this,
                    "Sélectionnez une ordonnance");
            return;
        }

        int confirmation = JOptionPane.showConfirmDialog(
                this,
                "Voulez-vous supprimer cette ordonnance ?",
                "Confirmation",
                JOptionPane.YES_NO_OPTION
        );

        if (confirmation == JOptionPane.YES_OPTION) {
            try {
                Long id = Long.parseLong(
                        ordonnancesModel.getValueAt(selectedRow, 0).toString());

                controller.supprimerOrdonnance(id);
                chargerOrdonnances();

                JOptionPane.showMessageDialog(this,
                        "Ordonnance supprimée avec succès");

            } catch (Exception e) {
                JOptionPane.showMessageDialog(this,
                        "Erreur : " + e.getMessage());
            }
        }
    }

    private void viderFormulaire() {
        txtConsultation.setText("");
        txtDate.setText(LocalDate.now().toString());
        txtInstructions.setText("");
        txtPosologie.setText("");
        txtDuree.setText("");
        txtQuantite.setText("");

        lignes.clear();
        lignesModel.setRowCount(0);
    }
}
