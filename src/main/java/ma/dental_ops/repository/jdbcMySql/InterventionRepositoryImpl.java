package ma.dental_ops.repository.jdbcMySql;

import ma.dental_ops.common.enums.StatutConsultation;
import ma.dental_ops.config.JdbcConnectionFactory;
import ma.dental_ops.domain.Intervention;
import ma.dental_ops.repository.api.InterventionRepository;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** US-09 : accès JDBC aux interventions (consultation_acte), requêtes paramétrées. */
public class InterventionRepositoryImpl implements InterventionRepository {

    private static final String SELECT = """
            SELECT ca.id_consultation_acte, ca.consultation_id, ca.acte_id,
                   COALESCE(ca.libelle_acte_snapshot, a.libelle) AS libelle,
                   ca.quantite, ca.prix_applique, ca.dent_fdi, ca.zone
            FROM consultation_acte ca
            JOIN acte a ON a.id_acte = ca.acte_id
            """;

    private final JdbcConnectionFactory connectionFactory;

    public InterventionRepositoryImpl() {
        this(JdbcConnectionFactory.getInstance());
    }

    public InterventionRepositoryImpl(JdbcConnectionFactory connectionFactory) {
        this.connectionFactory = Objects.requireNonNull(connectionFactory);
    }

    @Override
    public Intervention save(Intervention i) {
        String sql = """
                INSERT INTO consultation_acte
                (consultation_id, acte_id, libelle_acte_snapshot, quantite, prix_applique, dent_fdi, zone)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """;
        try (Connection c = connectionFactory.createConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, i.getConsultationId());
            ps.setLong(2, i.getActeId());
            ps.setString(3, i.getLibelleActe());
            ps.setInt(4, i.getQuantite());
            ps.setBigDecimal(5, i.getPrixApplique());
            if (i.getDentFdi() == null) {
                ps.setNull(6, Types.TINYINT);
            } else {
                ps.setInt(6, i.getDentFdi());
            }
            ps.setString(7, i.getZone());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) i.setId(rs.getLong(1));
            }
            return i;
        } catch (SQLException e) {
            throw new RuntimeException("Erreur lors de l'enregistrement de l'intervention : " + e.getMessage(), e);
        }
    }

    @Override
    public Intervention findById(Long id) {
        try (Connection c = connectionFactory.createConnection();
             PreparedStatement ps = c.prepareStatement(SELECT + " WHERE ca.id_consultation_acte = ?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? RowMappers.intervention(rs) : null;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erreur de recherche de l'intervention", e);
        }
    }

    @Override
    public List<Intervention> findByConsultationId(Long consultationId) {
        List<Intervention> liste = new ArrayList<>();
        try (Connection c = connectionFactory.createConnection();
             PreparedStatement ps = c.prepareStatement(
                     SELECT + " WHERE ca.consultation_id = ? ORDER BY ca.id_consultation_acte")) {
            ps.setLong(1, consultationId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) liste.add(RowMappers.intervention(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erreur de chargement des interventions", e);
        }
        return liste;
    }

    @Override
    public void deleteById(Long id) {
        try (Connection c = connectionFactory.createConnection();
             PreparedStatement ps = c.prepareStatement(
                     "DELETE FROM consultation_acte WHERE id_consultation_acte = ?")) {
            ps.setLong(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Erreur de suppression de l'intervention", e);
        }
    }

    @Override
    public StatutConsultation statutConsultation(Long consultationId) {
        try (Connection c = connectionFactory.createConnection();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT statut FROM consultation WHERE id_consultation = ?")) {
            ps.setLong(1, consultationId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? StatutConsultation.valueOf(rs.getString(1)) : null;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erreur de lecture de la consultation", e);
        }
    }
}
