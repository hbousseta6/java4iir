package ma.dental_ops.service;

import junit.framework.TestCase;
import ma.dental_ops.common.enums.StatutCertificat;
import ma.dental_ops.common.enums.StatutUtilisateur;
import ma.dental_ops.common.security.Session;
import ma.dental_ops.domain.CertificatMedical;
import ma.dental_ops.repository.api.CertificatMedicalRepository;
import ma.dental_ops.service.implementation.CertificatMedicalServiceImpl;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static ma.dental_ops.service.ActeServiceTest.assertInvalide;
import static ma.dental_ops.service.ActeServiceTest.assertRefuse;
import static ma.dental_ops.service.ActeServiceTest.connecter;

/** US-11 / SCRUM-150 : règles de validation et droits du service des certificats. Aucun accès MySQL. */
public class CertificatMedicalServiceTest extends TestCase {

    private FakeCertificatRepository repository;
    private CertificatMedicalServiceImpl service;

    @Override
    protected void setUp() {
        repository = new FakeCertificatRepository();
        service = new CertificatMedicalServiceImpl(repository);
        connecter(StatutUtilisateur.MEDECIN);
    }

    @Override
    protected void tearDown() {
        Session.getInstance().deconnecter();
    }

    public void testCertificatValideEnregistre() {
        CertificatMedical cree = service.creerCertificat(certificat(10L, "Extraction dentaire", 3));

        assertNotNull(cree.getId());
        assertSame(cree, service.rechercherCertificat(cree.getId()));
    }

    public void testCertificatNullRefuse() {
        assertInvalide(() -> service.creerCertificat(null), "Certificat obligatoire");
    }

    public void testConsultationObligatoire() {
        assertInvalide(() -> service.creerCertificat(certificat(null, "Soin", 1)), "ID consultation obligatoire");
    }

    public void testDateObligatoire() {
        CertificatMedical sansDate = certificat(10L, "Soin", 1);
        sansDate.setDateCertificat(null);

        assertInvalide(() -> service.creerCertificat(sansDate), "Date obligatoire");
    }

    public void testMotifObligatoire() {
        assertInvalide(() -> service.creerCertificat(certificat(10L, " ", 1)), "Motif obligatoire");
        assertInvalide(() -> service.creerCertificat(certificat(10L, null, 1)), "Motif obligatoire");
    }

    public void testDureeReposNegativeRefusee() {
        assertInvalide(() -> service.creerCertificat(certificat(10L, "Soin", -1)), "Durée de repos invalide");
        assertTrue(repository.findAll().isEmpty());
    }

    public void testDureeReposZeroOuAbsenteAcceptee() {
        assertNotNull(service.creerCertificat(certificat(10L, "Contrôle", 0)).getId());
        assertNotNull(service.creerCertificat(certificat(10L, "Contrôle", null)).getId());
    }

    public void testRechercheEtSuppressionSansIdRefusees() {
        assertInvalide(() -> service.rechercherCertificat(null), "ID obligatoire");
        assertInvalide(() -> service.supprimerCertificat(null), "ID obligatoire");
    }

    public void testSecretaireNeGerePasLesCertificats() {
        connecter(StatutUtilisateur.SECRETAIRE);

        assertRefuse(() -> service.creerCertificat(certificat(10L, "Soin", 1)));
        assertRefuse(() -> service.rechercherCertificat(1L));
        assertRefuse(() -> service.supprimerCertificat(1L));
        assertTrue(repository.findAll().isEmpty());
    }

    // ----- règle : date de fin avant le début refusée -----

    public void testFinAvantDebutRefusee() {
        CertificatMedical c = certificat(10L, "Extraction dentaire", 3);
        c.setDateDebut(LocalDate.of(2026, 12, 10));
        c.setDateFin(LocalDate.of(2026, 12, 9));

        assertInvalide(() -> service.creerCertificat(c), CertificatMedicalServiceImpl.MESSAGE_PERIODE_INVALIDE);
        assertTrue(repository.findAll().isEmpty());
    }

    public void testFinApresOuEgaleAuDebutAcceptee() {
        CertificatMedical periode = certificat(10L, "Extraction dentaire", 3);
        periode.setDateDebut(LocalDate.of(2026, 12, 7));
        periode.setDateFin(LocalDate.of(2026, 12, 9));
        CertificatMedical unJour = certificat(10L, "Soin", 1);
        unJour.setDateDebut(LocalDate.of(2026, 12, 7));
        unJour.setDateFin(LocalDate.of(2026, 12, 7));

        assertNotNull(service.creerCertificat(periode).getId());
        assertNotNull(service.creerCertificat(unJour).getId());
    }

