package ma.dental_ops.service.implementation;

import ma.dental_ops.common.enums.Droit;
import ma.dental_ops.common.security.Session;
import ma.dental_ops.domain.Medicament;
import ma.dental_ops.repository.api.MedicamentRepository;
import ma.dental_ops.service.api.MedicamentService;

import java.util.List;
import java.util.Objects;

public class MedicamentServiceImpl implements MedicamentService {

    private final MedicamentRepository repository;

    public MedicamentServiceImpl(MedicamentRepository repository) {
        this.repository = Objects.requireNonNull(repository);
    }

    @Override
    public Medicament ajouterMedicament(Medicament medicament) {
        Session.getInstance().exiger(Droit.GERER_REFERENTIELS);
        valider(medicament);
        if (medicament.getActif() == null) {
            medicament.setActif(Boolean.TRUE);
        }
        return repository.save(medicament);
    }

    @Override
    public Medicament modifierMedicament(Medicament medicament) {
        Session.getInstance().exiger(Droit.GERER_REFERENTIELS);
        valider(medicament);
        if (medicament.getId() == null) {
            throw new IllegalArgumentException("ID obligatoire");
        }
        if (repository.findById(medicament.getId()) == null) {
            throw new IllegalArgumentException("Médicament introuvable");
        }
        if (medicament.getActif() == null) {
            medicament.setActif(Boolean.TRUE);
        }
        return repository.update(medicament);
    }

    @Override
    public List<Medicament> afficherTousLesMedicaments() {
        Session.getInstance().exiger(Droit.GERER_REFERENTIELS);
        return repository.findAll();
    }

    @Override
    public List<Medicament> afficherMedicamentsActifs() {
        Session.getInstance().exigerConnexion();
        return repository.findAll().stream()
                .filter(m -> !Boolean.FALSE.equals(m.getActif()))
                .toList();
    }

    private static void valider(Medicament medicament) {
        if (medicament == null) {
            throw new IllegalArgumentException("Médicament obligatoire");
        }
        if (medicament.getNom() == null || medicament.getNom().isBlank()) {
            throw new IllegalArgumentException("Nom obligatoire");
        }
        if (medicament.getStock() != null && medicament.getStock() < 0) {
            throw new IllegalArgumentException("Stock invalide");
        }
    }
}
