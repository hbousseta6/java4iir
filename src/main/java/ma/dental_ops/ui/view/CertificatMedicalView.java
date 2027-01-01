
package ma.dental_ops.ui.view;

import ma.dental_ops.common.enums.StatutCertificat;
import ma.dental_ops.domain.CertificatMedical;
import ma.dental_ops.service.api.CertificatMedicalService;
import ma.dental_ops.ui.controller.CertificatMedicalController;
import ma.dental_ops.ui.view.charte.BoutonCharte;
import ma.dental_ops.ui.view.charte.CartePanel;
import ma.dental_ops.ui.view.charte.Charte;
import ma.dental_ops.ui.view.charte.IconeCharte;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;

public class CertificatMedicalView extends JFrame {

    private final CertificatMedicalController controller;

    private JTextField txtConsultation;
    private JTextField txtDate;
    private JTextField txtMotif;
    private JTextField txtDuree;
    private JTextField txtDebutRepos;
    private JTextField txtFinRepos;
    private JTextArea txtObservations;

    private DefaultTableModel model;

    /** Consultations du patient quand l'écran est un onglet de sa page ; null : tous les patients. */
    private final ConsultationsPatient consultationsPatient;

    public CertificatMedicalView(CertificatMedicalController controller) {
        this(controller, null);
    }

    /** Onglet de la page du patient : seulement ses documents, et ses consultations dans une liste. */
    CertificatMedicalView(CertificatMedicalController controller, ConsultationsPatient consultationsPatient) {
        this.controller = controller;
        this.consultationsPatient = consultationsPatient;

        setTitle("Gestion des certificats médicaux");
        setMinimumSize(new Dimension(900, 600));
        Charte.tailleInitiale(this, 1100, 780);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);

