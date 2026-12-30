package ma.dental_ops;

import junit.framework.TestCase;
import ma.dental_ops.common.enums.StatutUtilisateur;
import ma.dental_ops.common.security.Session;
import ma.dental_ops.common.security.AccesRefuseException;
import ma.dental_ops.domain.Utilisateur;
import ma.dental_ops.repository.api.ConsultationRepository;
import ma.dental_ops.service.implementation.ConsultationServiceImpl;
import ma.dental_ops.common.enums.StatutFacture;
import ma.dental_ops.domain.Consultation;
import ma.dental_ops.domain.Facture;
import ma.dental_ops.domain.LigneFacture;
import ma.dental_ops.domain.Notification;
import ma.dental_ops.dto.SourceFacture;
import ma.dental_ops.repository.api.FactureDAO;
import ma.dental_ops.repository.api.NotificationRepository;
import ma.dental_ops.service.shared.transaction.TransactionCallback;
import ma.dental_ops.service.shared.transaction.TransactionManager;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;

public class ConsultationServiceTest extends TestCase {
    @Override protected void tearDown() { Session.getInstance().deconnecter(); }

    public void testSecretaireRefuseeAvantToutAccesAuxObservations() {
        Session.getInstance().connecter(Utilisateur.builder()
                .statutUtilisateur(StatutUtilisateur.SECRETAIRE).build());
        ConsultationServiceImpl service = service((method, args) -> {
            fail("Le repository ne doit jamais être appelé pour une secrétaire.");
            return null;
        });
        refuser(() -> service.lister(1L));
        refuser(() -> service.consulter(1L, 2L));
        refuser(() -> service.enregistrerObservation(1L, 2L, "confidentiel"));
        refuser(() -> service.creer(1L, 3L));
        refuser(() -> service.cloturer(1L, 2L));
        refuser(() -> service.demarrer(3L));
    }

    public void testSessionFermeeRefusee() {
        Session.getInstance().deconnecter();
        refuser(() -> service((m, a) -> null).lister(1L));
    }

    public void testMedecinTransmetLeDossierEtLaConsultationExacte() {
        medecin();
        ConsultationServiceImpl service = service((method, args) -> {
            assertEquals("enregistrerObservation", method);
            assertEquals(4L, args[0]);
            assertEquals(12L, args[1]);
            assertEquals("Observation clinique", args[2]);
            return true;
        });
        service.enregistrerObservation(4L, 12L, "Observation clinique");
    }

    public void testRefusDeModificationEtClotureSiRepositoryRefuse() {
        medecin();
        ConsultationServiceImpl service = service((method, args) -> false);
        try {
            service.enregistrerObservation(4L, 12L, "texte");
            fail();
        } catch (IllegalStateException expected) { assertTrue(expected.getMessage().contains("VALIDEE")); }
        try {
            service.cloturer(4L, 12L);
            fail();
        } catch (IllegalStateException expected) { assertTrue(expected.getMessage().contains("VALIDEE")); }
    }

    public void testClotureTermineLeRdvCreeLaFactureEtPrevientLaSecretaire() {
        medecin();
        List<String> etapes = new ArrayList<>();
        lignes = List.of(new LigneFacture(1L, "Soin carie", 1, new BigDecimal("400.00")),
                new LigneFacture(2L, "Détartrage", 1, new BigDecimal("300.00")));
        service((methode, args) -> { etapes.add(methode); return true; }).cloturer(4L, 12L);
        assertEquals(List.of("valider", "terminerRendezVous"), etapes);
        assertEquals(new BigDecimal("700.00"), factureCreee.total());
        assertEquals(StatutFacture.EN_ATTENTE, factureCreee.statut());
        assertTrue(message, message.startsWith("Consultation de Chraibi Lina clôturée : facture FAC-"));
        assertTrue(message, message.contains("700,00"));
    }

    public void testClotureSansActePrevientSansCreerDeFacture() {
        medecin();
        service((methode, args) -> true).cloturer(4L, 12L);
        assertNull(factureCreee);
        assertTrue(message, message.contains("sans acte à facturer"));
    }

    public void testClotureRefuseeNePrevientPersonne() {
        medecin();
        try { service((methode, args) -> false).cloturer(4L, 12L); fail(); }
        catch (IllegalStateException expected) { assertNull(message); }
    }

    public void testDemarrerRenvoieLaConsultationDuRendezVous() {
        medecin();
        Consultation attendue = Consultation.builder().idConsultation(9L).build();
        assertSame(attendue, service((methode, args) -> {
            assertEquals("demarrer", methode);
            assertEquals(6L, args[1]);
            return attendue;
        }).demarrer(6L));
    }

    public void testMedecinPeutLister() {
        medecin();
        assertTrue(service((m, a) -> List.of()).lister(1L).isEmpty());
    }

    private void medecin() {
        Session.getInstance().connecter(Utilisateur.builder()
                .statutUtilisateur(StatutUtilisateur.MEDECIN).build());
    }

    private void refuser(Runnable action) {
        try { action.run(); fail("Accès clinique autorisé à tort."); }
        catch (AccesRefuseException expected) { }
    }

    private interface Reponse { Object executer(String methode, Object[] args); }

    private ConsultationServiceImpl service(Reponse reponse) {
        ConsultationRepository repository = (ConsultationRepository) Proxy.newProxyInstance(
                ConsultationRepository.class.getClassLoader(), new Class<?>[]{ConsultationRepository.class},
                (proxy, method, args) -> reponse.executer(method.getName(), args));
        FactureDAO dao = (FactureDAO) Proxy.newProxyInstance(FactureDAO.class.getClassLoader(),
                new Class<?>[]{FactureDAO.class}, (proxy, method, args) -> switch (method.getName()) {
                    case "verrouillerSource" -> new SourceFacture(6L, "Chraibi Lina", "VALIDEE", lignes);
                    case "reserverSequence" -> 3;
                    case "inserer" -> { factureCreee = (Facture) args[1]; yield 1L; }
                    case "lire" -> factureCreee;
                    default -> null;
                });
        NotificationRepository notifications = new NotificationRepository() {
            @Override public void notifierSecretaires(Connection cn, String titre, String texte) { message = texte; }
            @Override public List<Notification> findNonLues(Long id) { return List.of(); }
            @Override public void marquerLue(Long id, Long utilisateurId) { }
        };
        TransactionManager transactions = new TransactionManager() {
            @Override public <T> T executeInTransaction(TransactionCallback<T> traitement) {
                try { return traitement.execute(null); }
                catch (RuntimeException e) { throw e; }
                catch (Exception e) { throw new IllegalStateException(e); }
            }
        };
        return new ConsultationServiceImpl(repository, dao, notifications, transactions);
    }

    private List<LigneFacture> lignes = List.of();
    private Facture factureCreee;
    private String message;
}
