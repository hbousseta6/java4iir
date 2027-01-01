package ma.dental_ops.ui.view.comptes;

import ma.dental_ops.common.enums.StatutUtilisateur;
import ma.dental_ops.dto.utilisateur.UtilisateurCreateRequest;
import ma.dental_ops.dto.utilisateur.UtilisateurDto;
import ma.dental_ops.dto.utilisateur.UtilisateurUpdateRequest;
import ma.dental_ops.service.api.UtilisateurFormValidator;
import ma.dental_ops.ui.controller.GestionComptesController;
import ma.dental_ops.ui.model.UtilisateurTableModel;
import ma.dental_ops.ui.view.charte.BoutonCharte;
import ma.dental_ops.ui.view.charte.Charte;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Window;

/** Création ou modification d'un compte (E-12). En modification, le login et le mot de passe ne changent pas. */
public class CompteFormDialog extends JDialog {

    private final GestionComptesController controller;
    private final UtilisateurDto compte;
    private final ChampsFormulaire formulaire = new ChampsFormulaire();

    private final JTextField nom = Charte.champ(new JTextField(18));
    private final JTextField prenom = Charte.champ(new JTextField(18));
    private final JTextField login = Charte.champ(new JTextField(18));
    private final JTextField email = Charte.champ(new JTextField(18));
    private final JTextField telephone = Charte.champ(new JTextField(18));
    private final JComboBox<StatutUtilisateur> role = new JComboBox<>(new StatutUtilisateur[]{
            StatutUtilisateur.SECRETAIRE, StatutUtilisateur.MEDECIN, StatutUtilisateur.ADMINISTRATEUR});
    private final JPasswordField motDePasse = Charte.champ(new JPasswordField(18));
    private final JPasswordField confirmation = Charte.champ(new JPasswordField(18));
    private final JTextField specialite = Charte.champ(new JTextField(18));
    private final JTextField numeroOrdre = Charte.champ(new JTextField(18));

    private boolean enregistre;

    /** @param compte null pour créer un compte, sinon le compte à modifier */
    public CompteFormDialog(Window parent, GestionComptesController controller, UtilisateurDto compte) {
        super(parent, compte == null ? "Nouveau compte" : "Modifier le compte", ModalityType.APPLICATION_MODAL);
        this.controller = controller;
        this.compte = compte;
        if (ma.dental_ops.common.security.Session.getInstance().cibleComptes() == 0) {
            role.setModel(new javax.swing.DefaultComboBoxModel<>(new StatutUtilisateur[]{StatutUtilisateur.ADMINISTRATEUR}));
        } else {
            role.removeItem(StatutUtilisateur.ADMINISTRATEUR);
        }

        role.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean selected, boolean focus) {
                return super.getListCellRendererComponent(list,
                        UtilisateurTableModel.libelle((StatutUtilisateur) value), index, selected, focus);
            }
        });

        Charte.liste(role);
        formulaire.ajouterDemi(UtilisateurFormValidator.CHAMP_PRENOM, "Prénom *", prenom);
        formulaire.ajouterDemi(UtilisateurFormValidator.CHAMP_NOM, "Nom *", nom);
        formulaire.ajouterDemi(UtilisateurFormValidator.CHAMP_LOGIN, "Login *", login);
        formulaire.ajouterDemi(UtilisateurFormValidator.CHAMP_ROLE, "Rôle *", role);
        formulaire.ajouterDemi(UtilisateurFormValidator.CHAMP_EMAIL, "E-mail *", email);
        formulaire.ajouterDemi(UtilisateurFormValidator.CHAMP_TELEPHONE, "Téléphone", telephone);
        if (compte == null) {
            formulaire.ajouterDemi(UtilisateurFormValidator.CHAMP_MOT_DE_PASSE, "Mot de passe *", motDePasse);
            formulaire.ajouterDemi(UtilisateurFormValidator.CHAMP_CONFIRMATION, "Confirmation *", confirmation);
            formulaire.ajouterDemi("specialite", "Spécialité (médecin)", specialite);
            formulaire.ajouterDemi("numeroOrdre", "N° d'ordre (médecin)", numeroOrdre);
            role.addActionListener(e -> majChampsMedecin());
            majChampsMedecin();
        } else {
            nom.setText(compte.nom());
            prenom.setText(compte.prenom());
            login.setText(compte.login());
            login.setEditable(false);
            email.setText(compte.email());
            telephone.setText(compte.telephone());
            role.setSelectedItem(compte.role());
        }

        BoutonCharte enregistrer = Charte.boutonPrincipal(compte == null ? "Créer le compte" : "Enregistrer", null);
        BoutonCharte annuler = Charte.boutonSecondaire("Annuler", null);
        enregistrer.addActionListener(e -> enregistrer());
        annuler.addActionListener(e -> dispose());
        ChampsFormulaire.habiller(this, compte == null ? "Nouveau compte" : "Modifier le compte",
                compte == null ? "Le mot de passe sera haché et ne sera jamais affiché."
                        : "Le login ne change pas. Un nouveau rôle s'applique à la prochaine connexion.",
                formulaire, annuler, enregistrer);
    }

    /** @return true si le compte a été enregistré */
    public boolean afficher() {
        setVisible(true);
        return enregistre;
    }

    private void majChampsMedecin() {
        boolean medecin = role.getSelectedItem() == StatutUtilisateur.MEDECIN;
        specialite.setEnabled(medecin);
        numeroOrdre.setEnabled(medecin);
    }

    private void enregistrer() {
        formulaire.effacerErreurs();
        try {
            if (compte == null) {
                boolean medecin = role.getSelectedItem() == StatutUtilisateur.MEDECIN;
                controller.creerCompte(new UtilisateurCreateRequest(
                        nom.getText(), prenom.getText(), login.getText(), email.getText(), telephone.getText(),
                        new String(motDePasse.getPassword()), new String(confirmation.getPassword()),
                        (StatutUtilisateur) role.getSelectedItem(),
                        medecin ? specialite.getText() : null,
                        medecin ? numeroOrdre.getText() : null));
            } else {
                controller.modifierCompte(new UtilisateurUpdateRequest(
                        compte.id(), nom.getText(), prenom.getText(), email.getText(), telephone.getText(),
                        (StatutUtilisateur) role.getSelectedItem()));
            }
            enregistre = true;
            dispose();
        } catch (RuntimeException erreur) {
            formulaire.afficher(erreur);
            pack();
        } finally {
            // Le mot de passe ne reste pas en mémoire plus que nécessaire.
            if (enregistre) {
                motDePasse.setText("");
                confirmation.setText("");
            }
        }
    }
}
