package ma.dental_ops.repository.api;

import ma.dental_ops.domain.RendezVous;
import ma.dental_ops.dto.RendezVousAConfirmer;
import ma.dental_ops.dto.RendezVousDuJour;

import java.sql.Connection;
import java.time.LocalDate;
import java.util.List;

public interface RendezVousRepository {

    // --- Méthodes existantes pour le dashboard (ne pas supprimer) ---
    long compterRendezVous(LocalDate dateDebut, LocalDate dateFin);

    long compterPatientsRecus(LocalDate dateDebut, LocalDate dateFin);

    long compterRendezVousDuJour(LocalDate date);

    // --- US-05 : planification des rendez-vous ---

    // Planifier un nouveau RDV
    RendezVous save(RendezVous rdv);

    // Mettre à jour (déplacer, confirmer, annuler)
    void update(RendezVous rdv);

    // Récupérer un RDV par son ID
    RendezVous findById(Long id);

    // RDV qui occupent encore un créneau ce jour-là (ni annulés ni absents) : sert au contrôle de chevauchement
    List<RendezVous> findActifsDuJour(LocalDate date);

    // Agenda complet d'une journée, avec le nom du patient
    List<RendezVousDuJour> findAgendaDuJour(LocalDate date);

    // RDV encore PLANIFIE à partir d'une date, du plus proche au plus lointain
    List<RendezVousAConfirmer> findAConfirmer(LocalDate depuis);

    // --- US-05 / CA-18 : opérations dans une transaction existante ---

    /**
     * Verrouille le planning (SELECT ... FOR UPDATE sur les médecins) jusqu'à la fin de la
     * transaction : une seconde réservation attend la fin de la première. À appeler en premier.
     * L'agenda est commun au cabinet (rendez_vous n'a pas de médecin), donc tous les médecins sont verrouillés.
     */
    void verrouillerPlanning(Connection connection);

    RendezVous save(RendezVous rdv, Connection connection);

    void update(RendezVous rdv, Connection connection);

    RendezVous findById(Long id, Connection connection);

    List<RendezVous> findActifsDuJour(LocalDate date, Connection connection);
}
