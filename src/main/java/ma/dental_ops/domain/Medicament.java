
package ma.dental_ops.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class Medicament {
    private Long id;
    private String nom;
    private String description;
    private String dosage;
    private String forme;
    private Integer stock;
    /** US-10 / CA-25 : un médicament inactif reste dans l'historique mais n'est plus prescriptible. */
    @Builder.Default
    private Boolean actif = Boolean.TRUE;

    @Override
    public String toString() {
        return dosage == null || dosage.isBlank() ? nom : nom + " " + dosage;
    }
}

