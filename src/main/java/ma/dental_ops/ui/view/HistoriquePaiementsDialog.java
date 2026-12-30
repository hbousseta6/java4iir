package ma.dental_ops.ui.view;

import ma.dental_ops.common.enums.ModePaiement;
import ma.dental_ops.dto.FactureDTO;
import ma.dental_ops.dto.PaiementDTO;
import ma.dental_ops.dto.ResponseDTO;
import ma.dental_ops.ui.controller.CaisseController;
import ma.dental_ops.ui.view.charte.Charte;
import ma.dental_ops.ui.view.charte.IconeCharte;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.List;

import static ma.dental_ops.service.implementation.CaisseServiceImpl.formaterMAD;

/** US-13 : historique des paiements d'une facture, avec aperçu et impression du reçu de chacun. */
public class HistoriquePaiementsDialog extends JDialog {

    private static final DateTimeFormatter FORMAT_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final FactureDTO facture;
    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"Reçu", "Date", "Mode", "Montant", "Reste après"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(model);
    private final JLabel message = new JLabel(" ");
    private List<RecuDocument> recus = List.of();

    public HistoriquePaiementsDialog(Window parent, CaisseController controller, FactureDTO facture) {
        super(parent, "Historique des paiements", ModalityType.APPLICATION_MODAL);
        this.facture = facture;

        String numero = facture.getNumero() != null ? facture.getNumero() : "n° " + facture.getId();
        JPanel zone = ElementsVue.zoneTravail(Charte.enTete(IconeCharte.Type.HORLOGE,
                "Historique des paiements", "Facture " + numero + " - total " + formaterMAD(facture.getMontantTotal())));

        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        JComponent liste = ElementsVue.tableau(table);
        ElementsVue.alignerADroite(table, 3, 4);
        table.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 2) {
                    apercu();
                }
            }
        });
        message.setFont(Charte.TEXTE_NORMAL);
        message.setForeground(Charte.TEXTE_SECONDAIRE);

        JPanel centre = new JPanel(new BorderLayout(0, 8));
        centre.setOpaque(false);
        centre.add(liste, BorderLayout.CENTER);
        centre.add(message, BorderLayout.SOUTH);
        zone.add(centre, BorderLayout.CENTER);

        JButton apercu = Charte.boutonSecondaire("Aperçu du reçu", null);
        JButton imprimer = Charte.boutonPrincipal("Imprimer le reçu", null);
        JButton fermer = Charte.boutonSecondaire("Fermer", null);
        apercu.addActionListener(e -> apercu());
        imprimer.addActionListener(e -> {
            RecuDocument recu = selection();
            if (recu != null) recu.imprimer(this);
        });
        fermer.addActionListener(e -> dispose());
        zone.add(ElementsVue.barreBoutons(fermer, apercu, imprimer), BorderLayout.SOUTH);

        setContentPane(zone);
        setSize(720, 460);
        setLocationRelativeTo(parent);

        new AppelService(this).lire(() -> controller.historiquePaiements(facture.getId()), this::charger);
    }

    private void charger(ResponseDTO<List<PaiementDTO>> reponse) {
        message.setText(reponse.message() == null ? " " : reponse.message());
        message.setForeground(reponse.succes() ? Charte.TEXTE_SECONDAIRE : Charte.ROUGE);
        if (!reponse.succes()) {
            return;
        }
        recus = recus(reponse.data(), facture.getMontantTotal());
        for (RecuDocument r : recus) {
            PaiementDTO p = r.paiement();
            model.addRow(new Object[]{
                    r.numero(),
                    p.getDatePaiement() == null ? "" : p.getDatePaiement().format(FORMAT_DATE),
                    libelleMode(p.getModePaiement()),
                    formaterMAD(p.getMontant()),
                    formaterMAD(r.resteApres())
            });
        }
        if (!recus.isEmpty()) {
            table.setRowSelectionInterval(recus.size() - 1, recus.size() - 1);
        }
    }

    /** Reçus de l'historique (ordre chronologique), avec le reste à payer après chaque paiement. */
    static List<RecuDocument> recus(List<PaiementDTO> paiements, BigDecimal total) {
        BigDecimal reste = total == null ? BigDecimal.ZERO : total;
        java.util.ArrayList<RecuDocument> liste = new java.util.ArrayList<>();
        for (PaiementDTO p : paiements) {
            reste = reste.subtract(p.getMontant()).max(BigDecimal.ZERO);
            liste.add(new RecuDocument(p, total, reste));
        }
        return List.copyOf(liste);
    }

    /** Reçu du dernier paiement de la facture, ou null s'il n'y en a pas. */
    static RecuDocument dernierRecu(CaisseController controller, FactureDTO facture) {
        ResponseDTO<List<PaiementDTO>> reponse = controller.historiquePaiements(facture.getId());
        if (!reponse.succes() || reponse.data().isEmpty()) {
            return null;
        }
        List<RecuDocument> liste = recus(reponse.data(), facture.getMontantTotal());
        return liste.get(liste.size() - 1);
    }

    private void apercu() {
        RecuDocument recu = selection();
        if (recu != null) recu.apercu(this);
    }

    private RecuDocument selection() {
        int ligne = table.getSelectedRow();
        if (ligne < 0) {
            JOptionPane.showMessageDialog(this, "Sélectionnez un paiement.");
            return null;
        }
        return recus.get(table.convertRowIndexToModel(ligne));
    }

    private static String libelleMode(String mode) {
        try {
            return ModePaiement.valueOf(mode).getLibelle();
        } catch (IllegalArgumentException | NullPointerException e) {
            return mode;
        }
    }
}
