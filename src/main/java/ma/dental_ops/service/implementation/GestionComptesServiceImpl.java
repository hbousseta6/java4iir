package ma.dental_ops.service.implementation;

import ma.dental_ops.common.enums.Droit;
import ma.dental_ops.common.enums.StatutUtilisateur;
import ma.dental_ops.common.security.Session;
import ma.dental_ops.domain.Cabinet;
import ma.dental_ops.domain.Utilisateur;
import ma.dental_ops.dto.cabinet.CabinetDto;
import ma.dental_ops.dto.utilisateur.UtilisateurCreateRequest;
import ma.dental_ops.dto.utilisateur.UtilisateurDto;
import ma.dental_ops.dto.utilisateur.UtilisateurUpdateRequest;
import ma.dental_ops.repository.api.CabinetRepository;
import ma.dental_ops.repository.api.UtilisateurRepository;
import ma.dental_ops.service.api.GestionComptesService;
import ma.dental_ops.service.api.PasswordEncoder;
import ma.dental_ops.service.api.UtilisateurFormValidator;
import ma.dental_ops.service.shared.exception.ValidationException;
import ma.dental_ops.service.shared.transaction.TransactionManager;

import java.sql.Connection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import static ma.dental_ops.service.api.UtilisateurFormValidator.CHAMP_COMPTE;
import static ma.dental_ops.service.api.UtilisateurFormValidator.CHAMP_EMAIL;
import static ma.dental_ops.service.api.UtilisateurFormValidator.CHAMP_LOGIN;
import static ma.dental_ops.service.api.UtilisateurFormValidator.CHAMP_ROLE;

/**
 * US-18 : création, modification, activation / désactivation des comptes et
 * réinitialisation du mot de passe et paramètres du cabinet, réservés à l'administrateur.
 */
public class GestionComptesServiceImpl implements GestionComptesService {

    static final String LOGIN_DEJA_UTILISE = "Ce login est déjà utilisé.";
    static final String EMAIL_DEJA_UTILISE = "Cette adresse e-mail est déjà utilisée.";
    static final String DERNIER_MEDECIN = "Le dernier médecin actif ne peut pas être désactivé.";
    static final String DERNIER_MEDECIN_ROLE = "Le dernier médecin actif doit garder ce rôle.";
    static final String DERNIER_ADMIN = "Le dernier administrateur actif ne peut pas être désactivé.";
    static final String DERNIER_ADMIN_ROLE = "Le dernier administrateur actif doit garder ce rôle.";
    static final String PROPRE_COMPTE = "Vous ne pouvez pas désactiver votre propre compte.";

    private final UtilisateurRepository utilisateurRepository;
    private final PasswordEncoder passwordEncoder;
    private final UtilisateurFormValidator validator;
    private final TransactionManager transactionManager;
    private final CabinetRepository cabinetRepository;

    public GestionComptesServiceImpl(UtilisateurRepository utilisateurRepository,
                                     PasswordEncoder passwordEncoder,
                                     UtilisateurFormValidator validator,
                                     TransactionManager transactionManager,
                                     CabinetRepository cabinetRepository) {
        this.utilisateurRepository = Objects.requireNonNull(utilisateurRepository);
        this.passwordEncoder = Objects.requireNonNull(passwordEncoder);
        this.validator = Objects.requireNonNull(validator);
        this.transactionManager = Objects.requireNonNull(transactionManager);
        this.cabinetRepository = Objects.requireNonNull(cabinetRepository);
    }

    @Override
    public List<UtilisateurDto> listerComptes() {
        exigerGestionnaire();
        return utilisateurRepository.findAllUtilisateurs().stream()
                .map(UtilisateurDto::depuis)
                .toList();
    }

