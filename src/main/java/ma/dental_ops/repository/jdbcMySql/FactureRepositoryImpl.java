package ma.dental_ops.repository.jdbcMySql;

import ma.dental_ops.config.JdbcConnectionFactory;
import ma.dental_ops.dto.FactureDTO;
import ma.dental_ops.dto.FiltreFacturesDTO;
import ma.dental_ops.dto.PageResult;
import ma.dental_ops.dto.PaiementDTO;
import ma.dental_ops.repository.api.FactureRepository;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Caisse : factures (créées par la facturation) avec leurs paiements, et encaissement. */
public class FactureRepositoryImpl implements FactureRepository {

    private static final String SELECT_FACTURE = """
            SELECT f.id_facture, f.numero, f.patient_id, f.date_facture, f.montant_total, f.statut,
                   COALESCE(SUM(p.montant), 0) AS montant_paye
            FROM facture f
            LEFT JOIN paiement p ON p.facture_id = f.id_facture AND p.statut = 'PAYE'
            """;
    private static final String GROUP_BY =
            " GROUP BY f.id_facture, f.numero, f.patient_id, f.date_facture, f.montant_total, f.statut ";

    private final JdbcConnectionFactory connectionFactory;

    public FactureRepositoryImpl() {
        this(JdbcConnectionFactory.getInstance());
    }

    public FactureRepositoryImpl(JdbcConnectionFactory connectionFactory) {
        this.connectionFactory = java.util.Objects.requireNonNull(connectionFactory);
    }

