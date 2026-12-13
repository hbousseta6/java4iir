
package ma.dental_ops.service.api;

import ma.dental_ops.domain.Ordonnance;
import ma.dental_ops.domain.OrdonnanceMedicament;

import java.util.List;

public interface OrdonnanceService {

    Ordonnance creerOrdonnance(
            Ordonnance ordonnance,
            List<OrdonnanceMedicament> medicaments
    );

    List<Ordonnance> afficherOrdonnances();

    Ordonnance rechercherOrdonnance(Long id);

    List<OrdonnanceMedicament> afficherMedicaments(Long ordonnanceId);

    /** Modifie une ordonnance en brouillon ; une ordonnance émise est refusée. */
    Ordonnance modifierOrdonnance(Ordonnance ordonnance, List<OrdonnanceMedicament> medicaments);

    /** Émet l'ordonnance (date d'émission = aujourd'hui) : elle ne peut plus être modifiée ni supprimée. */
    Ordonnance emettreOrdonnance(Long id);

    void supprimerOrdonnance(Long id);
}
