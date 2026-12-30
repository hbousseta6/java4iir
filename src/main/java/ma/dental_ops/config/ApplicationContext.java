package ma.dental_ops.config;

import ma.dental_ops.repository.api.DocumentMedicalRepository;
import ma.dental_ops.repository.api.InterventionRepository;
import ma.dental_ops.service.api.InterventionService;
import ma.dental_ops.service.api.MedicamentService;
import ma.dental_ops.ui.controller.InterventionController;
import ma.dental_ops.ui.controller.MedicamentController;
import ma.dental_ops.repository.api.*;
import ma.dental_ops.service.api.*;
import ma.dental_ops.ui.controller.*;
import ma.dental_ops.repository.api.ChargeRepository;
import ma.dental_ops.repository.api.FactureDAO;
import ma.dental_ops.service.api.FacturationService;
import ma.dental_ops.repository.api.ConsultationRepository;
import ma.dental_ops.repository.api.DossierMedicalRepository;
import ma.dental_ops.repository.api.FactureRepository;
import ma.dental_ops.repository.api.FileAttenteRepository;
import ma.dental_ops.repository.api.PatientRepository;
import ma.dental_ops.repository.api.IndisponibiliteRepository;
import ma.dental_ops.repository.api.RendezVousRepository;
import ma.dental_ops.repository.api.UtilisateurRepository;
import ma.dental_ops.service.api.AuthService;
import ma.dental_ops.service.api.CaisseService;
import ma.dental_ops.service.api.ConsultationService;
import ma.dental_ops.repository.jdbcMySql.AdministrationRepository;
import ma.dental_ops.service.implementation.AdministrationService;
import ma.dental_ops.ui.controller.AdministrationController;
import ma.dental_ops.service.api.GestionComptesService;
import ma.dental_ops.service.api.UtilisateurFormValidator;
import ma.dental_ops.service.api.ChargeService;
import ma.dental_ops.service.api.DashboardService;
import ma.dental_ops.service.api.FileAttenteService;
import ma.dental_ops.service.api.LoginFormValidator;
import ma.dental_ops.service.api.PasswordEncoder;
import ma.dental_ops.service.api.PatientService;
import ma.dental_ops.service.api.AgendaService;
import ma.dental_ops.service.api.IndisponibiliteValidator;
import ma.dental_ops.service.api.RendezVousService;
import ma.dental_ops.service.api.UtilisateurService;
import ma.dental_ops.service.shared.transaction.JdbcTransactionManager;
import ma.dental_ops.service.shared.transaction.TransactionManager;
import ma.dental_ops.ui.controller.DashboardController;
import ma.dental_ops.ui.controller.AgendaController;
import ma.dental_ops.ui.controller.GestionComptesController;
import ma.dental_ops.ui.controller.LoginController;
import ma.dental_ops.ui.controller.PatientController;
import ma.dental_ops.ui.controller.UtilisateurController;

import java.lang.reflect.InvocationTargetException;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

/**
 * Contexte IoC minimal de DentalSoft.
 *
 * <p>Les classes concretes proviennent de application.properties (lu en dehors
 * du JAR, voir {@link AppConfig}). Le contexte cree par Reflection les
 * repositories, les services et les controleurs, et injecte leurs dependances
 * par constructeur.</p>
 */
public final class ApplicationContext {

    /**
     * Implémentations utilisées quand une clé est absente de application.properties :
     * les fichiers déjà présents sur les postes de l'équipe continuent de fonctionner.
     */
    private static final Map<String, String> DEFAULTS = Map.ofEntries(
            // Caisse : repository.facture = FactureRepository ; la facturation utilise repository.factureDAO
            Map.entry("repository.facture", "ma.dental_ops.repository.jdbcMySql.FactureRepositoryImpl"),
            Map.entry("service.caisse", "ma.dental_ops.service.implementation.CaisseServiceImpl"),
            Map.entry("service.passwordEncoder", "ma.dental_ops.service.implementation.BCryptPasswordEncoder"),
            Map.entry("service.loginFormValidator", "ma.dental_ops.service.implementation.LoginFormValidatorImpl"),
            Map.entry("service.rendezVous", "ma.dental_ops.service.implementation.RendezVousServiceImpl"));

    private static final ApplicationContext INSTANCE = new ApplicationContext();