    @Override
    public List<FactureDTO> findFacturesAvecPaiements(Long patientId) {
        String sql = SELECT_FACTURE + " WHERE f.patient_id = ? " + GROUP_BY
                + " ORDER BY f.date_facture DESC, f.id_facture DESC";

        List<FactureDTO> factures = new ArrayList<>();
        try (Connection cn = connectionFactory.createConnection();
             PreparedStatement ps = cn.prepareStatement(sql)) {

            ps.setLong(1, patientId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    factures.add(mapFacture(rs));
                }
            }

        } catch (SQLException e) {
            throw new RuntimeException("Erreur lors du chargement des factures du patient", e);
        }
        return factures;
    }

    @Override
    public FactureDTO findFactureAvecPaiements(Long factureId) {
        String sql = SELECT_FACTURE + " WHERE f.id_facture = ? " + GROUP_BY;
        try (Connection cn = connectionFactory.createConnection();
             PreparedStatement ps = cn.prepareStatement(sql)) {

            ps.setLong(1, factureId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapFacture(rs) : null;
            }

        } catch (SQLException e) {
            throw new RuntimeException("Erreur lors du chargement de la facture", e);
        }
    }

    @Override
    public void enregistrerPaiement(Long factureId, BigDecimal montant, LocalDate datePaiement, String modePaiement) {
        String sqlVerrou = "SELECT montant_total, statut FROM facture WHERE id_facture = ? FOR UPDATE";
        String sqlPaye = "SELECT COALESCE(SUM(montant), 0) FROM paiement WHERE facture_id = ? AND statut = 'PAYE'";
        String sqlInsert = "INSERT INTO paiement (facture_id, montant, date_paiement, mode_paiement, statut) VALUES (?, ?, ?, ?, 'PAYE')";
        String sqlSoldee = "UPDATE facture SET statut = 'PAYEE' WHERE id_facture = ?";

        try (Connection cn = connectionFactory.createConnection()) {
            cn.setAutoCommit(false);
            try {
                // Verrou sur la facture (le même que la facturation) : un encaissement et une
                // annulation, ou deux encaissements, ne peuvent pas se croiser.
                BigDecimal total;
                try (PreparedStatement ps = cn.prepareStatement(sqlVerrou)) {
                    ps.setLong(1, factureId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new IllegalStateException("Facture introuvable.");
                        }
                        if (!"VALIDEE".equals(rs.getString("statut"))) {
                            throw new IllegalStateException("Seule une facture validée peut être encaissée.");
                        }
                        total = rs.getBigDecimal("montant_total");
                    }
                }
                BigDecimal dejaPaye;
                try (PreparedStatement ps = cn.prepareStatement(sqlPaye)) {
                    ps.setLong(1, factureId);
                    try (ResultSet rs = ps.executeQuery()) {
                        rs.next();
                        dejaPaye = rs.getBigDecimal(1);
                    }
                }
                BigDecimal reste = total.subtract(dejaPaye);
                if (montant.compareTo(reste) > 0) {
                    throw new IllegalStateException("Le montant dépasse le reste à payer.");
                }

                try (PreparedStatement ps = cn.prepareStatement(sqlInsert)) {
                    ps.setLong(1, factureId);
                    ps.setBigDecimal(2, montant);
                    ps.setDate(3, Date.valueOf(datePaiement));
                    ps.setString(4, modePaiement);
                    ps.executeUpdate();
                }
                if (montant.compareTo(reste) == 0) {
                    try (PreparedStatement ps = cn.prepareStatement(sqlSoldee)) {
                        ps.setLong(1, factureId);
                        ps.executeUpdate();
                    }
                }
                cn.commit();
            } catch (SQLException | RuntimeException e) {
                cn.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erreur lors de l'enregistrement du paiement", e);
        }
    }

    @Override
    public List<PaiementDTO> findPaiementsDuJour(LocalDate date) {
        String sql = """
            SELECT p.id_paiement, p.facture_id, f.numero, p.montant, p.date_paiement, p.mode_paiement,
                   pa.id_patient, pa.nom, pa.prenom
            FROM paiement p
            JOIN facture f ON f.id_facture = p.facture_id
            JOIN patient pa ON pa.id_patient = f.patient_id
            WHERE p.date_paiement = ? AND p.statut = 'PAYE'
            ORDER BY p.id_paiement DESC
            """;

        List<PaiementDTO> paiements = new ArrayList<>();
        try (Connection cn = connectionFactory.createConnection();
             PreparedStatement ps = cn.prepareStatement(sql)) {

            ps.setDate(1, Date.valueOf(date));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    paiements.add(PaiementDTO.builder()
                            .id(rs.getLong("id_paiement"))
                            .factureId(rs.getLong("facture_id"))
                            .numeroFacture(rs.getString("numero"))
                            .patientId(rs.getLong("id_patient"))
                            .patient(rs.getString("prenom") + " " + rs.getString("nom"))
                            .datePaiement(rs.getDate("date_paiement").toLocalDate())
                            .montant(rs.getBigDecimal("montant"))
                            .modePaiement(rs.getString("mode_paiement"))
                            .build());
                }
            }

        } catch (SQLException e) {
            throw new RuntimeException("Erreur lors du chargement des encaissements du jour", e);
        }
        return paiements;
    }

    @Override
    public List<PaiementDTO> findPaiementsParFacture(Long factureId) {
        String sql = """
            SELECT p.id_paiement, p.facture_id, f.numero, p.montant, p.date_paiement, p.mode_paiement,
                   pa.id_patient, pa.nom, pa.prenom
            FROM paiement p
            JOIN facture f ON f.id_facture = p.facture_id
            JOIN patient pa ON pa.id_patient = f.patient_id
            WHERE p.facture_id = ? AND p.statut = 'PAYE'
            ORDER BY p.date_paiement, p.id_paiement
            """;

        List<PaiementDTO> paiements = new ArrayList<>();
        try (Connection cn = connectionFactory.createConnection();
             PreparedStatement ps = cn.prepareStatement(sql)) {

            ps.setLong(1, factureId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    paiements.add(mapPaiement(rs));
                }
            }

        } catch (SQLException e) {
            throw new RuntimeException("Erreur lors du chargement de l'historique des paiements", e);
        }
        return paiements;
    }

    @Override
    public PageResult<FactureDTO> rechercherFactures(FiltreFacturesDTO filtre) {
        // Le même filtre sert au comptage et à la page : le total reste cohérent avec la liste.
        StringBuilder where = new StringBuilder(" WHERE 1 = 1");
        List<Object> valeurs = new ArrayList<>();
        if (filtre.du() != null) {
            where.append(" AND f.date_facture >= ?");
            valeurs.add(Date.valueOf(filtre.du()));
        }
        if (filtre.au() != null) {
            where.append(" AND f.date_facture <= ?");
            valeurs.add(Date.valueOf(filtre.au()));
        }
        if (filtre.statut() != null) {
            where.append(" AND f.statut = ?");
            valeurs.add(filtre.statut().name());
        }
        String sqlTotal = "SELECT COUNT(*) FROM facture f" + where;
        String sqlPage = """
            SELECT f.id_facture, f.numero, f.patient_id, f.patient_nom, f.date_facture, f.montant_total, f.statut,
                   (SELECT COALESCE(SUM(p.montant), 0) FROM paiement p
                    WHERE p.facture_id = f.id_facture AND p.statut = 'PAYE') AS montant_paye
            FROM facture f
            """ + where + " ORDER BY f.date_facture DESC, f.id_facture DESC LIMIT ? OFFSET ?";

        try (Connection cn = connectionFactory.createConnection()) {
            long total;
            try (PreparedStatement ps = cn.prepareStatement(sqlTotal)) {
                remplir(ps, valeurs);
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    total = rs.getLong(1);
                }
            }
            List<FactureDTO> factures = new ArrayList<>();
            try (PreparedStatement ps = cn.prepareStatement(sqlPage)) {
                remplir(ps, valeurs);
                ps.setInt(valeurs.size() + 1, filtre.taille());
                ps.setLong(valeurs.size() + 2, (long) filtre.page() * filtre.taille());
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        FactureDTO facture = mapFacture(rs);
                        facture.setPatient(rs.getString("patient_nom"));
                        factures.add(facture);
                    }
                }
            }
            return new PageResult<>(factures, filtre.page(), filtre.taille(), total);
        } catch (SQLException e) {
            throw new RuntimeException("Erreur lors de la recherche des factures", e);
        }
    }

    private static void remplir(PreparedStatement ps, List<Object> valeurs) throws SQLException {
        for (int i = 0; i < valeurs.size(); i++) {
            ps.setObject(i + 1, valeurs.get(i));
        }
    }

    private static PaiementDTO mapPaiement(ResultSet rs) throws SQLException {
        return PaiementDTO.builder()
                .id(rs.getLong("id_paiement"))
                .factureId(rs.getLong("facture_id"))
                .numeroFacture(rs.getString("numero"))
                .patientId(rs.getLong("id_patient"))
                .patient(rs.getString("prenom") + " " + rs.getString("nom"))
                .datePaiement(rs.getDate("date_paiement").toLocalDate())
                .montant(rs.getBigDecimal("montant"))
                .modePaiement(rs.getString("mode_paiement"))
                .build();
    }

    private static FactureDTO mapFacture(ResultSet rs) throws SQLException {
        return FactureDTO.builder()
                .id(rs.getLong("id_facture"))
                .numero(rs.getString("numero"))
                .patientId(rs.getLong("patient_id"))
                .dateFacture(rs.getDate("date_facture").toLocalDate())
                .montantTotal(rs.getBigDecimal("montant_total"))
                .montantPaye(rs.getBigDecimal("montant_paye"))
                .statut(rs.getString("statut"))
                .build();
    }
}
