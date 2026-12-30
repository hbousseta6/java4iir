package ma.dental_ops.repository.jdbcMySql;

import ma.dental_ops.config.JdbcConnectionFactory;
import ma.dental_ops.repository.api.ConsultationRepository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.sql.Statement;
import java.util.List;
import java.util.ArrayList;
import ma.dental_ops.domain.Consultation;
import ma.dental_ops.common.enums.StatutConsultation;

public class ConsultationRepositoryImpl implements ConsultationRepository {

    // Le dossier est celui du patient du RDV, dont patient_id est UNIQUE dans dossier_medical.
    private static final String LECTURE = """
            SELECT c.*, d.id_dossier
            FROM consultation c
            JOIN rendez_vous r ON r.id_rendez_vous = c.rendez_vous_id
            JOIN dossier_medical d ON d.patient_id = r.patient_id
            """;

    @Override
    public Consultation creer(Long dossierId, Long rendezVousId, LocalDate date) {
        try (Connection cn = connectionFactory.createConnection()) {
            return creer(cn, dossierId, rendezVousId, date);
        } catch (SQLException e) {
            throw new IllegalStateException("Impossible de créer la consultation.", e);
        }
    }

    private Consultation creer(Connection cn, Long dossierId, Long rendezVousId, LocalDate date) {
        String sql = """
                INSERT INTO consultation (rendez_vous_id, date_consultation, observations, statut)
                SELECT r.id_rendez_vous, ?, '', 'EN_COURS'
                FROM rendez_vous r JOIN dossier_medical d ON d.patient_id = r.patient_id
                WHERE r.id_rendez_vous = ? AND d.id_dossier = ?
                """;
        try (PreparedStatement ps = cn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setDate(1, java.sql.Date.valueOf(date));
            ps.setLong(2, rendezVousId);
            ps.setLong(3, dossierId);
            if (ps.executeUpdate() != 1) {
                throw new IllegalArgumentException("Le rendez-vous ne correspond pas à ce dossier.");
            }
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (!keys.next()) throw new IllegalStateException("Identifiant de consultation absent.");
                return Consultation.builder().idConsultation(keys.getLong(1))
                        .rendezVousId(rendezVousId).dossierId(dossierId).dateConsultation(date)
                        .observations("").statut(StatutConsultation.EN_COURS).build();
            }
        } catch (SQLException e) {
            if (e.getErrorCode() == 1062) {
                throw new IllegalStateException("Ce rendez-vous possède déjà une consultation.", e);
            }
            throw new IllegalStateException("Impossible de créer la consultation.", e);
        }
    }

    @Override
    public Consultation trouver(Long dossierId, Long consultationId) {
        try (Connection cn = connectionFactory.createConnection();
             PreparedStatement ps = cn.prepareStatement(
                     LECTURE + " WHERE d.id_dossier = ? AND c.id_consultation = ?")) {
            ps.setLong(1, dossierId);
            ps.setLong(2, consultationId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapper(rs) : null;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Impossible de lire la consultation.", e);
        }
    }

    @Override
    public List<Consultation> lister(Long dossierId) {
        try (Connection cn = connectionFactory.createConnection();
             PreparedStatement ps = cn.prepareStatement(LECTURE
                     + " WHERE d.id_dossier = ? ORDER BY c.date_consultation DESC, c.id_consultation DESC")) {
            ps.setLong(1, dossierId);
            List<Consultation> consultations = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) consultations.add(mapper(rs));
            }
            return consultations;
        } catch (SQLException e) {
            throw new IllegalStateException("Impossible de lister les consultations.", e);
        }
    }

    @Override
    public boolean enregistrerObservation(Long dossierId, Long consultationId, String observation) {
        return modifier(dossierId, consultationId, observation, false);
    }

    @Override
    public boolean valider(Long dossierId, Long consultationId) {
        return modifier(dossierId, consultationId, null, true);
    }

    @Override
    public boolean valider(Connection cn, Long dossierId, Long consultationId) throws SQLException {
        return modifier(cn, dossierId, consultationId, null, true);
    }

    @Override
    public void terminerRendezVous(Connection cn, Long consultationId) throws SQLException {
        String sql = """
                UPDATE rendez_vous r JOIN consultation c ON c.rendez_vous_id = r.id_rendez_vous
                SET r.statut = 'TERMINE'
                WHERE c.id_consultation = ? AND r.statut IN ('PLANIFIE', 'CONFIRME', 'ARRIVE', 'EN_COURS')
                """;
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setLong(1, consultationId);
            ps.executeUpdate();
        }
    }

    @Override
    public Consultation demarrer(Connection cn, Long rendezVousId, LocalDate jour) throws SQLException {
        try (PreparedStatement ps = cn.prepareStatement("UPDATE rendez_vous SET statut = 'EN_COURS' "
                + "WHERE id_rendez_vous = ? AND date_rendez_vous = ? AND statut = 'ARRIVE'")) {
            ps.setLong(1, rendezVousId);
            ps.setDate(2, java.sql.Date.valueOf(jour));
            if (ps.executeUpdate() != 1) {
                throw new IllegalStateException("Seul un patient arrivé aujourd'hui peut passer en cours");
            }
        }
        try (PreparedStatement ps = cn.prepareStatement(LECTURE + " WHERE r.id_rendez_vous = ?")) {
            ps.setLong(1, rendezVousId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapper(rs);
            }
        }
        long dossierId;
        try (PreparedStatement ps = cn.prepareStatement("""
                SELECT d.id_dossier FROM dossier_medical d
                JOIN rendez_vous r ON r.patient_id = d.patient_id WHERE r.id_rendez_vous = ?
                """)) {
            ps.setLong(1, rendezVousId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new IllegalStateException("Ce patient n'a pas de dossier médical.");
                dossierId = rs.getLong(1);
            }
        }
        return creer(cn, dossierId, rendezVousId, jour);
    }

    private boolean modifier(Long dossierId, Long consultationId, String observation, boolean cloture) {
        try (Connection cn = connectionFactory.createConnection()) {
            return modifier(cn, dossierId, consultationId, observation, cloture);
        } catch (SQLException e) {
            throw new IllegalStateException("Impossible de modifier la consultation.", e);
        }
    }

    private boolean modifier(Connection cn, Long dossierId, Long consultationId, String observation,
                             boolean cloture) throws SQLException {
        String modification = cloture ? "c.statut = 'VALIDEE'" : "c.observations = ?";
        String sql = """
                UPDATE consultation c
                JOIN rendez_vous r ON r.id_rendez_vous = c.rendez_vous_id
                JOIN dossier_medical d ON d.patient_id = r.patient_id
                SET """ + " " + modification + """
                 WHERE c.id_consultation = ? AND d.id_dossier = ? AND c.statut = 'EN_COURS'
                """;
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            int index = 1;
            if (!cloture) ps.setString(index++, observation);
            ps.setLong(index++, consultationId);
            ps.setLong(index, dossierId);
            return ps.executeUpdate() == 1;
        }
    }

    private Consultation mapper(ResultSet rs) throws SQLException {
        return Consultation.builder().idConsultation(rs.getLong("id_consultation"))
                .rendezVousId(rs.getLong("rendez_vous_id")).dossierId(rs.getLong("id_dossier"))
                .dateConsultation(rs.getDate("date_consultation").toLocalDate())
                .observations(rs.getString("observations"))
                .statut(StatutConsultation.valueOf(rs.getString("statut"))).build();
    }

    private final JdbcConnectionFactory connectionFactory;

    public ConsultationRepositoryImpl() {
        this(JdbcConnectionFactory.getInstance());
    }

    public ConsultationRepositoryImpl(JdbcConnectionFactory connectionFactory) {
        this.connectionFactory = java.util.Objects.requireNonNull(connectionFactory);
    }

    @Override
    public long compterConsultations(LocalDate dateDebut, LocalDate dateFin) {

        String sql = """
                SELECT COUNT(*)
                FROM consultation
                WHERE date_consultation BETWEEN ? AND ?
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
                    "Erreur lors du comptage des consultations", e);
        }

        return 0;
    }
}
