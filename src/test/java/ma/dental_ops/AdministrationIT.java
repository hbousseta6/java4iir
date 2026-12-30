package ma.dental_ops;

import ma.dental_ops.common.enums.StatutUtilisateur;
import ma.dental_ops.common.security.*;
import ma.dental_ops.config.*;
import ma.dental_ops.dto.cabinet.Administration.Site;
import ma.dental_ops.dto.utilisateur.UtilisateurCreateRequest;
import ma.dental_ops.service.api.*;
import ma.dental_ops.ui.controller.AdministrationController;
import org.junit.Test;
import java.sql.*;
import static org.junit.Assert.*;

public class AdministrationIT {
    private final JdbcConnectionFactory factory = JdbcConnectionFactory.getInstance();

    private int nombre(String sql) throws Exception {
        try (var c=factory.createConnection(); var s=c.createStatement(); var r=s.executeQuery(sql)) {
            assertTrue(r.next());
            return r.getInt(1);
        }
    }

    @Test public void cabinetsIndependantsEtRevocation() throws Exception {
        try (var c=factory.createConnection()) {
            assertEquals("dentalsoft_recette_test", c.getCatalog());
            assertTrue(c.getMetaData().getURL().startsWith("jdbc:mysql://127.0.0.1:3309/"));
        }
        var ctx=ApplicationContext.getInstance();
        var auth=ctx.getBean(AuthService.class);
        var admin=ctx.getBean(AdministrationController.class);
        var comptes=ctx.getBean(GestionComptesService.class);
        var session=Session.getInstance();
        String login="rec"+System.nanoTime();
        try {
            auth.login("admin","Admin123!");
            var avant=admin.bilan();
            assertEquals(0,nombre("SELECT COUNT(*) FROM patient"));
            admin.enregistrer(new Site(0,login,"Rabat","Adresse de recette","0600000000",
                    login+"@example.org",null,true,null,0));
            var apres=admin.bilan();
            assertEquals(avant.sites().size()+1,apres.sites().size());
            Site site=apres.sites().stream().filter(x->x.nom().equals(login)).findFirst().orElseThrow();
            session.choisirCabinet(site.id());
            assertTrue(comptes.listerComptes().isEmpty());
            comptes.creerCompte(new UtilisateurCreateRequest("Recette","Cabinet",login,login+"@example.org",
                    "0600000000","TestRecette1!","TestRecette1!",StatutUtilisateur.MEDECIN,null,null));
            assertEquals(1,comptes.listerComptes().size());
            assertEquals(avant.comptes()+1,admin.bilan().comptes());
            session.choisirCabinet(1);
            assertFalse(comptes.listerComptes().stream().anyMatch(u->u.login().equals(login)));
            auth.logout();
            var med=auth.login(login,"TestRecette1!");
            assertThrows(AccesRefuseException.class,admin::bilan);
            assertEquals(0,nombre("SELECT COUNT(*) FROM patient"));
            assertEquals(0,nombre("SELECT COUNT(*) FROM facture"));
            try (var c=factory.createConnection(); var s=c.createStatement()) {
                assertEquals(1,s.executeUpdate("INSERT INTO acte(libelle,prix) VALUES ('"+login+"',120)"));
                assertThrows(SQLException.class,()->s.executeUpdate(
                    "INSERT INTO rendez_vous(patient_id,date_rendez_vous,heure_rendez_vous) VALUES(1,CURRENT_DATE,'09:00')"));
            }
            auth.logout();
            auth.login("medecin","Medecin123!");
            assertEquals(0,nombre("SELECT COUNT(*) FROM acte WHERE libelle='"+login+"'"));
            auth.logout();
            auth.login("admin","Admin123!");
            admin.basculer(site);
            assertTrue(admin.journal().stream().anyMatch(e->login.equals(e.cabinet())));
            auth.logout();
            assertThrows(AuthenticationException.class,()->auth.login(login,"TestRecette1!"));
            session.connecter(med);
            assertThrows(SQLInvalidAuthorizationSpecException.class,factory::createConnection);
        } finally { auth.logout(); }
    }
}
