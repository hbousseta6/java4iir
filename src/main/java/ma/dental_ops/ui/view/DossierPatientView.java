package ma.dental_ops.ui.view;

import ma.dental_ops.dto.DossierCompletDTO;
import ma.dental_ops.dto.PatientSecretariatDTO;
import ma.dental_ops.dto.ResponseDTO;
import ma.dental_ops.ui.controller.PatientController;
import ma.dental_ops.ui.view.charte.CartePanel;
import ma.dental_ops.ui.view.charte.Charte;
import ma.dental_ops.ui.view.charte.IconeCharte;
import ma.dental_ops.ui.view.charte.Marque;

import javax.swing.*;
import javax.swing.border.Border;
import java.awt.*;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Page d'un patient : tout ce qui le concerne, en onglets (informations, antécédents, consultations,
 * ordonnances, certificats, situation financière). Le menu principal ajoute les onglets selon les droits
 * du rôle ; chaque onglet reprend un écran existant, créé seulement à sa première ouverture.
 */
public class DossierPatientView extends JFrame {

    static final String CONSULTATIONS = "Consultations";
    private static final DateTimeFormatter FORMAT_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final PatientController controller;
    private final PatientSecretariatDTO patient;
    private final Runnable recharger;
    private final JTabbedPane onglets = ElementsVue.onglets();
    /** Action à lancer quand l'onglet de même rang s'affiche. */
    private final List<Runnable> affichages = new ArrayList<>();
    /** Fenêtres cachées dont les onglets reprennent le contenu : parents de leurs boîtes de dialogue. */
    private final List<Window> ecrans = new ArrayList<>();

    /**
     * @param dossier   null si le rôle n'a pas accès au dossier médical
     * @param retour    revient à la liste des patients
     * @param recharger rouvre la page après une modification de la fiche
     */
    public DossierPatientView(PatientController controller, PatientSecretariatDTO patient, DossierCompletDTO dossier,
                              Runnable retour, Runnable recharger) {
        this.controller = controller;
        this.patient = patient;
        this.recharger = recharger;
        setTitle("DentalSoft - Dossier patient");
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        JButton btnRetour = Charte.boutonSecondaire("Retour aux patients", IconeCharte.Type.CHEVRON_GAUCHE);
        btnRetour.addActionListener(e -> retour.run());
        JPanel zone = ElementsVue.zoneTravail(Charte.enTete(IconeCharte.Type.UTILISATEUR,
                patient.getPrenom() + " " + patient.getNom(), sousTitre(dossier), btnRetour));
        onglets.addTab("Informations", informations(dossier));
        affichages.add(() -> { });
        onglets.addChangeListener(e -> affichages.get(onglets.getSelectedIndex()).run());
        zone.add(onglets, BorderLayout.CENTER);
        setContentPane(zone);
        Charte.tailleInitiale(this, 1140, 800);
    }

    /** Marges communes aux écrans affichés dans un onglet. */
    static Border margeOnglet() {
        return BorderFactory.createEmptyBorder(14, 0, 0, 0);
    }

    /** Contenu plus haut que l'onglet : défilement vertical, à la largeur de la page. */
    static JScrollPane defilant(JComponent contenu) {
        JPanel page = new PageDefilante();
        page.add(contenu, BorderLayout.CENTER);
        JScrollPane defilement = Charte.defilement(page);
        defilement.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        defilement.getViewport().setBackground(Charte.FOND);
        return defilement;
    }

    /**
     * Ajoute un écran existant (fenêtre jamais affichée) comme onglet.
     *
     * @param fabrique  crée l'écran à la première ouverture de l'onglet
     * @param affichage relit les données à chaque ouverture de l'onglet, ou null
     */
    <T extends Window & RootPaneContainer> void ajouterOnglet(String titre, Supplier<T> fabrique,
                                                              Consumer<T> affichage) {
        JPanel page = new JPanel(new BorderLayout());
        page.setOpaque(false);
        List<T> cree = new ArrayList<>(1);
        affichages.add(() -> {
            if (cree.isEmpty()) {
                T ecran;
                try {
                    ecran = fabrique.get();
                } catch (RuntimeException e) {
                    JOptionPane.showMessageDialog(this, "Impossible d'ouvrir « " + titre + " » : " + e.getMessage(),
                            Marque.NOM, JOptionPane.ERROR_MESSAGE);
                    return;
                }
                ecran.setIconImages(Marque.iconesFenetre());
                Container contenu = ecran.getContentPane();
                ecran.setContentPane(new JPanel());
                page.add(contenu, BorderLayout.CENTER);
                page.revalidate();
                cree.add(ecran);
                ecrans.add(ecran);
            }
            if (affichage != null) {
                affichage.accept(cree.get(0));
            }
        });
        onglets.addTab(titre, page);
    }

