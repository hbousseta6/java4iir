
package ma.dental_ops.repository.jdbcMySql;

import ma.dental_ops.common.enums.StatutOrdonnance;

import ma.dental_ops.config.JdbcConnectionFactory;
import ma.dental_ops.domain.Ordonnance;
import ma.dental_ops.repository.api.OrdonnanceRepository;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class OrdonnanceRepositoryImpl implements OrdonnanceRepository {

    private final JdbcConnectionFactory connectionFactory;

    public OrdonnanceRepositoryImpl() {
        this(JdbcConnectionFactory.getInstance());
    }

    public OrdonnanceRepositoryImpl(JdbcConnectionFactory connectionFactory) {
        this.connectionFactory = java.util.Objects.requireNonNull(connectionFactory);
    }

    @Override
    public Ordonnance save(Ordonnance ordonnance) {
        String sql = """
                INSERT INTO ordonnance
                (consultation_id, date_ordonnance, instructions, statut, date_emission)
                VALUES (?, ?, ?, ?, ?)
                """;

        try (Connection c = connectionFactory.createConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setLong(1, ordonnance.getConsultationId());
            ps.setDate(2, Date.valueOf(ordonnance.getDateOrdonnance()));
            ps.setString(3, ordonnance.getInstructions());
            ps.setString(4, statut(ordonnance).name());
            ps.setDate(5, ordonnance.getDateEmission() == null ? null : Date.valueOf(ordonnance.getDateEmission()));

            ps.executeUpdate();

            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) ordonnance.setId(rs.getLong(1));
            }

            return ordonnance;

        } catch (SQLException e) {
            throw new RuntimeException("Erreur lors de l'ajout de l'ordonnance", e);
        }
    }

    @Override
    public Ordonnance findById(Long id) {
        String sql = "SELECT * FROM ordonnance WHERE id_ordonnance = ?";

        try (Connection c = connectionFactory.createConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {

            ps.setLong(1, id);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapper(rs);
            }

        } catch (SQLException e) {
            throw new RuntimeException("Erreur de recherche", e);
        }

        return null;
    }

    @Override
    public List<Ordonnance> findAll() {
        List<Ordonnance> liste = new ArrayList<>();
        String sql = "SELECT * FROM ordonnance ORDER BY id_ordonnance DESC";

        try (Connection c = connectionFactory.createConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) liste.add(mapper(rs));

        } catch (SQLException e) {
            throw new RuntimeException("Erreur de chargement des ordonnances", e);
        }

        return liste;
    }

    @Override
    public Ordonnance update(Ordonnance ordonnance) {
        String sql = """
                UPDATE ordonnance
                SET consultation_id = ?, date_ordonnance = ?, instructions = ?, statut = ?, date_emission = ?
                WHERE id_ordonnance = ?
                """;

        try (Connection c = connectionFactory.createConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {

            ps.setLong(1, ordonnance.getConsultationId());
            ps.setDate(2, Date.valueOf(ordonnance.getDateOrdonnance()));
            ps.setString(3, ordonnance.getInstructions());
            ps.setString(4, statut(ordonnance).name());
            ps.setDate(5, ordonnance.getDateEmission() == null ? null : Date.valueOf(ordonnance.getDateEmission()));
            ps.setLong(6, ordonnance.getId());

            if (ps.executeUpdate() == 0) {
                throw new RuntimeException("Ordonnance introuvable");
            }

            return ordonnance;

        } catch (SQLException e) {
            throw new RuntimeException("Erreur de modification de l'ordonnance", e);
        }
    }

    private static StatutOrdonnance statut(Ordonnance ordonnance) {
        return ordonnance.getStatut() == null ? StatutOrdonnance.BROUILLON : ordonnance.getStatut();
    }

    @Override
    public void deleteById(Long id) {
        String sql = "DELETE FROM ordonnance WHERE id_ordonnance = ?";

        try (Connection c = connectionFactory.createConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {

            ps.setLong(1, id);
            ps.executeUpdate();

        } catch (SQLException e) {
            throw new RuntimeException("Erreur de suppression", e);
        }
    }

    private Ordonnance mapper(ResultSet rs) throws SQLException {
        return Ordonnance.builder()
                .id(rs.getLong("id_ordonnance"))
                .consultationId(rs.getLong("consultation_id"))
                .dateOrdonnance(rs.getDate("date_ordonnance").toLocalDate())
                .instructions(rs.getString("instructions"))
                .statut(StatutOrdonnance.valueOf(rs.getString("statut")))
                .dateEmission(rs.getObject("date_emission", java.time.LocalDate.class))
                .build();
    }
}
