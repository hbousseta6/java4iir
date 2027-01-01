package ma.dental_ops.service.implementation;

import ma.dental_ops.common.security.AuthenticationException;
import ma.dental_ops.common.security.Session;
import ma.dental_ops.domain.Utilisateur;
import ma.dental_ops.repository.api.UtilisateurRepository;
import ma.dental_ops.service.api.AuthService;
import ma.dental_ops.service.api.LoginFormValidator;
import ma.dental_ops.service.api.PasswordEncoder;

import java.util.Objects;

public class AuthServiceImpl implements AuthService {

    private static final String ERREUR_IDENTIFIANTS = "Identifiant ou mot de passe incorrect.";

    private final UtilisateurRepository utilisateurRepository;
    private final PasswordEncoder passwordEncoder;
    private final LoginFormValidator loginFormValidator;

    /** Constructeur utilise par l'ApplicationContext (composants de application.properties). */
    public AuthServiceImpl(UtilisateurRepository utilisateurRepository,
                           PasswordEncoder passwordEncoder,
                           LoginFormValidator loginFormValidator) {
        this.utilisateurRepository = utilisateurRepository;
        this.passwordEncoder = Objects.requireNonNull(passwordEncoder, "passwordEncoder");
        this.loginFormValidator = Objects.requireNonNull(loginFormValidator, "loginFormValidator");
    }

    public AuthServiceImpl(UtilisateurRepository utilisateurRepository, PasswordEncoder passwordEncoder) {
        this(utilisateurRepository, passwordEncoder, new LoginFormValidatorImpl());
    }

    public AuthServiceImpl(UtilisateurRepository utilisateurRepository) {
        this(utilisateurRepository, new BCryptPasswordEncoder(), new LoginFormValidatorImpl());
    }

    @Override
    public Utilisateur login(String login, String motDePasse) {
        // Une saisie vide ou trop longue est refusée sans interroger la base.
        if (!loginFormValidator.estValide(login, motDePasse)) {
            throw new AuthenticationException(ERREUR_IDENTIFIANTS);
        }

        // L'identifiant peut être le login ou l'adresse e-mail.
        Utilisateur utilisateur = utilisateurRepository.authentifierParIdentifiant(login);

        // Message generique dans tous les cas (identifiant inconnu, mot de
        // passe errone ou compte inactif) pour ne jamais reveler quel champ
        // pose probleme, ni si le compte existe (CA-01).
        if (utilisateur == null
                || !utilisateur.isActif()
                || !passwordEncoder.matches(motDePasse, utilisateur.getMotDePasse())) {
            throw new AuthenticationException(ERREUR_IDENTIFIANTS);
        }

        Session.getInstance().connecter(utilisateur);
        return utilisateur;
    }

    @Override
    public void logout() {
        Session.getInstance().deconnecter();
    }
}
