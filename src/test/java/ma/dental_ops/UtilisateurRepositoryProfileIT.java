package ma.dental_ops;

import ma.dental_ops.common.enums.StatutUtilisateur;
import ma.dental_ops.common.security.AccesRefuseException;
import ma.dental_ops.common.security.Session;
import ma.dental_ops.config.ApplicationContext;
import ma.dental_ops.config.JdbcConnectionFactory;
import ma.dental_ops.domain.Utilisateur;
import ma.dental_ops.dto.utilisateur.UtilisateurCreateRequest;
import ma.dental_ops.repository.api.UtilisateurRepository;
import ma.dental_ops.service.api.*;
import ma.dental_ops.service.implementation.IndicateursFinanciersService;
import org.junit.*;
import java.time.LocalDate;
import static org.junit.Assert.*;

/** Recette V13 uniquement. Les vues MySQL dépendent de la session JDBC. */
public class UtilisateurRepositoryProfileIT {
    private final ApplicationContext contexte = ApplicationContext.getInstance();
    private final AuthService auth = contexte.getBean(AuthService.class);
    private final UtilisateurRepository repo = contexte.getBean(UtilisateurRepository.class);
    private final UtilisateurService service = contexte.getBean(UtilisateurService.class);
    private final String login = "profil" + System.nanoTime();
    private Utilisateur moi;
    private Long autreId;

    @Before public void preparer() throws Exception {
        try (var c = JdbcConnectionFactory.getInstance().createConnection()) {
            assertEquals("dentalsoft_recette_test", c.getCatalog());
            assertTrue(c.getMetaData().getURL().startsWith("jdbc:mysql://127.0.0.1:3309/"));
        }
        auth.login("admin","Admin123!");
        Session.getInstance().choisirCabinet(1);
        var comptes = contexte.getBean(GestionComptesService.class);
        autreId = comptes.listerComptes().stream().filter(u -> "medecin".equals(u.login()))
                .findFirst().orElseThrow().id();
        comptes.creerCompte(new UtilisateurCreateRequest("Avant","Test",login,login+"@example.org",
                "0600000000","Recette123!","Recette123!",StatutUtilisateur.SECRETAIRE,null,null));
        auth.logout();
        moi = auth.login(login,"Recette123!");
    }

    @After public void fermer() { auth.logout(); }

    @Test public void testProfileEmail() {
        Long id = moi.getIdUtilisateur();
        String occupe = repo.findUtilisateurById(autreId).getEmail();
        for (String email : new String[]{"", "invalide", occupe}) {
            assertThrows(IllegalArgumentException.class, () -> service.updateProfile(id,"Refus","Test",null,email));
            assertEquals("Avant",repo.findUtilisateurById(id).getNomUtilisateur());
        }
        String email = login+"-nouveau@example.org";
        assertThrows(SecurityException.class, () -> service.updateProfile(autreId,"Refus","Test",null,email));
        assertThrows(IllegalArgumentException.class, () -> repo.updateProfile(autreId,"Refus","Test",null,email));
        assertEquals(occupe,repo.findUtilisateurById(autreId).getEmail());
        service.updateProfile(id,"Après","Test","0612345678"," "+email+" ");
        var profil = repo.findUtilisateurById(id);
        assertEquals(email,profil.getEmail());
        assertEquals(login,profil.getLogin());
        assertEquals(moi.getMotDePasse(),profil.getMotDePasse());
        assertEquals(StatutUtilisateur.SECRETAIRE,profil.getStatutUtilisateur());
        auth.logout();
        assertEquals(id,auth.login(email,"Recette123!").getIdUtilisateur());
    }

    @Test public void testProfileCoordinatesPersistAfterReloadWithoutChangingLoginOrRole() {
        repo.updateProfile(moi.getIdUtilisateur(),"Nouveau","Nom","0612345678");
        var profil = repo.findUtilisateurById(moi.getIdUtilisateur());
        assertEquals("Nouveau",profil.getNomUtilisateur());
        assertEquals("Nom",profil.getPrenomUtilisateur());
        assertEquals("0612345678",profil.getTelephone());
        assertEquals(moi.getEmail(),profil.getEmail());
        assertEquals(login,profil.getLogin());
        assertEquals(moi.getMotDePasse(),profil.getMotDePasse());
        assertEquals(StatutUtilisateur.SECRETAIRE,profil.getStatutUtilisateur());
    }

    @Test public void tresorerieSelonRole() {
        var indicateurs = new IndicateursFinanciersService();
        var jour = LocalDate.now();
        var accueil = indicateurs.calculer(jour,jour);
        assertNull(accueil.totaux());
        auth.logout();
        auth.login("medecin","Medecin123!");
        var clinique = indicateurs.calculer(jour,jour);
        assertNotNull(clinique.totaux());
        assertEquals(accueil.nombrePaiements(),clinique.nombrePaiements());
        auth.logout();
        auth.login("admin","Admin123!");
        assertThrows(AccesRefuseException.class, () -> indicateurs.calculer(jour,jour));
    }
}
