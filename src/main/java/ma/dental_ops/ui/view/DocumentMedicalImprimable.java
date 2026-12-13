package ma.dental_ops.ui.view;

import ma.dental_ops.dto.EnTeteDocument;
import ma.dental_ops.ui.view.charte.Charte;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.awt.print.PageFormat;
import java.awt.print.Printable;
import java.awt.print.PrinterException;
import java.awt.print.PrinterJob;
import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * US-10 / US-11 (PV-12) : mise en page commune des documents médicaux imprimés
 * (logo, cabinet, médecin, patient, date, numéro et zone de signature).
 * L'aperçu et l'impression lisent seulement les données : une réimpression ne crée rien.
 */
public abstract class DocumentMedicalImprimable implements Printable {

    protected static final DateTimeFormatter FORMAT_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final int HAUTEUR_PAGE = 762;

    private final EnTeteDocument enTete;

    protected DocumentMedicalImprimable(EnTeteDocument enTete) {
        this.enTete = enTete;
    }

    /** Titre affiché sous l'en-tête, ex. « ORDONNANCE ». */
    protected abstract String titre();

    /** Numéro du document, ex. « ORD-000012 ». */
    public abstract String numero();

    /** Date imprimée sur le document. */
    protected abstract LocalDate dateDocument();

    /** Dessine le corps à partir de y ; renvoie la position y atteinte. */
    protected abstract int dessinerCorps(Graphics2D g, int largeur, int y);

