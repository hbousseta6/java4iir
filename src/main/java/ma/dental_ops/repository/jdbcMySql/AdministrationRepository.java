package ma.dental_ops.repository.jdbcMySql;

import ma.dental_ops.config.JdbcConnectionFactory;
import ma.dental_ops.dto.cabinet.Administration.*;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.*;

public final class AdministrationRepository {
    private final JdbcConnectionFactory factory;
    public AdministrationRepository(JdbcConnectionFactory factory) { this.factory = factory; }

    public Bilan bilan() throws SQLException {
        try (Connection c = factory.createConnection()) {
            c.setReadOnly(true);
            c.setAutoCommit(false);
            var sites = new ArrayList<Site>();
            try (var s = c.createStatement(); var r = s.executeQuery("""
                    SELECT c.*, (SELECT COUNT(*) FROM base_utilisateur u WHERE u.cabinet_id=c.id_cabinet) AS comptes
                    FROM cabinet c ORDER BY cree_le DESC, id_cabinet DESC
                    """)) {
                while (r.next()) sites.add(new Site(r.getLong("id_cabinet"), r.getString("nom"),
                        Objects.toString(r.getString("ville"), ""), r.getString("adresse"), r.getString("telephone"),
                        r.getString("email"), r.getString("logo_chemin"), r.getBoolean("actif"),
                        r.getObject("cree_le", LocalDateTime.class), r.getInt("comptes")));
            }
            var activite = journal(c, 5);
            try (var s = c.createStatement(); var r = s.executeQuery("""
                    SELECT COUNT(*), COUNT(IF(actif=0,1,NULL)), COUNT(IF(statut_utilisateur='MEDECIN',1,NULL)),
                           COUNT(IF(statut_utilisateur='SECRETAIRE',1,NULL)), COUNT(IF(statut_utilisateur='ADMINISTRATEUR',1,NULL))
                    FROM base_utilisateur
                    """)) {
                r.next();
                var bilan = new Bilan(List.copyOf(sites),r.getInt(1),r.getInt(2),r.getInt(3),r.getInt(4),r.getInt(5),activite);
                c.commit();
                return bilan;
            }
        }
    }

    public List<Evenement> journal() throws SQLException {
        try (var c = factory.createConnection()) { return journal(c, Integer.MAX_VALUE); }
    }

    private List<Evenement> journal(Connection c, int limite) throws SQLException {
        var lignes = new ArrayList<Evenement>();
        try (var p = c.prepareStatement("""
                SELECT j.date_action,a.login,j.action,COALESCE(c.nom,'Plateforme'),COALESCE(u.login,'')
                FROM journal_admin j JOIN base_utilisateur a ON a.id_utilisateur=j.auteur
                LEFT JOIN cabinet c ON j.cabinet_id=c.id_cabinet
                LEFT JOIN base_utilisateur u ON j.compte_id=u.id_utilisateur
                ORDER BY j.id DESC LIMIT ?
                """)) {
            p.setInt(1,limite);
            try (var r = p.executeQuery()) {
                while (r.next()) lignes.add(new Evenement(r.getObject(1,LocalDateTime.class),
                        r.getString(2),r.getString(3),r.getString(4),r.getString(5)));
            }
        }
        return List.copyOf(lignes);
    }

    public void enregistrer(Site site) throws SQLException {
        String sql = site.id()==0
                ? "INSERT INTO cabinet(nom,ville,adresse,telephone,email,logo_chemin,cree_le) VALUES (?,?,?,?,?,?,CURRENT_TIMESTAMP)"
                : "UPDATE cabinet SET nom=?,ville=?,adresse=?,telephone=?,email=?,logo_chemin=? WHERE id_cabinet=?";
        try (var c = factory.createConnection(); var p = c.prepareStatement(sql)) {
            p.setString(1,site.nom()); p.setString(2,site.ville()); p.setString(3,site.adresse());
            p.setString(4,site.telephone()); p.setString(5,site.email()); p.setString(6,site.logo());
            if (site.id()!=0) p.setLong(7,site.id());
            if (p.executeUpdate()!=1) throw new SQLException("Cabinet introuvable");
        }
    }

    public void basculer(Site site) throws SQLException {
        try (var c = factory.createConnection(); var p = c.prepareStatement(
                "UPDATE cabinet SET actif=NOT actif WHERE id_cabinet=? AND actif=?")) {
            p.setLong(1,site.id()); p.setBoolean(2,site.actif());
            if (p.executeUpdate()!=1) throw new SQLException("État déjà modifié");
        }
    }
}
