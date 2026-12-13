package ma.dental_ops.ui.controller;

import ma.dental_ops.domain.Acte;
import ma.dental_ops.domain.Intervention;
import ma.dental_ops.service.api.ActeService;
import ma.dental_ops.service.api.InterventionService;

import java.math.BigDecimal;
import java.util.List;

/** US-09 : interventions d'une consultation. */
public class InterventionController {

    private final InterventionService service;
    private final ActeService acteService;

    public InterventionController(InterventionService service, ActeService acteService) {
        this.service = service;
        this.acteService = acteService;
    }

    public List<Acte> actesActifs() {
        return acteService.afficherActesActifs();
    }

    public List<Intervention> lister(Long consultationId) {
        return service.listerInterventions(consultationId);
    }

    public Intervention ajouter(Long consultationId, Long acteId, Integer quantite, Integer dentFdi, String zone) {
        return service.ajouterIntervention(consultationId, acteId, quantite, dentFdi, zone);
    }

    public void supprimer(Long interventionId) {
        service.supprimerIntervention(interventionId);
    }

    public BigDecimal total(Long consultationId) {
        return service.totalConsultation(consultationId);
    }
}
