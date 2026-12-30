package ma.dental_ops.service.implementation;

import ma.dental_ops.common.enums.Droit;
import ma.dental_ops.common.security.Session;
import ma.dental_ops.dto.cabinet.Administration.*;
import ma.dental_ops.repository.jdbcMySql.AdministrationRepository;
import java.sql.SQLException;
import java.util.List;

public final class AdministrationService {
    private final AdministrationRepository repository;
    public AdministrationService(AdministrationRepository repository) { this.repository=repository; }
    private void verifier() { Session.getInstance().exiger(Droit.GERER_UTILISATEURS); }

    public Bilan bilan() throws SQLException { verifier(); return repository.bilan(); }
    public List<Evenement> journal() throws SQLException { verifier(); return repository.journal(); }
    public void basculer(Site site) throws SQLException { verifier(); repository.basculer(site); }
    public void enregistrer(Site site) throws SQLException {
        verifier();
        if (site.nom().isBlank() || site.ville().isBlank() || site.adresse().isBlank()
                || site.nom().length()>150 || site.ville().length()>100 || site.adresse().length()>255)
            throw new IllegalArgumentException("Vérifiez le nom, la ville et l’adresse du cabinet.");
        if (!site.telephone().matches("[+0-9 ().-]{6,20}") || site.telephone().replaceAll("[^0-9]","").length()<6)
            throw new IllegalArgumentException("Téléphone invalide.");
        if (!site.email().matches("[^ @]+@[^ @]+[.][^ @]+") || site.email().length()>150)
            throw new IllegalArgumentException("Adresse e-mail invalide.");
        if (site.logo()!=null && site.logo().length()>255) throw new IllegalArgumentException("Chemin du logo trop long.");
        repository.enregistrer(site);
    }
}
