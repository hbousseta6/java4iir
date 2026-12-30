package ma.dental_ops.repository.jdbcMySql;

import ma.dental_ops.config.JdbcConnectionFactory;
import ma.dental_ops.domain.RendezVous;
import ma.dental_ops.dto.RendezVousAConfirmer;
import ma.dental_ops.dto.RendezVousDuJour;
import ma.dental_ops.repository.api.RendezVousRepository;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Time;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class RendezVousRepositoryImpl implements RendezVousRepository {

    private final JdbcConnectionFactory connectionFactory;

    public RendezVousRepositoryImpl() {
        this(JdbcConnectionFactory.getInstance());
    }

    public RendezVousRepositoryImpl(JdbcConnectionFactory connectionFactory) {
        this.connectionFactory = java.util.Objects.requireNonNull(connectionFactory);
    }

    @Override
    public long compterRendezVous(LocalDate dateDebut, LocalDate dateFin) {

        String sql = """
                SELECT COUNT(*)
                FROM rendez_vous
                WHERE date_rendez_vous BETWEEN ? AND ?
                AND statut <> 'ANNULE'
                """;

        try (Connection cn = connectionFactory.createConnection();
             PreparedStatement ps = cn.prepareStatement(sql)) {

            ps.setDate(1, java.sql.Date.valueOf(dateDebut));
            ps.setDate(2, java.sql.Date.valueOf(dateFin));

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getLong(1);
                }
            }

        } catch (SQLException e) {
            e.printStackTrace();

            throw new RuntimeException(
                    "Erreur lors du comptage des rendez-vous du jour", e
            );
        }

        return 0;
    }

    @Override
    public long compterPatientsRecus(LocalDate dateDebut, LocalDate dateFin) {

        String sql = """
                SELECT COUNT(DISTINCT patient_id)
                FROM rendez_vous
                WHERE date_rendez_vous BETWEEN ? AND ?
                AND statut = 'TERMINE'
                """;

        try (Connection cn = connectionFactory.createConnection();
             PreparedStatement ps = cn.prepareStatement(sql)) {

            ps.setDate(1, java.sql.Date.valueOf(dateDebut));
            ps.setDate(2, java.sql.Date.valueOf(dateFin));

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getLong(1);
                }
            }

        } catch (SQLException e) {
            throw new RuntimeException(
                    "Erreur lors du comptage des patients reçus", e);
        }

        return 0;
    }
    @Override
    public long compterRendezVousDuJour(LocalDate date) {

        String sql = """
            SELECT COUNT(*)
            FROM rendez_vous
            WHERE date_rendez_vous = ?
            AND statut <> 'ANNULE'
            """;

        try (Connection cn = connectionFactory.createConnection();
             PreparedStatement ps = cn.prepareStatement(sql)) {

            ps.setDate(1, java.sql.Date.valueOf(date));

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getLong(1);
                }
            }

        } catch (SQLException e) {
            throw new RuntimeException(
                    "Erreur lors du comptage des rendez-vous du jour", e
            );
        }

        return 0;
    }

    // ===== US-05 : PLANIFICATION DES RENDEZ-VOUS =====

    @Override
    public RendezVous save(RendezVous rdv) {
        try (Connection cn = connectionFactory.createConnection()) {
            return save(rdv, cn);
        } catch (SQLException e) {
            throw new RuntimeException("Erreur lors de l'enregistrement du rendez-vous", e);
        }
    }

    @Override
    public RendezVous save(RendezVous rdv, Connection cn) {

        String sql = """
            INSERT INTO rendez_vous (patient_id, date_rendez_vous, heure_rendez_vous, statut)
            VALUES (?, ?, ?, ?)
            """;

        try (PreparedStatement ps = cn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setLong(1, rdv.getPatientId());
            ps.setDate(2, Date.valueOf(rdv.getDateRendezVous()));
            ps.setTime(3, Time.valueOf(rdv.getHeureRendezVous()));
            ps.setString(4, rdv.getStatut());
            ps.executeUpdate();

            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    rdv.setIdRendezVous(rs.getLong(1));
                }
            }
            return rdv;

        } catch (SQLException e) {
            throw new RuntimeException("Erreur lors de l'enregistrement du rendez-vous", e);
        }
    }

    @Override
    public void update(RendezVous rdv) {
        try (Connection cn = connectionFactory.createConnection()) {
            update(rdv, cn);
        } catch (SQLException e) {
            throw new RuntimeException("Erreur lors de la mise à jour du rendez-vous", e);
        }
    }

    @Override
    public void update(RendezVous rdv, Connection cn) {

        String sql = """
            UPDATE rendez_vous
            SET date_rendez_vous = ?, heure_rendez_vous = ?, statut = ?
            WHERE id_rendez_vous = ?
            """;

        try (PreparedStatement ps = cn.prepareStatement(sql)) {

            ps.setDate(1, Date.valueOf(rdv.getDateRendezVous()));
            ps.setTime(2, Time.valueOf(rdv.getHeureRendezVous()));
            ps.setString(3, rdv.getStatut());
            ps.setLong(4, rdv.getIdRendezVous());

            if (ps.executeUpdate() != 1) {
                throw new IllegalStateException("Rendez-vous introuvable");
            }

        } catch (SQLException e) {
            throw new RuntimeException("Erreur lors de la mise à jour du rendez-vous", e);
        }
    }

    @Override
    public RendezVous findById(Long id) {
        try (Connection cn = connectionFactory.createConnection()) {
            return findById(id, cn);
        } catch (SQLException e) {
            throw new RuntimeException("Erreur lors de la recherche du rendez-vous", e);
        }
    }

    @Override
    public RendezVous findById(Long id, Connection cn) {

        String sql = "SELECT * FROM rendez_vous WHERE id_rendez_vous = ?";

        try (PreparedStatement ps = cn.prepareStatement(sql)) {

            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRendezVous(rs);
                }
            }

        } catch (SQLException e) {
            throw new RuntimeException("Erreur lors de la recherche du rendez-vous", e);
        }
        return null;
    }

    @Override
    public List<RendezVous> findActifsDuJour(LocalDate date) {
        try (Connection cn = connectionFactory.createConnection()) {
            return findActifsDuJour(date, cn);
        } catch (SQLException e) {
            throw new RuntimeException("Erreur lors du chargement des rendez-vous", e);
        }
    }

    @Override
    public List<RendezVous> findActifsDuJour(LocalDate date, Connection cn) {

        String sql = """
            SELECT * FROM rendez_vous
            WHERE date_rendez_vous = ?
            AND statut NOT IN ('ANNULE', 'ABSENT')
            ORDER BY heure_rendez_vous
            """;

        List<RendezVous> result = new ArrayList<>();
        try (PreparedStatement ps = cn.prepareStatement(sql)) {

            ps.setDate(1, Date.valueOf(date));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(mapRendezVous(rs));
                }
            }

        } catch (SQLException e) {
            throw new RuntimeException("Erreur lors du chargement des rendez-vous", e);
        }
        return result;
    }

    @Override
    public List<RendezVousDuJour> findAgendaDuJour(LocalDate date) {

        String sql = """
            SELECT r.id_rendez_vous, p.id_patient, p.nom, p.prenom, r.heure_rendez_vous, r.statut
            FROM rendez_vous r JOIN patient p ON p.id_patient = r.patient_id
            WHERE r.date_rendez_vous = ?
            ORDER BY r.heure_rendez_vous, r.id_rendez_vous
            """;

        List<RendezVousDuJour> result = new ArrayList<>();
        try (Connection cn = connectionFactory.createConnection();
             PreparedStatement ps = cn.prepareStatement(sql)) {

            ps.setDate(1, Date.valueOf(date));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(new RendezVousDuJour(rs.getLong("id_rendez_vous"),
                            rs.getLong("id_patient"), rs.getString("nom"), rs.getString("prenom"),
                            rs.getTime("heure_rendez_vous").toLocalTime(), rs.getString("statut")));
                }
            }

        } catch (SQLException e) {
            throw new RuntimeException("Erreur lors du chargement de l'agenda", e);
        }
        return result;
    }

    @Override
    public void verrouillerPlanning(Connection cn) {
        String sql = """
            SELECT id_utilisateur FROM utilisateur
            WHERE statut_utilisateur = 'MEDECIN'
            ORDER BY id_utilisateur
            FOR UPDATE
            """;
        try (PreparedStatement ps = cn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            if (!rs.next()) {
                throw new IllegalStateException("Aucun médecin enregistré : impossible de gérer les rendez-vous.");
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erreur lors du verrouillage du planning", e);
        }
    }

    @Override
    public List<RendezVousAConfirmer> findAConfirmer(LocalDate depuis) {

        String sql = """
            SELECT r.id_rendez_vous, p.id_patient, p.nom, p.prenom, p.telephone,
                   r.date_rendez_vous, r.heure_rendez_vous
            FROM rendez_vous r JOIN patient p ON p.id_patient = r.patient_id
            WHERE r.date_rendez_vous >= ? AND r.statut = 'PLANIFIE'
            ORDER BY r.date_rendez_vous, r.heure_rendez_vous, r.id_rendez_vous
            """;

        List<RendezVousAConfirmer> result = new ArrayList<>();
        try (Connection cn = connectionFactory.createConnection();
             PreparedStatement ps = cn.prepareStatement(sql)) {

            ps.setDate(1, Date.valueOf(depuis));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(new RendezVousAConfirmer(rs.getLong("id_rendez_vous"), rs.getLong("id_patient"),
                            rs.getString("nom"), rs.getString("prenom"), rs.getString("telephone"),
                            rs.getDate("date_rendez_vous").toLocalDate(),
                            rs.getTime("heure_rendez_vous").toLocalTime()));
                }
            }

        } catch (SQLException e) {
            throw new RuntimeException("Erreur lors du chargement des rendez-vous à confirmer", e);
        }
        return result;
    }

    private RendezVous mapRendezVous(ResultSet rs) throws SQLException {
        return RendezVous.builder()
                .idRendezVous(rs.getLong("id_rendez_vous"))
                .patientId(rs.getLong("patient_id"))
                .dateRendezVous(rs.getDate("date_rendez_vous").toLocalDate())
                .heureRendezVous(rs.getTime("heure_rendez_vous").toLocalTime())
                .statut(rs.getString("statut"))
                .build();
    }
}
