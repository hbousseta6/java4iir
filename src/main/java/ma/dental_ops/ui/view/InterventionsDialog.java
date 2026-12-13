package ma.dental_ops.ui.view;

import ma.dental_ops.domain.Acte;
import ma.dental_ops.domain.Intervention;
import ma.dental_ops.ui.controller.InterventionController;
import ma.dental_ops.ui.view.charte.BoutonCharte;
import ma.dental_ops.ui.view.charte.CartePanel;
import ma.dental_ops.ui.view.charte.Charte;
import ma.dental_ops.ui.view.charte.IconeCharte;

import javax.swing.*;
import javax.swing.table.AbstractTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

/**
 * US-09 (E-05) : interventions d'une consultation. Tableau acte / dent ou zone / quantité /
 * prix appliqué / montant, total en MAD, et odontogramme FDI illustratif pour choisir la dent.
 * En lecture seule quand la consultation est validée.
 */
public class InterventionsDialog extends JDialog {

    private static final String[] ZONES = {"", "Bouche entière", "Maxillaire", "Mandibule",
            "Secteur 1", "Secteur 2", "Secteur 3", "Secteur 4", "Secteur antérieur"};

    private final InterventionController controller;
    private final Long consultationId;
    private final boolean modifiable;

    private final JComboBox<Acte> cmbActe = Charte.liste(new JComboBox<>());
    private final JTextField txtQuantite = Charte.champ(new JTextField("1", 4));
    private final JTextField txtDent = Charte.champ(new JTextField(4));
    private final JComboBox<String> cmbZone = Charte.liste(new JComboBox<>(ZONES));
    private final JLabel lblTotal = new JLabel();
    private final ModeleInterventions modele = new ModeleInterventions();
    private final JTable table = new JTable(modele);
    private final List<JComponent> saisie = new ArrayList<>();

    public InterventionsDialog(Window parent, InterventionController controller,
                               Long consultationId, boolean modifiable) {
        super(parent, "Interventions de la consultation " + consultationId, ModalityType.APPLICATION_MODAL);
        this.controller = controller;
        this.consultationId = consultationId;
        this.modifiable = modifiable;
        construire();
        Charte.tailleInitiale(this, 1000, 760);
        setLocationRelativeTo(parent);
        if (modifiable) {
            executer(controller::actesActifs, actes -> actes.forEach(cmbActe::addItem));
        }
        recharger();
    }

