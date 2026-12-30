package ma.dental_ops.dto;

import ma.dental_ops.domain.AntecedentMedical;
import ma.dental_ops.domain.Consultation;

import java.util.List;

/**
 * CA-12 : dossier complet, réservé au médecin (sortie). Contient les notes cliniques,
 * absentes de {@link PatientSecretariatDTO}.
 */
public record DossierCompletDTO(DossierMedecinDTO dossier, String medecinReferent,
                                List<AntecedentMedical> antecedents, List<Consultation> consultations) {
    public DossierCompletDTO {
        antecedents = List.copyOf(antecedents);
        consultations = List.copyOf(consultations);
    }
}
