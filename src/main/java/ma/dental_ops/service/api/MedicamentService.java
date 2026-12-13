package ma.dental_ops.service.api;

import ma.dental_ops.domain.Medicament;

import java.util.List;

/** US-10 : référentiel des médicaments (médecin). Seuls les médicaments actifs sont prescriptibles. */
public interface MedicamentService {

    Medicament ajouterMedicament(Medicament medicament);

    Medicament modifierMedicament(Medicament medicament);

    List<Medicament> afficherTousLesMedicaments();

    /** Médicaments proposés dans une ordonnance (CA-25). */
    List<Medicament> afficherMedicamentsActifs();
}
