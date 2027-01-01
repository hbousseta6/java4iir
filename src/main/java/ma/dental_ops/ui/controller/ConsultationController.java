package ma.dental_ops.ui.controller;

import ma.dental_ops.domain.Consultation;
import ma.dental_ops.service.api.ConsultationService;
import java.util.List;
import java.util.Objects;

/** Contrôleur E-05. Les droits et les règles métier restent dans le service. */
public class ConsultationController {
    private final ConsultationService service;

    public ConsultationController(ConsultationService service) {
        this.service = Objects.requireNonNull(service, "service");
    }

    public Consultation demarrer(Long rendezVousId) {
        return service.demarrer(rendezVousId);
    }

    public Consultation creer(Long dossierId, Long rendezVousId) {
        return service.creer(dossierId, rendezVousId);
    }

    public Consultation consulter(Long dossierId, Long consultationId) {
        return service.consulter(dossierId, consultationId);
    }

    public List<Consultation> lister(Long dossierId) {
        return service.lister(dossierId);
    }

    public void enregistrerObservation(Long dossierId, Long consultationId, String observation) {
        service.enregistrerObservation(dossierId, consultationId, observation);
    }

    public void cloturer(Long dossierId, Long consultationId) {
        service.cloturer(dossierId, consultationId);
    }
}
