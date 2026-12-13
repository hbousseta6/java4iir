package ma.dental_ops.service.api;

import ma.dental_ops.domain.Intervention;

import java.math.BigDecimal;
import java.util.List;

/** US-09 : enregistrer les interventions d'une consultation à partir du référentiel des actes. */
public interface InterventionService {

    /**
     * Ajoute une intervention : l'acte doit être actif et la consultation en cours.
     * Le libellé et le prix de l'acte sont copiés (snapshot).
     *
     * @param dentFdi numéro de dent FDI, ou null
     * @param zone    zone de la bouche, ou null ; dent et zone ne vont pas ensemble
     */
    Intervention ajouterIntervention(Long consultationId, Long acteId, Integer quantite,
                                     Integer dentFdi, String zone);

    List<Intervention> listerInterventions(Long consultationId);

    /** Retire une intervention tant que la consultation n'est pas validée. */
    void supprimerIntervention(Long interventionId);

    /** Total de la consultation : somme des prix appliqués × quantités. */
    BigDecimal totalConsultation(Long consultationId);
}
