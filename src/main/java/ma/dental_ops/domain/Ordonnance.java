
package ma.dental_ops.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import ma.dental_ops.common.enums.StatutOrdonnance;

import java.time.LocalDate;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class Ordonnance {
    private Long id;
    private Long consultationId;
    private LocalDate dateOrdonnance;
    private String instructions;
    @Builder.Default
    private StatutOrdonnance statut = StatutOrdonnance.BROUILLON;
    /** Renseignée au moment de l'émission. */
    private LocalDate dateEmission;
}
