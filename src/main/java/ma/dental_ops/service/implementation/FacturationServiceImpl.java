package ma.dental_ops.service.implementation;

import ma.dental_ops.common.enums.Droit;
import ma.dental_ops.common.enums.StatutFacture;
import ma.dental_ops.common.security.Session;
import ma.dental_ops.config.JdbcConnectionFactory;
import ma.dental_ops.domain.Facture;
import ma.dental_ops.domain.LigneFacture;
import ma.dental_ops.dto.ConsultationFacturable;
import ma.dental_ops.dto.SourceFacture;
import ma.dental_ops.repository.api.FactureDAO;
import ma.dental_ops.service.api.FacturationService;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

public class FacturationServiceImpl implements FacturationService {
    private final FactureDAO dao;
    private final JdbcConnectionFactory factory;

    public FacturationServiceImpl(FactureDAO dao, JdbcConnectionFactory factory) {
        this.dao = Objects.requireNonNull(dao);
        this.factory = Objects.requireNonNull(factory);
    }

    @Override
    public Facture generer(Long consultationId) {
        Session.getInstance().exiger(Droit.GERER_FINANCES);
        verifierId(consultationId);
        return transaction(cn -> {
            SourceFacture source = dao.verrouillerSource(cn, consultationId);
            if (!"VALIDEE".equals(source.statutConsultation())) {
                throw new IllegalStateException("La consultation doit être VALIDEE avant facturation.");
            }
            return creerFacture(dao, cn, consultationId, source);
        });
    }

    /** Facture EN_ATTENTE de la consultation, dans la transaction de l'appelant (aussi utilisé à la clôture). */
    static Facture creerFacture(FactureDAO dao, Connection cn, Long consultationId, SourceFacture source)
            throws SQLException {
        Facture existante = dao.parConsultation(cn, consultationId);
        if (existante != null) return existante; // Réessai et double clic sans doublon ni nouveau numéro.
        BigDecimal total = calculerTotal(source.lignes());
        LocalDate date = LocalDate.now();
        String numero = String.format(Locale.ROOT, "FAC-%04d-%05d",
                date.getYear(), dao.reserverSequence(cn, date.getYear()));
        Facture facture = new Facture(null, numero, consultationId, source.patientId(),
                source.patientNom(), date, total, StatutFacture.EN_ATTENTE, null, null, source.lignes());
        return dao.lire(cn, dao.inserer(cn, facture), false);
    }

    public static BigDecimal calculerTotal(List<LigneFacture> lignes) {
        if (lignes.isEmpty()) throw new IllegalArgumentException("La consultation ne contient aucune intervention.");
        BigDecimal total = lignes.stream().map(LigneFacture::montant)
                .reduce(new BigDecimal("0.00"), BigDecimal::add);
        if (total.compareTo(new BigDecimal("99999999.99")) > 0) {
            throw new IllegalArgumentException("Le total dépasse la capacité de la facture.");
        }
        return total;
    }

    @Override
    public Facture consulter(Long id) {
        Session.getInstance().exiger(Droit.CONSULTER_FINANCES);
        verifierId(id);
        return transaction(cn -> exigerFacture(dao.lire(cn, id, false)));
    }

    @Override
    public Facture valider(Long id) {
        Session.getInstance().exiger(Droit.GERER_FINANCES);
        verifierId(id);
        return transaction(cn -> {
            Facture facture = exigerFacture(dao.lire(cn, id, true));
            if (facture.statut() == StatutFacture.VALIDEE) return facture;
            if (facture.statut() != StatutFacture.EN_ATTENTE) {
                throw new IllegalStateException("Seule une facture EN_ATTENTE peut être validée.");
            }
            if (facture.total().compareTo(calculerTotal(facture.lignes())) != 0) {
                throw new IllegalStateException("Le total de la facture ne correspond pas à ses lignes.");
            }
            dao.valider(cn, id);
            return dao.lire(cn, id, false);
        });
    }

    @Override
    public Facture annuler(Long id, String motif) {
        Session.getInstance().exiger(Droit.GERER_FINANCES);
        verifierId(id);
        if (motif == null || motif.isBlank() || motif.trim().length() > 500) {
            throw new IllegalArgumentException("Un motif d'annulation de 1 à 500 caractères est obligatoire.");
        }
        return transaction(cn -> {
            Facture facture = exigerFacture(dao.lire(cn, id, true));
            if (facture.statut() == StatutFacture.ANNULEE || facture.statut() == StatutFacture.PAYEE) {
                throw new IllegalStateException("Cette facture ne peut pas être annulée.");
            }
            if (dao.contientPaiement(cn, id)) {
                throw new IllegalStateException("Annulation refusée : la facture possède un paiement.");
            }
            dao.annuler(cn, id, motif.trim());
            return dao.lire(cn, id, false);
        });
    }

    @Override
    public List<Facture> lister() {
        Session.getInstance().exiger(Droit.CONSULTER_FINANCES);
        return transaction(dao::lister);
    }

    @Override
    public List<ConsultationFacturable> consultationsValidees() {
        Session.getInstance().exiger(Droit.CONSULTER_FINANCES);
        return transaction(dao::consultationsValidees);
    }

    private Facture exigerFacture(Facture facture) {
        if (facture == null) throw new IllegalArgumentException("Facture introuvable.");
        return facture;
    }

    private void verifierId(Long id) {
        if (id == null || id <= 0) throw new IllegalArgumentException("Identifiant obligatoire et positif.");
    }

    private interface Operation<T> { T executer(Connection cn) throws SQLException; }

    private <T> T transaction(Operation<T> operation) {
        try (Connection cn = factory.createConnection()) {
            cn.setAutoCommit(false);
            try {
                T resultat = operation.executer(cn);
                cn.commit();
                return resultat;
            } catch (SQLException | RuntimeException e) {
                try { cn.rollback(); } catch (SQLException rollback) { e.addSuppressed(rollback); }
                throw e;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("L'opération de facturation a échoué.", e);
        }
    }
}
