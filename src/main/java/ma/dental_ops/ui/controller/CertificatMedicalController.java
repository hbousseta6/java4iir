package ma.dental_ops.ui.controller;

import ma.dental_ops.domain.CertificatMedical;
import ma.dental_ops.repository.api.DocumentMedicalRepository;
import ma.dental_ops.service.api.CertificatMedicalService;
import ma.dental_ops.ui.view.CertificatDocument;

import java.util.List;

public class CertificatMedicalController {

    private final CertificatMedicalService service;
    private final DocumentMedicalRepository documentRepository;

    public CertificatMedicalController(CertificatMedicalService service) {
        this(service, null);
    }

    public CertificatMedicalController(CertificatMedicalService service,
                                       DocumentMedicalRepository documentRepository) {
        this.service = service;
        this.documentRepository = documentRepository;
    }

    public CertificatMedical creerCertificat(CertificatMedical certificat) {
        return service.creerCertificat(certificat);
    }

    public CertificatMedical rechercherCertificat(Long id) {
        return service.rechercherCertificat(id);
    }

    public List<CertificatMedical> afficherCertificats() {
        return service.afficherTousLesCertificats();
    }

    public void supprimerCertificat(Long id) {
        service.supprimerCertificat(id);
    }

    public CertificatMedical emettreCertificat(Long id) {
        return service.emettreCertificat(id);
    }

    /** Document prêt à imprimer ; une réimpression ne crée aucun certificat (CA-35). */
    public CertificatDocument preparerImpression(Long id) {
        CertificatMedical certificat = service.rechercherCertificat(id);
        if (certificat == null) {
            throw new IllegalArgumentException("Certificat introuvable");
        }
        return new CertificatDocument(
                OrdonnanceController.enTete(documentRepository, certificat.getConsultationId()), certificat);
    }
}
