package ma.dental_ops.service.implementation;

import ma.dental_ops.common.enums.Droit;
import ma.dental_ops.common.security.Session;
import ma.dental_ops.domain.Patient;
import ma.dental_ops.domain.RendezVous;
import ma.dental_ops.dto.RendezVousAConfirmer;
import ma.dental_ops.dto.RendezVousDTO;
import ma.dental_ops.dto.RendezVousDuJour;
import ma.dental_ops.dto.RendezVousRequestDTO;
import ma.dental_ops.dto.ResponseDTO;
import ma.dental_ops.repository.api.IndisponibiliteRepository;
import ma.dental_ops.repository.api.PatientRepository;
import ma.dental_ops.repository.api.RendezVousRepository;
import ma.dental_ops.service.api.RendezVousService;
import ma.dental_ops.service.shared.exception.BaseIndisponibleException;
import ma.dental_ops.service.shared.transaction.TransactionCallback;
import ma.dental_ops.service.shared.transaction.TransactionManager;

import java.sql.Connection;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Objects;

public class RendezVousServiceImpl implements RendezVousService {

    /** Durée d'un rendez-vous : la table rendez_vous ne stocke que l'heure de début. */
    public static final int DUREE_MINUTES = 30;
    /** Premier et dernier créneau possibles dans la journée. */
    public static final LocalTime OUVERTURE = LocalTime.of(8, 0);
    public static final LocalTime DERNIER_CRENEAU = LocalTime.of(19, 30);

    private final RendezVousRepository rendezVousRepository;
    private final PatientRepository patientRepository;
    private final IndisponibiliteRepository indisponibiliteRepository;
    private final TransactionManager transactionManager;

    public RendezVousServiceImpl(RendezVousRepository rendezVousRepository, PatientRepository patientRepository,
                                 IndisponibiliteRepository indisponibiliteRepository,
                                 TransactionManager transactionManager) {
        this.rendezVousRepository = Objects.requireNonNull(rendezVousRepository);
        this.patientRepository = Objects.requireNonNull(patientRepository);
        this.indisponibiliteRepository = Objects.requireNonNull(indisponibiliteRepository);
        this.transactionManager = Objects.requireNonNull(transactionManager);
    }

    /**
     * CA-18 : exécute l'action dans une transaction, planning verrouillé. Deux réservations
     * simultanées passent donc l'une après l'autre ; un refus (exception) annule tout.
     */
    private RendezVous avecPlanningVerrouille(TransactionCallback<RendezVous> action) {
        return transactionManager.executeInTransaction(connection -> {
            rendezVousRepository.verrouillerPlanning(connection);
            return action.execute(connection);
        });
    }

    @Override
    public ResponseDTO<RendezVousDTO> planifierRdv(RendezVousRequestDTO demande) {
        try {
            Session.getInstance().exiger(Droit.GERER_AGENDA);
            if (demande == null || demande.getPatientId() == null) {
                return ResponseDTO.echec("Le patient est obligatoire.");
            }
            LocalDate date = demande.getDate();
            LocalTime heure = validerCreneau(date, demande.getHeure());

            RendezVous rdv = avecPlanningVerrouille(connection -> {
                // Le patient doit exister et ne pas être archivé
                Patient patient = patientRepository.findById(demande.getPatientId());
                if (patient == null) {
                    throw new IllegalArgumentException("Patient introuvable.");
                }
                if (patient.isArchive()) {
                    throw new IllegalStateException(
                            "Ce patient est archivé : impossible de lui donner un rendez-vous.");
                }

                // Pas de chevauchement avec un autre RDV (CA-18) ni une indisponibilité (CA-16)
                verifierChevauchement(date, heure, null, connection);
                verifierDisponibilite(date, heure);

                return rendezVousRepository.save(RendezVous.builder()
                        .patientId(demande.getPatientId())
                        .dateRendezVous(date)
                        .heureRendezVous(heure)
                        .statut("PLANIFIE")
                        .build(), connection);
            });
            return ResponseDTO.succes(versDTO(rdv), "Rendez-vous planifié le " + date + " à " + heure + ".");
        } catch (RuntimeException e) {
            BaseIndisponibleException.siPanne(e);
            return ResponseDTO.echec(e.getMessage());
        }
    }

    @Override
    public ResponseDTO<RendezVousDTO> deplacerRdv(Long rdvId, RendezVousRequestDTO nouveauCreneau) {
        try {
            Session.getInstance().exiger(Droit.GERER_AGENDA);
            if (nouveauCreneau == null) {
                return ResponseDTO.echec("La date et l'heure sont obligatoires.");
            }
            LocalDate date = nouveauCreneau.getDate();
            LocalTime heure = validerCreneau(date, nouveauCreneau.getHeure());

            RendezVous rdv = avecPlanningVerrouille(connection -> {
                RendezVous existant = trouverModifiable(rdvId, connection);
                // On ignore le RDV lui-même : il libère son ancien créneau
                verifierChevauchement(date, heure, existant.getIdRendezVous(), connection);
                verifierDisponibilite(date, heure);

                existant.setDateRendezVous(date);
                existant.setHeureRendezVous(heure);
                rendezVousRepository.update(existant, connection);
                return existant;
            });
            return ResponseDTO.succes(versDTO(rdv), "Rendez-vous déplacé au " + date + " à " + heure + ".");
        } catch (RuntimeException e) {
            BaseIndisponibleException.siPanne(e);
            return ResponseDTO.echec(e.getMessage());
        }
    }

