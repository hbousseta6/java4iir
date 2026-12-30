package ma.dental_ops.ui.view;

import ma.dental_ops.common.enums.StatutConsultation;
import ma.dental_ops.domain.AntecedentMedical;
import ma.dental_ops.domain.Consultation;
import ma.dental_ops.dto.DossierCompletDTO;
import ma.dental_ops.dto.DossierMedecinDTO;
import ma.dental_ops.ui.view.charte.Charte;
import ma.dental_ops.ui.view.charte.IconeCharte;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.format.DateTimeFormatter;

/** CA-12 : dossier médical complet en lecture seule (médecin) : antécédents et consultations avec leurs notes. */
class DossierDialog extends JDialog {
    private static final DateTimeFormatter FORMAT_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    DossierDialog(Window parent, DossierCompletDTO complet) {
        super(parent, "Dossier médical", ModalityType.APPLICATION_MODAL);
        DossierMedecinDTO d = complet.dossier();
        String creation = d.getDateCreationDossier() == null ? "-" : d.getDateCreationDossier().format(FORMAT_DATE);
        String medecin = complet.medecinReferent() == null ? "-" : complet.medecinReferent();
        JPanel zone = ElementsVue.zoneTravail(Charte.enTete(IconeCharte.Type.UTILISATEURS,
                d.getPrenom() + " " + d.getNom(),
                "Dossier n° " + d.getDossierId() + " · créé le " + creation + " · médecin référent : " + medecin));

        JTabbedPane onglets = ElementsVue.onglets();
        onglets.addTab("Consultations (" + complet.consultations().size() + ")", consultations(complet));
        onglets.addTab("Antécédents (" + complet.antecedents().size() + ")", antecedents(complet));
        zone.add(onglets, BorderLayout.CENTER);

        JButton fermer = Charte.boutonSecondaire("Fermer", null);
        fermer.addActionListener(e -> dispose());
        zone.add(ElementsVue.barreBoutons(fermer), BorderLayout.SOUTH);
        getRootPane().setDefaultButton(fermer);

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setContentPane(zone);
        setSize(860, 560);
        setLocationRelativeTo(parent);
    }

    private static JComponent consultations(DossierCompletDTO complet) {
        DefaultTableModel modele = modele("N°", "Date", "Statut", "Notes cliniques");
        for (Consultation c : complet.consultations()) {
            modele.addRow(new Object[]{c.getIdConsultation(), c.getDateConsultation().format(FORMAT_DATE),
                    c.getStatut() == StatutConsultation.VALIDEE ? "Validée" : "En cours", texte(c.getObservations())});
        }
        return tableauEtDetail(modele, 3, 60, 130, 110, 500);
    }

    private static JComponent antecedents(DossierCompletDTO complet) {
        DefaultTableModel modele = modele("Type", "Depuis", "Description", "Observations");
        for (AntecedentMedical a : complet.antecedents()) {
            modele.addRow(new Object[]{a.getTypeAntecedent(),
                    a.getDateDebut() == null ? "-" : a.getDateDebut().format(FORMAT_DATE),
                    texte(a.getDescription()), texte(a.getObservations())});
        }
        return tableauEtDetail(modele, 3, 130, 130, 270, 270);
    }

    /** Tableau, avec le texte complet de la ligne choisie en dessous. */
    private static JComponent tableauEtDetail(DefaultTableModel modele, int colonneTexte, int... largeurs) {
        JTable table = new JTable(modele);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        JComponent tableau = ElementsVue.tableau(table);
        ElementsVue.largeurs(table, largeurs);

        JTextArea detail = new JTextArea(5, 40);
        detail.setEditable(false);
        detail.setLineWrap(true);
        detail.setWrapStyleWord(true);
        detail.setFont(Charte.TEXTE_NORMAL);
        detail.setForeground(Charte.TEXTE);
        detail.setBackground(Charte.BLANC);
        detail.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        table.getSelectionModel().addListSelectionListener(e -> {
            int ligne = table.getSelectedRow();
            detail.setText(ligne == -1 ? "" : String.valueOf(modele.getValueAt(ligne, colonneTexte)));
            detail.setCaretPosition(0);
        });
        if (modele.getRowCount() > 0) {
            table.setRowSelectionInterval(0, 0);
        } else {
            detail.setText("Aucun élément dans ce dossier.");
        }

        JPanel panneau = new JPanel(new BorderLayout(0, 10));
        panneau.setOpaque(false);
        panneau.setBorder(BorderFactory.createEmptyBorder(12, 0, 0, 0));
        panneau.add(tableau, BorderLayout.CENTER);
        panneau.add(Charte.defilement(detail), BorderLayout.SOUTH);
        return panneau;
    }

    private static String texte(String valeur) {
        return valeur == null || valeur.isBlank() ? "-" : valeur;
    }

    private static DefaultTableModel modele(String... colonnes) {
        return new DefaultTableModel(colonnes, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
    }
}
