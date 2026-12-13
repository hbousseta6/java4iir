package ma.dental_ops.ui.view;

import ma.dental_ops.domain.Medicament;
import ma.dental_ops.ui.controller.MedicamentController;
import ma.dental_ops.ui.view.charte.BoutonCharte;
import ma.dental_ops.ui.view.charte.CartePanel;
import ma.dental_ops.ui.view.charte.Charte;
import ma.dental_ops.ui.view.charte.IconeCharte;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

/** US-10 : gestion de la liste des médicaments (médecin). Un médicament inactif n'est plus prescriptible. */
public class MedicamentView extends JFrame {

    private final MedicamentController controller;

    private final JTextField txtNom = Charte.champ(new JTextField(20));
    private final JTextField txtDosage = Charte.champ(new JTextField(20));
    private final JTextField txtForme = Charte.champ(new JTextField(20));
    private final JTextField txtStock = Charte.champ(new JTextField("0", 20));
    private final JTextField txtDescription = Charte.champ(new JTextField(20));
    private final JCheckBox chkActif = new JCheckBox("Médicament actif (prescriptible)", true);

    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"ID", "Nom", "Dosage", "Forme", "Stock", "Statut"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(model);
    private List<Medicament> medicaments = List.of();
    private Long selectedId;

    public MedicamentView(MedicamentController controller) {
        this.controller = controller;
        setTitle("DentalSoft - Médicaments");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        Charte.tailleInitiale(this, 1000, 760);
        construire();
        charger();
    }

    private void construire() {
        Charte.fenetre(this);
        setLayout(new BorderLayout());
        add(Charte.enTete(IconeCharte.Type.LIVRE, "Médicaments",
                "Liste des médicaments proposés dans les ordonnances"), BorderLayout.NORTH);

        JPanel champs = new JPanel(new GridBagLayout());
        champs.setOpaque(false);
        ajouterChamp(champs, 0, 0, "Nom", txtNom);
        ajouterChamp(champs, 1, 0, "Dosage", txtDosage);
        ajouterChamp(champs, 0, 1, "Forme", txtForme);
        ajouterChamp(champs, 1, 1, "Stock", txtStock);
        ajouterChamp(champs, 0, 2, "Description", txtDescription);
        chkActif.setOpaque(false);
        chkActif.setFont(Charte.TEXTE_NORMAL);
        chkActif.setForeground(Charte.TEXTE);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 3;
        gbc.gridy = 2;
        gbc.anchor = GridBagConstraints.WEST;
        champs.add(chkActif, gbc);

        BoutonCharte btnAjouter = Charte.boutonPrincipal("Ajouter", IconeCharte.Type.PLUS);
        BoutonCharte btnModifier = Charte.boutonSecondaire("Modifier", IconeCharte.Type.CRAYON);
        BoutonCharte btnVider = Charte.boutonSecondaire("Vider", null);
        btnAjouter.addActionListener(e -> enregistrer(true));
        btnModifier.addActionListener(e -> enregistrer(false));
        btnVider.addActionListener(e -> vider());
        JPanel boutons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        boutons.setOpaque(false);
        boutons.add(btnVider);
        boutons.add(btnModifier);
        boutons.add(btnAjouter);

        CartePanel carteFormulaire = Charte.carte(20);
        carteFormulaire.setLayout(new BorderLayout(0, 12));
        carteFormulaire.add(titre("Médicament"), BorderLayout.NORTH);
        carteFormulaire.add(champs, BorderLayout.CENTER);
        carteFormulaire.add(boutons, BorderLayout.SOUTH);

        Charte.styliserTable(table, 40);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) remplir();
        });
        CartePanel carteListe = Charte.carte(20);
        carteListe.setLayout(new BorderLayout(0, 12));
        carteListe.add(titre("Liste des médicaments"), BorderLayout.NORTH);
        carteListe.add(Charte.defilement(table), BorderLayout.CENTER);

        JPanel contenu = new JPanel(new BorderLayout(0, 16));
        contenu.setOpaque(false);
        contenu.setBorder(BorderFactory.createEmptyBorder(0, 28, 24, 28));
        contenu.add(carteFormulaire, BorderLayout.NORTH);
        contenu.add(carteListe, BorderLayout.CENTER);
        add(contenu, BorderLayout.CENTER);
    }

    private static void ajouterChamp(JPanel panel, int colonne, int ligne, String libelle, JComponent champ) {
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 8, 6, 8);
        gbc.gridy = ligne;
        gbc.gridx = colonne * 2;
        gbc.anchor = GridBagConstraints.WEST;
        panel.add(Charte.libelle(libelle), gbc);
        gbc.gridx = colonne * 2 + 1;
        gbc.weightx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        panel.add(champ, gbc);
    }

    private static JLabel titre(String texte) {
        JLabel titre = new JLabel(texte);
        titre.setFont(Charte.TITRE_CARTE);
        titre.setForeground(Charte.PETROLE);
        return titre;
    }

    private void enregistrer(boolean nouveau) {
        try {
            if (!nouveau && selectedId == null) {
                JOptionPane.showMessageDialog(this, "Sélectionnez un médicament à modifier.");
                return;
            }
            String stock = txtStock.getText().trim();
            Medicament m = Medicament.builder()
                    .id(nouveau ? null : selectedId)
                    .nom(txtNom.getText().trim())
                    .dosage(vide(txtDosage.getText()))
                    .forme(vide(txtForme.getText()))
                    .description(vide(txtDescription.getText()))
                    .stock(stock.isEmpty() ? 0 : Integer.parseInt(stock))
                    .actif(chkActif.isSelected())
                    .build();
            if (nouveau) {
                controller.ajouter(m);
            } else {
                controller.modifier(m);
            }
            JOptionPane.showMessageDialog(this, nouveau ? "Médicament ajouté." : "Médicament modifié.");
            vider();
            charger();
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "Le stock doit être un nombre entier.",
                    "Erreur", JOptionPane.ERROR_MESSAGE);
        } catch (RuntimeException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Erreur", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void charger() {
        try {
            medicaments = controller.afficherMedicaments();
            model.setRowCount(0);
            for (Medicament m : medicaments) {
                model.addRow(new Object[]{m.getId(), m.getNom(), m.getDosage(), m.getForme(), m.getStock(),
                        Boolean.FALSE.equals(m.getActif()) ? "Inactif" : "Actif"});
            }
        } catch (RuntimeException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Erreur", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void remplir() {
        int ligne = table.getSelectedRow();
        if (ligne < 0) return;
        Medicament m = medicaments.get(ligne);
        selectedId = m.getId();
        txtNom.setText(m.getNom());
        txtDosage.setText(m.getDosage() == null ? "" : m.getDosage());
        txtForme.setText(m.getForme() == null ? "" : m.getForme());
        txtStock.setText(String.valueOf(m.getStock() == null ? 0 : m.getStock()));
        txtDescription.setText(m.getDescription() == null ? "" : m.getDescription());
        chkActif.setSelected(!Boolean.FALSE.equals(m.getActif()));
    }

    private void vider() {
        selectedId = null;
        txtNom.setText("");
        txtDosage.setText("");
        txtForme.setText("");
        txtStock.setText("0");
        txtDescription.setText("");
        chkActif.setSelected(true);
        table.clearSelection();
    }

    private static String vide(String texte) {
        return texte == null || texte.isBlank() ? null : texte.trim();
    }
}
