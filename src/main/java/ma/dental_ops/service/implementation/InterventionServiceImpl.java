package ma.dental_ops.service.implementation;

import ma.dental_ops.common.enums.Droit;
import ma.dental_ops.common.enums.StatutConsultation;
import ma.dental_ops.common.security.Session;
import ma.dental_ops.domain.Acte;
import ma.dental_ops.domain.Intervention;
import ma.dental_ops.repository.api.ActeRepository;
import ma.dental_ops.repository.api.InterventionRepository;
import ma.dental_ops.service.api.InterventionService;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Objects;

/** US-09 : règles CA-22 à CA-24, RG-07 et RG-08 sur les interventions. */
public class InterventionServiceImpl implements InterventionService {

    public static final String MESSAGE_CONSULTATION_VALIDEE =
            "Consultation validée : ses interventions ne peuvent plus être modifiées.";
    public static final String MESSAGE_DENT_INVALIDE =
            "Numéro de dent FDI invalide (11 à 48, ou 51 à 85 pour une dent temporaire).";

    private final InterventionRepository interventionRepository;
    private final ActeRepository acteRepository;

    public InterventionServiceImpl(InterventionRepository interventionRepository,
                                   ActeRepository acteRepository) {
        this.interventionRepository = Objects.requireNonNull(interventionRepository);
        this.acteRepository = Objects.requireNonNull(acteRepository);
    }

    @Override
    public Intervention ajouterIntervention(Long consultationId, Long acteId, Integer quantite,
                                            Integer dentFdi, String zone) {
        Session.getInstance().exiger(Droit.GERER_CONSULTATIONS);

        if (consultationId == null) {
            throw new IllegalArgumentException("Consultation obligatoire");
        }
        if (acteId == null) {
            throw new IllegalArgumentException("Choisissez un acte");
        }
        if (quantite == null || quantite <= 0) {
            throw new IllegalArgumentException("La quantité doit être supérieure à 0");
        }
        String zoneNettoyee = zone == null || zone.isBlank() ? null : zone.trim();
        if (dentFdi != null && zoneNettoyee != null) {
            throw new IllegalArgumentException("Indiquez soit une dent, soit une zone, pas les deux");
        }
        if (dentFdi != null && !dentFdiValide(dentFdi)) {
            throw new IllegalArgumentException(MESSAGE_DENT_INVALIDE);
        }
        exigerConsultationEnCours(consultationId);

        Acte acte = acteRepository.findById(acteId);
        if (acte == null) {
            throw new IllegalArgumentException("Acte introuvable");
        }
        if (Boolean.FALSE.equals(acte.getActif())) {
            throw new IllegalStateException(ActeServiceImpl.MESSAGE_ACTE_INACTIF);
        }

        Intervention intervention = Intervention.builder()
                .consultationId(consultationId)
                .acteId(acte.getId())
                .libelleActe(acte.getLibelle())
                .prixApplique(acte.getPrix())
                .quantite(quantite)
                .dentFdi(dentFdi)
                .zone(zoneNettoyee)
                .build();
        return interventionRepository.save(intervention);
    }

    @Override
    public List<Intervention> listerInterventions(Long consultationId) {
        Session.getInstance().exiger(Droit.GERER_CONSULTATIONS);
        if (consultationId == null) {
            throw new IllegalArgumentException("Consultation obligatoire");
        }
        return interventionRepository.findByConsultationId(consultationId);
    }

    @Override
    public void supprimerIntervention(Long interventionId) {
        Session.getInstance().exiger(Droit.GERER_CONSULTATIONS);
        if (interventionId == null) {
            throw new IllegalArgumentException("ID obligatoire");
        }
        Intervention intervention = interventionRepository.findById(interventionId);
        if (intervention == null) {
            throw new IllegalArgumentException("Intervention introuvable");
        }
        exigerConsultationEnCours(intervention.getConsultationId());
        interventionRepository.deleteById(interventionId);
    }

    @Override
    public BigDecimal totalConsultation(Long consultationId) {
        return total(listerInterventions(consultationId));
    }

    /** Somme des montants des lignes, arrondie au centime. */
    public static BigDecimal total(List<Intervention> interventions) {
        return interventions.stream()
                .map(Intervention::getMontant)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
    }

    /** Notation FDI : quadrant 1 à 4 et dent 1 à 8 (adulte), ou quadrant 5 à 8 et dent 1 à 5 (enfant). */
    public static boolean dentFdiValide(int dent) {
        int quadrant = dent / 10;
        int position = dent % 10;
        if (quadrant >= 1 && quadrant <= 4) {
            return position >= 1 && position <= 8;
        }
        if (quadrant >= 5 && quadrant <= 8) {
            return position >= 1 && position <= 5;
        }
        return false;
    }

    private void exigerConsultationEnCours(Long consultationId) {
        StatutConsultation statut = interventionRepository.statutConsultation(consultationId);
        if (statut == null) {
            throw new IllegalArgumentException("Consultation introuvable");
        }
        if (statut == StatutConsultation.VALIDEE) {
            throw new IllegalStateException(MESSAGE_CONSULTATION_VALIDEE);
        }
    }
}
