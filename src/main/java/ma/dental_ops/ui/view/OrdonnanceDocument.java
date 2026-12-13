package ma.dental_ops.ui.view;

import ma.dental_ops.domain.Ordonnance;
import ma.dental_ops.domain.OrdonnanceMedicament;
import ma.dental_ops.dto.EnTeteDocument;

import java.awt.*;
import java.time.LocalDate;
import java.util.List;

/** US-10 (CA-26, CA-35) : ordonnance imprimée ; seul le contenu saisi par le médecin y figure. */
public class OrdonnanceDocument extends DocumentMedicalImprimable {

    private final Ordonnance ordonnance;
    private final List<OrdonnanceMedicament> lignes;

    public OrdonnanceDocument(EnTeteDocument enTete, Ordonnance ordonnance, List<OrdonnanceMedicament> lignes) {
        super(enTete);
        this.ordonnance = ordonnance;
        this.lignes = List.copyOf(lignes);
    }

    @Override
    protected String titre() {
        return "ORDONNANCE";
    }

    @Override
    public String numero() {
        return String.format("ORD-%06d", ordonnance.getId());
    }

    @Override
    protected LocalDate dateDocument() {
        return ordonnance.getDateEmission() != null ? ordonnance.getDateEmission() : ordonnance.getDateOrdonnance();
    }

    @Override
    protected int dessinerCorps(Graphics2D g, int largeur, int y) {
        int numero = 1;
        for (OrdonnanceMedicament ligne : lignes) {
            g.setFont(new Font("SansSerif", Font.BOLD, 12));
            String nom = ligne.getNomMedicament() != null ? ligne.getNomMedicament()
                    : "Médicament n° " + ligne.getMedicamentId();
            g.drawString(numero++ + ". " + nom, 0, y);
            String qte = "Qté : " + valeur(ligne.getQuantite());
            g.drawString(qte, largeur - g.getFontMetrics().stringWidth(qte), y);
            y += 18;
            g.setFont(new Font("SansSerif", Font.PLAIN, 11));
            y = paragraphe(g, valeur(ligne.getPosologie())
                    + (ligne.getDuree() == null || ligne.getDuree().isBlank() ? "" : " — pendant " + ligne.getDuree()),
                    18, y, largeur - 18);
            y += 10;
        }
        if (ordonnance.getInstructions() != null && !ordonnance.getInstructions().isBlank()) {
            y += 8;
            g.setFont(new Font("SansSerif", Font.BOLD, 11));
            g.drawString("Instructions", 0, y);
            y += 16;
            g.setFont(new Font("SansSerif", Font.PLAIN, 11));
            y = paragraphe(g, ordonnance.getInstructions(), 0, y, largeur);
        }
        return y;
    }
}
