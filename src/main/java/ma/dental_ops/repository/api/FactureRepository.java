package ma.dental_ops.repository.api;

import ma.dental_ops.dto.FactureDTO;
import ma.dental_ops.dto.FiltreFacturesDTO;
import ma.dental_ops.dto.PageResult;
import ma.dental_ops.dto.PaiementDTO;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Caisse : lecture des factures avec leurs paiements, et encaissement.
 * Les factures sont créées et validées par la facturation (FactureDAO).
 */
public interface FactureRepository {

    // Factures d'un patient avec le montant déjà payé sur chacune (paiements PAYE)
    List<FactureDTO> findFacturesAvecPaiements(Long patientId);

    // Une facture avec le montant déjà payé ; null si elle n'existe pas
    FactureDTO findFactureAvecPaiements(Long factureId);

    /**
     * Enregistre un paiement dans une transaction : la facture est verrouillée, elle doit
     * être VALIDEE, le montant ne peut pas dépasser le reste, et elle passe à PAYEE quand
     * elle est soldée.
     */
    void enregistrerPaiement(Long factureId, BigDecimal montant, LocalDate datePaiement, String modePaiement);

    // Paiements valides (PAYE) d'une journée, avec le nom du patient
    List<PaiementDTO> findPaiementsDuJour(LocalDate date);

    // US-13 : historique des paiements valides (PAYE) d'une facture, du plus ancien au plus récent
    List<PaiementDTO> findPaiementsParFacture(Long factureId);

    // SCRUM-124 : toutes les factures, filtrées par période et statut, une page à la fois
    PageResult<FactureDTO> rechercherFactures(FiltreFacturesDTO filtre);
}
