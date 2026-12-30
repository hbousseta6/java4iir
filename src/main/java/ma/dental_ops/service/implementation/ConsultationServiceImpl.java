package ma.dental_ops.service.implementation;

import ma.dental_ops.common.enums.Droit;
import ma.dental_ops.common.security.Session;
import ma.dental_ops.domain.Consultation;
import ma.dental_ops.domain.Facture;
import ma.dental_ops.dto.SourceFacture;
import ma.dental_ops.repository.api.ConsultationRepository;
import ma.dental_ops.repository.api.FactureDAO;
import ma.dental_ops.repository.api.NotificationRepository;
import ma.dental_ops.service.api.ConsultationService;
import ma.dental_ops.service.shared.transaction.TransactionManager;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

public class ConsultationServiceImpl implements ConsultationService {
    static final String TITRE_NOTIFICATION = "Situation financière mise à jour";

    private final ConsultationRepository repository;
    private final FactureDAO factureDAO;
    private final NotificationRepository notificationRepository;
    private final TransactionManager transactionManager;

    public ConsultationServiceImpl(ConsultationRepository repository, FactureDAO factureDAO,
                                   NotificationRepository notificationRepository,
                                   TransactionManager transactionManager) {
        this.repository = Objects.requireNonNull(repository);
        this.factureDAO = Objects.requireNonNull(factureDAO);
        this.notificationRepository = Objects.requireNonNull(notificationRepository);
        this.transactionManager = Objects.requireNonNull(transactionManager);
    }

    @Override
    public Consultation demarrer(Long rendezVousId) {
        Session.getInstance().exiger(Droit.GERER_CONSULTATIONS);
        verifierId(rendezVousId);
        return transactionManager.executeInTransaction(
                cn -> repository.demarrer(cn, rendezVousId, LocalDate.now()));
    }

    @Override
    public Consultation creer(Long dossierId, Long rendezVousId) {
        autoriser(dossierId);
        verifierId(rendezVousId);
        return repository.creer(dossierId, rendezVousId, LocalDate.now());
    }

    @Override
    public Consultation consulter(Long dossierId, Long consultationId) {
        autoriser(dossierId);
        verifierId(consultationId);
        Consultation consultation = repository.trouver(dossierId, consultationId);
        if (consultation == null) throw new IllegalArgumentException("Consultation introuvable dans ce dossier.");
        return consultation;
    }

    @Override
    public List<Consultation> lister(Long dossierId) {
        autoriser(dossierId);
        return List.copyOf(repository.lister(dossierId));
    }

    @Override
    public void enregistrerObservation(Long dossierId, Long consultationId, String observation) {
        autoriser(dossierId);
        verifierId(consultationId);
        if (observation == null) throw new IllegalArgumentException("L'observation est obligatoire.");
        if (!repository.enregistrerObservation(dossierId, consultationId, observation)) {
            throw new IllegalStateException("Consultation introuvable dans ce dossier ou déjà VALIDEE.");
        }
    }

    @Override
    public void cloturer(Long dossierId, Long consultationId) {
        autoriser(dossierId);
        verifierId(consultationId);
        // Tout ou rien : si la facture ou la notification échoue, la consultation reste EN_COURS.
        transactionManager.executeInTransaction(cn -> {
            if (!repository.valider(cn, dossierId, consultationId)) {
                throw new IllegalStateException("Consultation introuvable dans ce dossier ou déjà VALIDEE.");
            }
            repository.terminerRendezVous(cn, consultationId);
            notificationRepository.notifierSecretaires(cn, TITRE_NOTIFICATION, facturer(cn, consultationId));
            return null;
        });
    }

    /**
     * PV-07 : le médecin n'a pas le droit de gérer les factures. La clôture en prépare une EN_ATTENTE ;
     * la secrétaire la vérifie, la valide et l'encaisse. Renvoie le message destiné à la secrétaire.
     */
    private String facturer(Connection cn, Long consultationId) throws SQLException {
        SourceFacture source = factureDAO.verrouillerSource(cn, consultationId);
        if (source.lignes().isEmpty()) {
            return "Consultation de " + source.patientNom() + " clôturée sans acte à facturer.";
        }
        Facture facture = FacturationServiceImpl.creerFacture(factureDAO, cn, consultationId, source);
        return "Consultation de " + source.patientNom() + " clôturée : facture " + facture.numero()
                + " à valider, " + CaisseServiceImpl.formaterMAD(facture.total());
    }

    private void autoriser(Long dossierId) {
        Session.getInstance().exiger(Droit.GERER_CONSULTATIONS);
        verifierId(dossierId);
    }

    private void verifierId(Long id) {
        if (id == null || id <= 0) throw new IllegalArgumentException("Identifiant obligatoire et strictement positif.");
    }
}