    @Override
    public ResponseDTO<RendezVousDTO> confirmerRdv(Long rdvId) {
        return changerStatut(rdvId, "CONFIRME", "Rendez-vous confirmé.");
    }

    @Override
    public ResponseDTO<RendezVousDTO> annulerRdv(Long rdvId) {
        return changerStatut(rdvId, "ANNULE", "Rendez-vous annulé.");
    }

    @Override
    public List<RendezVousDuJour> getAgenda(LocalDate date) {
        Session.getInstance().exiger(Droit.GERER_AGENDA);
        Objects.requireNonNull(date, "La date est obligatoire");
        return List.copyOf(rendezVousRepository.findAgendaDuJour(date));
    }

    @Override
    public List<RendezVousAConfirmer> getRendezVousAConfirmer() {
        Session.getInstance().exiger(Droit.GERER_AGENDA);
        LocalDateTime maintenant = LocalDateTime.now();
        return rendezVousRepository.findAConfirmer(maintenant.toLocalDate()).stream()
                .filter(r -> !LocalDateTime.of(r.date(), r.heure()).isBefore(maintenant))
                .toList();
    }

    private ResponseDTO<RendezVousDTO> changerStatut(Long rdvId, String statut, String message) {
        try {
            Session.getInstance().exiger(Droit.GERER_AGENDA);
            RendezVous rdv = avecPlanningVerrouille(connection -> {
                RendezVous existant = trouverModifiable(rdvId, connection);
                existant.setStatut(statut);
                rendezVousRepository.update(existant, connection);
                return existant;
            });
            return ResponseDTO.succes(versDTO(rdv), message);
        } catch (RuntimeException e) {
            BaseIndisponibleException.siPanne(e);
            return ResponseDTO.echec(e.getMessage());
        }
    }

    // Seuls les RDV encore à venir (planifiés ou confirmés) peuvent être déplacés, confirmés ou annulés.
    private RendezVous trouverModifiable(Long rdvId, Connection connection) {
        if (rdvId == null || rdvId <= 0) {
            throw new IllegalArgumentException("Identifiant de rendez-vous invalide.");
        }
        RendezVous rdv = rendezVousRepository.findById(rdvId, connection);
        if (rdv == null) {
            throw new IllegalArgumentException("Rendez-vous introuvable.");
        }
        if (!"PLANIFIE".equals(rdv.getStatut()) && !"CONFIRME".equals(rdv.getStatut())) {
            throw new IllegalStateException("Ce rendez-vous est " + rdv.getStatut()
                    + " : seul un rendez-vous planifié ou confirmé peut être modifié.");
        }
        return rdv;
    }

    private LocalTime validerCreneau(LocalDate date, LocalTime heure) {
        if (date == null || heure == null) {
            throw new IllegalArgumentException("La date et l'heure sont obligatoires.");
        }
        heure = heure.withSecond(0).withNano(0);
        if (LocalDateTime.of(date, heure).isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("Impossible de placer un rendez-vous dans le passé.");
        }
        if (heure.isBefore(OUVERTURE) || heure.isAfter(DERNIER_CRENEAU)) {
            throw new IllegalArgumentException("Les rendez-vous sont possibles de " + OUVERTURE
                    + " à " + DERNIER_CRENEAU + ".");
        }
        return heure;
    }

    // Deux RDV de DUREE_MINUTES se chevauchent si leurs débuts sont à moins de DUREE_MINUTES d'écart.
    private void verifierChevauchement(LocalDate date, LocalTime heure, Long rdvIgnore, Connection connection) {
        for (RendezVous existant : rendezVousRepository.findActifsDuJour(date, connection)) {
            if (existant.getIdRendezVous().equals(rdvIgnore)) {
                continue;
            }
            long ecart = Math.abs(Duration.between(existant.getHeureRendezVous(), heure).toMinutes());
            if (ecart < DUREE_MINUTES) {
                LocalTime debut = existant.getHeureRendezVous();
                throw new IllegalStateException("Le créneau est déjà occupé pour ce médecin. Un rendez-vous existe de "
                        + debut + " à " + debut.plusMinutes(DUREE_MINUTES) + ".");
            }
        }
    }

    // US-04 / CA-16 : aucun rendez-vous pendant une indisponibilité du médecin.
    private void verifierDisponibilite(LocalDate date, LocalTime heure) {
        LocalDateTime debut = LocalDateTime.of(date, heure);
        if (indisponibiliteRepository.existeChevauchement(debut, debut.plusMinutes(DUREE_MINUTES))) {
            throw new IllegalStateException("Le médecin est indisponible sur ce créneau.");
        }
    }

    private static RendezVousDTO versDTO(RendezVous rdv) {
        return RendezVousDTO.builder()
                .id(rdv.getIdRendezVous())
                .patientId(rdv.getPatientId())
                .date(rdv.getDateRendezVous())
                .heureDebut(rdv.getHeureRendezVous())
                .heureFin(rdv.getHeureRendezVous().plusMinutes(DUREE_MINUTES))
                .statut(rdv.getStatut())
                .build();
    }
}
