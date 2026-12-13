package ma.dental_ops.ui.controller;

import ma.dental_ops.domain.Medicament;
import ma.dental_ops.service.api.MedicamentService;

import java.util.List;

/** US-10 : gestion de la liste des médicaments. */
public class MedicamentController {

    private final MedicamentService service;

    public MedicamentController(MedicamentService service) {
        this.service = service;
    }

    public List<Medicament> afficherMedicaments() {
        return service.afficherTousLesMedicaments();
    }

    public Medicament ajouter(Medicament medicament) {
        return service.ajouterMedicament(medicament);
    }

    public Medicament modifier(Medicament medicament) {
        return service.modifierMedicament(medicament);
    }
}
