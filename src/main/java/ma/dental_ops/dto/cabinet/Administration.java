package ma.dental_ops.dto.cabinet;

import java.util.List;
import java.time.LocalDateTime;

public final class Administration {
    private Administration() {}

    public record Site(long id, String nom, String ville, String adresse, String telephone,
                       String email, String logo, boolean actif, LocalDateTime creation, int comptes) {
        @Override public String toString() { return nom + " · " + (ville.isBlank() ? "#" + id : ville + " #" + id); }
    }
    public record Evenement(LocalDateTime date, String auteur, String action, String cabinet, String compte) {}
    public record Bilan(List<Site> sites, int comptes, int inactifs, int medecins, int secretaires,
                        int administrateurs, List<Evenement> activite) {}
}
