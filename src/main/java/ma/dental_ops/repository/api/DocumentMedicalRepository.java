package ma.dental_ops.repository.api;

import ma.dental_ops.dto.EnTeteDocument;

/** Lecture seule : données nécessaires à l'impression d'un document médical. */
public interface DocumentMedicalRepository {

    /**
     * Patient de la consultation et coordonnées du cabinet.
     *
     * @param medecinNom nom du médecin à reporter sur le document ;
     *                   null = médecin référent du dossier du patient
     * @return l'en-tête, ou null si la consultation n'existe pas
     */
    EnTeteDocument enTete(Long consultationId, String medecinNom);
}