    @Override
    public int print(Graphics graphics, PageFormat format, int pageIndex) {
        if (pageIndex > 0) {
            return NO_SUCH_PAGE;
        }
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.translate(format.getImageableX(), format.getImageableY());
            int largeur = (int) format.getImageableWidth();
            g.setColor(Color.WHITE);
            g.fillRect(0, 0, largeur, HAUTEUR_PAGE);

            int y = dessinerEnTete(g, largeur);
            g.setColor(Color.BLACK);
            y = dessinerCorps(g, largeur, y + 24);
            dessinerSignature(g, largeur, Math.max(y + 40, 600));
            return PAGE_EXISTS;
        } finally {
            g.dispose();
        }
    }

    private int dessinerEnTete(Graphics2D g, int largeur) {
        BufferedImage logo = logo();
        int xTexte = 0;
        if (logo != null) {
            int largeurLogo = Math.min(160, 56 * logo.getWidth() / Math.max(1, logo.getHeight()));
            g.drawImage(logo, 0, 0, largeurLogo, 56, null);
            xTexte = largeurLogo + 12;
        }
        g.setColor(Charte.PETROLE);
        g.setFont(new Font("SansSerif", Font.BOLD, 18));
        g.drawString(valeur(enTete.cabinetNom()), xTexte, 20);
        g.setColor(Color.DARK_GRAY);
        g.setFont(new Font("SansSerif", Font.PLAIN, 10));
        int y = 36;
        if (enTete.cabinetAdresse() != null) {
            g.drawString(enTete.cabinetAdresse(), xTexte, y);
            y += 14;
        }
        if (enTete.cabinetTelephone() != null) {
            g.drawString("Tél. " + enTete.cabinetTelephone(), xTexte, y);
        }
        g.setFont(new Font("SansSerif", Font.BOLD, 11));
        String medecin = "Dr " + valeur(enTete.medecinNom());
        g.drawString(medecin, largeur - g.getFontMetrics().stringWidth(medecin), 20);

        g.setColor(Charte.TURQUOISE);
        g.fillRect(0, 70, largeur, 2);

        g.setColor(Color.BLACK);
        g.setFont(new Font("SansSerif", Font.BOLD, 16));
        String titre = titre();
        g.drawString(titre, (largeur - g.getFontMetrics().stringWidth(titre)) / 2, 100);

        g.setFont(new Font("SansSerif", Font.PLAIN, 11));
        g.drawString("N° " + numero(), 0, 128);
        String date = "Le " + (dateDocument() == null ? "" : dateDocument().format(FORMAT_DATE));
        g.drawString(date, largeur - g.getFontMetrics().stringWidth(date), 128);
        g.setFont(new Font("SansSerif", Font.BOLD, 12));
        g.drawString("Patient : " + valeur(enTete.patientNom()), 0, 150);
        return 150;
    }

    private void dessinerSignature(Graphics2D g, int largeur, int y) {
        g.setFont(new Font("SansSerif", Font.PLAIN, 11));
        String texte = "Signature et cachet du médecin";
        int x = largeur - 220;
        g.drawString(texte, x, y);
        g.drawRect(x, y + 8, 220, 70);
    }

    /** Écrit un texte sur plusieurs lignes dans la largeur donnée ; renvoie le y suivant. */
    protected static int paragraphe(Graphics2D g, String texte, int x, int y, int largeur) {
        if (texte == null || texte.isBlank()) {
            return y;
        }
        FontMetrics fm = g.getFontMetrics();
        for (String bloc : texte.split("\\R")) {
            StringBuilder ligne = new StringBuilder();
            for (String mot : bloc.split(" ")) {
                String essai = ligne.isEmpty() ? mot : ligne + " " + mot;
                if (fm.stringWidth(essai) > largeur && !ligne.isEmpty()) {
                    g.drawString(ligne.toString(), x, y);
                    y += fm.getHeight();
                    ligne = new StringBuilder(mot);
                } else {
                    ligne = new StringBuilder(essai);
                }
            }
            g.drawString(ligne.toString(), x, y);
            y += fm.getHeight();
        }
        return y;
    }

    protected static String valeur(Object o) {
        return o == null ? "" : o.toString();
    }

    private static BufferedImage logo() {
        try (InputStream in = DocumentMedicalImprimable.class.getResourceAsStream("/images/logo-dentalsoft.png")) {
            return in == null ? null : ImageIO.read(in);
        } catch (IOException e) {
            return null;
        }
    }

    /** Affiche le document à l'écran, avec un bouton pour l'imprimer. */
    public void apercu(Window parent) {
        BufferedImage image = new BufferedImage(794, 1123, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        try {
            g.setColor(Color.WHITE);
            g.fillRect(0, 0, image.getWidth(), image.getHeight());
            g.scale(794.0 / 595, 794.0 / 595);
            print(g, FactureDocument.formatA4(), 0);
        } finally {
            g.dispose();
        }

        JDialog fenetre = new JDialog(parent, titre() + " " + numero(), Dialog.ModalityType.APPLICATION_MODAL);
        JButton imprimer = Charte.boutonPrincipal("Imprimer", null);
        JButton fermer = Charte.boutonSecondaire("Fermer", null);
        imprimer.addActionListener(e -> imprimer(fenetre));
        fermer.addActionListener(e -> fenetre.dispose());
        JPanel contenu = new JPanel(new BorderLayout());
        JScrollPane defilement = new JScrollPane(new JLabel(new ImageIcon(image)));
        defilement.getVerticalScrollBar().setUnitIncrement(24);
        contenu.add(defilement, BorderLayout.CENTER);
        contenu.add(ElementsVue.barreBoutons(fermer, imprimer), BorderLayout.SOUTH);
        fenetre.setContentPane(contenu);
        fenetre.setSize(860, 760);
        fenetre.setLocationRelativeTo(parent);
        fenetre.setVisible(true);
    }

    /** Ouvre la boîte d'impression du système. */
    public void imprimer(Component parent) {
        PrinterJob job = PrinterJob.getPrinterJob();
        job.setJobName(titre() + " " + numero());
        job.setPrintable(this, FactureDocument.formatA4());
        if (!job.printDialog()) {
            return;
        }
        try {
            job.print();
            JOptionPane.showMessageDialog(parent, "Document transmis à l'imprimante.");
        } catch (PrinterException e) {
            JOptionPane.showMessageDialog(parent, "Impression impossible : " + e.getMessage(),
                    "Erreur", JOptionPane.ERROR_MESSAGE);
        }
    }
}