    @Override
    public UtilisateurDto creerCompte(UtilisateurCreateRequest r) {
        exigerGestionnaire();

        Map<String, String> erreurs = new java.util.LinkedHashMap<>(validator.validerCreation(r));
        String login = r == null || r.login() == null ? null : r.login().trim();
        String email = normaliserEmail(r == null ? null : r.email());

        // CA-04 : identifiant unique. Le login ne doit pas non plus être l'e-mail
        // d'un autre compte, puisque la connexion accepte les deux.
        if (!erreurs.containsKey(CHAMP_LOGIN)
                && (utilisateurRepository.findByLogin(login) != null
                || utilisateurRepository.findByEmail(login) != null)) {
            erreurs.put(CHAMP_LOGIN, LOGIN_DEJA_UTILISE);
        }
        if (!erreurs.containsKey(CHAMP_EMAIL)
                && (utilisateurRepository.findByEmail(email) != null
                || utilisateurRepository.findByLogin(email) != null)) {
            erreurs.put(CHAMP_EMAIL, EMAIL_DEJA_UTILISE);
        }
        if (!erreurs.isEmpty()) {
            throw new ValidationException(erreurs);
        }

        Utilisateur utilisateur = Utilisateur.builder()
                .nomUtilisateur(r.nom().trim())
                .prenomUtilisateur(r.prenom().trim())
                .login(login)
                .email(email)
                .telephone(nettoyer(r.telephone()))
                // Le mot de passe n'est jamais stocké en clair.
                .motDePasse(passwordEncoder.encode(r.motDePasse()))
                .statutUtilisateur(r.role())
                .actif(true)
                .build();

        // Le compte et sa fiche médecin / secrétaire sont créés ensemble ou pas du tout.
        Utilisateur cree = transactionManager.executeInTransaction(connection -> {
            Utilisateur sauve = utilisateurRepository.save(utilisateur, connection);
            creerFicheDuRole(sauve, nettoyer(r.specialite()), nettoyer(r.numeroOrdre()), connection);
            return sauve;
        });
        return UtilisateurDto.depuis(cree);
    }

    @Override
    public UtilisateurDto modifierCompte(UtilisateurUpdateRequest r) {
        exigerGestionnaire();

        Map<String, String> erreurs = new java.util.LinkedHashMap<>(validator.validerModification(r));
        if (erreurs.containsKey(CHAMP_COMPTE)) {
            throw new ValidationException(erreurs);
        }
        Utilisateur existant = trouver(r.id());
        String email = normaliserEmail(r.email());

        if (!erreurs.containsKey(CHAMP_EMAIL)) {
            Utilisateur memeEmail = utilisateurRepository.findByEmail(email);
            Utilisateur memeLogin = utilisateurRepository.findByLogin(email);
            if ((memeEmail != null && !memeEmail.getIdUtilisateur().equals(existant.getIdUtilisateur()))
                    || (memeLogin != null && !memeLogin.getIdUtilisateur().equals(existant.getIdUtilisateur()))) {
                erreurs.put(CHAMP_EMAIL, EMAIL_DEJA_UTILISE);
            }
        }
        if (!erreurs.containsKey(CHAMP_ROLE)
                && estMedecinActif(existant)
                && r.role() != StatutUtilisateur.MEDECIN
                && utilisateurRepository.countMedecinsActifs() <= 1) {
            erreurs.put(CHAMP_ROLE, DERNIER_MEDECIN_ROLE);
        }
        if (!erreurs.containsKey(CHAMP_ROLE)
                && estAdminActif(existant)
                && r.role() != StatutUtilisateur.ADMINISTRATEUR
                && utilisateurRepository.countAdministrateursActifs() <= 1) {
            erreurs.put(CHAMP_ROLE, DERNIER_ADMIN_ROLE);
        }
        if (!erreurs.isEmpty()) {
            throw new ValidationException(erreurs);
        }

        if ((existant.getStatutUtilisateur() == StatutUtilisateur.ADMINISTRATEUR)
                != (r.role() == StatutUtilisateur.ADMINISTRATEUR)) {
            throw ValidationException.surChamp(CHAMP_ROLE, "Un administrateur doit avoir un compte global distinct.");
        }
        existant.setNomUtilisateur(r.nom().trim());
        existant.setPrenomUtilisateur(r.prenom().trim());
        existant.setEmail(email);
        existant.setTelephone(nettoyer(r.telephone()));
        existant.setStatutUtilisateur(r.role());

        transactionManager.executeInTransaction(connection -> {
            utilisateurRepository.update(existant, connection);
            creerFicheDuRole(existant, null, null, connection);
            return null;
        });
        return UtilisateurDto.depuis(existant);
    }

    @Override
    public void activerCompte(Long utilisateurId) {
        exigerGestionnaire();
        trouver(utilisateurId);
        utilisateurRepository.updateActif(utilisateurId, true);
    }

