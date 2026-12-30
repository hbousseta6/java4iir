package ma.dental_ops.ui.controller;

import ma.dental_ops.dto.CaisseJourDTO;
import ma.dental_ops.dto.FactureDTO;
import ma.dental_ops.dto.PageResult;
import ma.dental_ops.dto.FiltreFacturesDTO;
import ma.dental_ops.dto.PaiementDTO;
import ma.dental_ops.dto.PaiementRequestDTO;
import ma.dental_ops.dto.PatientSecretariatDTO;
import ma.dental_ops.dto.ResponseDTO;
import ma.dental_ops.dto.SituationFinanciereDTO;
import ma.dental_ops.service.api.CaisseService;
import ma.dental_ops.service.api.PatientService;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

public class CaisseController {
    private static final int MAX_PATIENTS = 200;

    private final CaisseService service;
    private final PatientService patientService;

    public CaisseController(CaisseService service) {
        this(service, null);
    }

    public CaisseController(CaisseService service, PatientService patientService) {
        this.service = Objects.requireNonNull(service);
        this.patientService = patientService;
    }

    public ResponseDTO<SituationFinanciereDTO> situationFinanciere(Long patientId) {
        return service.getSituationFinanciere(patientId);
    }

    public ResponseDTO<FactureDTO> encaisser(PaiementRequestDTO demande) {
        return service.encaisserPaiement(demande);
    }

    public ResponseDTO<List<PaiementDTO>> historiquePaiements(Long factureId) {
        return service.getHistoriquePaiements(factureId);
    }

    public ResponseDTO<CaisseJourDTO> caisseDuJour(LocalDate date) {
        return service.getCaisseDuJour(date);
    }

    public ResponseDTO<PageResult<FactureDTO>> rechercherFactures(FiltreFacturesDTO filtre) {
        return service.rechercherFactures(filtre);
    }

    /** Patients pour l'écran Caisse (archivés compris : ils peuvent encore devoir de l'argent). */
    public List<PatientSecretariatDTO> rechercherPatients(String terme) {
        if (patientService == null) {
            throw new IllegalStateException("Recherche de patients non disponible.");
        }
        PageResult<PatientSecretariatDTO> page = patientService.rechercherPatients(terme, 0, MAX_PATIENTS);
        return page.items();
    }
}
