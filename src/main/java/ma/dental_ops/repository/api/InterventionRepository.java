package ma.dental_ops.repository.api;

import ma.dental_ops.common.enums.StatutConsultation;
import ma.dental_ops.domain.Intervention;

import java.util.List;

/** US-09 : interventions d'une consultation (table consultation_acte). */
public interface InterventionRepository {

    Intervention save(Intervention intervention);

    Intervention findById(Long id);

    List<Intervention> findByConsultationId(Long consultationId);

    void deleteById(Long id);

    /** Statut de la consultation, ou null si elle n'existe pas. */
    StatutConsultation statutConsultation(Long consultationId);
}
