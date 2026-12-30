package ma.dental_ops.dto;

import java.time.LocalDate;
import java.time.LocalTime;

/** Rendez-vous planifié mais pas encore confirmé, avec le téléphone pour appeler le patient (sortie). */
public record RendezVousAConfirmer(long rendezVousId, long patientId, String nom, String prenom,
                                   String telephone, LocalDate date, LocalTime heure) { }
