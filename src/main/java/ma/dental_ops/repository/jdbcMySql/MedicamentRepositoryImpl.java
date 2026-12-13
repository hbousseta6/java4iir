
package ma.dental_ops.repository.jdbcMySql;

import ma.dental_ops.config.JdbcConnectionFactory;
import ma.dental_ops.domain.Medicament;
import ma.dental_ops.repository.api.MedicamentRepository;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class MedicamentRepositoryImpl implements MedicamentRepository {

    private final JdbcConnectionFactory connectionFactory;

    public MedicamentRepositoryImpl() {
        this(JdbcConnectionFactory.getInstance());
    }

    public MedicamentRepositoryImpl(JdbcConnectionFactory connectionFactory) {
        this.connectionFactory = java.util.Objects.requireNonNull(connectionFactory);
    }

    @Override
    public Medicament save(Medicament m) {
        String sql = """
                INSERT INTO medicament
                (nom, description, dosage, forme, stock, actif)
                VALUES (?, ?, ?, ?, ?, ?)
                """;

        try (Connection c = connectionFactory.createConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setString(1, m.getNom());
            ps.setString(2, m.getDescription());
            ps.setString(3, m.getDosage());
            ps.setString(4, m.getForme());
            ps.setInt(5, m.getStock() == null ? 0 : m.getStock());
            ps.setBoolean(6, !Boolean.FALSE.equals(m.getActif()));

            ps.executeUpdate();

            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) m.setId(rs.getLong(1));
            }

            return m;

        } catch (SQLException e) {
            throw new RuntimeException("Erreur lors de l'ajout du médicament", e);
        }
    }

    @Override
    public Medicament findById(Long id) {
        String sql = "SELECT * FROM medicament WHERE id_medicament = ?";

        try (Connection c = connectionFactory.createConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {

            ps.setLong(1, id);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapper(rs);
            }

        } catch (SQLException e) {
            throw new RuntimeException("Erreur de recherche du médicament", e);
        }

        return null;
    }

    @Override
    public List<Medicament> findAll() {
        List<Medicament> liste = new ArrayList<>();
        String sql = "SELECT * FROM medicament ORDER BY nom";

        try (Connection c = connectionFactory.createConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) liste.add(mapper(rs));

        } catch (SQLException e) {
            throw new RuntimeException("Erreur de chargement des médicaments", e);
        }

        return liste;
    }

    @Override
    public void updateStock(Long id, Integer stock) {
        String sql = "UPDATE medicament SET stock = ? WHERE id_medicament = ?";

        try (Connection c = connectionFactory.createConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {

            ps.setInt(1, stock);
            ps.setLong(2, id);

            if (ps.executeUpdate() == 0) {
                throw new RuntimeException("Médicament introuvable");
            }

        } catch (SQLException e) {
            throw new RuntimeException("Erreur de modification du stock", e);
        }
    }

    @Override
    public Medicament update(Medicament m) {
        String sql = """
                UPDATE medicament
                SET nom = ?, description = ?, dosage = ?, forme = ?, stock = ?, actif = ?
                WHERE id_medicament = ?
                """;

        try (Connection c = connectionFactory.createConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {

            ps.setString(1, m.getNom());
            ps.setString(2, m.getDescription());
            ps.setString(3, m.getDosage());
            ps.setString(4, m.getForme());
            ps.setInt(5, m.getStock() == null ? 0 : m.getStock());
            ps.setBoolean(6, !Boolean.FALSE.equals(m.getActif()));
            ps.setLong(7, m.getId());

            if (ps.executeUpdate() == 0) {
                throw new RuntimeException("Médicament introuvable");
            }
            return m;

        } catch (SQLException e) {
            throw new RuntimeException("Erreur de modification du médicament", e);
        }
    }

    private Medicament mapper(ResultSet rs) throws SQLException {
        return Medicament.builder()
                .id(rs.getLong("id_medicament"))
                .nom(rs.getString("nom"))
                .description(rs.getString("description"))
                .dosage(rs.getString("dosage"))
                .forme(rs.getString("forme"))
                .stock(rs.getInt("stock"))
                .actif(rs.getBoolean("actif"))
                .build();
    }
}
