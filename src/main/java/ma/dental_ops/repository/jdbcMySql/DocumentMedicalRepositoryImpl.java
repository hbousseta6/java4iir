package ma.dental_ops.repository.jdbcMySql;

import ma.dental_ops.config.JdbcConnectionFactory;
import ma.dental_ops.dto.EnTeteDocument;
import ma.dental_ops.repository.api.DocumentMedicalRepository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Objects;

public class DocumentMedicalRepositoryImpl implements DocumentMedicalRepository {

    private final JdbcConnectionFactory connectionFactory;

    public DocumentMedicalRepositoryImpl() {
        this(JdbcConnectionFactory.getInstance());
    }

    public DocumentMedicalRepositoryImpl(JdbcConnectionFactory connectionFactory) {
        this.connectionFactory = Objects.requireNonNull(connectionFactory);
    }

    @Override
    public EnTeteDocument enTete(Long consultationId, String medecinNom) {
        String sql = """
                SELECT CONCAT(UPPER(p.nom), ' ', p.prenom) AS patient,
                       cb.nom AS cabinet, cb.adresse, cb.telephone,
                       CONCAT(u.prenom_utilisateur, ' ', UPPER(u.nom_utilisateur)) AS referent
                FROM consultation c
                JOIN rendez_vous r ON r.id_rendez_vous = c.rendez_vous_id
                JOIN patient p ON p.id_patient = r.patient_id
                LEFT JOIN dossier_medical d ON d.patient_id = p.id_patient
                LEFT JOIN utilisateur u ON u.id_utilisateur = d.medecin_id
                LEFT JOIN cabinet cb ON cb.id_cabinet = @cabinet
                WHERE c.id_consultation = ?
                """;
        try (Connection c = connectionFactory.createConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, consultationId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                String cabinet = rs.getString("cabinet");
                return new EnTeteDocument(cabinet == null ? "Dental Soft" : cabinet,
                        rs.getString("adresse"), rs.getString("telephone"),
                        rs.getString("patient"),
                        medecinNom == null ? rs.getString("referent") : medecinNom);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erreur de lecture des informations du document", e);
        }
    }
}
