package ma.dental_ops.ui.langue;

import javax.swing.AbstractButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JTabbedPane;
import javax.swing.JTextArea;
import javax.swing.JToolTip;
import javax.swing.SwingUtilities;
import javax.swing.border.Border;
import javax.swing.border.CompoundBorder;
import javax.swing.border.TitledBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.AWTEvent;
import java.awt.Component;
import java.awt.Dialog;
import java.awt.Frame;
import java.awt.Toolkit;
import java.awt.Window;
import java.awt.event.ContainerEvent;
import java.beans.PropertyChangeListener;
import java.util.Arrays;
import java.util.Set;
import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;

/**
 * Affiche l'application dans la langue choisie. Les écrans restent écrits en français :
 * chaque libellé, bouton, titre, onglet, info-bulle ou cellule est traduit quand il est ajouté
 * à une fenêtre, puis chaque fois que son texte change. En français, rien n'est modifié.
 * <p>
 * Les champs de saisie ne sont jamais traduits, et les documents imprimés restent en français.
 * Un composant qui dessine lui-même son texte appelle {@link #t(String)}.
 */
public final class Traducteur {

    private static final String PLACEHOLDER = "JTextField.placeholderText";
    private static final Set<String> PROPRIETES = Set.of("text", "title", "tiptext", "indexForTitle", "border",
            JComponent.TOOL_TIP_TEXT_KEY, PLACEHOLDER);
    private static final String CLE_POSTE = "langue";

    private static final PropertyChangeListener CHANGEMENT = e -> {
        if (e.getPropertyName() != null && PROPRIETES.contains(e.getPropertyName())) {
            traduire((Component) e.getSource());
        }
    };

    private static boolean installe;
    private static volatile Langue langue = Langue.FRANCAIS;
    private static volatile Dictionnaire dictionnaire;

    private Traducteur() {
    }

    /** À appeler une fois au démarrage, avant de créer les fenêtres. */
    public static synchronized void installer() {
        if (!installe) {
            Toolkit.getDefaultToolkit().addAWTEventListener(Traducteur::surAjout, AWTEvent.CONTAINER_EVENT_MASK);
            installe = true;
        }
    }

    public static Langue langue() {
        return langue;
    }

    /** Change la langue des prochaines fenêtres ; une fenêtre déjà ouverte doit être recréée. */
    public static void appliquer(Langue nouvelle) {
        dictionnaire = nouvelle.fichier() == null ? null : Dictionnaire.charger(nouvelle.fichier());
        langue = nouvelle;
        JComponent.setDefaultLocale(nouvelle.locale());
    }

    /** Dernière langue utilisée sur ce poste : c'est celle de l'écran de connexion. */
    public static Langue dernierePoste() {
        try {
            return Langue.depuis(noeudPoste().get(CLE_POSTE, null));
        } catch (RuntimeException e) {
            return Langue.FRANCAIS;
        }
    }

    /** Retient la langue pour le prochain écran de connexion ; sans effet si l'écriture échoue. */
    public static void retenirPoste(Langue choisie) {
        try {
            Preferences p = noeudPoste();
            p.put(CLE_POSTE, choisie.name());
            p.flush();
        } catch (RuntimeException | BackingStoreException e) {
            System.err.println("Langue du poste non enregistrée : " + e.getMessage());
        }
    }

    /** Traduit un texte dans la langue choisie ; rend le texte tel quel s'il n'a pas de traduction. */
    public static String t(String texte) {
        Dictionnaire d = dictionnaire;
        return d == null ? texte : d.traduire(texte);
    }

    private static Preferences noeudPoste() {
        return Preferences.userRoot().node("dentalsoft");
    }

    private static void surAjout(AWTEvent evenement) {
        if (dictionnaire == null || evenement.getID() != ContainerEvent.COMPONENT_ADDED) {
            return;
        }
        ContainerEvent ajout = (ContainerEvent) evenement;
        if (ajout.getContainer() instanceof Window || ajout.getContainer() instanceof JTabbedPane) {
            suivre(ajout.getContainer());
        }
        suivre(ajout.getChild());
    }

    private static void suivre(Component c) {
        if (c instanceof JComponent || c instanceof Frame || c instanceof Dialog) {
            if (!Arrays.asList(c.getPropertyChangeListeners()).contains(CHANGEMENT)) {
                c.addPropertyChangeListener(CHANGEMENT);
                if (c instanceof JTextArea zone && sertDeLibelle(zone)) {
                    zone.getDocument().addDocumentListener(new SuiviTexte(zone));
                }
            }
            traduire(c);
        }
    }

    /** Un texte déjà traduit n'est pas dans le dictionnaire : le second passage ne change rien. */
    private static void traduire(Component c) {
        switch (c) {
            case Frame f -> {
                if (change(f.getTitle())) {
                    f.setTitle(t(f.getTitle()));
                }
            }
            case Dialog d -> {
                if (change(d.getTitle())) {
                    d.setTitle(t(d.getTitle()));
                }
            }
            case JComponent composant -> traduireComposant(composant);
            default -> {
            }
        }
    }

    private static void traduireComposant(JComponent c) {
        if (c instanceof JLabel label && change(label.getText())) {
            label.setText(t(label.getText()));
        } else if (c instanceof AbstractButton bouton && change(bouton.getText())) {
            bouton.setText(t(bouton.getText()));
        } else if (c instanceof JToolTip bulle && change(bulle.getTipText())) {
            bulle.setTipText(t(bulle.getTipText()));
        } else if (c instanceof JTextArea zone && sertDeLibelle(zone) && change(zone.getText())) {
            zone.setText(t(zone.getText()));
        } else if (c instanceof JTabbedPane onglets) {
            for (int i = 0; i < onglets.getTabCount(); i++) {
                if (change(onglets.getTitleAt(i))) {
                    onglets.setTitleAt(i, t(onglets.getTitleAt(i)));
                }
            }
        }
        if (c.getClientProperty(JComponent.TOOL_TIP_TEXT_KEY) instanceof String bulle && change(bulle)) {
            c.setToolTipText(t(bulle));
        }
        if (c.getClientProperty(PLACEHOLDER) instanceof String indication && change(indication)) {
            c.putClientProperty(PLACEHOLDER, t(indication));
        }
        traduireBordure(c.getBorder());
    }

    private static void traduireBordure(Border bordure) {
        if (bordure instanceof TitledBorder titre && change(titre.getTitle())) {
            titre.setTitle(t(titre.getTitle()));
        } else if (bordure instanceof CompoundBorder double_) {
            traduireBordure(double_.getOutsideBorder());
            traduireBordure(double_.getInsideBorder());
        }
    }

    /** Texte sur plusieurs lignes affiché dans une zone où l'on ne peut ni écrire ni cliquer. */
    private static boolean sertDeLibelle(JTextArea zone) {
        return !zone.isEditable() && !zone.isFocusable();
    }

    /** Une zone de texte ne signale pas son changement comme un libellé : on écoute son contenu. */
    private record SuiviTexte(JTextArea zone) implements DocumentListener {
        @Override
        public void insertUpdate(DocumentEvent e) {
            // Le contenu ne peut pas être modifié pendant l'événement
            SwingUtilities.invokeLater(() -> traduire(zone));
        }

        @Override
        public void removeUpdate(DocumentEvent e) {
            // Rien à traduire dans un texte vidé
        }

        @Override
        public void changedUpdate(DocumentEvent e) {
            // Mise en forme seulement
        }
    }

    private static boolean change(String texte) {
        return texte != null && !texte.equals(t(texte));
    }
}
