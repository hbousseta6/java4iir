package ma.dental_ops.service.api;

import ma.dental_ops.domain.Utilisateur;

import java.util.List;

public interface UtilisateurService {

    List<Utilisateur> findAll();

    /** Compte correspondant au login, ou null s'il n'existe pas. */
    Utilisateur findByLogin(String login);

    /** Compte correspondant au login ou, a defaut, a l'adresse e-mail ; null sinon. */
    Utilisateur findByLoginOrEmail(String identifiant);

    Utilisateur updateProfile(Long utilisateurId, String nom, String prenom, String telephone);

    Utilisateur updateProfile(Long utilisateurId, String nom, String prenom, String telephone, String email);
}
