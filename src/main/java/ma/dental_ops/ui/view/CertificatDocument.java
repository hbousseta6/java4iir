package ma.dental_ops.ui.view;

import ma.dental_ops.domain.CertificatMedical;
import ma.dental_ops.dto.EnTeteDocument;

import java.awt.*;
import java.time.LocalDate;

/** US-11 (CA-27, CA-35) : certificat imprimé avec patient, médecin, période et motif. */
public class CertificatDocument extends DocumentMedicalImprimable {

    private final CertificatMedical certificat;
    private final EnTeteDocument enTete;

    public CertificatDocument(EnTeteDocument enTete, CertificatMedical certificat) {
        super(enTete);
        this.enTete = enTete;
        this.certificat = certificat;
    }

    @Override
    protected String titre() {
        return "CERTIFICAT MÉDICAL";
    }

    @Override
    public String numero() {
        return String.format("CERT-%06d", certificat.getId());
    }

    @Override
    protected LocalDate dateDocument() {
        return certificat.getDateEmission() != null ? certificat.getDateEmission() : certificat.getDateCertificat();
    }

    @Override
    protected int dessinerCorps(Graphics2D g, int largeur, int y) {
        g.setFont(new Font("SansSerif", Font.PLAIN, 12));
        StringBuilder texte = new StringBuilder("Je soussigné(e), Dr ")
                .append(valeur(enTete.medecinNom()))
                .append(", certifie avoir examiné ce jour ")
                .append(valeur(enTete.patientNom()))
                .append(".");
        if (certificat.getDateDebut() != null && certificat.getDateFin() != null) {
            texte.append(" Son état de santé nécessite un repos de ")
                    .append(certificat.getDureeRepos() == null ? "" : certificat.getDureeRepos() + " jour(s), ")
                    .append("du ").append(certificat.getDateDebut().format(FORMAT_DATE))
                    .append(" au ").append(certificat.getDateFin().format(FORMAT_DATE)).append(" inclus.");
        } else if (certificat.getDureeRepos() != null && certificat.getDureeRepos() > 0) {
            texte.append(" Son état de santé nécessite un repos de ")
                    .append(certificat.getDureeRepos()).append(" jour(s).");
        }
        y = paragraphe(g, texte.toString(), 0, y, largeur);
        y += 12;
        g.setFont(new Font("SansSerif", Font.BOLD, 12));
        g.drawString("Motif", 0, y);
        y += 18;
        g.setFont(new Font("SansSerif", Font.PLAIN, 12));
        y = paragraphe(g, certificat.getMotif(), 0, y, largeur);
        if (certificat.getObservations() != null && !certificat.getObservations().isBlank()) {
            y += 12;
            g.setFont(new Font("SansSerif", Font.BOLD, 12));
            g.drawString("Observations", 0, y);
            y += 18;
            g.setFont(new Font("SansSerif", Font.PLAIN, 12));
            y = paragraphe(g, certificat.getObservations(), 0, y, largeur);
        }
        y += 16;
        g.setFont(new Font("SansSerif", Font.ITALIC, 10));
        g.drawString("Certificat remis en main propre à l'intéressé(e) pour servir et valoir ce que de droit.", 0, y);
        return y;
    }
}
