
package ma.dental_ops.service.api;

import ma.dental_ops.domain.CertificatMedical;
import java.util.List;

public interface CertificatMedicalService {

    CertificatMedical creerCertificat(CertificatMedical certificat);

    CertificatMedical rechercherCertificat(Long id);

    List<CertificatMedical> afficherTousLesCertificats();

    /** Supprime un certificat en brouillon ; un certificat émis est refusé. */
    void supprimerCertificat(Long id);

    /** Émet le certificat (date d'émission = aujourd'hui) : il ne peut plus être modifié ni supprimé. */
    CertificatMedical emettreCertificat(Long id);

    /** Durée du repos en jours, bornes comprises (du 1er au 3 = 3 jours). */
    static int dureeEnJours(java.time.LocalDate debut, java.time.LocalDate fin) {
        return (int) java.time.temporal.ChronoUnit.DAYS.between(debut, fin) + 1;
    }
}