    private void construire() {
        Charte.fenetre(this);
        setLayout(new BorderLayout());
        add(Charte.enTete(IconeCharte.Type.CRAYON, "Interventions",
                modifiable ? "Consultation n° " + consultationId + " — en cours"
                        : "Consultation n° " + consultationId + " — validée (lecture seule)"), BorderLayout.NORTH);

        cmbActe.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof Acte a) {
                    setText(a.getLibelle() + " — " + Charte.montant(a.getPrix()));
                }
                return this;
            }
        });
        txtDent.setToolTipText("Numéro FDI (ex. 36), ou cliquez sur une dent ci-dessous");
        cmbZone.addActionListener(e -> {
            if (cmbZone.getSelectedIndex() > 0) txtDent.setText("");
        });

        JPanel champs = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
        champs.setOpaque(false);
        champs.add(Charte.libelle("Acte"));
        champs.add(cmbActe);
        champs.add(Charte.libelle("Quantité"));
        champs.add(txtQuantite);
        champs.add(Charte.libelle("Dent"));
        champs.add(txtDent);
        champs.add(Charte.libelle("ou zone"));
        champs.add(cmbZone);

        BoutonCharte btnAjouter = Charte.boutonPrincipal("Ajouter un acte", IconeCharte.Type.PLUS);
        btnAjouter.addActionListener(e -> ajouter());
        JPanel ligneBouton = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        ligneBouton.setOpaque(false);
        ligneBouton.add(btnAjouter);

        CartePanel carteSaisie = Charte.carte(16);
        carteSaisie.setLayout(new BorderLayout(0, 8));
        carteSaisie.add(champs, BorderLayout.NORTH);
        carteSaisie.add(odontogramme(), BorderLayout.CENTER);
        carteSaisie.add(ligneBouton, BorderLayout.SOUTH);
        saisie.addAll(List.of(cmbActe, txtQuantite, txtDent, cmbZone, btnAjouter));

        Charte.styliserTable(table, 36);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        lblTotal.setFont(Charte.TITRE_CARTE);
        lblTotal.setForeground(Charte.PETROLE);

        BoutonCharte btnRetirer = Charte.boutonDanger("Retirer", IconeCharte.Type.CORBEILLE);
        btnRetirer.addActionListener(e -> retirer());
        BoutonCharte btnFermer = Charte.boutonSecondaire("Fermer", null);
        btnFermer.addActionListener(e -> dispose());
        saisie.add(btnRetirer);

        JPanel bas = new JPanel(new BorderLayout());
        bas.setOpaque(false);
        bas.add(lblTotal, BorderLayout.WEST);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actions.setOpaque(false);
        actions.add(btnRetirer);
        actions.add(btnFermer);
        bas.add(actions, BorderLayout.EAST);

        CartePanel carteListe = Charte.carte(16);
        carteListe.setLayout(new BorderLayout(0, 10));
        carteListe.add(Charte.defilement(table), BorderLayout.CENTER);
        carteListe.add(bas, BorderLayout.SOUTH);

        JPanel contenu = new JPanel(new BorderLayout(0, 14));
        contenu.setOpaque(false);
        contenu.setBorder(BorderFactory.createEmptyBorder(0, 24, 20, 24));
        if (modifiable) {
            contenu.add(carteSaisie, BorderLayout.NORTH);
        } else {
            btnRetirer.setVisible(false);
        }
        contenu.add(carteListe, BorderLayout.CENTER);
        add(contenu, BorderLayout.CENTER);
    }

    /** Odontogramme FDI : arcade du haut 18→11 | 21→28, arcade du bas 48→41 | 31→38. */
    private JPanel odontogramme() {
        JPanel grille = new JPanel(new GridLayout(2, 17, 3, 3));
        grille.setOpaque(false);
        int[][] arcades = {{18, 17, 16, 15, 14, 13, 12, 11, 0, 21, 22, 23, 24, 25, 26, 27, 28},
                {48, 47, 46, 45, 44, 43, 42, 41, 0, 31, 32, 33, 34, 35, 36, 37, 38}};
        for (int[] arcade : arcades) {
            for (int dent : arcade) {
                if (dent == 0) {
                    grille.add(new JLabel("|", SwingConstants.CENTER));
                    continue;
                }
                JButton b = new JButton(String.valueOf(dent));
                b.setMargin(new Insets(2, 2, 2, 2));
                b.setFont(Charte.PETIT);
                b.setFocusable(false);
                b.setToolTipText("Dent " + dent);
                b.addActionListener(e -> {
                    txtDent.setText(String.valueOf(dent));
                    cmbZone.setSelectedIndex(0);
                });
                grille.add(b);
                saisie.add(b);
            }
        }
        JPanel panel = new JPanel(new BorderLayout(0, 4));
        panel.setOpaque(false);
        JLabel aide = Charte.libelle("Odontogramme (notation FDI) : cliquez sur une dent, "
                + "ou laissez dent et zone vides pour un acte global.");
        aide.setFont(Charte.PETIT);
        panel.add(aide, BorderLayout.NORTH);
        panel.add(grille, BorderLayout.CENTER);
        return panel;
    }

    private void ajouter() {
        Acte acte = (Acte) cmbActe.getSelectedItem();
        Integer quantite;
        Integer dent;
        try {
            quantite = Integer.parseInt(txtQuantite.getText().trim());
            String texteDent = txtDent.getText().trim();
            dent = texteDent.isEmpty() ? null : Integer.parseInt(texteDent);
        } catch (NumberFormatException e) {
            erreur(new IllegalArgumentException("La quantité et la dent doivent être des nombres."));
            return;
        }
        String zone = (String) cmbZone.getSelectedItem();
        Long acteId = acte == null ? null : acte.getId();
        executer(() -> controller.ajouter(consultationId, acteId, quantite, dent, zone), i -> {
            txtQuantite.setText("1");
            txtDent.setText("");
            cmbZone.setSelectedIndex(0);
            recharger();
        });
    }

    private void retirer() {
        int ligne = table.getSelectedRow();
        if (ligne < 0) {
            JOptionPane.showMessageDialog(this, "Sélectionnez une intervention.");
            return;
        }
        Intervention i = modele.get(ligne);
        if (JOptionPane.showConfirmDialog(this, "Retirer « " + i.getLibelleActe() + " » ?",
                "Confirmation", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        executer(() -> {
            controller.supprimer(i.getId());
            return null;
        }, r -> recharger());
    }

    private void recharger() {
        executer(() -> controller.lister(consultationId), liste -> {
            modele.remplacer(liste);
            BigDecimal total = liste.stream().map(Intervention::getMontant)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            lblTotal.setText("Total de la consultation : " + Charte.montant(total));
        });
    }

    /** Appel au service hors de l'EDT (SwingWorker), saisie désactivée pendant l'appel. */
    private <T> void executer(Callable<T> action, Consumer<T> resultat) {
        saisie.forEach(c -> c.setEnabled(false));
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws Exception {
                return action.call();
            }

            @Override
            protected void done() {
                try {
                    resultat.accept(get());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    erreur(e.getCause());
                } finally {
                    saisie.forEach(c -> c.setEnabled(modifiable));
                }
            }
        }.execute();
    }

    private void erreur(Throwable e) {
        JOptionPane.showMessageDialog(this, e.getMessage(), "Interventions", JOptionPane.ERROR_MESSAGE);
    }

    private static final class ModeleInterventions extends AbstractTableModel {
        private static final String[] COLONNES = {"Acte", "Dent / zone", "Quantité", "Prix appliqué", "Montant"};
        private List<Intervention> lignes = List.of();

        void remplacer(List<Intervention> nouvelles) {
            lignes = List.copyOf(nouvelles);
            fireTableDataChanged();
        }

        Intervention get(int ligne) {
            return lignes.get(ligne);
        }

        @Override
        public int getRowCount() {
            return lignes.size();
        }

        @Override
        public int getColumnCount() {
            return COLONNES.length;
        }

        @Override
        public String getColumnName(int column) {
            return COLONNES[column];
        }

        @Override
        public Object getValueAt(int row, int column) {
            Intervention i = lignes.get(row);
            return switch (column) {
                case 0 -> i.getLibelleActe();
                case 1 -> i.getLocalisation();
                case 2 -> i.getQuantite();
                case 3 -> Charte.montant(i.getPrixApplique());
                default -> Charte.montant(i.getMontant());
            };
        }
    }
}
