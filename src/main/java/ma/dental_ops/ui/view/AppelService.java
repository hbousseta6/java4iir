package ma.dental_ops.ui.view;

import ma.dental_ops.service.shared.exception.BaseIndisponibleException;

import javax.swing.JOptionPane;
import javax.swing.SwingWorker;
import java.awt.Component;
import java.awt.Cursor;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

/**
 * Appelle un service en arrière-plan (SwingWorker) : la fenêtre ne se fige pas si la base est lente.
 * Si la base est arrêtée, propose « Réessayer » et relance le même appel : la saisie n'est pas perdue.
 */
final class AppelService {

    private final Component ecran;
    private int enCours;

    AppelService(Component ecran) {
        this.ecran = ecran;
    }

    /** Pour une lecture : plusieurs peuvent se suivre. */
    <T> void lire(Callable<T> appel, Consumer<T> resultat) {
        executer(appel, resultat);
    }

    /** Pour une écriture : ignorée si un appel est déjà en cours (pas de double clic). */
    <T> void ecrire(Callable<T> appel, Consumer<T> resultat) {
        if (enCours == 0) {
            executer(appel, resultat);
        }
    }

    private <T> void executer(Callable<T> appel, Consumer<T> resultat) {
        enCours++;
        ecran.setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws Exception {
                return appel.call();
            }

            @Override
            protected void done() {
                if (--enCours == 0) {
                    ecran.setCursor(Cursor.getDefaultCursor());
                }
                T valeur;
                try {
                    valeur = get();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                } catch (ExecutionException e) {
                    signaler(e.getCause(), () -> executer(appel, resultat));
                    return;
                }
                resultat.accept(valeur);
            }
        }.execute();
    }

    private void signaler(Throwable erreur, Runnable reessayer) {
        if (BaseIndisponibleException.estPanne(erreur)) {
            Object[] choix = {"Réessayer", "Fermer"};
            int reponse = JOptionPane.showOptionDialog(ecran, BaseIndisponibleException.MESSAGE,
                    "Base indisponible", JOptionPane.DEFAULT_OPTION, JOptionPane.ERROR_MESSAGE,
                    null, choix, choix[0]);
            if (reponse == 0) {
                reessayer.run();
            }
            return;
        }
        JOptionPane.showMessageDialog(ecran, erreur.getMessage(), "Erreur", JOptionPane.ERROR_MESSAGE);
    }
}
