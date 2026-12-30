package ma.dental_ops.service.api;

import ma.dental_ops.dto.RendezVousAConfirmer;
import ma.dental_ops.dto.RendezVousDTO;
import ma.dental_ops.dto.RendezVousDuJour;
import ma.dental_ops.dto.RendezVousRequestDTO;
import ma.dental_ops.dto.ResponseDTO;

import java.time.LocalDate;
import java.util.List;

public interface RendezVousService {

    // US-05 : planifier un RDV sans chevauchement avec un RDV existant
    ResponseDTO<RendezVousDTO> planifierRdv(RendezVousRequestDTO demande);

    // Déplacer un RDV vers un autre créneau libre (seules la date et l'heure de la demande sont utilisées)
    ResponseDTO<RendezVousDTO> deplacerRdv(Long rdvId, RendezVousRequestDTO nouveauCreneau);

    ResponseDTO<RendezVousDTO> confirmerRdv(Long rdvId);

    ResponseDTO<RendezVousDTO> annulerRdv(Long rdvId);

    // Agenda d'une journée (tous statuts)
    List<RendezVousDuJour> getAgenda(LocalDate date);

    // RDV à venir encore PLANIFIE, à confirmer auprès du patient
    List<RendezVousAConfirmer> getRendezVousAConfirmer();
}
