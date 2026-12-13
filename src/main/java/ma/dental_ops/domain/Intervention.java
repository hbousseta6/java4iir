package ma.dental_ops.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * US-09 : acte réalisé pendant une consultation (table consultation_acte).
 * Le libellé et le prix sont copiés depuis le référentiel au moment de l'enregistrement :
 * changer le tarif du catalogue ne modifie pas les interventions déjà saisies (CA-22, CA-23).
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class Intervention {

    private Long id;
    private Long consultationId;
    private Long acteId;
    /** Libellé de l'acte au moment de l'intervention. */
    private String libelleActe;
    private Integer quantite;
    /** Prix unitaire appliqué (copie du tarif du référentiel). */
    private BigDecimal prixApplique;
    /** Numéro de dent FDI (11 à 48, ou 51 à 85 pour les dents temporaires), ou null. */
    private Integer dentFdi;
    /** Zone de la bouche (ex. « Maxillaire »), ou null. Un acte global n'a ni dent ni zone. */
    private String zone;

    /** Montant de la ligne : prix appliqué × quantité. */
    public BigDecimal getMontant() {
        if (prixApplique == null || quantite == null) {
            return BigDecimal.ZERO;
        }
        return prixApplique.multiply(BigDecimal.valueOf(quantite));
    }

    /** Texte « Dent 36 », « Zone : Maxillaire » ou « Acte global ». */
    public String getLocalisation() {
        if (dentFdi != null) {
            return "Dent " + dentFdi;
        }
        if (zone != null && !zone.isBlank()) {
            return "Zone : " + zone;
        }
        return "Acte global";
    }
}