    @Override
    public void desactiverCompte(Long utilisateurId) {
        exigerGestionnaire();
        Utilisateur compte = trouver(utilisateurId);

        Utilisateur connecte = Session.getInstance().getUtilisateurConnecte();
        if (connecte != null && utilisateurId.equals(connecte.getIdUtilisateur())) {
            throw ValidationException.surChamp(CHAMP_COMPTE, PROPRE_COMPTE);
        }
        if (estMedecinActif(compte) && utilisateurRepository.countMedecinsActifs() <= 1) {
            throw ValidationException.surChamp(CHAMP_COMPTE, DERNIER_MEDECIN);
        }
        if (estAdminActif(compte) && utilisateurRepository.countAdministrateursActifs() <= 1) {
            throw ValidationException.surChamp(CHAMP_COMPTE, DERNIER_ADMIN);
        }
        utilisateurRepository.updateActif(utilisateurId, false);
    }

    @Override
    public void reinitialiserMotDePasse(Long utilisateurId, String nouveauMotDePasse, String confirmation) {
        exigerGestionnaire();
        trouver(utilisateurId);

        Map<String, String> erreurs = validator.validerMotDePasse(nouveauMotDePasse, confirmation);
        if (!erreurs.isEmpty()) {
            throw new ValidationException(erreurs);
        }
        utilisateurRepository.updateMotDePasse(utilisateurId, passwordEncoder.encode(nouveauMotDePasse));
    }

    // ----- paramètres du cabinet (CA-07) -----

    @Override
    public CabinetDto getParametresCabinet() {
        Cabinet cabinet = cabinetRepository.find();
        return cabinet == null ? new CabinetDto("", "", "", "", "") : CabinetDto.depuis(cabinet);
    }

    @Override
    public CabinetDto enregistrerParametresCabinet(CabinetDto p) {
        exigerGestionnaire();
        Map<String, String> erreurs = validator.validerCabinet(p);
        if (!erreurs.isEmpty()) {
            throw new ValidationException(erreurs);
        }
        Cabinet cabinet = Cabinet.builder()
                .nom(p.nom().trim())
                .adresse(nettoyer(p.adresse()))
                .telephone(nettoyer(p.telephone()))
                .email(nettoyer(p.email()))
                .logoChemin(nettoyer(p.logoChemin()))
                .build();
        cabinetRepository.save(cabinet);
        return CabinetDto.depuis(cabinet);
    }

    // ----- outils -----

    /** BNF-01 : le contrôle du droit se fait ici, pas seulement en masquant le menu. */
    private static void exigerGestionnaire() {
        Session.getInstance().exiger(Droit.GERER_UTILISATEURS);
    }

    private Utilisateur trouver(Long utilisateurId) {
        Utilisateur utilisateur = utilisateurId == null ? null
                : utilisateurRepository.findUtilisateurById(utilisateurId);
        if (utilisateur == null) {
            throw new IllegalArgumentException("Compte introuvable.");
        }
        return utilisateur;
    }

    private void creerFicheDuRole(Utilisateur utilisateur, String specialite, String numeroOrdre,
                                  Connection connection) {
        if (utilisateur.getStatutUtilisateur() == StatutUtilisateur.MEDECIN) {
            utilisateurRepository.creerProfilMedecin(
                    utilisateur.getIdUtilisateur(), specialite, numeroOrdre, connection);
        } else if (utilisateur.getStatutUtilisateur() == StatutUtilisateur.SECRETAIRE) {
            utilisateurRepository.creerProfilSecretaire(
                    utilisateur.getIdUtilisateur(), utilisateur.getTelephone(), connection);
        }
    }

    private static boolean estMedecinActif(Utilisateur utilisateur) {
        return utilisateur.isActif() && utilisateur.getStatutUtilisateur() == StatutUtilisateur.MEDECIN;
    }

    private static boolean estAdminActif(Utilisateur utilisateur) {
        return utilisateur.isActif() && utilisateur.getStatutUtilisateur() == StatutUtilisateur.ADMINISTRATEUR;
    }

    private static String normaliserEmail(String email) {
        return email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }

    private static String nettoyer(String valeur) {
        return valeur == null || valeur.isBlank() ? null : valeur.trim();
    }
}
