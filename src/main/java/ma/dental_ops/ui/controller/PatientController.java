package ma.dental_ops.ui.controller;

import ma.dental_ops.common.enums.StatutUtilisateur;
import ma.dental_ops.domain.Utilisateur;
import ma.dental_ops.dto.DossierCompletDTO;
import ma.dental_ops.dto.DossierMedecinDTO;
import ma.dental_ops.dto.PageResult;
import ma.dental_ops.dto.PatientRequestDTO;
import ma.dental_ops.dto.PatientSecretariatDTO;
import ma.dental_ops.dto.ResponseDTO;
import ma.dental_ops.service.api.AntecedentMedicalService;
import ma.dental_ops.service.api.ConsultationService;
import ma.dental_ops.service.api.PatientService;
import ma.dental_ops.service.api.UtilisateurService;

import java.util.List;
import java.util.Objects;

public class PatientController {
    private final PatientService service;
    private final UtilisateurService utilisateurService;
    private final AntecedentMedicalService antecedentService;
    private final ConsultationService consultationService;

    public PatientController(PatientService service) { this(service, null); }

    public PatientController(PatientService service, UtilisateurService utilisateurService) {
        this(service, utilisateurService, null, null);
    }

    public PatientController(PatientService service, UtilisateurService utilisateurService,
                             AntecedentMedicalService antecedentService, ConsultationService consultationService) {
        this.service = Objects.requireNonNull(service);
        this.utilisateurService = utilisateurService;
        this.antecedentService = antecedentService;
        this.consultationService = consultationService;
    }

    public PageResult<PatientSecretariatDTO> rechercher(String terme, int page, int pageSize) {
        return service.rechercherPatients(terme, page, pageSize);
    }

    // US-02 : création du patient et de son dossier médical
    public ResponseDTO<PatientSecretariatDTO> creer(PatientRequestDTO demande) {
        return service.creerPatientAvecDossier(demande);
    }

    // T13 : modification
    public ResponseDTO<PatientSecretariatDTO> modifier(PatientRequestDTO demande) {
        return service.modifierPatient(demande);
    }

    // US-03 : archiver / désarchiver
    public ResponseDTO<PatientSecretariatDTO> archiver(Long patientId, boolean archive) {
        return service.archiverPatient(patientId, archive);
    }

    public PatientSecretariatDTO getPatient(Long patientId) {
        return service.getPatientPourSecretariat(patientId);
    }

    public DossierMedecinDTO getDossier(Long patientId) {
        return service.getDossierPourMedecin(patientId);
    }

    /** CA-12 : dossier complet du médecin (antécédents et notes cliniques). Chaque service vérifie le droit. */
    public DossierCompletDTO getDossierComplet(Long patientId) {
        DossierMedecinDTO dossier = service.getDossierPourMedecin(patientId);
        String medecin = utilisateurService == null ? null : utilisateurService.findAll().stream()
                .filter(u -> u.getIdUtilisateur().equals(dossier.getMedecinReferentId()))
                .map(u -> "Dr " + u.getPrenomUtilisateur() + " " + u.getNomUtilisateur())
                .findFirst().orElse(null);
        return new DossierCompletDTO(dossier, medecin,
                antecedentService == null ? List.of() : antecedentService.consulterParPatient(patientId),
                consultationService == null ? List.of() : consultationService.lister(dossier.getDossierId()));
    }

    // Médecins actifs, pour choisir le médecin référent du dossier
    public List<Utilisateur> listerMedecins() {
        if (utilisateurService == null) {
            return List.of();
        }
        return utilisateurService.findAll().stream()
                .filter(u -> u.getStatutUtilisateur() == StatutUtilisateur.MEDECIN && u.isActif())
                .toList();
    }
}
