package ma.dental_ops.ui.controller;

import ma.dental_ops.common.security.Session;
import ma.dental_ops.domain.*;
import ma.dental_ops.dto.EnTeteDocument;
import ma.dental_ops.repository.api.DocumentMedicalRepository;
import ma.dental_ops.repository.api.MedicamentRepository;
import ma.dental_ops.service.api.OrdonnanceService;
import ma.dental_ops.ui.view.OrdonnanceDocument;

import java.util.List;

public class OrdonnanceController {

    private final OrdonnanceService service;
    private final MedicamentRepository medicamentRepository;
    private final DocumentMedicalRepository documentRepository;

    public OrdonnanceController(
            OrdonnanceService service,
            MedicamentRepository medicamentRepository) {
        this(service, medicamentRepository, null);
    }

    public OrdonnanceController(
            OrdonnanceService service,
            MedicamentRepository medicamentRepository,
            DocumentMedicalRepository documentRepository) {
        this.service = service;
        this.medicamentRepository = medicamentRepository;
        this.documentRepository = documentRepository;
    }

    /** CA-25 : seuls les médicaments actifs sont proposés. */
    public List<Medicament> afficherMedicamentsDisponibles() {
        return medicamentRepository.findAll().stream()
                .filter(m -> !Boolean.FALSE.equals(m.getActif()))
                .toList();
    }

    public List<Ordonnance> afficherOrdonnances() {
        return service.afficherOrdonnances();
    }

    public List<OrdonnanceMedicament> afficherMedicamentsOrdonnance(Long id) {
        return service.afficherMedicaments(id);
    }

    public void creerOrdonnance(
            Ordonnance ordonnance,
            List<OrdonnanceMedicament> medicaments) {
        service.creerOrdonnance(ordonnance, medicaments);
    }

    public void emettreOrdonnance(Long id) {
        service.emettreOrdonnance(id);
    }

    public void supprimerOrdonnance(Long id) {
        service.supprimerOrdonnance(id);
    }

    /** Document prêt à imprimer ; aucune donnée n'est créée ni modifiée (CA-35). */
    public OrdonnanceDocument preparerImpression(Long id) {
        Ordonnance ordonnance = service.rechercherOrdonnance(id);
        List<OrdonnanceMedicament> lignes = service.afficherMedicaments(id);
        return new OrdonnanceDocument(enTete(documentRepository, ordonnance.getConsultationId()), ordonnance, lignes);
    }

    static EnTeteDocument enTete(DocumentMedicalRepository repository, Long consultationId) {
        Utilisateur medecin = Session.getInstance().exigerConnexion();
        String nomMedecin = (medecin.getPrenomUtilisateur() == null ? "" : medecin.getPrenomUtilisateur() + " ")
                + (medecin.getNomUtilisateur() == null ? "" : medecin.getNomUtilisateur().toUpperCase());
        EnTeteDocument enTete = repository == null ? null : repository.enTete(consultationId, nomMedecin.trim());
        if (enTete == null) {
            return new EnTeteDocument("DentalSoft", null, null,
                    "Consultation n° " + consultationId, nomMedecin.trim());
        }
        return enTete;
    }
}
