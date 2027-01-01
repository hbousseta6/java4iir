package ma.dental_ops.ui.view;

import ma.dental_ops.common.enums.Droit;
import ma.dental_ops.common.enums.StatutFacture;
import ma.dental_ops.common.security.Session;
import ma.dental_ops.domain.Facture;
import ma.dental_ops.domain.LigneFacture;
import ma.dental_ops.dto.ConsultationFacturable;
import ma.dental_ops.dto.cabinet.CabinetDto;
import ma.dental_ops.ui.controller.FactureController;
import ma.dental_ops.ui.view.charte.Marque;
import ma.dental_ops.ui.view.component.RoundedButton;
import ma.dental_ops.ui.view.component.RoundedPanel;
import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.awt.print.PageFormat;
import java.awt.print.PrinterJob;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Écran E-06 : facture issue des interventions, total en lecture seule. */
public final class FactureView extends JFrame {
    private static final Color SOFT_TEAL = new Color(234, 246, 246);
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private final FactureController controller;
    private final Supplier<CabinetDto> cabinet;
    private final JComboBox<ConsultationFacturable> consultations = new JComboBox<>();
    private final JComboBox<Facture> factures = new JComboBox<>();
    private final JLabel numero = texte("Aucune facture sélectionnée", Theme.FONT_TITLE.deriveFont(23f), Theme.TEAL_DARK);
    private final JLabel patient = texte("—", Theme.FONT_LABEL.deriveFont(Font.BOLD), Theme.TEXT_LABEL);
    private final JLabel statut = texte("Aucune sélection", Theme.FONT_CHECK.deriveFont(Font.BOLD), Theme.TEXT_MUTED);
    private final JLabel date = texte("—", Theme.FONT_LABEL, Theme.TEXT_LABEL);
    private final JLabel consultation = texte("—", Theme.FONT_LABEL, Theme.TEXT_LABEL);
    private final JLabel total = texte("0,00 MAD", Theme.FONT_TITLE.deriveFont(29f), Theme.TEAL_DARK);
    private final JTextArea motif = new JTextArea();
    private final JLabel information = texte("Chargement des factures…", Theme.FONT_CHECK, Theme.TEXT_MUTED);
    private final JLabel nombreLignes = texte("Aucune intervention", Theme.FONT_CHECK, Theme.TEXT_MUTED);
    private final JPanel lignes = new JPanel(new CardLayout());
    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"Intervention", "Quantité", "Prix unitaire (MAD)", "Montant (MAD)"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JButton actualiser = bouton("Actualiser", false);
    private final JButton generer = bouton("Générer la facture", true);
    private final JButton valider = bouton("Valider la facture", true);
    private final JButton annuler = bouton("Annuler", false);
    private final JButton previsualiser = bouton("Prévisualiser", false);
    private final JButton imprimer = bouton("Imprimer", false);
    private JPanel entete;
    private Facture courante;
    private boolean busy;
    private boolean remplissage;

    public FactureView(FactureController controller) {
        this(controller, () -> null);
    }

    /** @param cabinet coordonnées imprimées en tête de la facture, relues à chaque impression */
    public FactureView(FactureController controller, Supplier<CabinetDto> cabinet) {
        Session.getInstance().exiger(Droit.CONSULTER_FINANCES);
        this.controller = Objects.requireNonNull(controller);
        this.cabinet = Objects.requireNonNull(cabinet);
        setTitle("DentalSoft — Facturation");
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setMinimumSize(new Dimension(1000, 740));
        setSize(1180, 860);
        setLocationRelativeTo(null);
        construireInterface();
        actualiser.addActionListener(e -> charger(courante == null ? null : courante.id()));
        generer.addActionListener(e -> {
            ConsultationFacturable c = (ConsultationFacturable) consultations.getSelectedItem();
            if (c != null) executer(() -> controller.generer(c.id()), f -> charger(f.id()));
        });
        factures.addActionListener(e -> {
            if (!busy && !remplissage && factures.getSelectedItem() instanceof Facture f) {
                executer(() -> controller.consulter(f.id()), this::afficher);
            }
        });
        valider.addActionListener(e -> {
            if (courante == null) return;
            Long id = courante.id();
            executer(() -> controller.valider(id), f -> charger(f.id()));
        });
        annuler.addActionListener(e -> {
            if (courante == null) return;
            String raison = JOptionPane.showInputDialog(this, "Motif d'annulation (obligatoire)");
            if (raison != null) {
                Long id = courante.id();
                executer(() -> controller.annuler(id, raison), f -> charger(f.id()));
            }
        });
        previsualiser.addActionListener(e -> document(false));
        imprimer.addActionListener(e -> document(true));
        consultations.addActionListener(e -> { if (!remplissage) activer(); });
        charger(null);
    }

