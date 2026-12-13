
package ma.dental_ops.repository.jdbcMySql;

import ma.dental_ops.config.JdbcConnectionFactory;
import ma.dental_ops.domain.CertificatMedical;
import ma.dental_ops.repository.api.CertificatMedicalRepository;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class CertificatMedicalRepositoryImpl implements CertificatMedicalRepository {

    private final JdbcConnectionFactory connectionFactory;

    public CertificatMedicalRepositoryImpl() {
        this(JdbcConnectionFactory.getInstance());
    }

    public CertificatMedicalRepositoryImpl(JdbcConnectionFactory connectionFactory) {
        this.connectionFactory = java.util.Objects.requireNonNull(connectionFactory);
    }

    @Override
    public CertificatMedical save(CertificatMedical certificat) {
        String sql = "INSERT INTO certificat_medical " +
                "(consultation_id, date_certificat, motif, duree_repos, observations, date_debut, date_fin) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = connectionFactory.createConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setLong(1, certificat.getConsultationId());
            ps.setDate(2, Date.valueOf(certificat.getDateCertificat()));
            ps.setString(3, certificat.getMotif());

            if (certificat.getDureeRepos() != null) {
                ps.setInt(4, certificat.getDureeRepos());
            } else {
                ps.setNull(4, Types.INTEGER);
            }

            ps.setString(5, certificat.getObservations());
            ps.setDate(6, certificat.getDateDebut() == null ? null : Date.valueOf(certificat.getDateDebut()));
            ps.setDate(7, certificat.getDateFin() == null ? null : Date.valueOf(certificat.getDateFin()));

            ps.executeUpdate();

            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    certificat.setId(rs.getLong(1));
                }
            }

            return certificat;

        } catch (SQLException e) {
            throw new RuntimeException("Erreur lors de l'enregistrement du certificat", e);
        }
    }

    @Override
    public CertificatMedical findById(Long id) {
        String sql = "SELECT * FROM certificat_medical WHERE id_certificat = ?";

        try (Connection conn = connectionFactory.createConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setLong(1, id);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapCertificat(rs);
                }
            }

        } catch (SQLException e) {
            throw new RuntimeException("Erreur lors de la recherche du certificat", e);
        }

        return null;
    }

    @Override
    public List<CertificatMedical> findAll() {
        List<CertificatMedical> certificats = new ArrayList<>();
        String sql = "SELECT * FROM certificat_medical ORDER BY id_certificat DESC";

        try (Connection conn = connectionFactory.createConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                certificats.add(mapCertificat(rs));
            }

        } catch (SQLException e) {
            throw new RuntimeException("Erreur lors du chargement des certificats", e);
        }

        return certificats;
    }

    @Override
    public void deleteById(Long id) {
        String sql = "DELETE FROM certificat_medical WHERE id_certificat = ?";

        try (Connection conn = connectionFactory.createConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setLong(1, id);
            ps.executeUpdate();

        } catch (SQLException e) {
            throw new RuntimeException("Erreur lors de la suppression du certificat", e);
        }
    }

    @Override
    public CertificatMedical marquerEmis(Long id, java.time.LocalDate dateEmission) {
        String sql = "UPDATE certificat_medical SET statut = 'EMIS', date_emission = ? "
                + "WHERE id_certificat = ? AND statut = 'BROUILLON'";

        try (Connection conn = connectionFactory.createConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setDate(1, Date.valueOf(dateEmission));
            ps.setLong(2, id);
            ps.executeUpdate();

        } catch (SQLException e) {
            throw new RuntimeException("Erreur lors de l'émission du certificat", e);
        }
        return findById(id);
    }

    private CertificatMedical mapCertificat(ResultSet rs) throws SQLException {
        return CertificatMedical.builder()
                .id(rs.getLong("id_certificat"))
                .consultationId(rs.getLong("consultation_id"))
                .dateCertificat(rs.getDate("date_certificat").toLocalDate())
                .motif(rs.getString("motif"))
                .dureeRepos((Integer) rs.getObject("duree_repos"))
                .observations(rs.getString("observations"))
                .dateDebut(rs.getObject("date_debut", java.time.LocalDate.class))
                .dateFin(rs.getObject("date_fin", java.time.LocalDate.class))
                .statut(ma.dental_ops.common.enums.StatutCertificat.valueOf(rs.getString("statut")))
                .dateEmission(rs.getObject("date_emission", java.time.LocalDate.class))
                .build();
    }
}