        initComponents();
        if (consultationsPatient == null) {
            chargerCertificats(); // un onglet se charge à chaque affichage
        }
    }

    /** Relit les consultations du patient, puis la liste ; la saisie en cours est gardée. */
    void actualiser() {
        if (consultationsPatient != null) {
            try {
                consultationsPatient.recharger();
            } catch (RuntimeException e) {
                JOptionPane.showMessageDialog(this, "Erreur de chargement : " + e.getMessage());
                return;
            }
        }
        chargerCertificats();
    }

    private void initComponents() {

        Charte.fenetre(this);
        setLayout(new BorderLayout());

        if (consultationsPatient == null) {
            add(Charte.enTete(IconeCharte.Type.CRAYON, "Gestion des certificats médicaux",
                    "Certificats délivrés à l'issue des consultations"), BorderLayout.NORTH);
        }

        JPanel contenu = new JPanel(new BorderLayout(0, 16));
        contenu.setOpaque(false);
        contenu.setBorder(consultationsPatient == null ? BorderFactory.createEmptyBorder(0, 28, 24, 28)
                : DossierPatientView.margeOnglet());

        // FORMULAIRE
        JPanel champs = new JPanel(new GridBagLayout());
        champs.setOpaque(false);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 8, 6, 8);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        txtConsultation = Charte.champ(new JTextField(15));
        txtDate = Charte.champ(new JTextField(LocalDate.now().toString(), 15));
        txtMotif = Charte.champ(new JTextField(20));
        txtDuree = Charte.champ(new JTextField(15));
        txtObservations = new JTextArea(4, 30);
        txtObservations.setLineWrap(true);
        txtObservations.setWrapStyleWord(true);
        txtObservations.setFont(Charte.TEXTE_NORMAL);
        txtObservations.setForeground(Charte.TEXTE);
        txtObservations.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));

        if (consultationsPatient == null) {
            ajouterChamp(champs, gbc, 0, 0, "ID Consultation", txtConsultation);
        } else {
            ajouterChamp(champs, gbc, 0, 0, "Consultation", consultationsPatient.liste());
        }
        ajouterChamp(champs, gbc, 1, 0, "Date", txtDate);
        ajouterChamp(champs, gbc, 0, 1, "Motif", txtMotif);
        ajouterChamp(champs, gbc, 1, 1, "Durée de repos (jours)", txtDuree);

        txtDebutRepos = Charte.champ(new JTextField(15));
        txtFinRepos = Charte.champ(new JTextField(15));
        txtDebutRepos.setToolTipText("AAAA-MM-JJ, facultatif");
        txtFinRepos.setToolTipText("AAAA-MM-JJ, facultatif, pas avant le début");
        ajouterChamp(champs, gbc, 0, 2, "Début du repos", txtDebutRepos);
        ajouterChamp(champs, gbc, 1, 2, "Fin du repos", txtFinRepos);
        // Durée calculée à partir de la période (bornes comprises)
        java.awt.event.FocusAdapter calcul = new java.awt.event.FocusAdapter() {
            @Override
            public void focusLost(java.awt.event.FocusEvent e) {
                calculerDuree();
            }
        };
        txtDebutRepos.addFocusListener(calcul);
        txtFinRepos.addFocusListener(calcul);

        gbc.gridx = 0;
        gbc.gridy = 3;
        gbc.weightx = 0;
        gbc.anchor = GridBagConstraints.NORTHWEST;
        champs.add(Charte.libelle("Observations"), gbc);

        gbc.gridx = 1;
        gbc.gridwidth = 3;
        gbc.weightx = 1;
        JScrollPane zoneObservations = Charte.defilement(txtObservations);
        zoneObservations.setBorder(Charte.bordureChamp());
        champs.add(zoneObservations, gbc);
        gbc.gridwidth = 1;

        BoutonCharte btnAjouter = Charte.boutonPrincipal("Enregistrer certificat", IconeCharte.Type.PLUS);
        btnAjouter.addActionListener(e -> ajouterCertificat());

        BoutonCharte btnVider = Charte.boutonSecondaire("Vider", null);
        btnVider.addActionListener(e -> viderFormulaire());

        JPanel actionsFormulaire = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actionsFormulaire.setOpaque(false);
        actionsFormulaire.add(btnVider);
        actionsFormulaire.add(btnAjouter);

        CartePanel formulaire = Charte.carte(20);
        formulaire.setLayout(new BorderLayout(0, 12));
        formulaire.add(titreCarte("Nouveau certificat médical"), BorderLayout.NORTH);
        formulaire.add(champs, BorderLayout.CENTER);
        formulaire.add(actionsFormulaire, BorderLayout.SOUTH);

        // TABLEAU
        CartePanel tableauPanel = Charte.carte(20);
        tableauPanel.setLayout(new BorderLayout(0, 12));
        tableauPanel.add(titreCarte("Liste des certificats"), BorderLayout.NORTH);

        model = new DefaultTableModel(
                new String[]{"ID", "Consultation", "Date", "Motif",
                        "Durée repos", "Début repos", "Fin repos", "Statut", "Émis le"}, 0) {

            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        JTable table = new JTable(model);
        Charte.styliserTable(table, 40);
        if (consultationsPatient != null) {
            table.setPreferredScrollableViewportSize(new Dimension(450, 130));
        }

        tableauPanel.add(Charte.defilement(table), BorderLayout.CENTER);

        BoutonCharte btnSupprimer = Charte.boutonDanger("Supprimer", IconeCharte.Type.CORBEILLE);
        btnSupprimer.addActionListener(e -> supprimerCertificat(table));

        BoutonCharte btnActualiser = Charte.boutonSecondaire("Actualiser", null);
        btnActualiser.addActionListener(e -> actualiser());

        BoutonCharte btnImprimer = Charte.boutonSecondaire("Aperçu / Imprimer", IconeCharte.Type.DOCUMENT);
        btnImprimer.addActionListener(e -> imprimerCertificat(table));

        BoutonCharte btnEmettre = Charte.boutonPrincipal("Émettre", null);
        btnEmettre.addActionListener(e -> emettreCertificat(table));

        JPanel actionsTableau = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actionsTableau.setOpaque(false);
        actionsTableau.add(btnActualiser);
        actionsTableau.add(btnSupprimer);
        actionsTableau.add(btnImprimer);
        actionsTableau.add(btnEmettre);

        tableauPanel.add(actionsTableau, BorderLayout.SOUTH);

        if (consultationsPatient == null) {
            contenu.add(formulaire, BorderLayout.NORTH);
            contenu.add(tableauPanel, BorderLayout.CENTER);
            add(contenu, BorderLayout.CENTER);
        } else {
            // Page du patient : ses documents d'abord, puis le formulaire
            contenu.add(tableauPanel, BorderLayout.CENTER);
            contenu.add(formulaire, BorderLayout.SOUTH);
            add(DossierPatientView.defilant(contenu), BorderLayout.CENTER);
        }
    }

    private void ajouterChamp(JPanel panel, GridBagConstraints gbc,
                              int x, int y, String label, JComponent champ) {

        gbc.gridx = x * 2;
        gbc.gridy = y;
        gbc.gridwidth = 1;
        gbc.weightx = 0;
        gbc.anchor = GridBagConstraints.WEST;
        panel.add(Charte.libelle(label), gbc);

        gbc.gridx = x * 2 + 1;
        gbc.weightx = 1;
        panel.add(champ, gbc);
    }

    private static JLabel titreCarte(String texte) {
        JLabel titre = new JLabel(texte);
        titre.setFont(Charte.TITRE_CARTE);
        titre.setForeground(Charte.PETROLE);
        return titre;
    }

    private void ajouterCertificat() {

        try {
            Long consultationId = consultationsPatient != null ? consultationsPatient.choisie()
                    : Long.valueOf(txtConsultation.getText().trim());

            LocalDate date =
                    LocalDate.parse(txtDate.getText().trim());

            String motif = txtMotif.getText().trim();

            Integer duree = txtDuree.getText().trim().isEmpty()
                    ? null
                    : Integer.parseInt(txtDuree.getText().trim());

            CertificatMedical certificat = CertificatMedical.builder()
                    .consultationId(consultationId)
                    .dateCertificat(date)
                    .motif(motif)
                    .dureeRepos(duree)
                    .observations(txtObservations.getText().trim())
                    .dateDebut(lireDate(txtDebutRepos))
                    .dateFin(lireDate(txtFinRepos))
                    .build();

            controller.creerCertificat(certificat);

            JOptionPane.showMessageDialog(this,
                    "Certificat médical enregistré avec succès !");

            viderFormulaire();
            chargerCertificats();

        } catch (Exception e) {
            JOptionPane.showMessageDialog(this,
                    "Erreur : " + e.getMessage());
        }
    }

    private void chargerCertificats() {

        try {
            model.setRowCount(0);

            for (CertificatMedical certificat : controller.afficherCertificats()) {
                if (consultationsPatient != null && !consultationsPatient.contient(certificat.getConsultationId())) {
                    continue;
                }

                model.addRow(new Object[]{
                        certificat.getId(),
                        certificat.getConsultationId(),
                        certificat.getDateCertificat(),
                        certificat.getMotif(),
                        certificat.getDureeRepos(),
                        certificat.getDateDebut(),
                        certificat.getDateFin(),
                        certificat.getStatut() == StatutCertificat.EMIS ? "Émis" : "Brouillon",
                        Charte.date(certificat.getDateEmission())
                });
            }

        } catch (Exception e) {
            JOptionPane.showMessageDialog(this,
                    "Erreur de chargement : " + e.getMessage());
        }
    }

    private void calculerDuree() {
        try {
            LocalDate debut = lireDate(txtDebutRepos);
            LocalDate fin = lireDate(txtFinRepos);
            if (debut != null && fin != null && !fin.isBefore(debut)) {
                txtDuree.setText(String.valueOf(CertificatMedicalService.dureeEnJours(debut, fin)));
            }
        } catch (java.time.format.DateTimeParseException ignored) {
            // date en cours de saisie : la vérification se fait à l'enregistrement
        }
    }

    private Long idSelectionne(JTable table) {
        int ligne = table.getSelectedRow();
        if (ligne == -1) {
            JOptionPane.showMessageDialog(this, "Sélectionnez un certificat.");
            return null;
        }
        return Long.parseLong(model.getValueAt(ligne, 0).toString());
    }

    private void emettreCertificat(JTable table) {
        Long id = idSelectionne(table);
        if (id == null) return;
        if (JOptionPane.showConfirmDialog(this,
                "Une fois émis, le certificat ne pourra plus être modifié ni supprimé. Continuer ?",
                "Émettre le certificat", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            controller.emettreCertificat(id);
            chargerCertificats();
            JOptionPane.showMessageDialog(this, "Certificat émis.");
        } catch (RuntimeException e) {
            JOptionPane.showMessageDialog(this, "Erreur : " + e.getMessage());
        }
    }

    /** US-11 / CA-35 : aperçu puis impression ; une réimpression ne crée aucun certificat. */
    private void imprimerCertificat(JTable table) {
        Long id = idSelectionne(table);
        if (id == null) return;
        try {
            controller.preparerImpression(id).apercu(this);
        } catch (RuntimeException e) {
            JOptionPane.showMessageDialog(this, "Erreur : " + e.getMessage());
        }
    }

    private void supprimerCertificat(JTable table) {

        int selectedRow = table.getSelectedRow();

        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(this,
                    "Sélectionnez un certificat.");
            return;
        }

        int confirmation = JOptionPane.showConfirmDialog(
                this,
                "Voulez-vous supprimer ce certificat ?",
                "Confirmation",
                JOptionPane.YES_NO_OPTION
        );

        if (confirmation == JOptionPane.YES_OPTION) {

            try {
                Long id = Long.parseLong(
                        model.getValueAt(selectedRow, 0).toString());

                controller.supprimerCertificat(id);

                chargerCertificats();

                JOptionPane.showMessageDialog(this,
                        "Certificat supprimé avec succès !");

            } catch (Exception e) {
                JOptionPane.showMessageDialog(this,
                        "Erreur : " + e.getMessage());
            }
        }
    }

    private void viderFormulaire() {
        txtConsultation.setText("");
        txtDate.setText(LocalDate.now().toString());
        txtMotif.setText("");
        txtDuree.setText("");
        txtDebutRepos.setText("");
        txtFinRepos.setText("");
        txtObservations.setText("");
    }

    private static LocalDate lireDate(JTextField champ) {
        String texte = champ.getText().trim();
        return texte.isEmpty() ? null : LocalDate.parse(texte);
    }
}
