package ma.dental_ops.repository.api;

import ma.dental_ops.common.enums.StatutUtilisateur;
import ma.dental_ops.domain.Utilisateur;

import java.sql.Connection;
import java.util.List;

public interface UtilisateurRepository extends CrudRepository<Utilisateur, Long> {

    List<Utilisateur> findAllUtilisateurs();

    Utilisateur findUtilisateurById(Long idUtilisateur);

    Utilisateur findByLogin(String login);

    Utilisateur findByEmail(String email);

    /**
     * Recherche le compte qui correspond à l'identifiant saisi à la connexion :
     * le login, ou à défaut l'adresse e-mail (l'écran accepte les deux).
     */
    default Utilisateur findByLoginOrEmail(String identifiant) {
        if (identifiant == null || identifiant.isBlank()) {
            return null;
        }
        String valeur = identifiant.trim();
        Utilisateur utilisateur = findByLogin(valeur);
        return utilisateur != null ? utilisateur : findByEmail(valeur);
    }

    /** Seul le service de connexion effectue une recherche inter-cabinets. */
    default Utilisateur authentifierParIdentifiant(String identifiant) {
        return findByLoginOrEmail(identifiant);
    }

    Utilisateur save(Utilisateur utilisateur);

    void updateProfile(Long utilisateurId, String nom, String prenom, String telephone);

    default void updateProfile(Long utilisateurId, String nom, String prenom, String telephone, String email) {
        throw new UnsupportedOperationException("Modification de l’adresse e-mail non prise en charge");
    }

    // ----- Gestion des comptes (US-18) -----

    /** Crée le compte avec la connexion de la transaction en cours. */
    Utilisateur save(Utilisateur utilisateur, Connection connection);

    /** Met à jour nom, prénom, e-mail, téléphone et rôle (le login et le mot de passe ne changent pas). */
    void update(Utilisateur utilisateur, Connection connection);

    void updateActif(Long utilisateurId, boolean actif);

    /** Enregistre un nouveau hachage de mot de passe (jamais le mot de passe en clair). */
    void updateMotDePasse(Long utilisateurId, String motDePasseHache);

    /** Nombre de médecins actifs (CA-05 : le dernier ne peut pas être désactivé). */
    long countMedecinsActifs();

    /** Nombre d'administrateurs actifs : le dernier doit garder son rôle et son accès. */
    default long countAdministrateursActifs() {
        return findAllUtilisateurs().stream()
                .filter(u -> u.isActif() && u.getStatutUtilisateur() == StatutUtilisateur.ADMINISTRATEUR)
                .count();
    }

    /** Ajoute la fiche « médecin » du compte si elle n'existe pas encore. */
    void creerProfilMedecin(Long utilisateurId, String specialite, String numeroOrdre, Connection connection);

    /** Ajoute la fiche « secrétaire » du compte si elle n'existe pas encore. */
    void creerProfilSecretaire(Long utilisateurId, String telephone, Connection connection);
}
