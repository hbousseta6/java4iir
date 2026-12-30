package ma.dental_ops.repository.api;

import java.time.LocalDate;
import java.util.List;
import ma.dental_ops.domain.Consultation;
import java.sql.Connection;
import java.sql.SQLException;

public interface ConsultationRepository {

    long compterConsultations(LocalDate dateDebut, LocalDate dateFin);

    Consultation creer(Long dossierId, Long rendezVousId, LocalDate date);
    Consultation trouver(Long dossierId, Long consultationId);
    List<Consultation> lister(Long dossierId);
    boolean enregistrerObservation(Long dossierId, Long consultationId, String observation);
    boolean valider(Long dossierId, Long consultationId);

    // Étapes d'une transaction ouverte par le service : même connexion pour toutes.
    boolean valider(Connection cn, Long dossierId, Long consultationId) throws SQLException;
    /** Le rendez-vous de la consultation passe à TERMINE. */
    void terminerRendezVous(Connection cn, Long consultationId) throws SQLException;
    /** Le patient ARRIVE passe EN_COURS ; renvoie sa consultation, créée si elle n'existe pas. */
    Consultation demarrer(Connection cn, Long rendezVousId, LocalDate jour) throws SQLException;
}
