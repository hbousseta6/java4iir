package ma.dental_ops.ui.controller;

import ma.dental_ops.domain.Facture;
import ma.dental_ops.dto.ConsultationFacturable;
import ma.dental_ops.service.api.FacturationService;

import java.util.List;
import java.util.Objects;

/**
 * Contrôleur de l'écran E-06 : transmet les actions de la vue au service.
 * Les droits, validations et transactions restent dans FacturationService.
 */
public class FactureController {
    private final FacturationService service;

    public FactureController(FacturationService service) {
        this.service = Objects.requireNonNull(service, "service");
    }

    public Facture generer(Long consultationId) {
        return service.generer(consultationId);
    }

    public Facture consulter(Long factureId) {
        return service.consulter(factureId);
    }

    public Facture valider(Long factureId) {
        return service.valider(factureId);
    }

    public Facture annuler(Long factureId, String motif) {
        return service.annuler(factureId, motif);
    }

    public List<Facture> lister() {
        return service.lister();
    }

    public List<ConsultationFacturable> consultationsValidees() {
        return service.consultationsValidees();
    }
}
