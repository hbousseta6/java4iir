package ma.dental_ops.service.implementation;

import ma.dental_ops.common.security.Session;
import ma.dental_ops.common.enums.Droit;
import ma.dental_ops.domain.Utilisateur;
import ma.dental_ops.repository.api.UtilisateurRepository;
import ma.dental_ops.service.api.UtilisateurService;

import java.util.List;

public class UtilisateurServiceImpl implements UtilisateurService {

    private final UtilisateurRepository utilisateurRepository;

    public UtilisateurServiceImpl(UtilisateurRepository utilisateurRepository) {
        this.utilisateurRepository = java.util.Objects.requireNonNull(utilisateurRepository);
    }

    @Override
    public List<Utilisateur> findAll() {
        // BNF-01 : session obligatoire ; la secrétaire en a besoin pour choisir le médecin référent
        Session.getInstance().exigerConnexion();
        return utilisateurRepository.findAllUtilisateurs();
    }

    @Override
    public Utilisateur findByLogin(String login) {
        if (login == null || login.isBlank()) {
            return null;
        }
        return utilisateurRepository.findByLogin(login.trim());
    }

    @Override
    public Utilisateur findByLoginOrEmail(String identifiant) {
        return utilisateurRepository.findByLoginOrEmail(identifiant);
    }

    @Override
    public Utilisateur updateProfile(Long utilisateurId, String nom, String prenom, String telephone) {
        return enregistrerCoordonnees(utilisateurId, nom, prenom, telephone, null);
    }

    @Override
    public Utilisateur updateProfile(Long utilisateurId, String nom, String prenom, String telephone, String email) {
        Session session = Session.getInstance();
        session.exiger(Droit.GERER_PROFIL);
        if (utilisateurId == null || !utilisateurId.equals(session.exigerConnexion().getIdUtilisateur())) {
            throw new SecurityException("Vous pouvez modifier uniquement votre profil.");
        }
        if (email == null || email.trim().length() > 150
                || !email.trim().matches("[^@\\s]+@[^@\\s]+\\.[A-Za-z]{2,}")) {
            throw new IllegalArgumentException("Adresse e-mail invalide");
        }
        Utilisateur autre = utilisateurRepository.findByLoginOrEmail(email.trim());
        if (autre != null && !utilisateurId.equals(autre.getIdUtilisateur())) {
            throw new IllegalArgumentException("Adresse e-mail déjà utilisée");
        }
        return enregistrerCoordonnees(utilisateurId, nom, prenom, telephone, email.trim());
    }

    private Utilisateur enregistrerCoordonnees(Long utilisateurId, String nom, String prenom,
                                               String telephone, String email) {
        if (utilisateurId == null) throw new IllegalArgumentException("Utilisateur non identifié");
        if (nom == null || nom.isBlank() || prenom == null || prenom.isBlank()) {
            throw new IllegalArgumentException("Le nom et le prénom sont obligatoires");
        }
        if (telephone != null && !telephone.isBlank() && !telephone.trim().matches("\\+?[0-9][0-9 ()-]{6,19}")) {
            throw new IllegalArgumentException("Numéro de téléphone invalide");
        }
        String numero = telephone == null || telephone.isBlank() ? null : telephone.trim();
        if (email == null) {
            utilisateurRepository.updateProfile(utilisateurId, nom.trim(), prenom.trim(), numero);
        } else {
            utilisateurRepository.updateProfile(utilisateurId, nom.trim(), prenom.trim(), numero, email);
        }
        return utilisateurRepository.findUtilisateurById(utilisateurId);
    }
}
