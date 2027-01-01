package ma.dental_ops.ui.view;

import ma.dental_ops.common.enums.Droit;
import ma.dental_ops.common.enums.ModePaiement;
import ma.dental_ops.common.enums.StatutFacture;
import ma.dental_ops.common.security.Session;
import ma.dental_ops.dto.CaisseJourDTO;
import ma.dental_ops.dto.FactureDTO;
import ma.dental_ops.dto.FiltreFacturesDTO;
import ma.dental_ops.dto.PaiementDTO;
import ma.dental_ops.dto.PaiementRequestDTO;
import ma.dental_ops.dto.PatientSecretariatDTO;
import ma.dental_ops.dto.ResponseDTO;
import ma.dental_ops.dto.SituationFinanciereDTO;
import ma.dental_ops.service.api.CaisseService;
import ma.dental_ops.ui.controller.CaisseController;
import ma.dental_ops.ui.view.charte.Charte;
import ma.dental_ops.ui.view.charte.IconeCharte;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

import static ma.dental_ops.service.implementation.CaisseServiceImpl.formaterMAD;

/**
 * E-03 / E-06 — Factures et caisse (aux couleurs de la charte, chap. 3.2) :
 * <ul>
 *   <li>onglet « Facturation » : générer, valider, annuler et imprimer une facture (FactureView) ;</li>
 *   <li>onglet « Encaissement » : situation financière (BF-31) et encaissement des factures validées ;</li>
 *   <li>onglet « Encaissements du jour » : total encaissé par mode de paiement et détail ;</li>
 *   <li>onglet « Toutes les factures » : liste paginée, filtrée par période et par statut.</li>
 * </ul>
 * Une seule entrée de menu : la secrétaire valide la facture puis l'encaisse au même endroit.
 * La secrétaire gère (G) ; le médecin consulte (C).
 */
public class CaisseView extends JFrame {
    private static final DateTimeFormatter FORMAT_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final int COL_ID = 0;

    private final CaisseController controller;
    private final FactureView facturation;
    private final boolean gestion = Session.getInstance().peut(Droit.GERER_FINANCES);

    // --- Onglet Encaissement ---
    private final JTextField recherche = Charte.champ(new JTextField(14));
    private final DefaultTableModel patientsModel = tableModel("ID", "Nom", "Prénom", "Téléphone");
    private final JTable patientsTable = new JTable(patientsModel);
    private final JLabel patientTitre = new JLabel("Sélectionnez un patient");
    private final JLabel totalFacture = new JLabel();
    private final JLabel totalPaye = new JLabel();
    private final JLabel reste = new JLabel();
    private final JLabel impayees = new JLabel();
    // La colonne 0 (id technique) est masquée : on affiche le numéro de facture
    private final DefaultTableModel facturesModel =
            tableModel("id", "N° facture", "Date", "Montant", "Réglé", "Reste", "Statut");
    private final JTable facturesTable = new JTable(facturesModel);
    private final JLabel messagePatient = new JLabel(" ");
    private SituationFinanciereDTO situation;
    private JButton btnEncaisser;
    private JButton btnHistorique;

    // --- Onglet Encaissements du jour ---
    private final JTextField champDate = Charte.champ(new JTextField(9));
    private final JLabel libelleJour = new JLabel();
    private final JLabel jourTotal = new JLabel();
    private final JLabel jourEspeces = new JLabel();
    private final JLabel jourCarte = new JLabel();
    private final JLabel jourVirement = new JLabel();
    private final DefaultTableModel paiementsModel =
            tableModel("N° paiement", "Facture", "Patient", "Mode", "Montant");
    private final JLabel messageJour = new JLabel(" ");
    private LocalDate jour = LocalDate.now();

