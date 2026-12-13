package ma.dental_ops.repository.jdbcMySql;

import ma.dental_ops.common.enums.StatutFacture;
import ma.dental_ops.domain.Facture;
import ma.dental_ops.domain.LigneFacture;
import ma.dental_ops.dto.ConsultationFacturable;
import ma.dental_ops.dto.SourceFacture;
import ma.dental_ops.repository.api.FactureDAO;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class FactureDAOImpl implements FactureDAO {
    @Override
    public SourceFacture verrouillerSource(Connection cn, Long id) throws SQLException {
        Long patientId;
        String patientNom;
        String statut;
        try (PreparedStatement ps = cn.prepareStatement("""
                SELECT p.id_patient, CONCAT(p.nom, ' ', p.prenom) AS patient_nom, c.statut
                FROM consultation c
                JOIN rendez_vous r ON r.id_rendez_vous = c.rendez_vous_id
                JOIN patient p ON p.id_patient = r.patient_id
                WHERE c.id_consultation = ? FOR UPDATE
                """)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new IllegalArgumentException("Consultation introuvable.");
                patientId = rs.getLong("id_patient");
                patientNom = rs.getString("patient_nom");
                statut = rs.getString("statut");
            }
        }
        List<LigneFacture> lignes = new ArrayList<>();
        try (PreparedStatement ps = cn.prepareStatement("""
                SELECT ca.id_consultation_acte, COALESCE(ca.libelle_acte_snapshot, a.libelle), ca.quantite, ca.prix_applique
                FROM consultation_acte ca JOIN acte a ON a.id_acte = ca.acte_id
                WHERE ca.consultation_id = ? ORDER BY ca.id_consultation_acte FOR UPDATE
                """)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lignes.add(new LigneFacture(rs.getLong(1), rs.getString(2),
                            rs.getInt(3), rs.getBigDecimal(4)));
                }
            }
        }
        return new SourceFacture(patientId, patientNom, statut, lignes);
    }

    @Override
    public Facture lire(Connection cn, Long id, boolean verrouiller) throws SQLException {
        try (PreparedStatement ps = cn.prepareStatement(
                "SELECT * FROM facture WHERE id_facture = ?" + (verrouiller ? " FOR UPDATE" : ""))) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapper(cn, rs) : null;
            }
        }
    }

    @Override
    public Facture parConsultation(Connection cn, Long id) throws SQLException {
        try (PreparedStatement ps = cn.prepareStatement(
                "SELECT * FROM facture WHERE consultation_id = ? FOR UPDATE")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? mapper(cn, rs) : null; }
        }
    }

    @Override
    public int reserverSequence(Connection cn, int annee) throws SQLException {
        // L'UPSERT et le SELECT verrouillent la même ligne jusqu'au commit du service.
        try (PreparedStatement ps = cn.prepareStatement("""
                INSERT INTO facture_sequence (annee, dernier_numero) VALUES (?, 0)
                ON DUPLICATE KEY UPDATE dernier_numero = dernier_numero
                """)) {
            ps.setInt(1, annee);
            ps.executeUpdate();
        }
        int suivant;
        try (PreparedStatement ps = cn.prepareStatement(
                "SELECT dernier_numero FROM facture_sequence WHERE annee = ? FOR UPDATE")) {
            ps.setInt(1, annee);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new SQLException("Séquence annuelle introuvable.");
                suivant = rs.getInt(1) + 1;
            }
        }
        if (suivant > 99999) throw new IllegalStateException("La séquence annuelle des factures est épuisée.");
        try (PreparedStatement ps = cn.prepareStatement(
                "UPDATE facture_sequence SET dernier_numero = ? WHERE annee = ?")) {
            ps.setInt(1, suivant);
            ps.setInt(2, annee);
            ps.executeUpdate();
        }
        return suivant;
    }

    @Override
    public Long inserer(Connection cn, Facture f) throws SQLException {
        Long id;
        try (PreparedStatement ps = cn.prepareStatement("""
                INSERT INTO facture
                (numero, consultation_id, patient_id, patient_nom, date_facture, montant_total, statut)
                VALUES (?, ?, ?, ?, ?, ?, 'EN_ATTENTE')
                """, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, f.numero());
            ps.setLong(2, f.consultationId());
            ps.setLong(3, f.patientId());
            ps.setString(4, f.patientNom());
            ps.setDate(5, Date.valueOf(f.date()));
            ps.setBigDecimal(6, f.total());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (!rs.next()) throw new SQLException("Identifiant de facture absent.");
                id = rs.getLong(1);
            }
        }
        try (PreparedStatement ps = cn.prepareStatement("""
                INSERT INTO detail_facture
                (facture_id, intervention_id, designation, quantite, prix_unitaire) VALUES (?, ?, ?, ?, ?)
                """)) {
            for (LigneFacture ligne : f.lignes()) {
                ps.setLong(1, id);
                ps.setLong(2, ligne.interventionId());
                ps.setString(3, ligne.designation());
                ps.setInt(4, ligne.quantite());
                ps.setBigDecimal(5, ligne.prixUnitaire());
                ps.addBatch();
            }
            ps.executeBatch();
        }
        return id;
    }

    @Override
    public void valider(Connection cn, Long id) throws SQLException {
        try (PreparedStatement ps = cn.prepareStatement("""
                UPDATE facture SET statut = 'VALIDEE', date_validation = CURRENT_TIMESTAMP
                WHERE id_facture = ? AND statut = 'EN_ATTENTE'
                """)) {
            ps.setLong(1, id);
            if (ps.executeUpdate() != 1) throw new IllegalStateException("Facture non validable.");
        }
    }

    @Override
    public boolean contientPaiement(Connection cn, Long id) throws SQLException {
        try (PreparedStatement ps = cn.prepareStatement(
                "SELECT id_paiement FROM paiement WHERE facture_id = ? AND statut = 'PAYE' FOR UPDATE")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) { return rs.next(); }
        }
    }

    @Override
    public void annuler(Connection cn, Long id, String motif) throws SQLException {
        try (PreparedStatement ps = cn.prepareStatement("""
                UPDATE facture SET statut = 'ANNULEE', motif_annulation = ?
                WHERE id_facture = ? AND statut IN ('EN_ATTENTE','VALIDEE')
                """)) {
            ps.setString(1, motif);
            ps.setLong(2, id);
            if (ps.executeUpdate() != 1) throw new IllegalStateException("Facture non annulable.");
        }
    }

    @Override
    public List<ConsultationFacturable> consultationsValidees(Connection cn) throws SQLException {
        List<ConsultationFacturable> result = new ArrayList<>();
        try (PreparedStatement ps = cn.prepareStatement("""
                SELECT c.id_consultation, CONCAT(p.nom, ' ', p.prenom), c.date_consultation
                FROM consultation c
                JOIN rendez_vous r ON r.id_rendez_vous = c.rendez_vous_id
                JOIN patient p ON p.id_patient = r.patient_id
                WHERE c.statut = 'VALIDEE'
                ORDER BY c.date_consultation DESC, c.id_consultation DESC
                """); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) result.add(new ConsultationFacturable(
                    rs.getLong(1), rs.getString(2), rs.getDate(3).toLocalDate()));
        }
        return List.copyOf(result);
    }

    @Override
    public List<Facture> lister(Connection cn) throws SQLException {
        List<Facture> result = new ArrayList<>();
        try (PreparedStatement ps = cn.prepareStatement("SELECT * FROM facture ORDER BY id_facture DESC");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) result.add(mapper(cn, rs));
        }
        return List.copyOf(result);
    }

    private Facture mapper(Connection cn, ResultSet rs) throws SQLException {
        Long id = rs.getLong("id_facture");
        Long consultationId = rs.getObject("consultation_id", Long.class);
        Timestamp validation = rs.getTimestamp("date_validation");
        List<LigneFacture> lignes = new ArrayList<>();
        try (PreparedStatement ps = cn.prepareStatement(
                "SELECT * FROM detail_facture WHERE facture_id = ? ORDER BY id_detail")) {
            ps.setLong(1, id);
            try (ResultSet detail = ps.executeQuery()) {
                while (detail.next()) lignes.add(new LigneFacture(
                        detail.getObject("intervention_id", Long.class), detail.getString("designation"),
                        detail.getInt("quantite"), detail.getBigDecimal("prix_unitaire")));
            }
        }
        return new Facture(id, rs.getString("numero"), consultationId, rs.getLong("patient_id"),
                rs.getString("patient_nom"), rs.getDate("date_facture").toLocalDate(),
                rs.getBigDecimal("montant_total"), StatutFacture.valueOf(rs.getString("statut")),
                rs.getString("motif_annulation"), validation == null ? null : validation.toLocalDateTime(), lignes);
    }
}