    void selectionner(String titre) {
        int i = onglets.indexOfTab(titre);
        if (i >= 0) {
            onglets.setSelectedIndex(i);
        }
    }

    @Override
    public void dispose() {
        ecrans.forEach(Window::dispose);
        ecrans.clear();
        super.dispose();
    }

    private static String sousTitre(DossierCompletDTO dossier) {
        return dossier == null ? "Fiche du patient" : "Dossier n° " + dossier.dossier().getDossierId();
    }

    // ----- onglet « Informations » -----

    private JComponent informations(DossierCompletDTO dossier) {
        CartePanel carte = Charte.carte(24);
        carte.setLayout(new BorderLayout(0, 18));
        JPanel champs = new JPanel(new GridBagLayout());
        champs.setOpaque(false);
        int n = 0;
        ajouter(champs, n++, "Nom", patient.getNom());
        ajouter(champs, n++, "Prénom", patient.getPrenom());
        ajouter(champs, n++, "Date de naissance",
                patient.getDateNaissance() == null ? null : patient.getDateNaissance().format(FORMAT_DATE));
        ajouter(champs, n++, "Téléphone", patient.getTelephone());
        ajouter(champs, n++, "Email", patient.getEmail());
        ajouter(champs, n++, "État", patient.isArchive() ? "Archivé" : "Actif");
        if (dossier != null) {
            var creation = dossier.dossier().getDateCreationDossier();
            ajouter(champs, n++, "Dossier créé le", creation == null ? null : creation.format(FORMAT_DATE));
            ajouter(champs, n, "Médecin référent", dossier.medecinReferent());
        }
        carte.add(champs, BorderLayout.CENTER);
        if (!patient.isArchive()) {
            JButton modifier = Charte.boutonSecondaire("Modifier", IconeCharte.Type.CRAYON);
            modifier.addActionListener(e -> modifier());
            carte.add(ElementsVue.barreBoutons(modifier), BorderLayout.SOUTH);
        }
        JPanel page = new JPanel(new BorderLayout());
        page.setOpaque(false);
        page.setBorder(margeOnglet());
        page.add(carte, BorderLayout.NORTH);
        return page;
    }

    /** Deux informations par ligne. */
    private static void ajouter(JPanel champs, int rang, String libelle, String valeur) {
        JLabel v = new JLabel(valeur == null || valeur.isBlank() ? "-" : valeur);
        v.setFont(Charte.TEXTE_GRAS);
        v.setForeground(Charte.TEXTE);
        JPanel bloc = new JPanel(new GridLayout(2, 1, 0, 2));
        bloc.setOpaque(false);
        bloc.add(Charte.libelle(libelle));
        bloc.add(v);
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = rang % 2;
        c.gridy = rang / 2;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(8, 0, 8, 24);
        bloc.setPreferredSize(new Dimension(200, bloc.getPreferredSize().height));
        champs.add(bloc, c);
    }

    private void modifier() {
        PatientFormDialog dialogue = new PatientFormDialog(this, patient);
        dialogue.setVisible(true);
        if (!dialogue.estValide()) {
            return;
        }
        var demande = dialogue.getDemande();
        new AppelService(this).ecrire(() -> controller.modifier(demande), (ResponseDTO<PatientSecretariatDTO> r) -> {
            JOptionPane.showMessageDialog(this, r.message(), r.succes() ? "Succès" : "Échec",
                    r.succes() ? JOptionPane.INFORMATION_MESSAGE : JOptionPane.ERROR_MESSAGE);
            if (r.succes()) {
                recharger.run();
            }
        });
    }

    private static final class PageDefilante extends JPanel implements Scrollable {
        PageDefilante() {
            super(new BorderLayout());
            setBackground(Charte.FOND);
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle visible, int orientation, int direction) {
            return 16;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visible, int orientation, int direction) {
            return Math.max(16, visible.height - 32);
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return getParent() != null && getParent().getHeight() > getPreferredSize().height;
        }
    }
}