    // --- Onglet Toutes les factures (SCRUM-124) ---
    private static final int TAILLE_PAGE = 25;
    private final JTextField filtreDu = Charte.champ(new JTextField(9));
    private final JTextField filtreAu = Charte.champ(new JTextField(9));
    private final JComboBox<FiltreStatut> filtreStatut = new JComboBox<>(FiltreStatut.values());
    private final DefaultTableModel toutesModel =
            tableModel("idPatient", "N° facture", "Date", "Patient", "Montant", "Réglé", "Reste", "Statut");
    private final JTable toutesTable = new JTable(toutesModel);
    private final JLabel messageToutes = new JLabel(" ");
    private final JLabel pagination = new JLabel(" ");
    private final JButton pagePrecedente = Charte.boutonSecondaire("", IconeCharte.Type.CHEVRON_GAUCHE);
    private final JButton pageSuivante = Charte.boutonSecondaire("", IconeCharte.Type.CHEVRON_DROITE);
    private FiltreFacturesDTO filtre = new FiltreFacturesDTO(null, null, null, 0, TAILLE_PAGE);

    private final JTabbedPane onglets = ElementsVue.onglets();
    private final AppelService appels = new AppelService(this);

    public CaisseView(CaisseController controller) {
        this(controller, null);
    }

    /** @param facturation écran Facturation, affiché en premier onglet (null : pas d'onglet) */
    public CaisseView(CaisseController controller, FactureView facturation) {
        this.controller = controller;
        this.facturation = facturation;
        setTitle("DentalSoft - Caisse");
        setSize(1240, 680);
        setMinimumSize(new Dimension(1200, 620));
        setLocationRelativeTo(null);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        JPanel zone = ElementsVue.zoneTravail(entete());

        onglets.addTab("Encaissement", ongletFactures());
        onglets.addTab("Encaissements du jour", ongletJour());
        onglets.addTab("Toutes les factures", ongletToutes());
        if (Session.getInstance().peut(Droit.CONSULTER_FINANCES)) {
            onglets.addTab("Trésorerie", new IndicateursFinanciersPanel());
        }
        onglets.addChangeListener(e -> {
            // Chaque onglet relit la base : une facture validée ou payée est à jour partout
            int onglet = onglets.getSelectedIndex() - (facturation == null ? 0 : 1);
            if (onglet == -1) facturation.recharger();
            if (onglet == 0) chargerSituation();
            if (onglet == 1) chargerJour();
            if (onglet == 2) chargerToutes();
        });
        zone.add(onglets, BorderLayout.CENTER);
        setContentPane(zone);
        if (facturation != null) {
            onglets.insertTab("Facturation", null, facturation.contenuOnglet(), null, 0);
            onglets.setSelectedIndex(0);
        }

        chargerPatients();
        afficherSituation(null);
    }

    // =================================================================
    // Construction
    // =================================================================

    private JPanel entete() {
        String sousTitre = gestion
                ? "Validez une facture, encaissez-la et suivez les paiements"
                : "Consultation de la facturation (lecture seule)";
        return Charte.enTete(IconeCharte.Type.BATIMENT, "Factures et caisse", sousTitre);
    }

    /** La fenêtre cachée de l'onglet Facturation (parent de ses messages) est libérée avec l'écran. */
    @Override
    public void dispose() {
        if (facturation != null) facturation.dispose();
        super.dispose();
    }

