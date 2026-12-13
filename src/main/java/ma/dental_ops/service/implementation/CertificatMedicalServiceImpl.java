
package ma.dental_ops.service.implementation;
import ma.dental_ops.common.security.Session;
import ma.dental_ops.common.enums.Droit;
import ma.dental_ops.common.enums.StatutCertificat;

import ma.dental_ops.domain.CertificatMedical;
import ma.dental_ops.repository.api.CertificatMedicalRepository;
import ma.dental_ops.service.api.CertificatMedicalService;

import java.time.LocalDate;
import java.util.List;

public class CertificatMedicalServiceImpl implements CertificatMedicalService {

    private final CertificatMedicalRepository repository;

    public CertificatMedicalServiceImpl(CertificatMedicalRepository repository) {
        this.repository = repository;
    }

    public static final String MESSAGE_PERIODE_INVALIDE =
            "La date de fin ne peut pas être avant la date de début.";
    public static final String MESSAGE_CERTIFICAT_EMIS =
            "Certificat émis : il ne peut plus être modifié ni supprimé.";

    @Override
    public CertificatMedical creerCertificat(CertificatMedical certificat) {
        Session.getInstance().exiger(Droit.GERER_DOCUMENTS_MEDICAUX);

        if (certificat == null) {
            throw new IllegalArgumentException("Certificat obligatoire");
        }

        if (certificat.getConsultationId() == null) {
            throw new IllegalArgumentException("ID consultation obligatoire");
        }

        if (certificat.getDateCertificat() == null) {
            throw new IllegalArgumentException("Date obligatoire");
        }

        if (certificat.getMotif() == null || certificat.getMotif().isBlank()) {
            throw new IllegalArgumentException("Motif obligatoire");
        }

        if (certificat.getDureeRepos() != null && certificat.getDureeRepos() < 0) {
            throw new IllegalArgumentException("Durée de repos invalide");
        }

        if (certificat.getDateFin() != null && certificat.getDateDebut() == null) {
            throw new IllegalArgumentException("Date de début obligatoire avec une date de fin");
        }

        if (certificat.getDateDebut() != null && certificat.getDateFin() != null
                && certificat.getDateFin().isBefore(certificat.getDateDebut())) {
            throw new IllegalArgumentException(MESSAGE_PERIODE_INVALIDE);
        }

        // Durée calculée à partir de la période quand le médecin ne la saisit pas
        if (certificat.getDureeRepos() == null
                && certificat.getDateDebut() != null && certificat.getDateFin() != null) {
            certificat.setDureeRepos(CertificatMedicalService.dureeEnJours(
                    certificat.getDateDebut(), certificat.getDateFin()));
        }

        certificat.setStatut(StatutCertificat.BROUILLON);
        certificat.setDateEmission(null);
        return repository.save(certificat);
    }

    @Override
    public CertificatMedical rechercherCertificat(Long id) {
        Session.getInstance().exiger(Droit.GERER_DOCUMENTS_MEDICAUX);
        if (id == null) {
            throw new IllegalArgumentException("ID obligatoire");
        }
        return repository.findById(id);
    }

    @Override
    public List<CertificatMedical> afficherTousLesCertificats() {
        Session.getInstance().exiger(Droit.GERER_DOCUMENTS_MEDICAUX);
        return repository.findAll();
    }

    @Override
    public void supprimerCertificat(Long id) {
        Session.getInstance().exiger(Droit.GERER_DOCUMENTS_MEDICAUX);
        exigerBrouillon(id);
        repository.deleteById(id);
    }

    @Override
    public CertificatMedical emettreCertificat(Long id) {
        Session.getInstance().exiger(Droit.GERER_DOCUMENTS_MEDICAUX);
        exigerBrouillon(id);
        return repository.marquerEmis(id, LocalDate.now());
    }

    private CertificatMedical exigerBrouillon(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("ID obligatoire");
        }
        CertificatMedical certificat = repository.findById(id);
        if (certificat == null) {
            throw new IllegalArgumentException("Certificat introuvable");
        }
        if (certificat.getStatut() == StatutCertificat.EMIS) {
            throw new IllegalStateException(MESSAGE_CERTIFICAT_EMIS);
        }
        return certificat;
    }
}
