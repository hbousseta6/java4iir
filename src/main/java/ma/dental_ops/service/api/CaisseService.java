package ma.dental_ops.service.api;

import ma.dental_ops.dto.CaisseJourDTO;
import ma.dental_ops.dto.FactureDTO;
import ma.dental_ops.dto.FiltreFacturesDTO;
import ma.dental_ops.dto.PageResult;
import ma.dental_ops.dto.PaiementDTO;
import ma.dental_ops.dto.PaiementRequestDTO;
import ma.dental_ops.dto.ResponseDTO;
import ma.dental_ops.dto.SituationFinanciereDTO;

import java.time.LocalDate;
import java.util.List;

/**
 * Caisse : suivi et encaissement des factures.
 * La création, la validation et l'annulation des factures sont faites par la
 * facturation (FacturationService) ; la caisse encaisse les factures VALIDÉES.
 */
public interface CaisseService {

    /** Début du message d'échec quand un paiement identique a déjà été saisi aujourd'hui (US-13). */
    String DOUBLON_POSSIBLE = "Doublon possible";

    // BF-31 : situation financière d'un patient (facturé, payé, reste à payer)
    ResponseDTO<SituationFinanciereDTO> getSituationFinanciere(Long patientId);

    // Encaissement d'un paiement sur une facture validée (jamais plus que le reste) — secrétaire uniquement
    ResponseDTO<FactureDTO> encaisserPaiement(PaiementRequestDTO demande);

    // Pilotage : encaissements d'une journée (total, par mode, détail)
    ResponseDTO<CaisseJourDTO> getCaisseDuJour(LocalDate date);

    // US-13 : historique des paiements d'une facture (pour le suivi et les reçus)
    ResponseDTO<List<PaiementDTO>> getHistoriquePaiements(Long factureId);

    // SCRUM-124 : toutes les factures, filtrées par période et par statut, page par page
    ResponseDTO<PageResult<FactureDTO>> rechercherFactures(FiltreFacturesDTO filtre);
}