    private final Map<Class<?>, Object> beans = new HashMap<>();
    private final Properties properties;

    private ApplicationContext() {
        properties = new Properties();
        properties.putAll(AppConfig.load());
        // Compatibilité avec la clé utilisée avant l'intégration de la caisse.
        if ("ma.dental_ops.repository.jdbcMySql.FactureDAOImpl".equals(properties.getProperty("repository.facture"))) {
            properties.putIfAbsent("repository.factureDAO", properties.getProperty("repository.facture"));
            properties.remove("repository.facture");
        }
        initializeBeans();
    }

    public static ApplicationContext getInstance() {
        return INSTANCE;
    }

    public <T> T getBean(Class<T> contract) {
        Object bean = beans.get(contract);
        if (bean == null) {
            throw new IllegalArgumentException("Aucun composant configure pour " + contract.getName());
        }
        return contract.cast(bean);
    }

    private void initializeBeans() {
        JdbcConnectionFactory connectionFactory = JdbcConnectionFactory.getInstance();
        register(JdbcConnectionFactory.class, connectionFactory);
        register(AdministrationRepository.class, createOuDefaut("repository.administration", AdministrationRepository.class,
                AdministrationRepository.class.getName(), new Class<?>[]{JdbcConnectionFactory.class}, connectionFactory));
        register(AdministrationService.class, createOuDefaut("service.administration", AdministrationService.class,
                AdministrationService.class.getName(), new Class<?>[]{AdministrationRepository.class}, getBean(AdministrationRepository.class)));
        register(AdministrationController.class, createOuDefaut("controller.administration", AdministrationController.class,
                AdministrationController.class.getName(), new Class<?>[]{AdministrationService.class}, getBean(AdministrationService.class)));

        UtilisateurRepository utilisateurRepository = create(
                "repository.utilisateur", UtilisateurRepository.class,
                new Class<?>[]{JdbcConnectionFactory.class}, connectionFactory);
        PatientRepository patientRepository = create(
                "repository.patient", PatientRepository.class,
                new Class<?>[]{JdbcConnectionFactory.class}, connectionFactory);
        DossierMedicalRepository dossierRepository = create(
                "repository.dossierMedical", DossierMedicalRepository.class,
                new Class<?>[]{JdbcConnectionFactory.class}, connectionFactory);
        FileAttenteRepository fileAttenteRepository = create(
                "repository.fileAttente", FileAttenteRepository.class,
                new Class<?>[]{JdbcConnectionFactory.class}, connectionFactory);
        RendezVousRepository rendezVousRepository = create(
                "repository.rendezVous", RendezVousRepository.class,
                new Class<?>[]{JdbcConnectionFactory.class}, connectionFactory);
        ConsultationRepository consultationRepository = create(
                "repository.consultation", ConsultationRepository.class,
                new Class<?>[]{JdbcConnectionFactory.class}, connectionFactory);
        ChargeRepository chargeRepository = create(
                "repository.charge", ChargeRepository.class,
                new Class<?>[]{JdbcConnectionFactory.class}, connectionFactory);

        register(UtilisateurRepository.class, utilisateurRepository);
        register(PatientRepository.class, patientRepository);
        register(DossierMedicalRepository.class, dossierRepository);
        register(FileAttenteRepository.class, fileAttenteRepository);
        register(RendezVousRepository.class, rendezVousRepository);
        register(ConsultationRepository.class, consultationRepository);
        register(ChargeRepository.class, chargeRepository);
        FactureDAO factureDAO = createOuDefaut("repository.factureDAO", FactureDAO.class,
                "ma.dental_ops.repository.jdbcMySql.FactureDAOImpl",
                new Class<?>[]{});
        register(FactureDAO.class, factureDAO);
        register(FacturationService.class, createOuDefaut("service.facturation", FacturationService.class,
                "ma.dental_ops.service.implementation.FacturationServiceImpl",
                new Class<?>[]{FactureDAO.class, JdbcConnectionFactory.class}, factureDAO, connectionFactory));

        PasswordEncoder passwordEncoder = create(
                "service.passwordEncoder", PasswordEncoder.class, new Class<?>[]{});
        LoginFormValidator loginFormValidator = create(
                "service.loginFormValidator", LoginFormValidator.class, new Class<?>[]{});
        register(PasswordEncoder.class, passwordEncoder);
        register(LoginFormValidator.class, loginFormValidator);

        register(AuthService.class, create(
                "service.auth", AuthService.class,
                new Class<?>[]{UtilisateurRepository.class, PasswordEncoder.class, LoginFormValidator.class},
                utilisateurRepository, passwordEncoder, loginFormValidator));
        register(UtilisateurService.class, create(
                "service.utilisateur", UtilisateurService.class,
                new Class<?>[]{UtilisateurRepository.class}, utilisateurRepository));
        // Service de transaction partagé (optionnel dans application.properties :
        // JdbcTransactionManager par défaut).
        TransactionManager transactionManager = properties.getProperty("service.transactionManager") == null
                ? new JdbcTransactionManager(connectionFactory)
                : create("service.transactionManager", TransactionManager.class,
                        new Class<?>[]{JdbcConnectionFactory.class}, connectionFactory);
        register(TransactionManager.class, transactionManager);

        register(PatientService.class, create(
                "service.patient", PatientService.class,
                new Class<?>[]{PatientRepository.class, DossierMedicalRepository.class, TransactionManager.class},
                patientRepository, dossierRepository, transactionManager));

        // ----- US-18 : gestion des comptes et parametres du cabinet -----
        // Cles optionnelles : sans elles, les implementations par defaut sont utilisees.
        CabinetRepository cabinetRepository = createOuDefaut(
                "repository.cabinet", CabinetRepository.class,
                "ma.dental_ops.repository.jdbcMySql.CabinetRepositoryImpl",
                new Class<?>[]{JdbcConnectionFactory.class}, connectionFactory);
        register(CabinetRepository.class, cabinetRepository);
        UtilisateurFormValidator utilisateurFormValidator = createOuDefaut(
                "service.utilisateurFormValidator", UtilisateurFormValidator.class,
                "ma.dental_ops.service.implementation.UtilisateurFormValidatorImpl", new Class<?>[]{});
        register(UtilisateurFormValidator.class, utilisateurFormValidator);
        register(GestionComptesService.class, createOuDefaut(
                "service.gestionComptes", GestionComptesService.class,
                "ma.dental_ops.service.implementation.GestionComptesServiceImpl",
                new Class<?>[]{UtilisateurRepository.class, PasswordEncoder.class,
                        UtilisateurFormValidator.class, TransactionManager.class, CabinetRepository.class},
                utilisateurRepository, passwordEncoder, utilisateurFormValidator, transactionManager,
                cabinetRepository));
        register(FileAttenteService.class, create(
                "service.fileAttente", FileAttenteService.class,
                new Class<?>[]{FileAttenteRepository.class}, fileAttenteRepository));
        register(DashboardService.class, create(
                "service.dashboard", DashboardService.class,
                new Class<?>[]{RendezVousRepository.class, ConsultationRepository.class},
                rendezVousRepository, consultationRepository));
        register(ChargeService.class, create(
                "service.charge", ChargeService.class,
                new Class<?>[]{ChargeRepository.class}, chargeRepository));
        // ----- US-04 : agenda et indisponibilites (cles optionnelles) -----
        IndisponibiliteRepository indisponibiliteRepository = createOuDefaut(
                "repository.indisponibilite", IndisponibiliteRepository.class,
                "ma.dental_ops.repository.jdbcMySql.IndisponibiliteRepositoryImpl",
                new Class<?>[]{JdbcConnectionFactory.class}, connectionFactory);
        register(IndisponibiliteRepository.class, indisponibiliteRepository);
        IndisponibiliteValidator indisponibiliteValidator = createOuDefaut(
                "service.indisponibiliteValidator", IndisponibiliteValidator.class,
                "ma.dental_ops.service.implementation.IndisponibiliteValidatorImpl", new Class<?>[]{});
        register(IndisponibiliteValidator.class, indisponibiliteValidator);
        register(AgendaService.class, createOuDefaut(
                "service.agenda", AgendaService.class,
                "ma.dental_ops.service.implementation.AgendaServiceImpl",
                new Class<?>[]{RendezVousRepository.class, IndisponibiliteRepository.class, IndisponibiliteValidator.class},
                rendezVousRepository, indisponibiliteRepository, indisponibiliteValidator));

        // Clé facultative : les application.properties existants n'ont pas à être modifiés.
        // Le repository des indisponibilites bloque les rendez-vous pendant une indisponibilite (CA-16).
        register(RendezVousService.class, create(
                "service.rendezVous", RendezVousService.class,
                new Class<?>[]{RendezVousRepository.class, PatientRepository.class, IndisponibiliteRepository.class,
                        TransactionManager.class},
                rendezVousRepository, patientRepository, indisponibiliteRepository, transactionManager));

        FactureRepository factureRepository = create(
                "repository.facture", FactureRepository.class,
                new Class<?>[]{JdbcConnectionFactory.class}, connectionFactory);
        register(FactureRepository.class, factureRepository);
        register(CaisseService.class, create(
                "service.caisse", CaisseService.class,
                new Class<?>[]{FactureRepository.class, PatientRepository.class},
                factureRepository, patientRepository));
        // ----- Notifications (clés facultatives) -----
        register(NotificationRepository.class, createOuDefaut("repository.notification", NotificationRepository.class,
                "ma.dental_ops.repository.jdbcMySql.NotificationRepositoryImpl",
                new Class<?>[]{JdbcConnectionFactory.class}, connectionFactory));
        register(NotificationService.class, createOuDefaut("service.notification", NotificationService.class,
                "ma.dental_ops.service.implementation.NotificationServiceImpl",
                new Class<?>[]{NotificationRepository.class}, getBean(NotificationRepository.class)));
        register(NotificationController.class, createOuDefaut("controller.notification", NotificationController.class,
                "ma.dental_ops.ui.controller.NotificationController",
                new Class<?>[]{NotificationService.class}, getBean(NotificationService.class)));
        register(ConsultationService.class, createOuDefaut("service.consultation", ConsultationService.class,
                "ma.dental_ops.service.implementation.ConsultationServiceImpl",
                new Class<?>[]{ConsultationRepository.class, FactureDAO.class,
                        NotificationRepository.class, TransactionManager.class},
                consultationRepository, factureDAO, getBean(NotificationRepository.class), transactionManager));
        register(ActeRepository.class, createOuDefaut("repository.acte", ActeRepository.class,
                "ma.dental_ops.repository.jdbcMySql.ActeRepositoryImpl",
                new Class<?>[]{JdbcConnectionFactory.class}, connectionFactory));
        register(OrdonnanceRepository.class, createOuDefaut("repository.ordonnance", OrdonnanceRepository.class,
                "ma.dental_ops.repository.jdbcMySql.OrdonnanceRepositoryImpl",
                new Class<?>[]{JdbcConnectionFactory.class}, connectionFactory));
        register(OrdonnanceMedicamentRepository.class, createOuDefaut("repository.ordonnanceMedicament", OrdonnanceMedicamentRepository.class,
                "ma.dental_ops.repository.jdbcMySql.OrdonnanceMedicamentRepositoryImpl",
                new Class<?>[]{JdbcConnectionFactory.class}, connectionFactory));
        register(MedicamentRepository.class, createOuDefaut("repository.medicament", MedicamentRepository.class,
                "ma.dental_ops.repository.jdbcMySql.MedicamentRepositoryImpl",
                new Class<?>[]{JdbcConnectionFactory.class}, connectionFactory));
        register(CertificatMedicalRepository.class, createOuDefaut("repository.certificatMedical", CertificatMedicalRepository.class,
                "ma.dental_ops.repository.jdbcMySql.CertificatMedicalRepositoryImpl",
                new Class<?>[]{JdbcConnectionFactory.class}, connectionFactory));
        register(AntecedentMedicalRepository.class, createOuDefaut("repository.antecedentMedical", AntecedentMedicalRepository.class,
                "ma.dental_ops.repository.jdbcMySql.AntecedentMedicalRepositoryImpl",
                new Class<?>[]{JdbcConnectionFactory.class}, connectionFactory));
        register(ActeService.class, createOuDefaut("service.acte", ActeService.class,
                "ma.dental_ops.service.implementation.ActeServiceImpl",
                new Class<?>[]{ActeRepository.class}, getBean(ActeRepository.class)));
        // ----- US-09 / US-10 / US-11 : interventions, médicaments et impression (clés facultatives) -----
        register(InterventionRepository.class, createOuDefaut("repository.intervention", InterventionRepository.class,
                "ma.dental_ops.repository.jdbcMySql.InterventionRepositoryImpl",
                new Class<?>[]{JdbcConnectionFactory.class}, connectionFactory));
        register(DocumentMedicalRepository.class, createOuDefaut("repository.documentMedical", DocumentMedicalRepository.class,
                "ma.dental_ops.repository.jdbcMySql.DocumentMedicalRepositoryImpl",
                new Class<?>[]{JdbcConnectionFactory.class}, connectionFactory));
        register(InterventionService.class, createOuDefaut("service.intervention", InterventionService.class,
                "ma.dental_ops.service.implementation.InterventionServiceImpl",
                new Class<?>[]{InterventionRepository.class, ActeRepository.class},
                getBean(InterventionRepository.class), getBean(ActeRepository.class)));
        register(MedicamentService.class, createOuDefaut("service.medicament", MedicamentService.class,
                "ma.dental_ops.service.implementation.MedicamentServiceImpl",
                new Class<?>[]{MedicamentRepository.class}, getBean(MedicamentRepository.class)));
        register(OrdonnanceService.class, createOuDefaut("service.ordonnance", OrdonnanceService.class,
                "ma.dental_ops.service.implementation.OrdonnanceServiceImpl",
                new Class<?>[]{OrdonnanceRepository.class, OrdonnanceMedicamentRepository.class, MedicamentRepository.class}, getBean(OrdonnanceRepository.class), getBean(OrdonnanceMedicamentRepository.class), getBean(MedicamentRepository.class)));
        register(CertificatMedicalService.class, createOuDefaut("service.certificatMedical", CertificatMedicalService.class,
                "ma.dental_ops.service.implementation.CertificatMedicalServiceImpl",
                new Class<?>[]{CertificatMedicalRepository.class}, getBean(CertificatMedicalRepository.class)));
        // ----- Rapports financiers : recettes, charges et solde (clés facultatives) -----
        register(RapportRepository.class, createOuDefaut("repository.rapport", RapportRepository.class,
                "ma.dental_ops.repository.jdbcMySql.RapportRepositoryImpl",
                new Class<?>[]{JdbcConnectionFactory.class}, connectionFactory));
        register(RapportService.class, createOuDefaut("service.rapport", RapportService.class,
                "ma.dental_ops.service.implementation.RapportServiceImpl",
                new Class<?>[]{RapportRepository.class}, getBean(RapportRepository.class)));
        register(RapportController.class, createOuDefaut("controller.rapport", RapportController.class,
                "ma.dental_ops.ui.controller.RapportController",
                new Class<?>[]{RapportService.class}, getBean(RapportService.class)));
        // ----- US-07 : antécédents médicaux (clés facultatives) -----
        register(AntecedentMedicalService.class, createOuDefaut("service.antecedentMedical", AntecedentMedicalService.class,
                "ma.dental_ops.service.implementation.AntecedentMedicalServiceImpl",
                new Class<?>[]{AntecedentMedicalRepository.class, DossierMedicalRepository.class},
                getBean(AntecedentMedicalRepository.class), dossierRepository));
        register(AntecedentController.class, createOuDefaut("controller.antecedent", AntecedentController.class,
                "ma.dental_ops.ui.controller.AntecedentController",
                new Class<?>[]{AntecedentMedicalService.class, PatientService.class},
                getBean(AntecedentMedicalService.class), getBean(PatientService.class)));
        register(ConsultationController.class, createOuDefaut("controller.consultation", ConsultationController.class,
                "ma.dental_ops.ui.controller.ConsultationController",
                new Class<?>[]{ConsultationService.class}, getBean(ConsultationService.class)));
        register(FactureController.class, createOuDefaut("controller.facture", FactureController.class,
                "ma.dental_ops.ui.controller.FactureController",
                new Class<?>[]{FacturationService.class}, getBean(FacturationService.class)));
        register(LoginController.class, createOuDefaut("controller.login", LoginController.class,
                "ma.dental_ops.ui.controller.LoginController",
                new Class<?>[]{AuthService.class, LoginFormValidator.class}, getBean(AuthService.class), getBean(LoginFormValidator.class)));
        register(UtilisateurController.class, createOuDefaut("controller.utilisateur", UtilisateurController.class,
                "ma.dental_ops.ui.controller.UtilisateurController",
                new Class<?>[]{UtilisateurService.class}, getBean(UtilisateurService.class)));
        register(PatientController.class, createOuDefaut("controller.patient", PatientController.class,
                "ma.dental_ops.ui.controller.PatientController",
                new Class<?>[]{PatientService.class, UtilisateurService.class}, getBean(PatientService.class), getBean(UtilisateurService.class)));
        register(DashboardController.class, createOuDefaut("controller.dashboard", DashboardController.class,
                "ma.dental_ops.ui.controller.DashboardController",
                new Class<?>[]{DashboardService.class}, getBean(DashboardService.class)));
        register(AgendaController.class, createOuDefaut("controller.agenda", AgendaController.class,
                "ma.dental_ops.ui.controller.AgendaController",
                new Class<?>[]{AgendaService.class}, getBean(AgendaService.class)));
        register(GestionComptesController.class, createOuDefaut("controller.gestionComptes", GestionComptesController.class,
                "ma.dental_ops.ui.controller.GestionComptesController",
                new Class<?>[]{GestionComptesService.class}, getBean(GestionComptesService.class)));
        register(ActeController.class, createOuDefaut("controller.acte", ActeController.class,
                "ma.dental_ops.ui.controller.ActeController",
                new Class<?>[]{ActeService.class}, getBean(ActeService.class)));
        register(OrdonnanceController.class, createOuDefaut("controller.ordonnance", OrdonnanceController.class,
                "ma.dental_ops.ui.controller.OrdonnanceController",
                new Class<?>[]{OrdonnanceService.class, MedicamentRepository.class, DocumentMedicalRepository.class},
                getBean(OrdonnanceService.class), getBean(MedicamentRepository.class), getBean(DocumentMedicalRepository.class)));
        register(CertificatMedicalController.class, createOuDefaut("controller.certificatMedical", CertificatMedicalController.class,
                "ma.dental_ops.ui.controller.CertificatMedicalController",
                new Class<?>[]{CertificatMedicalService.class, DocumentMedicalRepository.class},
                getBean(CertificatMedicalService.class), getBean(DocumentMedicalRepository.class)));
        register(InterventionController.class, createOuDefaut("controller.intervention", InterventionController.class,
                "ma.dental_ops.ui.controller.InterventionController",
                new Class<?>[]{InterventionService.class, ActeService.class},
                getBean(InterventionService.class), getBean(ActeService.class)));
        register(MedicamentController.class, createOuDefaut("controller.medicament", MedicamentController.class,
                "ma.dental_ops.ui.controller.MedicamentController",
                new Class<?>[]{MedicamentService.class}, getBean(MedicamentService.class)));

    }

