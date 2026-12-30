package ma.dental_ops;

import junit.framework.TestCase;
import ma.dental_ops.config.ApplicationContext;
import ma.dental_ops.common.enums.StatutUtilisateur;
import ma.dental_ops.common.security.Session;
import ma.dental_ops.common.security.AccesRefuseException;
import ma.dental_ops.domain.Utilisateur;
import ma.dental_ops.service.api.*;
import ma.dental_ops.ui.controller.*;
import ma.dental_ops.repository.api.*;

/** Contrats à préserver lors de la fusion des trois PR. Aucun accès MySQL. */
public class HoudaIntegrationContextTest extends TestCase {
    public void testTousLesModulesPeuventEtreCreesEnsemble() {
        ApplicationContext c = ApplicationContext.getInstance();
        Class<?>[] contrats = { LoginController.class, PatientController.class,
            DashboardController.class, UtilisateurController.class,
            GestionComptesController.class, ConsultationService.class, ConsultationController.class,
            FacturationService.class, FactureController.class, CaisseService.class, RendezVousService.class,
            FactureDAO.class, FactureRepository.class, ActeController.class,
            OrdonnanceController.class, CertificatMedicalController.class };
        for (Class<?> contrat : contrats) assertNotNull(c.getBean(contrat));
    }

    public void testSecretaireNePeutPasLireLesDocumentsMedicaux() {
        Utilisateur secretaire = new Utilisateur();
        secretaire.setStatutUtilisateur(StatutUtilisateur.SECRETAIRE);
        Session.getInstance().connecter(secretaire);
        try {
            ApplicationContext c = ApplicationContext.getInstance();
            assertRefuse(() -> c.getBean(OrdonnanceService.class).afficherOrdonnances());
            assertRefuse(() -> c.getBean(CertificatMedicalService.class).afficherTousLesCertificats());
            assertRefuse(() -> c.getBean(ActeService.class).afficherTousLesActes());
        } finally { Session.getInstance().deconnecter(); }
    }
    private void assertRefuse(Runnable action) {
        try { action.run(); fail("Accès médical refusé attendu"); }
        catch (AccesRefuseException attendu) { assertNotNull(attendu.getMessage()); }
    }
}
