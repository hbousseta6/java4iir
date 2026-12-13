package ma.dental_ops.repository.jdbcMySql;

import ma.dental_ops.domain.Intervention;
import ma.dental_ops.domain.Patient;

import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * T17 : conversion manuelle d'une ligne de ResultSet en objet Java (notre « ORM » maison).
 * Chaque méthode lit la ligne courante sans avancer le curseur.
 */
public final class RowMappers {

    private RowMappers() {
    }

    /** Ligne de la table patient vers {@link Patient}. */
    public static Patient patient(ResultSet rs) throws SQLException {
        Patient patient = new Patient();
        patient.setId(rs.getLong("id_patient"));
        patient.setNom(rs.getString("nom"));
        patient.setPrenom(rs.getString("prenom"));
        patient.setTelephone(rs.getString("telephone"));
        patient.setEmail(rs.getString("email"));
        patient.setArchive(rs.getBoolean("archive"));
        return patient;
    }

    /**
     * Ligne de consultation_acte (jointe à acte) vers {@link Intervention}.
     * Colonnes attendues : id_consultation_acte, consultation_id, acte_id, libelle,
     * quantite, prix_applique, dent_fdi, zone.
     */
    public static Intervention intervention(ResultSet rs) throws SQLException {
        int dent = rs.getInt("dent_fdi");
        Integer dentFdi = rs.wasNull() ? null : dent;
        return Intervention.builder()
                .id(rs.getLong("id_consultation_acte"))
                .consultationId(rs.getLong("consultation_id"))
                .acteId(rs.getLong("acte_id"))
                .libelleActe(rs.getString("libelle"))
                .quantite(rs.getInt("quantite"))
                .prixApplique(rs.getBigDecimal("prix_applique"))
                .dentFdi(dentFdi)
                .zone(rs.getString("zone"))
                .build();
    }
}