    private <T> void register(Class<T> contract, T bean) {
        beans.put(contract, bean);
    }

    private <T> T create(
            String propertyKey,
            Class<T> contract,
            Class<?>[] parameterTypes,
            Object... arguments) {
        return instancier(requiredProperty(propertyKey), contract, parameterTypes, arguments);
    }

    /** Comme create, mais utilise la classe par defaut si la cle est absente du fichier. */
    private <T> T createOuDefaut(
            String propertyKey,
            Class<T> contract,
            String classeParDefaut,
            Class<?>[] parameterTypes,
            Object... arguments) {
        String configuree = properties.getProperty(propertyKey);
        String className = configuree == null || configuree.isBlank() ? classeParDefaut : configuree.trim();
        return instancier(className, contract, parameterTypes, arguments);
    }

    private <T> T instancier(
            String className,
            Class<T> contract,
            Class<?>[] parameterTypes,
            Object... arguments) {
        try {
            Class<?> implementation = Class.forName(className);
            if (!contract.isAssignableFrom(implementation)) {
                throw new IllegalStateException(
                        className + " n'implemente pas " + contract.getName());
            }
            Object bean = implementation
                    .getDeclaredConstructor(parameterTypes)
                    .newInstance(arguments);
            return contract.cast(bean);
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException("Classe configuree introuvable : " + className, e);
        } catch (NoSuchMethodException e) {
            throw new IllegalStateException("Constructeur d'injection introuvable sur " + className, e);
        } catch (InstantiationException | IllegalAccessException | InvocationTargetException e) {
            throw new IllegalStateException("Impossible de creer le composant " + className, e);
        }
    }

    private String requiredProperty(String key) {
        String value = properties.getProperty(key, DEFAULTS.get(key));
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Composant non configure : " + key
                    + " (fichier : " + AppConfig.source() + ")");
        }
        return value.trim();
    }
}
