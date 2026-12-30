package ma.dental_ops.ui.view;

import ma.dental_ops.domain.Facture;
import ma.dental_ops.domain.LigneFacture;
import ma.dental_ops.dto.cabinet.CabinetDto;
import ma.dental_ops.ui.view.charte.Marque;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.awt.print.PageFormat;
import java.awt.print.Paper;
import java.awt.print.Printable;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Le même document immuable est utilisé en prévisualisation et à l'impression. */
public final class FactureDocument implements Printable {
    private static final Font TEXTE = new Font("SansSerif", Font.PLAIN, 10);
    private final Facture facture;

    private final CabinetDto cabinet;

    public FactureDocument(Facture facture) { this(facture, null); }

    /** @param cabinet coordonnées en haut à droite ; null : logo seul */
    public FactureDocument(Facture facture, CabinetDto cabinet) {
        this.facture = facture;
        this.cabinet = cabinet;
    }

    public Facture facture() { return facture; }

    public static String montant(java.math.BigDecimal valeur) {
        return new DecimalFormat("#,##0.00", DecimalFormatSymbols.getInstance(Locale.FRANCE))
                .format(valeur) + " MAD";
    }

    public static PageFormat formatA4() {
        Paper paper = new Paper();
        paper.setSize(595, 842);
        paper.setImageableArea(40, 40, 515, 762);
        PageFormat format = new PageFormat();
        format.setPaper(paper);
        return format;
    }

    private record Rang(LigneFacture ligne, List<String> texte, int hauteur) { }

    private List<List<Rang>> pages(PageFormat format, FontMetrics metrics) {
        int largeur = (int) format.getImageableWidth();
        int reservePatient = decouper("Patient : " + facture.patientNom(), metrics, largeur).size() * 14;
        int reserveMotif = facture.motifAnnulation() == null ? 0
                : decouper("Motif : " + facture.motifAnnulation(), metrics, largeur).size() * 14;
        int capacite = (int) format.getImageableHeight() - 230 - reservePatient - reserveMotif;
        if (capacite < 50) throw new IllegalArgumentException("Format de papier trop petit.");
        List<List<Rang>> pages = new ArrayList<>();
        List<Rang> page = new ArrayList<>();
        int hauteur = 0;
        for (LigneFacture ligne : facture.lignes()) {
            List<String> texte = decouper(ligne.designation(), metrics,
                    Math.max(80, (int) format.getImageableWidth() - 255));
            Rang rang = new Rang(ligne, texte, Math.max(26, texte.size() * 14 + 10));
            if (!page.isEmpty() && hauteur + rang.hauteur() > capacite) {
                pages.add(page);
                page = new ArrayList<>();
                hauteur = 0;
            }
            page.add(rang);
            hauteur += rang.hauteur();
        }
        pages.add(page);
        return pages;
    }

    private List<String> decouper(String texte, FontMetrics metrics, int largeur) {
        List<String> lignes = new ArrayList<>();
        StringBuilder ligne = new StringBuilder();
        for (char c : texte.toCharArray()) {
            if (metrics.stringWidth(ligne.toString() + c) > largeur && ligne.length() > 0) {
                lignes.add(ligne.toString());
                ligne.setLength(0);
            }
            ligne.append(c);
        }
        if (ligne.length() > 0) lignes.add(ligne.toString());
        return lignes;
    }

    public int nombrePages(PageFormat format) {
        BufferedImage image = new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        try { return pages(format, g.getFontMetrics(TEXTE)).size(); }
        finally { g.dispose(); }
    }

