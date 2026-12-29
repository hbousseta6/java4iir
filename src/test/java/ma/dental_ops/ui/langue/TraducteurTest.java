package ma.dental_ops.ui.langue;

import junit.framework.TestCase;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.JTextField;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Traduction des textes de l'application (« Paramètres », Langue). */
public class TraducteurTest extends TestCase {

    @Override
    protected void setUp() {
        Traducteur.appliquer(Langue.ANGLAIS);
    }

    @Override
    protected void tearDown() {
        Traducteur.appliquer(Langue.FRANCAIS);
    }

    public void testEnFrancaisRienNeChange() {
        Traducteur.appliquer(Langue.FRANCAIS);
        assertEquals("Rendez-vous", Traducteur.t("Rendez-vous"));
    }

    public void testTexteExact() {
        assertEquals("Appointments", Traducteur.t("Rendez-vous"));
        assertEquals("Waiting room", Traducteur.t("File d’attente"));
        assertEquals(" Save ", Traducteur.t(" Enregistrer "));
        assertEquals("First name *", Traducteur.t("Prénom *"));
        assertEquals("HOME AND PATIENTS", Traducteur.t("ACCUEIL ET PATIENTS"));
    }

    public void testTexteInconnuRenduTelQuel() {
        assertEquals("Fatima Zahra Alaoui", Traducteur.t("Fatima Zahra Alaoui"));
        assertEquals("250,00 MAD", Traducteur.t("250,00 MAD"));
        assertEquals("Facture électricité du cabinet", Traducteur.t("Facture électricité du cabinet"));
        assertEquals("", Traducteur.t(""));
        assertNull(Traducteur.t(null));
    }

    public void testTexteAvecVariables() {
        assertEquals("3 payments", Traducteur.t("3 paiements"));
        assertEquals("Dental Soft - Settings", Traducteur.t("Dental Soft - Paramètres"));
        assertEquals("Archive patient Vert Carte?", Traducteur.t("Archiver le patient Vert Carte ?"));
        assertEquals("Error: Patient not found", Traducteur.t("Erreur : Patient introuvable"));
        assertEquals("Payment of 300,00 MAD saved. Balance due: 50,00 MAD.",
                Traducteur.t("Paiement de 300,00 MAD enregistré. Reste à payer : 50,00 MAD."));
    }

    public void testDates() {
        assertEquals("Tuesday 29 December 2026", Traducteur.t("Mardi 29 décembre 2026"));
        assertEquals("Tue 29/12 10:00", Traducteur.t("mar. 29/12 10:00"));
        assertEquals("August 2026", Traducteur.t("Août 2026"));
        assertEquals("Aug 26", Traducteur.t("Août 26"));
        assertEquals("29 Dec – 4 Jan 2027", Traducteur.t("29 déc. – 4 janv. 2027"));
        assertEquals("Delete the unavailability of Tue 29/12 10:00?",
                Traducteur.t("Supprimer l'indisponibilité du mar. 29/12 10:00 ?"));
        assertEquals("Mars Avril", Traducteur.t("Mars Avril")); // un nom, pas une date
    }

    public void testPhrasesLignesEtBalises() {
        assertEquals("Invalid date. Use the DD/MM/YYYY format.",
                Traducteur.t("Date invalide. Utilisez le format JJ/MM/AAAA."));
        assertEquals("Patient: Sara Idrissi\nRecord no.: 4",
                Traducteur.t("Patient : Sara Idrissi\nDossier n° : 4"));
        assertEquals("<html><b>Unavailability saved.</b><br>2 appointment(s) to reschedule:</html>",
                Traducteur.t("<html><b>Indisponibilité enregistrée.</b><br>2 rendez-vous à déplacer :</html>"));
        assertEquals("<html><b>&#9679;</b>&nbsp;Scheduled</html>",
                Traducteur.t("<html><b>&#9679;</b>&nbsp;Planifié</html>"));
    }

    /** Un texte déjà traduit ne doit plus changer, sinon l'affichage serait traduit deux fois. */
    public void testFichierSansDoublonEtStable() throws Exception {
        List<String> lignes = Files.readAllLines(Path.of("src/main/resources/langues/anglais.txt"),
                StandardCharsets.UTF_8);
        Set<String> textes = new HashSet<>();
        for (String ligne : lignes) {
            if (ligne.isBlank() || ligne.startsWith("#")) {
                continue;
            }
            String[] parties = ligne.split(" = ", 2);
            assertEquals("Ligne sans traduction : " + ligne, 2, parties.length);
            assertTrue("Texte en double : " + ligne, textes.add(parties[0]));
            String exemple = parties[0].replaceAll("\\{n\\d?}", "2").replaceAll("\\{t?\\d}", "X");
            String traduit = Traducteur.t(exemple);
            assertEquals("Traduction instable : " + ligne, traduit, Traducteur.t(traduit));
        }
    }

    public void testLibelleBoutonOngletEtBulle() {
        Traducteur.installer();
        JPanel panneau = new JPanel();
        JLabel libelle = new JLabel("Patients reçus");
        JButton bouton = new JButton("Enregistrer");
        bouton.setToolTipText("Page suivante");
        JTextField saisie = new JTextField("Carte");
        JTabbedPane onglets = new JTabbedPane();
        onglets.addTab("Activité", new JPanel());
        panneau.add(libelle);
        panneau.add(bouton);
        panneau.add(saisie);
        panneau.add(onglets);
        assertEquals("Patients seen", libelle.getText());
        assertEquals("Save", bouton.getText());
        assertEquals("Next page", bouton.getToolTipText());
        assertEquals("Activity", onglets.getTitleAt(0));
        assertEquals("Ce que l'utilisateur écrit ne change pas", "Carte", saisie.getText());
        libelle.setText("Aucune consultation.");
        assertEquals("No consultations.", libelle.getText());
    }

    public void testLangueInconnueRemplaceeParLeFrancais() {
        assertEquals(Langue.FRANCAIS, Langue.depuis(null));
        assertEquals(Langue.FRANCAIS, Langue.depuis("KLINGON"));
        assertEquals(Langue.ANGLAIS, Langue.depuis("ANGLAIS"));
    }
}
