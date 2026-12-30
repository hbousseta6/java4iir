package ma.dental_ops.ui.controller;

import ma.dental_ops.common.enums.StatutUtilisateur;
import ma.dental_ops.domain.Utilisateur;
import ma.dental_ops.dto.PatientRequestDTO;
import ma.dental_ops.dto.PatientSecretariatDTO;
import ma.dental_ops.dto.RendezVousAConfirmer;
import ma.dental_ops.dto.RendezVousDTO;
import ma.dental_ops.dto.RendezVousDuJour;
import ma.dental_ops.dto.RendezVousRequestDTO;
import ma.dental_ops.dto.ResponseDTO;
import ma.dental_ops.service.api.PatientService;
import ma.dental_ops.service.api.RendezVousService;
import ma.dental_ops.service.api.UtilisateurService;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Objects;

public class RendezVousController {
    private final RendezVousService service;
    private final PatientService patientService;
    private final UtilisateurService utilisateurService;

    public RendezVousController(RendezVousService service, PatientService patientService) {
        this(service, patientService, null);
    }

    public RendezVousController(RendezVousService service, PatientService patientService,
                                UtilisateurService utilisateurService) {
        this.service = Objects.requireNonNull(service);
        this.patientService = Objects.requireNonNull(patientService);
        this.utilisateurService = utilisateurService;
    }

    public List<RendezVousDuJour> agenda(LocalDate date) {
        return service.getAgenda(date);
    }

    public List<RendezVousAConfirmer> aConfirmer() {
        return service.getRendezVousAConfirmer();
    }

    public ResponseDTO<RendezVousDTO> planifier(Long patientId, LocalDate date, LocalTime heure) {
        return service.planifierRdv(RendezVousRequestDTO.builder()
                .patientId(patientId).date(date).heure(heure).build());
    }

    public ResponseDTO<RendezVousDTO> deplacer(Long rdvId, LocalDate date, LocalTime heure) {
        return service.deplacerRdv(rdvId, RendezVousRequestDTO.builder()
                .date(date).heure(heure).build());
    }

    public ResponseDTO<RendezVousDTO> confirmer(Long rdvId) {
        return service.confirmerRdv(rdvId);
    }

    public ResponseDTO<RendezVousDTO> annuler(Long rdvId) {
        return service.annulerRdv(rdvId);
    }

    // Patients non archivés correspondant à la recherche, pour choisir à qui donner le RDV
    public List<PatientSecretariatDTO> rechercherPatientsActifs(String terme) {
        return patientService.rechercherPatients(terme, 0, 50).items().stream()
                .filter(p -> !p.isArchive())
                .toList();
    }

    // Tous les patients actifs, pour les afficher en liste dans la prise de RDV
    public List<PatientSecretariatDTO> listerPatientsActifs() {
        return patientService.rechercherPatients("", 0, 500).items().stream()
                .filter(p -> !p.isArchive())
                .toList();
    }

    // Médecins actifs, pour choisir le référent d'un nouveau patient créé depuis la prise de RDV
    public List<Utilisateur> listerMedecins() {
        if (utilisateurService == null) {
            return List.of();
        }
        return utilisateurService.findAll().stream()
                .filter(u -> u.getStatutUtilisateur() == StatutUtilisateur.MEDECIN && u.isActif())
                .toList();
    }

    // Création d'un patient et de son dossier depuis la prise de RDV
    public ResponseDTO<PatientSecretariatDTO> creerPatient(PatientRequestDTO demande) {
        return patientService.creerPatientAvecDossier(demande);
    }
}