    public void testFinSansDebutRefusee() {
        CertificatMedical c = certificat(10L, "Soin", 1);
        c.setDateFin(LocalDate.of(2026, 12, 9));

        assertInvalide(() -> service.creerCertificat(c), "Date de début obligatoire avec une date de fin");
    }

    public void testPeriodeFacultative() {
        CertificatMedical sansPeriode = certificat(10L, "Soin", null);
        CertificatMedical debutSeul = certificat(10L, "Soin", null);
        debutSeul.setDateDebut(LocalDate.of(2026, 12, 7));

        assertNotNull(service.creerCertificat(sansPeriode).getId());
        assertNotNull(service.creerCertificat(debutSeul).getId());
    }

    // ----- US-11 : cycle BROUILLON -> EMIS, durée calculée -----

    public void testCertificatCreeEnBrouillonSansDateEmission() {
        CertificatMedical cree = service.creerCertificat(certificat(10L, "Soin", 1));

        assertEquals(StatutCertificat.BROUILLON, cree.getStatut());
        assertNull(cree.getDateEmission());
    }

    public void testEmissionFixeStatutEtDateEmission() {
        CertificatMedical cree = service.creerCertificat(certificat(10L, "Soin", 1));

        CertificatMedical emis = service.emettreCertificat(cree.getId());

        assertEquals(StatutCertificat.EMIS, emis.getStatut());
        assertEquals(LocalDate.now(), emis.getDateEmission());
    }

    public void testCertificatEmisNePeutEtreNiReemisNiSupprime() {
        Long id = service.creerCertificat(certificat(10L, "Soin", 1)).getId();
        service.emettreCertificat(id);

        assertEmis(() -> service.emettreCertificat(id));
        assertEmis(() -> service.supprimerCertificat(id));
        assertNotNull(repository.findById(id));
    }

    public void testSuppressionDUnBrouillonAcceptee() {
        Long id = service.creerCertificat(certificat(10L, "Soin", 1)).getId();

        service.supprimerCertificat(id);

        assertNull(repository.findById(id));
    }

    public void testEmissionCertificatInexistantRefusee() {
        assertInvalide(() -> service.emettreCertificat(99L), "Certificat introuvable");
    }

    public void testSecretaireNePeutPasEmettre() {
        Long id = service.creerCertificat(certificat(10L, "Soin", 1)).getId();
        connecter(StatutUtilisateur.SECRETAIRE);

        assertRefuse(() -> service.emettreCertificat(id));
    }

    public void testDureeCalculeeDepuisLaPeriode() {
        CertificatMedical c = certificat(10L, "Extraction dentaire", null);
        c.setDateDebut(LocalDate.of(2026, 12, 7));
        c.setDateFin(LocalDate.of(2026, 12, 9));

        assertEquals(Integer.valueOf(3), service.creerCertificat(c).getDureeRepos());
    }

    private static void assertEmis(Runnable action) {
        try {
            action.run();
            fail("Un certificat émis doit être refusé.");
        } catch (IllegalStateException attendu) {
            assertEquals(CertificatMedicalServiceImpl.MESSAGE_CERTIFICAT_EMIS, attendu.getMessage());
        }
    }

    // ----- outils -----

    private static CertificatMedical certificat(Long consultationId, String motif, Integer dureeRepos) {
        return CertificatMedical.builder().consultationId(consultationId).dateCertificat(LocalDate.of(2026, 12, 7))
                .motif(motif).dureeRepos(dureeRepos).build();
    }

    private static class FakeCertificatRepository implements CertificatMedicalRepository {
        private final Map<Long, CertificatMedical> donnees = new LinkedHashMap<>();
        private long prochainId = 1;

        @Override
        public CertificatMedical save(CertificatMedical c) {
            c.setId(prochainId++);
            donnees.put(c.getId(), c);
            return c;
        }

        @Override
        public CertificatMedical findById(Long id) {
            return donnees.get(id);
        }

        @Override
        public List<CertificatMedical> findAll() {
            return new ArrayList<>(donnees.values());
        }

        @Override
        public void deleteById(Long id) {
            donnees.remove(id);
        }

        @Override
        public CertificatMedical marquerEmis(Long id, LocalDate dateEmission) {
            CertificatMedical c = donnees.get(id);
            c.setStatut(StatutCertificat.EMIS);
            c.setDateEmission(dateEmission);
            return c;
        }
    }
}
