package ma.dental_ops.ui.view;

import ma.dental_ops.common.enums.ModePaiement;
import ma.dental_ops.dto.PaiementDTO;
import ma.dental_ops.ui.view.charte.Marque;

import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.awt.print.PageFormat;
import java.awt.print.Printable;
import java.awt.print.PrinterException;
import java.awt.print.PrinterJob;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;

import static ma.dental_ops.service.implementation.CaisseServiceImpl.formaterMAD;

/**
 * US-13 : reçu d'un paiement. Le même document sert à l'aperçu et à l'impression.
 *
 * @param paiement     le paiement encaissé
 * @param totalFacture montant total de la facture
 * @param resteApres   reste à payer sur la facture juste après ce paiement
 */
public record RecuDocument(PaiementDTO paiement, BigDecimal totalFacture, BigDecimal resteApres) implements Printable {

    private static final DateTimeFormatter FORMAT_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    /** Numéro du reçu, dérivé du numéro de paiement : REC-000012. */
    public String numero() {
        return String.format("REC-%06d", paiement.getId());
    }

    @Override
    public int print(Graphics graphics, PageFormat format, int pageIndex) {
        if (pageIndex > 0) {
            return NO_SUCH_PAGE;
        }
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            g.translate(format.getImageableX(), format.getImageableY());
            int largeur = (int) format.getImageableWidth();
            g.setColor(Color.WHITE);
            g.fillRect(0, 0, largeur, 360);
            g.setColor(Color.BLACK);

            Marque.horizontal(24, false).dessiner(g, 0, 4);
            g.setFont(new Font("SansSerif", Font.BOLD, 14));
            g.drawString("Reçu de paiement " + numero(), 0, 50);
            g.drawLine(0, 62, largeur, 62);

            g.setFont(new Font("SansSerif", Font.PLAIN, 11));
            int y = 90;
            y = ligne(g, largeur, y, "Date du paiement", paiement.getDatePaiement() == null ? ""
                    : paiement.getDatePaiement().format(FORMAT_DATE));
            y = ligne(g, largeur, y, "Patient", paiement.getPatient());
            y = ligne(g, largeur, y, "Facture", paiement.getNumeroFacture() != null
                    ? paiement.getNumeroFacture() : "n° " + paiement.getFactureId());
            y = ligne(g, largeur, y, "Mode de paiement", libelleMode(paiement.getModePaiement()));
            y = ligne(g, largeur, y, "Montant total de la facture", formaterMAD(totalFacture));
            y += 6;
            g.drawLine(0, y - 14, largeur, y - 14);
            g.setFont(new Font("SansSerif", Font.BOLD, 13));
            y = ligne(g, largeur, y + 6, "Montant reçu", formaterMAD(paiement.getMontant()));
            g.setFont(new Font("SansSerif", Font.PLAIN, 11));
            y = ligne(g, largeur, y, "Reste à payer", formaterMAD(resteApres));

            g.setFont(new Font("SansSerif", Font.ITALIC, 10));
            g.drawString(resteApres != null && resteApres.signum() == 0
                    ? "Facture soldée. Merci de votre confiance."
                    : "Merci de votre confiance.", 0, y + 24);
            return PAGE_EXISTS;
        } finally {
            g.dispose();
        }
    }

    private static int ligne(Graphics2D g, int largeur, int y, String libelle, String valeur) {
        g.drawString(libelle, 0, y);
        String texte = valeur == null ? "" : valeur;
        g.drawString(texte, largeur - g.getFontMetrics().stringWidth(texte), y);
        return y + 22;
    }

    private static String libelleMode(String mode) {
        try {
            return ModePaiement.valueOf(mode).getLibelle();
        } catch (IllegalArgumentException | NullPointerException e) {
            return mode;
        }
    }

    /** Affiche le reçu à l'écran, avec un bouton pour l'imprimer. */
    public void apercu(Window parent) {
        PageFormat format = FactureDocument.formatA4();
        BufferedImage image = new BufferedImage(794, 520, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        try {
            g.setColor(Color.WHITE);
            g.fillRect(0, 0, image.getWidth(), image.getHeight());
            g.scale(794.0 / 595, 794.0 / 595);
            print(g, format, 0);
        } finally {
            g.dispose();
        }

        JDialog fenetre = new JDialog(parent, "Reçu " + numero(), Dialog.ModalityType.APPLICATION_MODAL);
        JButton imprimer = ma.dental_ops.ui.view.charte.Charte.boutonPrincipal("Imprimer", null);
        JButton fermer = ma.dental_ops.ui.view.charte.Charte.boutonSecondaire("Fermer", null);
        imprimer.addActionListener(e -> imprimer(fenetre));
        fermer.addActionListener(e -> fenetre.dispose());
        JPanel contenu = new JPanel(new BorderLayout());
        contenu.add(new JScrollPane(new JLabel(new ImageIcon(image))), BorderLayout.CENTER);
        contenu.add(ElementsVue.barreBoutons(fermer, imprimer), BorderLayout.SOUTH);
        fenetre.setContentPane(contenu);
        fenetre.setSize(840, 620);
        fenetre.setLocationRelativeTo(parent);
        fenetre.setVisible(true);
    }

    /** Ouvre la boîte d'impression du système. */
    public void imprimer(Component parent) {
        PrinterJob job = PrinterJob.getPrinterJob();
        job.setJobName("Reçu " + numero());
        job.setPrintable(this, FactureDocument.formatA4());
        if (!job.printDialog()) {
            return;
        }
        try {
            job.print();
            JOptionPane.showMessageDialog(parent, "Reçu transmis à l'imprimante.");
        } catch (PrinterException e) {
            JOptionPane.showMessageDialog(parent, "Impression impossible : " + e.getMessage(),
                    "Erreur", JOptionPane.ERROR_MESSAGE);
        }
    }
}