    private JComponent ongletFactures() {
        // Gauche : recherche + liste des patients
        JPanel gauche = new JPanel(new BorderLayout(0, 8));
        gauche.setOpaque(false);
        gauche.setBorder(BorderFactory.createEmptyBorder(12, 0, 0, 8));
        JButton chercher = Charte.boutonSecondaire("Rechercher", null);
        chercher.addActionListener(e -> chargerPatients());
        recherche.addActionListener(e -> chargerPatients());
        recherche.setToolTipText("Nom ou téléphone");
        JPanel barre = new JPanel(new BorderLayout(6, 4));
        barre.setOpaque(false);
        barre.add(Charte.libelle("Patient (nom ou téléphone)"), BorderLayout.NORTH);
        barre.add(recherche, BorderLayout.CENTER);
        barre.add(chercher, BorderLayout.EAST);
        patientsTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        JComponent listePatients = ElementsVue.tableau(patientsTable);
        ElementsVue.largeurs(patientsTable, 40, 85, 85, 115);
        patientsTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) chargerSituation();
        });
        gauche.add(barre, BorderLayout.NORTH);
        gauche.add(listePatients, BorderLayout.CENTER);

        // Droite : situation financière + factures + encaissement
        JPanel droite = new JPanel(new BorderLayout(0, 12));
        droite.setOpaque(false);
        droite.setBorder(BorderFactory.createEmptyBorder(12, 8, 0, 0));
        patientTitre.setFont(Charte.TITRE_CARTE);
        patientTitre.setForeground(Charte.PETROLE);

        JPanel cartes = new JPanel(new GridLayout(1, 4, 10, 0));
        cartes.setOpaque(false);
        cartes.add(ElementsVue.indicateur("Total facturé", totalFacture, Charte.PETROLE));
        cartes.add(ElementsVue.indicateur("Total réglé", totalPaye, Charte.VERT));
        cartes.add(ElementsVue.indicateur("Reste à régler", reste, Charte.ROUGE));
        cartes.add(ElementsVue.indicateur("Factures impayées", impayees, Charte.ORANGE));
        JPanel haut = new JPanel(new BorderLayout(0, 10));
        haut.setOpaque(false);
        haut.add(patientTitre, BorderLayout.NORTH);
        haut.add(cartes, BorderLayout.CENTER);

        facturesTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        JComponent listeFactures = ElementsVue.tableau(facturesTable);
        ElementsVue.alignerADroite(facturesTable, 3, 4, 5);
        ElementsVue.badgeStatut(facturesTable, 6);
        facturesTable.removeColumn(facturesTable.getColumnModel().getColumn(COL_ID));
        ElementsVue.largeurs(facturesTable, 140, 100, 130, 120, 130, 105);
        facturesTable.getSelectionModel().addListSelectionListener(e -> majBoutons());

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actions.setOpaque(false);
        if (gestion) {
            btnEncaisser = Charte.boutonPrincipal("Encaisser un paiement", null);
            btnEncaisser.addActionListener(e -> encaisser());
            actions.add(btnEncaisser);
        } else {
            JLabel lecture = Charte.libelle("Lecture seule : les encaissements sont faits par la secrétaire.");
            lecture.setForeground(Charte.TEXTE_SECONDAIRE);
            actions.add(lecture);
        }
        btnHistorique = Charte.boutonSecondaire("Historique et reçus", null);
        btnHistorique.addActionListener(e -> ouvrirHistorique());
        btnHistorique.setEnabled(false);
        actions.add(btnHistorique);
        JButton actualiser = Charte.boutonSecondaire("Actualiser", null);
        actualiser.addActionListener(e -> chargerSituation());
        actions.add(actualiser);
        messagePatient.setFont(Charte.TEXTE_NORMAL);
        JPanel bas = new JPanel(new BorderLayout(0, 6));
        bas.setOpaque(false);
        bas.add(actions, BorderLayout.NORTH);
        bas.add(messagePatient, BorderLayout.SOUTH);

        droite.add(haut, BorderLayout.NORTH);
        droite.add(listeFactures, BorderLayout.CENTER);
        droite.add(bas, BorderLayout.SOUTH);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, gauche, droite);
        split.setDividerLocation(360);
        split.setBorder(BorderFactory.createEmptyBorder(0, 8, 8, 8));
        split.setBackground(Charte.FOND); // fond de la charte au lieu du bleu Swing par défaut
        return split;
    }

    private JComponent ongletJour() {
        JPanel panneau = new JPanel(new BorderLayout(0, 12));
        panneau.setBackground(Charte.FOND);
        panneau.setBorder(BorderFactory.createEmptyBorder(12, 8, 8, 8));

        JButton veille = Charte.boutonSecondaire("", IconeCharte.Type.CHEVRON_GAUCHE);
        JButton lendemain = Charte.boutonSecondaire("", IconeCharte.Type.CHEVRON_DROITE);
        JButton aujourdhui = Charte.boutonSecondaire("Aujourd'hui", null);
        JButton afficher = Charte.boutonSecondaire("Afficher", null);
        veille.addActionListener(e -> { jour = jour.minusDays(1); chargerJour(); });
        lendemain.addActionListener(e -> { jour = jour.plusDays(1); chargerJour(); });
        aujourdhui.addActionListener(e -> { jour = LocalDate.now(); chargerJour(); });
        afficher.addActionListener(e -> lireDateEtCharger());
        champDate.addActionListener(e -> lireDateEtCharger());
        libelleJour.setFont(Charte.TITRE_CARTE);
        libelleJour.setForeground(Charte.PETROLE);
        JPanel navigation = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        navigation.setOpaque(false);
        navigation.add(veille);
        navigation.add(libelleJour);
        navigation.add(lendemain);
        navigation.add(Box.createHorizontalStrut(12));
        navigation.add(aujourdhui);
        navigation.add(Box.createHorizontalStrut(12));
        navigation.add(Charte.libelle("Aller au"));
        navigation.add(champDate);
        navigation.add(afficher);

        JPanel cartes = new JPanel(new GridLayout(1, 4, 10, 0));
        cartes.setOpaque(false);
        cartes.add(ElementsVue.indicateur("Total encaissé", jourTotal, Charte.VERT));
        cartes.add(ElementsVue.indicateur(ModePaiement.ESPECES.getLibelle(), jourEspeces, Charte.PETROLE));
        cartes.add(ElementsVue.indicateur(ModePaiement.CARTE.getLibelle(), jourCarte, Charte.PETROLE));
        cartes.add(ElementsVue.indicateur(ModePaiement.VIREMENT.getLibelle(), jourVirement, Charte.PETROLE));
        JPanel haut = new JPanel(new BorderLayout(0, 12));
        haut.setOpaque(false);
        haut.add(navigation, BorderLayout.NORTH);
        haut.add(cartes, BorderLayout.CENTER);

        JTable paiementsTable = new JTable(paiementsModel);
        JComponent liste = ElementsVue.tableau(paiementsTable);
        ElementsVue.alignerADroite(paiementsTable, 4);
        messageJour.setFont(Charte.TEXTE_NORMAL);

        panneau.add(haut, BorderLayout.NORTH);
        panneau.add(liste, BorderLayout.CENTER);
        panneau.add(messageJour, BorderLayout.SOUTH);
        return panneau;
    }

    private JComponent ongletToutes() {
        JPanel panneau = new JPanel(new BorderLayout(0, 12));
        panneau.setBackground(Charte.FOND);
        panneau.setBorder(BorderFactory.createEmptyBorder(12, 8, 8, 8));

        JButton filtrer = Charte.boutonPrincipal("Filtrer", null);
        JButton effacer = Charte.boutonSecondaire("Effacer les filtres", null);
        filtreDu.setToolTipText("jj/mm/aaaa");
        filtreAu.setToolTipText("jj/mm/aaaa");
        Charte.liste(filtreStatut);
        filtrer.addActionListener(e -> filtrer());
        filtreDu.addActionListener(e -> filtrer());
        filtreAu.addActionListener(e -> filtrer());
        effacer.addActionListener(e -> {
            filtreDu.setText("");
            filtreAu.setText("");
            filtreStatut.setSelectedItem(FiltreStatut.TOUS);
            filtrer();
        });
        JPanel filtres = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        filtres.setOpaque(false);
        filtres.add(Charte.libelle("Du"));
        filtres.add(filtreDu);
        filtres.add(Charte.libelle("au"));
        filtres.add(filtreAu);
        filtres.add(Charte.libelle("Statut"));
        filtres.add(filtreStatut);
        filtres.add(filtrer);
        filtres.add(effacer);

        toutesTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        JComponent liste = ElementsVue.tableau(toutesTable);
        ElementsVue.alignerADroite(toutesTable, 4, 5, 6);
        ElementsVue.badgeStatut(toutesTable, 7);
        toutesTable.removeColumn(toutesTable.getColumnModel().getColumn(COL_ID));
        ElementsVue.largeurs(toutesTable, 140, 100, 220, 130, 130, 130, 110);

        JButton situationPatient = Charte.boutonSecondaire("Situation du patient", null);
        situationPatient.addActionListener(e -> ouvrirPatientDeLaFacture());
        pagePrecedente.setToolTipText("Page précédente");
        pageSuivante.setToolTipText("Page suivante");
        pagePrecedente.addActionListener(e -> allerALaPage(filtre.page() - 1));
        pageSuivante.addActionListener(e -> allerALaPage(filtre.page() + 1));
        pagePrecedente.setDisabledIcon(new IconeCharte(IconeCharte.Type.CHEVRON_GAUCHE, 16, Charte.BORDURE));
        pageSuivante.setDisabledIcon(new IconeCharte(IconeCharte.Type.CHEVRON_DROITE, 16, Charte.BORDURE));
        pagePrecedente.setEnabled(false);
        pageSuivante.setEnabled(false);
        pagination.setFont(Charte.TEXTE_NORMAL);
        pagination.setForeground(Charte.TEXTE_SECONDAIRE);
        messageToutes.setFont(Charte.TEXTE_NORMAL);

        JPanel gauche = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        gauche.setOpaque(false);
        gauche.add(situationPatient);
        gauche.add(messageToutes);
        JPanel droite = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        droite.setOpaque(false);
        droite.add(pagePrecedente);
        droite.add(pagination);
        droite.add(pageSuivante);
        JPanel bas = new JPanel(new BorderLayout());
        bas.setOpaque(false);
        bas.add(gauche, BorderLayout.WEST);
        bas.add(droite, BorderLayout.EAST);

        panneau.add(filtres, BorderLayout.NORTH);
        panneau.add(liste, BorderLayout.CENTER);
        panneau.add(bas, BorderLayout.SOUTH);
        return panneau;
    }

    // =================================================================
    // Chargements
    // =================================================================

    private void filtrer() {
        LocalDate du;
        LocalDate au;
        try {
            du = dateOuNull(filtreDu);
            au = dateOuNull(filtreAu);
        } catch (DateTimeParseException ex) {
            JOptionPane.showMessageDialog(this, "Date invalide : utilisez le format jj/mm/aaaa.");
            return;
        }
        FiltreStatut choisi = (FiltreStatut) filtreStatut.getSelectedItem();
        filtre = new FiltreFacturesDTO(du, au, choisi == null ? null : choisi.statut, 0, TAILLE_PAGE);
        chargerToutes();
    }

    private void allerALaPage(int page) {
        filtre = new FiltreFacturesDTO(filtre.du(), filtre.au(), filtre.statut(), page, TAILLE_PAGE);
        chargerToutes();
    }

    private void chargerToutes() {
        FiltreFacturesDTO demande = filtre;
        appels.lire(() -> controller.rechercherFactures(demande), reponse -> {
            if (demande != filtre) return; // les filtres ont changé entre-temps
            message(messageToutes, reponse);
            toutesModel.setRowCount(0);
            int pages = 0;
            if (reponse.succes()) {
                for (FactureDTO f : reponse.data().items()) {
                    toutesModel.addRow(new Object[]{f.getPatientId(), numero(f), f.getDateFacture().format(FORMAT_DATE),
                            f.getPatient(), formaterMAD(f.getMontantTotal()), formaterMAD(f.getMontantPaye()),
                            formaterMAD(f.getResteAPayer()), f.getStatut()});
                }
                pages = reponse.data().totalPages();
            }
            pagination.setText("page " + (pages == 0 ? 0 : demande.page() + 1) + " / " + pages);
            pagePrecedente.setEnabled(demande.page() > 0);
            pageSuivante.setEnabled(demande.page() + 1 < pages);
        });
    }

    /** Ouvre l'onglet « Encaissement » sur le patient de la facture choisie. */
    private void ouvrirPatientDeLaFacture() {
        int row = toutesTable.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(this, "Sélectionnez une facture.");
            return;
        }
        long patientId = ((Number) toutesModel.getValueAt(toutesTable.convertRowIndexToModel(row), COL_ID)).longValue();
        appels.lire(() -> controller.situationFinanciere(patientId), reponse -> {
            if (!reponse.succes()) {
                afficher(reponse);
                return;
            }
            recherche.setText(reponse.data().getNom());
            onglets.setSelectedIndex(facturation == null ? 0 : 1); // onglet Encaissement
            chargerPatients(patientId);
        });
    }

    private static LocalDate dateOuNull(JTextField champ) {
        String texte = champ.getText().trim();
        return texte.isEmpty() ? null : LocalDate.parse(texte, FORMAT_DATE);
    }

    private void chargerPatients() {
        chargerPatients(null);
    }

    /** @param aSelectionner patient à sélectionner après la recherche (null : aucun) */
    private void chargerPatients(Long aSelectionner) {
        String terme = recherche.getText().trim();
        appels.lire(() -> controller.rechercherPatients(terme), patients -> {
            patientsModel.setRowCount(0);
            for (PatientSecretariatDTO p : patients) {
                patientsModel.addRow(new Object[]{p.getId(), p.getNom(),
                        p.getPrenom() + (p.isArchive() ? " (archivé)" : ""), p.getTelephone()});
                if (p.getId().equals(aSelectionner)) {
                    int ligne = patientsTable.convertRowIndexToView(patientsModel.getRowCount() - 1);
                    patientsTable.setRowSelectionInterval(ligne, ligne);
                }
            }
        });
    }

    private void chargerSituation() {
        Long patientId = patientSelectionne();
        if (patientId == null) {
            afficherSituation(null);
            return;
        }
        appels.lire(() -> controller.situationFinanciere(patientId), reponse -> {
            if (!patientId.equals(patientSelectionne())) return; // un autre patient a été choisi entre-temps
            afficherSituation(reponse.succes() ? reponse.data() : null);
            message(messagePatient, reponse);
        });
    }

    private void afficherSituation(SituationFinanciereDTO s) {
        Long factureSelectionnee = factureSelectionnee();
        situation = s;
        facturesModel.setRowCount(0);
        if (s == null) {
            patientTitre.setText("Sélectionnez un patient");
            for (JLabel l : new JLabel[]{totalFacture, totalPaye, reste}) l.setText(formaterMAD(BigDecimal.ZERO));
            impayees.setText("0");
            messagePatient.setText(" ");
        } else {
            patientTitre.setText(s.getPrenom() + " " + s.getNom());
            totalFacture.setText(formaterMAD(s.getTotalFacture()));
            totalPaye.setText(formaterMAD(s.getTotalPaye()));
            reste.setText(formaterMAD(s.getResteAPayer()));
            reste.setForeground(s.getResteAPayer().signum() > 0 ? Charte.ROUGE : Charte.VERT);
            impayees.setText(String.valueOf(s.getNombreFacturesImpayees()));
            for (FactureDTO f : s.getFactures()) {
                facturesModel.addRow(new Object[]{f.getId(), numero(f), f.getDateFacture().format(FORMAT_DATE),
                        formaterMAD(f.getMontantTotal()), formaterMAD(f.getMontantPaye()),
                        formaterMAD(f.getResteAPayer()), f.getStatut()});
            }
            selectionnerFacture(factureSelectionnee); // garde la facture choisie après un rechargement
        }
        majBoutons();
    }

    private void chargerJour() {
        champDate.setText(jour.format(FORMAT_DATE));
        libelleJour.setText(jour.format(FORMAT_DATE) + (jour.equals(LocalDate.now()) ? "  (aujourd'hui)" : ""));
        LocalDate demande = jour;
        appels.lire(() -> controller.caisseDuJour(demande), reponse -> {
            if (demande.equals(jour)) afficherJour(reponse);
        });
    }

    private void afficherJour(ResponseDTO<CaisseJourDTO> reponse) {
        paiementsModel.setRowCount(0);
        message(messageJour, reponse);
        if (!reponse.succes()) return;

        CaisseJourDTO c = reponse.data();
        jourTotal.setText(formaterMAD(c.getTotalEncaisse()));
        jourEspeces.setText(formaterMAD(c.getTotalParMode().get(ModePaiement.ESPECES.name())));
        jourCarte.setText(formaterMAD(c.getTotalParMode().get(ModePaiement.CARTE.name())));
        jourVirement.setText(formaterMAD(c.getTotalParMode().get(ModePaiement.VIREMENT.name())));
        for (PaiementDTO p : c.getPaiements()) {
            paiementsModel.addRow(new Object[]{p.getId(),
                    p.getNumeroFacture() != null ? p.getNumeroFacture() : "n° " + p.getFactureId(),
                    p.getPatient(), libelleMode(p.getModePaiement()), formaterMAD(p.getMontant())});
        }
    }

    private void lireDateEtCharger() {
        try {
            jour = LocalDate.parse(champDate.getText().trim(), FORMAT_DATE);
            chargerJour();
        } catch (DateTimeParseException ex) {
            JOptionPane.showMessageDialog(this, "Date invalide : utilisez le format jj/mm/aaaa.");
        }
    }

    // =================================================================
    // Encaissement (secrétaire)
    // =================================================================

    private void encaisser() {
        FactureDTO facture = factureCourante();
        if (facture == null) {
            JOptionPane.showMessageDialog(this, "Sélectionnez une facture.");
            return;
        }
        if (!"VALIDEE".equals(facture.getStatut())) {
            JOptionPane.showMessageDialog(this, "Seule une facture validée peut être encaissée.\n"
                    + "Validez-la d'abord dans l'onglet Facturation.", "Facture non validée",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }
        PaiementDialog dialog = new PaiementDialog(this, facture);
        dialog.setVisible(true);
        if (!dialog.estValide()) return;
        enregistrerPaiement(dialog.getDemande(), facture);
    }

    private void enregistrerPaiement(PaiementRequestDTO demande, FactureDTO facture) {
        appels.ecrire(() -> controller.encaisser(demande), reponse -> {
            // US-13 : paiement identique déjà saisi aujourd'hui -> la secrétaire confirme ou annule
            if (!reponse.succes() && reponse.message() != null
                    && reponse.message().startsWith(CaisseService.DOUBLON_POSSIBLE)) {
                int choix = JOptionPane.showConfirmDialog(this,
                        reponse.message() + "\nEnregistrer quand même ce paiement ?",
                        "Doublon possible", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
                if (choix != JOptionPane.YES_OPTION) return;
                demande.setConfirmerDoublon(true);
                enregistrerPaiement(demande, facture);
                return;
            }
            if (afficher(reponse)) {
                chargerSituation();
                chargerJour();
                proposerRecu(reponse.data() != null ? reponse.data() : facture);
            }
        });
    }

    /** US-13 : après un encaissement, propose d'afficher le reçu du paiement. */
    private void proposerRecu(FactureDTO facture) {
        int choix = JOptionPane.showConfirmDialog(this, "Afficher le reçu de ce paiement ?",
                "Reçu", JOptionPane.YES_NO_OPTION);
        if (choix != JOptionPane.YES_OPTION) return;
        appels.lire(() -> HistoriquePaiementsDialog.dernierRecu(controller, facture), recu -> {
            if (recu == null) {
                JOptionPane.showMessageDialog(this, "Reçu introuvable.");
                return;
            }
            recu.apercu(this);
        });
    }

    private void ouvrirHistorique() {
        FactureDTO facture = factureCourante();
        if (facture == null) {
            JOptionPane.showMessageDialog(this, "Sélectionnez une facture.");
            return;
        }
        new HistoriquePaiementsDialog(this, controller, facture).setVisible(true);
    }

    private void majBoutons() {
        FactureDTO f = factureCourante();
        btnHistorique.setEnabled(f != null);
        if (btnEncaisser == null) return;
        btnEncaisser.setEnabled(f != null && "VALIDEE".equals(f.getStatut()) && f.getResteAPayer().signum() > 0);
        btnEncaisser.setToolTipText(f != null && "EN_ATTENTE".equals(f.getStatut())
                ? "Facture à valider d'abord dans l'onglet Facturation" : null);
    }

    // =================================================================
    // Utilitaires
    // =================================================================

    private static String numero(FactureDTO f) {
        return f.getNumero() != null ? f.getNumero() : "n° " + f.getId();
    }

    private Long patientSelectionne() {
        int row = patientsTable.getSelectedRow();
        return row == -1 ? null
                : ((Number) patientsModel.getValueAt(patientsTable.convertRowIndexToModel(row), 0)).longValue();
    }

    private Long factureSelectionnee() {
        int row = facturesTable.getSelectedRow();
        return row == -1 ? null
                : ((Number) facturesModel.getValueAt(facturesTable.convertRowIndexToModel(row), COL_ID)).longValue();
    }

    private FactureDTO factureCourante() {
        Long id = factureSelectionnee();
        if (id == null || situation == null) return null;
        return situation.getFactures().stream().filter(f -> f.getId().equals(id)).findFirst().orElse(null);
    }

    private void selectionnerFacture(Long id) {
        if (id == null) return;
        for (int row = 0; row < facturesModel.getRowCount(); row++) {
            if (facturesModel.getValueAt(row, COL_ID).equals(id)) {
                int vue = facturesTable.convertRowIndexToView(row);
                facturesTable.setRowSelectionInterval(vue, vue);
                return;
            }
        }
    }

    private boolean afficher(ResponseDTO<?> reponse) {
        JOptionPane.showMessageDialog(this, reponse.message(),
                reponse.succes() ? "Succès" : "Échec",
                reponse.succes() ? JOptionPane.INFORMATION_MESSAGE : JOptionPane.ERROR_MESSAGE);
        return reponse.succes();
    }

    private static void message(JLabel label, ResponseDTO<?> reponse) {
        label.setText(reponse.message() == null ? " " : reponse.message());
        label.setForeground(reponse.succes() ? Charte.TEXTE_SECONDAIRE : Charte.ROUGE);
    }

    private static String libelleMode(String mode) {
        try {
            return ModePaiement.valueOf(mode).getLibelle();
        } catch (IllegalArgumentException | NullPointerException e) {
            return mode;
        }
    }

    private static DefaultTableModel tableModel(String... colonnes) {
        return new DefaultTableModel(colonnes, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
    }

    /** Choix de la liste « Statut ». */
    private enum FiltreStatut {
        TOUS("Tous", null),
        EN_ATTENTE("En attente", StatutFacture.EN_ATTENTE),
        VALIDEE("Validée", StatutFacture.VALIDEE),
        PAYEE("Payée", StatutFacture.PAYEE),
        ANNULEE("Annulée", StatutFacture.ANNULEE);

        private final String libelle;
        private final StatutFacture statut;

        FiltreStatut(String libelle, StatutFacture statut) {
            this.libelle = libelle;
            this.statut = statut;
        }

        @Override public String toString() {
            return libelle;
        }
    }
}
