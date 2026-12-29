package ma.dental_ops.ui.controller;

import ma.dental_ops.common.enums.StatutUtilisateur;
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

    /** Le document porte le nom du médecin connecté ; pour un administrateur, celui du médecin référent. */
    static EnTeteDocument enTete(DocumentMedicalRepository repository, Long consultationId) {
        Utilisateur connecte = Session.getInstance().exigerConnexion();
        String nomMedecin = connecte.getStatutUtilisateur() == StatutUtilisateur.ADMINISTRATEUR ? null
                : ((connecte.getPrenomUtilisateur() == null ? "" : connecte.getPrenomUtilisateur() + " ")
                + (connecte.getNomUtilisateur() == null ? "" : connecte.getNomUtilisateur().toUpperCase())).trim();
        EnTeteDocument enTete = repository == null ? null : repository.enTete(consultationId, nomMedecin);
        if (enTete == null) {
            return new EnTeteDocument("Dental Soft", null, null,
                    "Consultation n° " + consultationId, nomMedecin);
        }
        return enTete;
    }
}
