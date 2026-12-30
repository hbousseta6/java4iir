package ma.dental_ops.dto;

import ma.dental_ops.common.enums.StatutFacture;

import java.time.LocalDate;

/**
 * Filtres de la liste des factures de la caisse (entrée). Une date ou un statut null = pas de filtre.
 * page commence à 0.
 */
public record FiltreFacturesDTO(LocalDate du, LocalDate au, StatutFacture statut, int page, int taille) { }