    /** Contenu affiché en onglet de « Factures et caisse » : sans son en-tête, l'écran a déjà le sien. */
    Container contenuOnglet() {
        Container contenu = getContentPane();
        setContentPane(new JPanel());
        entete.setVisible(false);
        return contenu;
    }

    /** Relit les factures en gardant celle affichée (elle a pu être payée à la caisse). */
    void recharger() {
        if (!busy) charger(courante == null ? null : courante.id());
    }

    private void construireInterface() {
        FacturationBackground fond = new FacturationBackground();
        fond.setLayout(new BorderLayout(0, 14));
        fond.setBorder(BorderFactory.createEmptyBorder(22, 28, 20, 28));
        JScrollPane page = new JScrollPane(fond,
                ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED, ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        page.setBorder(BorderFactory.createEmptyBorder());
        page.getVerticalScrollBar().setUnitIncrement(20);
        LoginBackgroundPanel cadre = new LoginBackgroundPanel();
        cadre.setLayout(new BorderLayout());
        cadre.add(page, BorderLayout.CENTER);
        setContentPane(cadre);

        JPanel haut = transparent(new BorderLayout(0, 15));
        entete = transparent(new BorderLayout(18, 0));
        JLabel logo = new JLabel(Marque.symbole(40, false));
        JPanel titre = transparent(new GridLayout(0, 1, 0, 3));
        titre.add(texte("Facturation", Theme.FONT_TITLE, Theme.TEAL_DARK));
        titre.add(texte("Gérez les factures de vos consultations", Theme.FONT_SUBTITLE, Theme.TEXT_MUTED));
        entete.add(logo, BorderLayout.WEST);
        entete.add(titre, BorderLayout.CENTER);
        JLabel role = texte(Session.getInstance().peut(Droit.GERER_FINANCES)
                ? "Secrétariat" : "Médecin · lecture seule", Theme.FONT_CHECK.deriveFont(Font.BOLD), Theme.TEAL_DARK);
        role.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        entete.add(role, BorderLayout.EAST);
        haut.add(entete, BorderLayout.NORTH);

        JPanel choix = carte(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(5, 0, 5, 12);
        c.fill = GridBagConstraints.HORIZONTAL;
        c.anchor = GridBagConstraints.WEST;
        c.gridx = 0; c.gridy = 0;
        choix.add(texte("Consultation validée", Theme.FONT_LABEL.deriveFont(Font.BOLD), Theme.TEXT_LABEL), c);
        c.gridx = 1; c.weightx = 1;
        styliserChoix(consultations);
        consultations.setRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean selected, boolean focus) {
                Object libelle = value instanceof ConsultationFacturable consultation
                        ? consultation.patient() + " · Consultation n° " + consultation.id() + " · " + DATE.format(consultation.date())
                        : "Aucune consultation validée disponible";
                return super.getListCellRendererComponent(list, libelle, index, selected, focus);
            }
        });
        choix.add(consultations, c);
        c.gridx = 2; c.weightx = 0; c.insets = new Insets(5, 0, 5, 0);
        choix.add(generer, c);
        c.gridx = 0; c.gridy = 1; c.insets = new Insets(5, 0, 5, 12);
        choix.add(texte("Facture enregistrée", Theme.FONT_LABEL.deriveFont(Font.BOLD), Theme.TEXT_LABEL), c);
        c.gridx = 1; c.weightx = 1;
        styliserChoix(factures);
        factures.setRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean selected, boolean focus) {
                Object libelle = value instanceof Facture facture
                        ? facture.numero() + " · " + facture.patientNom() + " · " + libelleStatut(facture.statut())
                        : "Aucune facture enregistrée";
                return super.getListCellRendererComponent(list, libelle, index, selected, focus);
            }
        });
        choix.add(factures, c);
        c.gridx = 2; c.weightx = 0; c.insets = new Insets(5, 0, 5, 0);
        choix.add(actualiser, c);
        haut.add(choix, BorderLayout.CENTER);
        fond.add(haut, BorderLayout.NORTH);

        JPanel facture = carte(new BorderLayout(0, 14));
        JPanel identite = transparent(new BorderLayout(0, 16));
        JPanel reference = transparent(new BorderLayout(12, 0));
        reference.add(numero, BorderLayout.WEST);
        statut.setOpaque(true);
        statut.setBorder(BorderFactory.createEmptyBorder(7, 13, 7, 13));
        reference.add(statut, BorderLayout.EAST);
        identite.add(reference, BorderLayout.NORTH);
        JPanel metadonnees = transparent(new GridLayout(1, 3, 20, 0));
        metadonnees.add(champ("PATIENT", patient));
        metadonnees.add(champ("CONSULTATION", consultation));
        metadonnees.add(champ("DATE DE FACTURATION", date));
        identite.add(metadonnees, BorderLayout.CENTER);
        facture.add(identite, BorderLayout.NORTH);

        JPanel detail = transparent(new BorderLayout(0, 8));
        JPanel titreLignes = transparent(new BorderLayout());
        titreLignes.add(texte("Détail des interventions", Theme.FONT_LABEL.deriveFont(Font.BOLD), Theme.TEAL_DARK), BorderLayout.WEST);
        titreLignes.add(nombreLignes, BorderLayout.EAST);
        detail.add(titreLignes, BorderLayout.NORTH);
        JTable table = creerTable();
        JScrollPane defilement = new JScrollPane(table);
        defilement.setBorder(BorderFactory.createLineBorder(Theme.SEPARATOR));
        defilement.getViewport().setBackground(Color.WHITE);
        lignes.setOpaque(false);
        lignes.add(defilement, "table");
        JPanel vide = transparent(new GridBagLayout());
        JPanel message = transparent(new GridLayout(0, 1, 0, 8));
        JLabel invitation = texte("Votre facture apparaîtra ici", Theme.FONT_SUBTITLE.deriveFont(Font.BOLD), Theme.TEAL_DARK);
        invitation.setHorizontalAlignment(SwingConstants.CENTER);
        JLabel explication = texte("Choisissez une facture ou générez-en une depuis une consultation validée.", Theme.FONT_CHECK, Theme.TEXT_MUTED);
        explication.setHorizontalAlignment(SwingConstants.CENTER);
        message.add(invitation); message.add(explication); vide.add(message);
        lignes.add(vide, "vide");
        ((CardLayout) lignes.getLayout()).show(lignes, "vide");
        detail.add(lignes, BorderLayout.CENTER);
        facture.add(detail, BorderLayout.CENTER);

        JPanel resume = transparent(new BorderLayout(20, 0));
        ((javax.swing.text.DefaultCaret) motif.getCaret()).setUpdatePolicy(javax.swing.text.DefaultCaret.NEVER_UPDATE); // la page reste en haut
        motif.setEditable(false); motif.setFocusable(false);
        motif.setOpaque(false); motif.setLineWrap(true); motif.setWrapStyleWord(true);
        motif.setFont(Theme.FONT_CHECK); motif.setForeground(Theme.TEXT_MUTED);
        motif.setBorder(BorderFactory.createEmptyBorder(12, 0, 0, 0));
        resume.add(motif, BorderLayout.CENTER);
        JPanel montant = new RoundedPanel(16, SOFT_TEAL);
        montant.setLayout(new BorderLayout(20, 3));
        montant.setBorder(BorderFactory.createEmptyBorder(12, 18, 18, 22));
        montant.add(texte("TOTAL À FACTURER", Theme.FONT_CHECK.deriveFont(Font.BOLD), Theme.TEAL_ACCENT), BorderLayout.NORTH);
        total.setHorizontalAlignment(SwingConstants.RIGHT);
        montant.add(total, BorderLayout.CENTER);
        resume.add(montant, BorderLayout.EAST);
        facture.add(resume, BorderLayout.SOUTH);
        fond.add(facture, BorderLayout.CENTER);

        JPanel bas = transparent(new BorderLayout(0, 9));
        JPanel actions = transparent(new BorderLayout());
        JPanel documents = transparent(new FlowLayout(FlowLayout.LEFT, 8, 0));
        documents.add(previsualiser); documents.add(imprimer);
        JPanel gestion = transparent(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        annuler.setForeground(Theme.ERROR);
        gestion.add(annuler); gestion.add(valider);
        actions.add(documents, BorderLayout.WEST); actions.add(gestion, BorderLayout.EAST);
        bas.add(actions, BorderLayout.CENTER);
        bas.add(information, BorderLayout.SOUTH);
        bas.setBorder(BorderFactory.createEmptyBorder(10, 28, 16, 28));
        cadre.add(bas, BorderLayout.SOUTH);
        afficher(null);
    }

    private JTable creerTable() {
        JTable table = new JTable(model);
        table.setFont(Theme.FONT_FIELD);
        table.setRowHeight(42);
        table.setFillsViewportHeight(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setShowVerticalLines(false);
        table.setGridColor(Theme.SEPARATOR);
        table.setSelectionBackground(Theme.BG_TOP);
        table.setSelectionForeground(Theme.TEAL_DARK);
        table.getTableHeader().setReorderingAllowed(false);
        table.getTableHeader().setPreferredSize(new Dimension(0, 40));
        DefaultTableCellRenderer header = new DefaultTableCellRenderer();
        header.setBackground(SOFT_TEAL); header.setForeground(Theme.TEAL_DARK);
        header.setFont(Theme.FONT_CHECK.deriveFont(Font.BOLD));
        header.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
        table.getTableHeader().setDefaultRenderer(header);
        DefaultTableCellRenderer cell = new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable t, Object value, boolean selected, boolean focus, int row, int column) {
                super.getTableCellRendererComponent(t, value, selected, focus, row, column);
                setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
                setHorizontalAlignment(column == 0 ? SwingConstants.LEFT : SwingConstants.RIGHT);
                if (!selected) { setBackground(row % 2 == 0 ? Color.WHITE : new Color(247, 251, 252)); setForeground(Theme.TEXT_LABEL); }
                return this;
            }
        };
        table.setDefaultRenderer(Object.class, cell);
        table.getColumnModel().getColumn(0).setPreferredWidth(430);
        table.getColumnModel().getColumn(1).setPreferredWidth(85);
        table.getColumnModel().getColumn(2).setPreferredWidth(190);
        table.getColumnModel().getColumn(3).setPreferredWidth(190);
        return table;
    }

    /** Conserve un tableau lisible ; les petites fenêtres peuvent faire défiler la page. */
    private static final class FacturationBackground extends LoginBackgroundPanel implements Scrollable {
        @Override public Dimension getPreferredSize() { return new Dimension(1100, 740); }
        @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        @Override public int getScrollableUnitIncrement(Rectangle visible, int orientation, int direction) { return 20; }
        @Override public int getScrollableBlockIncrement(Rectangle visible, int orientation, int direction) {
            return Math.max(20, visible.height - 40);
        }
        @Override public boolean getScrollableTracksViewportWidth() { return true; }
        @Override public boolean getScrollableTracksViewportHeight() {
            return getParent() != null && getParent().getHeight() >= getPreferredSize().height;
        }
    }

    private static JPanel transparent(LayoutManager layout) {
        JPanel panel = new JPanel(layout); panel.setOpaque(false); return panel;
    }

    private static JPanel carte(LayoutManager layout) {
        JPanel panel = new RoundedPanel(22, Theme.CARD_BG);
        panel.setLayout(layout);
        panel.setBorder(BorderFactory.createEmptyBorder(18, 22, 26, 26));
        return panel;
    }

    private static JPanel champ(String titre, JLabel valeur) {
        JPanel panel = transparent(new GridLayout(0, 1, 0, 5));
        panel.add(texte(titre, Theme.FONT_FOOTER, Theme.TEXT_MUTED)); panel.add(valeur);
        return panel;
    }

    private static JLabel texte(String texte, Font police, Color couleur) {
        JLabel label = new JLabel(texte); label.setFont(police); label.setForeground(couleur); return label;
    }

    private static JButton bouton(String titre, boolean principal) {
        RoundedButton bouton = new RoundedButton(titre, 13) {
            @Override protected void paintComponent(Graphics g) {
                if (isEnabled()) { super.paintComponent(g); return; }
                Graphics2D copie = (Graphics2D) g.create();
                copie.setComposite(AlphaComposite.SrcOver.derive(0.42f));
                super.paintComponent(copie); copie.dispose();
            }
        };
        bouton.setFont(Theme.FONT_LABEL.deriveFont(Font.BOLD, 14f));
        bouton.setBorder(BorderFactory.createEmptyBorder(10, 17, 10, 17));
        if (principal) {
            bouton.setBackground(Theme.LOGIN_BUTTON); bouton.setHoverBackground(Theme.LOGIN_BUTTON_HOVER);
        } else {
            bouton.setBackground(SOFT_TEAL); bouton.setHoverBackground(Theme.BG_TOP); bouton.setForeground(Theme.TEAL_DARK);
        }
        return bouton;
    }

    private static void styliserChoix(JComboBox<?> choix) {
        choix.setFont(Theme.FONT_FIELD);
        choix.setBackground(Color.WHITE); choix.setForeground(Theme.TEXT_LABEL);
        choix.setPreferredSize(new Dimension(350, 39));
        choix.setMinimumSize(new Dimension(150, 39));
        choix.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
    }

    private static String libelleStatut(StatutFacture statut) {
        return switch (statut) {
            case EN_ATTENTE -> "En attente";
            case VALIDEE -> "Validée";
            case PAYEE -> "Payée";
            case ANNULEE -> "Annulée";
        };
    }

    private record Donnees(List<Facture> factures, List<ConsultationFacturable> consultations) { }

    private void charger(Long selectionId) {
        executer(() -> new Donnees(controller.lister(), controller.consultationsValidees()), donnees -> {
            remplissage = true;
            try {
                factures.removeAllItems();
                consultations.removeAllItems();
                donnees.factures().forEach(factures::addItem);
                donnees.consultations().forEach(consultations::addItem);
                consultations.setToolTipText(donnees.consultations().isEmpty()
                        ? "Le médecin doit d'abord valider une consultation."
                        : "Choisissez la consultation et son patient.");
                Facture selection = donnees.factures().stream().filter(f -> f.id().equals(selectionId))
                        .findFirst().orElse(donnees.factures().isEmpty() ? null : donnees.factures().get(0));
                factures.setSelectedItem(selection);
                afficher(selection);
            } finally { remplissage = false; }
        });
    }

    private void afficher(Facture f) {
        courante = f;
        model.setRowCount(0);
        numero.setText(f == null ? "Aucune facture sélectionnée" : f.numero());
        patient.setText(f == null ? "—" : f.patientNom());
        patient.setToolTipText(f == null ? null : f.patientNom());
        date.setText(f == null ? "—" : DATE.format(f.date()));
        consultation.setText(f == null ? "—" : "Consultation n° " + f.consultationId());
        statut.setText(f == null ? "Aucune sélection" : libelleStatut(f.statut()));
        statut.setBackground(f == null ? SOFT_TEAL : switch (f.statut()) {
            case EN_ATTENTE -> new Color(255, 243, 220);
            case VALIDEE, PAYEE -> new Color(222, 243, 233);
            case ANNULEE -> new Color(252, 231, 228);
        });
        statut.setForeground(f == null ? Theme.TEXT_MUTED : switch (f.statut()) {
            case EN_ATTENTE -> new Color(147, 94, 20);
            case VALIDEE, PAYEE -> Theme.TEAL_ACCENT;
            case ANNULEE -> Theme.ERROR;
        });
        total.setText(f == null ? "0,00 MAD" : FactureDocument.montant(f.total()));
        motif.setForeground(f != null && f.motifAnnulation() != null ? Theme.ERROR : Theme.TEXT_MUTED);
        motif.setText(f == null ? "Les interventions et leurs prix sont repris automatiquement."
                : f.motifAnnulation() != null ? "Motif d’annulation : " + f.motifAnnulation()
                : f.statut() == StatutFacture.EN_ATTENTE
                    ? "Vérifiez les lignes avant de valider la facture."
                    : "Les prix et le total de cette facture sont figés.");
        if (f != null) {
            for (LigneFacture ligne : f.lignes()) {
                model.addRow(new Object[]{ligne.designation(), ligne.quantite(),
                        FactureDocument.montant(ligne.prixUnitaire()), FactureDocument.montant(ligne.montant())});
            }
        }
        nombreLignes.setText(model.getRowCount() + (model.getRowCount() == 1 ? " intervention" : " interventions"));
        ((CardLayout) lignes.getLayout()).show(lignes, f == null ? "vide" : "table");
    }

    private void document(boolean impression) {
        if (courante == null) return;
        Long id = courante.id();
        executer(() -> new FactureDocument(controller.consulter(id), cabinet.get()), document -> {
            afficher(document.facture());
            if (impression) imprimer(document);
            else previsualiser(document);
        });
    }

    private void previsualiser(FactureDocument document) {
        PageFormat format = FactureDocument.formatA4();
        JPanel pages = new JPanel();
        pages.setLayout(new BoxLayout(pages, BoxLayout.Y_AXIS));
        for (int page = 0; page < document.nombrePages(format); page++) {
            BufferedImage image = new BufferedImage(794, 1123, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = image.createGraphics();
            try {
                g.setColor(Color.WHITE);
                g.fillRect(0, 0, image.getWidth(), image.getHeight());
                g.scale(794.0 / 595, 1123.0 / 842);
                document.print(g, format, page);
            } finally { g.dispose(); }
            JLabel label = new JLabel(new ImageIcon(image));
            label.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
            pages.add(label);
        }
        JDialog fenetre = new JDialog(this, "Prévisualisation de la facture", false);
        fenetre.add(new JScrollPane(pages));
        fenetre.setSize(850, 760);
        fenetre.setLocationRelativeTo(this);
        fenetre.setVisible(true);
    }

    private void imprimer(FactureDocument document) {
        try {
            PrinterJob job = PrinterJob.getPrinterJob();
            job.setJobName("Facture " + Marque.NOM);
            job.setPrintable(document, FactureDocument.formatA4());
            if (job.printDialog()) {
                executer(() -> { job.print(); return true; }, ok ->
                        JOptionPane.showMessageDialog(this, "Facture transmise à l'imprimante."));
            }
        } catch (RuntimeException e) { erreur(e); }
    }

    private <T> void executer(Callable<T> operation, Consumer<T> resultat) {
        busy = true;
        activer();
        new SwingWorker<T, Void>() {
            @Override protected T doInBackground() throws Exception { return operation.call(); }
            @Override protected void done() {
                try {
                    T donnees = get();
                    busy = false;
                    resultat.accept(donnees);
                }
                catch (InterruptedException e) { busy = false; Thread.currentThread().interrupt(); erreur(e); }
                catch (ExecutionException e) {
                    busy = false;
                    afficher(null);
                    erreur(e.getCause());
                } finally { activer(); }
            }
        }.execute();
    }

    private void activer() {
        information.setText(busy ? "Chargement en cours…" : factures.getItemCount() + " facture(s) enregistrée(s) · "
                + (Session.getInstance().peut(Droit.GERER_FINANCES)
                    ? "Sélectionnez une consultation validée pour générer sa facture."
                    : "Consultation des factures en lecture seule."));
        boolean lecture = !busy && Session.getInstance().peut(Droit.CONSULTER_FINANCES);
        boolean gestion = lecture && Session.getInstance().peut(Droit.GERER_FINANCES);
        actualiser.setEnabled(lecture);
        consultations.setEnabled(lecture);
        factures.setEnabled(lecture);
        generer.setEnabled(gestion && consultations.getSelectedItem() != null);
        valider.setEnabled(gestion && courante != null && courante.statut() == StatutFacture.EN_ATTENTE);
        annuler.setEnabled(gestion && courante != null
                && (courante.statut() == StatutFacture.EN_ATTENTE || courante.statut() == StatutFacture.VALIDEE));
        previsualiser.setEnabled(lecture && courante != null);
        imprimer.setEnabled(lecture && courante != null);
    }

    private void erreur(Throwable e) {
        JOptionPane.showMessageDialog(this, e.getMessage(), "Facturation", JOptionPane.ERROR_MESSAGE);
    }
}