    @Override
    public int print(Graphics graphics, PageFormat format, int pageIndex) {
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            List<List<Rang>> pages = pages(format, g.getFontMetrics(TEXTE));
            if (pageIndex < 0 || pageIndex >= pages.size()) return NO_SUCH_PAGE;
            g.translate(format.getImageableX(), format.getImageableY());
            int largeur = (int) format.getImageableWidth();
            g.setColor(Color.WHITE);
            g.fillRect(0, 0, largeur, (int) format.getImageableHeight());
            g.setColor(Color.BLACK);
            Marque.horizontal(24, false).dessiner(g, 0, 4);
            dessinerCabinet(g, largeur);
            g.setFont(new Font("SansSerif", Font.BOLD, 14));
            g.drawString("Facture " + facture.numero(), 0, 49);
            g.setFont(TEXTE);
            g.drawString("Date : " + facture.date() + "     Statut : " + facture.statut(), 0, 70);
            List<String> patient = decouper("Patient : " + facture.patientNom(), g.getFontMetrics(), largeur);
            int y = 90;
            for (String ligne : patient) { g.drawString(ligne, 0, y); y += 14; }
            if (facture.consultationId() != null) {
                g.drawString("Consultation : " + facture.consultationId(), 0, y);
            }
            y += 28;
            g.setFont(new Font("SansSerif", Font.BOLD, 10));
            g.drawString("Désignation", 0, y);
            droite(g, "Qté", largeur - 215, y);
            droite(g, "Prix unitaire", largeur - 110, y);
            droite(g, "Montant", largeur, y);
            g.drawLine(0, y + 7, largeur, y + 7);
            g.setFont(TEXTE);
            y += 26;
            for (Rang rang : pages.get(pageIndex)) {
                int ligneY = y;
                for (String texte : rang.texte()) {
                    g.drawString(texte, 0, ligneY);
                    ligneY += 14;
                }
                droite(g, Integer.toString(rang.ligne().quantite()), largeur - 215, y);
                droite(g, montant(rang.ligne().prixUnitaire()), largeur - 110, y);
                droite(g, montant(rang.ligne().montant()), largeur, y);
                y += rang.hauteur();
            }
            if (pageIndex == pages.size() - 1) {
                g.drawLine(0, y, largeur, y);
                g.setFont(new Font("SansSerif", Font.BOLD, 13));
                droite(g, "Total : " + montant(facture.total()), largeur, y + 25);
                g.setFont(TEXTE);
                if (facture.motifAnnulation() != null) {
                    int motifY = y + 48;
                    for (String ligne : decouper("Motif : " + facture.motifAnnulation(),
                            g.getFontMetrics(), largeur)) {
                        g.drawString(ligne, 0, motifY);
                        motifY += 14;
                    }
                }
            }
            g.setFont(TEXTE);
            g.drawString(facture.numero() + " — Page " + (pageIndex + 1) + "/" + pages.size(),
                    0, (int) format.getImageableHeight() - 5);
            return PAGE_EXISTS;
        } finally { g.dispose(); }
    }

    /** Nom, adresse et contact du cabinet, alignés à droite du logo (4 lignes au plus). */
    private void dessinerCabinet(Graphics2D g, int droite) {
        if (cabinet == null || vide(cabinet.nom())) return;
        int largeur = droite / 2;
        g.setFont(new Font("SansSerif", Font.BOLD, 11));
        droite(g, decouper(cabinet.nom(), g.getFontMetrics(), largeur).get(0), droite, 14);
        g.setFont(new Font("SansSerif", Font.PLAIN, 9));
        List<String> lignes = new ArrayList<>();
        if (!vide(cabinet.adresse())) {
            List<String> adresse = decouper(cabinet.adresse(), g.getFontMetrics(), largeur);
            lignes.addAll(adresse.subList(0, Math.min(2, adresse.size())));
        }
        String contact = String.join(" · ", java.util.stream.Stream.of(cabinet.telephone(), cabinet.email())
                .filter(v -> !vide(v)).toList());
        if (!contact.isEmpty()) lignes.add(decouper(contact, g.getFontMetrics(), largeur).get(0));
        int y = 26;
        for (String ligne : lignes) {
            droite(g, ligne.strip(), droite, y);
            y += 11;
        }
    }

    private static boolean vide(String texte) { return texte == null || texte.isBlank(); }

    private void droite(Graphics2D g, String texte, int droite, int y) {
        g.drawString(texte, droite - g.getFontMetrics().stringWidth(texte), y);
    }
}
