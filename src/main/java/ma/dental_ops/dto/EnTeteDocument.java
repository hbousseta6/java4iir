package ma.dental_ops.dto;

/**
 * US-10 / US-11 (PV-12) : informations imprimées en tête d'une ordonnance ou d'un certificat.
 *
 * @param cabinetNom       nom du cabinet (paramètres du cabinet)
 * @param cabinetAdresse   adresse du cabinet, ou null
 * @param cabinetTelephone téléphone du cabinet, ou null
 * @param patientNom       « NOM Prénom » du patient de la consultation
 * @param medecinNom       médecin auteur du document
 */
public record EnTeteDocument(String cabinetNom, String cabinetAdresse, String cabinetTelephone,
                             String patientNom, String medecinNom) {
}
