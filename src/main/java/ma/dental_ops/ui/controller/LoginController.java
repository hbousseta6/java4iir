package ma.dental_ops.ui.controller;

import ma.dental_ops.common.security.AuthenticationException;
import ma.dental_ops.config.PreferencesUtilisateur;
import ma.dental_ops.config.ThemeConfig;
import ma.dental_ops.domain.Utilisateur;
import ma.dental_ops.service.api.AuthService;
import ma.dental_ops.service.api.LoginFormValidator;
import ma.dental_ops.service.implementation.LoginFormValidatorImpl;
import ma.dental_ops.ui.langue.Traducteur;
import ma.dental_ops.ui.view.LoginView;
import ma.dental_ops.ui.view.MainView;

import javax.swing.JOptionPane;
import javax.swing.SwingWorker;
import java.util.Map;
import java.util.concurrent.ExecutionException;

/**
 * T12 : relie l'ecran de connexion (E-07) a l'AuthService et gere la
 * deconnexion (CA-02 : retour a un ecran de connexion qui exige une
 * nouvelle authentification).
 */
public class LoginController {

    private static final String ERREUR_TECHNIQUE =
            "Connexion impossible pour le moment. Vérifiez que la base de données est démarrée.";

    private final AuthService authService;
    private final LoginFormValidator loginFormValidator;

    /** Constructeur utilise par l'ApplicationContext. */
    public LoginController(AuthService authService, LoginFormValidator loginFormValidator) {
        this.authService = authService;
        this.loginFormValidator = loginFormValidator;
    }

    public LoginController(AuthService authService) {
        this(authService, new LoginFormValidatorImpl());
    }

    public void start() {
        showLoginView();
    }

    private void showLoginView() {
        LoginView view = new LoginView();

        // Bouton « Se connecter » ou touche Entrée dans un des champs.
        view.onSubmit(() -> seConnecter(view));

        view.getForgotPasswordLink().addActionListener(e -> JOptionPane.showMessageDialog(view,
                "Veuillez contacter l'administrateur du cabinet pour reinitialiser votre mot de passe.",
                "Mot de passe oublié",
                JOptionPane.INFORMATION_MESSAGE));

        view.setVisible(true);
    }

    private void seConnecter(LoginView view) {
        view.clearError();
        String identifiant = view.getIdentifiant();
        String motDePasse = view.getPassword();

        // 1. Validation du formulaire (service LoginFormValidator) : erreurs par champ.
        Map<String, String> erreurs = loginFormValidator.valider(identifiant, motDePasse);
        if (!erreurs.isEmpty()) {
            view.showError(String.join(" ", erreurs.values()));
            if (erreurs.containsKey(LoginFormValidator.CHAMP_IDENTIFIANT)) {
                view.focusIdentifiant();
            } else {
                view.focusMotDePasse();
            }
            return;
        }

        // 2. Vérification hors du thread de l'interface (la fenêtre reste réactive).
        view.setChargement(true);
        new SwingWorker<Utilisateur, Void>() {
            @Override
            protected Utilisateur doInBackground() {
                return authService.login(identifiant, motDePasse);
            }

            @Override
            protected void done() {
                view.setChargement(false);
                try {
                    Utilisateur utilisateur = get();
                    view.dispose();
                    showMainView(utilisateur);
                } catch (ExecutionException ex) {
                    Throwable cause = ex.getCause();
                    view.showError(cause instanceof AuthenticationException
                            ? cause.getMessage()
                            : ERREUR_TECHNIQUE);
                    view.focusMotDePasse();
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
    }

    private void showMainView(Utilisateur utilisateur) {
        // Chaque compte retrouve son thème et sa langue ; l'écran de connexion garde la charte d'origine.
        PreferencesUtilisateur preferences = PreferencesUtilisateur.charger(utilisateur.getIdUtilisateur());
        ThemeConfig.appliquer(preferences.theme());
        Traducteur.appliquer(preferences.langue());
        Traducteur.retenirPoste(preferences.langue());
        MainView mainView = new MainView(utilisateur, () -> {
            authService.logout();
            ThemeConfig.appliquer();
            showLoginView();
        });
        mainView.setVisible(true);
        mainView.ouvrirEcranDemarrage();
    }
}
