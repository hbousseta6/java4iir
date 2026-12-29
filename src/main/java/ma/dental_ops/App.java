package ma.dental_ops;

import ma.dental_ops.config.ApplicationContext;
import ma.dental_ops.config.ThemeConfig;
import ma.dental_ops.ui.controller.LoginController;
import ma.dental_ops.ui.langue.Traducteur;

import javax.swing.SwingUtilities;

public class App {

    public static void main(String[] args) {
        ThemeConfig.appliquer();
        Traducteur.installer();
        Traducteur.appliquer(Traducteur.dernierePoste());
        SwingUtilities.invokeLater(() -> {
            // Tous les composants viennent du contexte IoC (application.properties externe).
            ApplicationContext.getInstance().getBean(LoginController.class).start();
        });
    }
}
