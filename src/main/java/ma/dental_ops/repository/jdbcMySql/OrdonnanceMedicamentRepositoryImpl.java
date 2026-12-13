
package ma.dental_ops.repository.jdbcMySql;

import ma.dental_ops.config.JdbcConnectionFactory;
import ma.dental_ops.domain.OrdonnanceMedicament;
import ma.dental_ops.repository.api.OrdonnanceMedicamentRepository;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class OrdonnanceMedicamentRepositoryImpl
        implements OrdonnanceMedicamentRepository {

    private final JdbcConnectionFactory connectionFactory;

    public OrdonnanceMedicamentRepositoryImpl() {
        this(JdbcConnectionFactory.getInstance());
    }

    public OrdonnanceMedicamentRepositoryImpl(JdbcConnectionFactory connectionFactory) {
        this.connectionFactory = java.util.Objects.requireNonNull(connectionFactory);
    }

    @Override
    public OrdonnanceMedicament save(OrdonnanceMedicament ligne) {
        String sql = """
                INSERT INTO ordonnance_medicament
                (ordonnance_id, medicament_id, posologie, duree, quantite, nom_medicament_snapshot)
                VALUES (?, ?, ?, ?, ?, ?)
                """;

        try (Connection c = connectionFactory.createConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setLong(1, ligne.getOrdonnanceId());
            ps.setLong(2, ligne.getMedicamentId());
            ps.setString(3, ligne.getPosologie());
            ps.setString(4, ligne.getDuree());
            ps.setInt(5, ligne.getQuantite());
            ps.setString(6, ligne.getNomMedicament());

            ps.executeUpdate();

            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) ligne.setId(rs.getLong(1));
            }

            return ligne;

        } catch (SQLException e) {
            throw new RuntimeException("Erreur lors de l'ajout du médicament à l'ordonnance", e);
        }
    }

    @Override
    public List<OrdonnanceMedicament> findByOrdonnanceId(Long ordonnanceId) {
        List<OrdonnanceMedicament> liste = new ArrayList<>();

        String sql = """
                SELECT * FROM ordonnance_medicament
                WHERE ordonnance_id = ?
                """;

        try (Connection c = connectionFactory.createConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {

            ps.setLong(1, ordonnanceId);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    liste.add(OrdonnanceMedicament.builder()
                            .id(rs.getLong("id_ordonnance_medicament"))
                            .ordonnanceId(rs.getLong("ordonnance_id"))
                            .medicamentId(rs.getLong("medicament_id"))
                            .posologie(rs.getString("posologie"))
                            .duree(rs.getString("duree"))
                            .quantite(rs.getInt("quantite"))
                            .nomMedicament(rs.getString("nom_medicament_snapshot"))
                            .build());
                }
            }

        } catch (SQLException e) {
            throw new RuntimeException("Erreur de chargement des médicaments prescrits", e);
        }

        return liste;
    }

    @Override
    public void deleteByOrdonnanceId(Long ordonnanceId) {
        String sql = "DELETE FROM ordonnance_medicament WHERE ordonnance_id = ?";

        try (Connection c = connectionFactory.createConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {

            ps.setLong(1, ordonnanceId);
            ps.executeUpdate();

        } catch (SQLException e) {
            throw new RuntimeException("Erreur de suppression des lignes", e);
        }
    }
}
