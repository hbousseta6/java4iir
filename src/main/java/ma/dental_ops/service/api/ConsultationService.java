package ma.dental_ops.service.api;

import ma.dental_ops.domain.Consultation;
import java.util.List;

public interface ConsultationService {
    Consultation creer(Long dossierId, Long rendezVousId);
    /** Appelle le patient de la file d'attente et ouvre sa consultation. */
    Consultation demarrer(Long rendezVousId);
    Consultation consulter(Long dossierId, Long consultationId);
    List<Consultation> lister(Long dossierId);
    void enregistrerObservation(Long dossierId, Long consultationId, String observation);
    /** Valide la consultation, termine le rendez-vous, crée la facture EN_ATTENTE et prévient les secrétaires. */
    void cloturer(Long dossierId, Long consultationId);
}
