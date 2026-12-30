package ma.dental_ops;

import junit.framework.TestCase;
import ma.dental_ops.domain.Utilisateur;
import ma.dental_ops.common.security.Session;
import ma.dental_ops.common.enums.StatutUtilisateur;
import ma.dental_ops.domain.Indisponibilite;
import ma.dental_ops.domain.Patient;
import ma.dental_ops.domain.RendezVous;
import ma.dental_ops.dto.PageResult;
import ma.dental_ops.dto.RendezVousAConfirmer;
import ma.dental_ops.dto.RendezVousDTO;
import ma.dental_ops.dto.RendezVousDuJour;
import ma.dental_ops.dto.RendezVousRequestDTO;
import ma.dental_ops.dto.ResponseDTO;
import ma.dental_ops.repository.api.IndisponibiliteRepository;
import ma.dental_ops.repository.api.PatientRepository;
import ma.dental_ops.repository.api.RendezVousRepository;
import ma.dental_ops.service.implementation.RendezVousServiceImpl;
import ma.dental_ops.service.shared.exception.BaseIndisponibleException;
import ma.dental_ops.service.shared.transaction.JdbcTransactionManager;
import ma.dental_ops.service.shared.transaction.TransactionCallback;
import ma.dental_ops.service.shared.transaction.TransactionManager;

import java.sql.Connection;
import java.sql.DriverManager;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class RendezVousServiceTest extends TestCase {

    @Override
    protected void tearDown() {
        Session.getInstance().deconnecter();
    }

    private static final LocalDate DEMAIN = LocalDate.now().plusDays(1);

    private FakeRdvRepository rdvRepository;
    private RendezVousServiceImpl service;

    @Override
    protected void setUp() {
        // BNF-01 : les services exigent une session ; le médecin a les droits utiles ici
        Session.getInstance().connecter(Utilisateur.builder().idUtilisateur(1L)
                .statutUtilisateur(StatutUtilisateur.MEDECIN).actif(true).build());
        rdvRepository = new FakeRdvRepository();
        FakePatientRepository patients = new FakePatientRepository();
        patients.add(1L, false);
        patients.add(2L, false);
        patients.add(3L, true); // archivé
        service = new RendezVousServiceImpl(rdvRepository, patients, new SansIndisponibilite(), SANS_BASE);
    }

    private ResponseDTO<RendezVousDTO> planifier(long patientId, LocalDate date, LocalTime heure) {
        return service.planifierRdv(RendezVousRequestDTO.builder().patientId(patientId).date(date).heure(heure).build());
    }

    private static RendezVousRequestDTO creneau(LocalDate date, LocalTime heure) {
        return RendezVousRequestDTO.builder().date(date).heure(heure).build();
    }

    public void testPlanifierCreneauLibre() {
        ResponseDTO<RendezVousDTO> reponse = planifier(1L, DEMAIN, LocalTime.of(10, 0));
        assertTrue(reponse.succes());
        assertNotNull(reponse.data().getId());
        assertEquals("PLANIFIE", reponse.data().getStatut());
        assertEquals(LocalTime.of(10, 30), reponse.data().getHeureFin());
    }

    public void testChevauchementRefuse() {
        planifier(1L, DEMAIN, LocalTime.of(10, 0));
        ResponseDTO<RendezVousDTO> reponse = planifier(2L, DEMAIN, LocalTime.of(10, 15));

        assertFalse("Un RDV à 10h15 chevauche celui de 10h00-10h30", reponse.succes());
        assertNull(reponse.data());
        assertTrue(reponse.message().startsWith("Le créneau est déjà occupé pour ce médecin."));
        assertEquals(1, rdvRepository.rdvs.size());
    }

    public void testCreneauxConsecutifsAcceptes() {
        assertTrue(planifier(1L, DEMAIN, LocalTime.of(10, 0)).succes());
        assertTrue(planifier(2L, DEMAIN, LocalTime.of(10, 30)).succes());
        assertTrue(planifier(2L, DEMAIN, LocalTime.of(9, 30)).succes());
        assertEquals(3, rdvRepository.rdvs.size());
    }

    public void testRdvAnnuleLibereLeCreneau() {
        Long id = planifier(1L, DEMAIN, LocalTime.of(10, 0)).data().getId();
        assertTrue(service.annulerRdv(id).succes());
        assertTrue(planifier(2L, DEMAIN, LocalTime.of(10, 0)).succes());
        assertEquals(2, rdvRepository.rdvs.size());
    }

    public void testDeplacerSurSonPropreCreneauAutorise() {
        Long id = planifier(1L, DEMAIN, LocalTime.of(10, 0)).data().getId();
        ResponseDTO<RendezVousDTO> reponse = service.deplacerRdv(id, creneau(DEMAIN, LocalTime.of(10, 15)));
        assertTrue(reponse.succes());
        assertEquals(LocalTime.of(10, 15), reponse.data().getHeureDebut());
    }

    public void testDeplacerVersCreneauOccupeRefuse() {
        planifier(1L, DEMAIN, LocalTime.of(10, 0));
        Long autre = planifier(2L, DEMAIN, LocalTime.of(14, 0)).data().getId();

        ResponseDTO<RendezVousDTO> reponse = service.deplacerRdv(autre, creneau(DEMAIN, LocalTime.of(10, 0)));

        assertFalse("Le créneau de 10h est déjà pris", reponse.succes());
        assertEquals(LocalTime.of(14, 0), rdvRepository.rdvs.get(autre).getHeureRendezVous());
    }

    public void testPatientArchiveRefuse() {
        ResponseDTO<RendezVousDTO> reponse = planifier(3L, DEMAIN, LocalTime.of(10, 0));
        assertFalse("Un patient archivé ne peut pas avoir de RDV", reponse.succes());
        assertTrue(rdvRepository.rdvs.isEmpty());
    }

    public void testDateDansLePasseRefusee() {
        assertFalse(planifier(1L, LocalDate.now().minusDays(1), LocalTime.of(10, 0)).succes());
        assertTrue(rdvRepository.rdvs.isEmpty());
    }

    public void testHorsHorairesRefuse() {
        assertFalse(planifier(1L, DEMAIN, LocalTime.of(7, 30)).succes());
        assertTrue(rdvRepository.rdvs.isEmpty());
    }

    public void testRdvAnnuleNePeutPlusEtreConfirme() {
        Long id = planifier(1L, DEMAIN, LocalTime.of(10, 0)).data().getId();
        service.annulerRdv(id);

        ResponseDTO<RendezVousDTO> reponse = service.confirmerRdv(id);

        assertFalse("Un RDV annulé ne se confirme pas", reponse.succes());
        assertEquals("ANNULE", rdvRepository.rdvs.get(id).getStatut());
    }

    public void testLePlanningEstVerrouilleAvantChaqueEcriture() {
        Long id = planifier(1L, DEMAIN, LocalTime.of(10, 0)).data().getId();
        service.deplacerRdv(id, creneau(DEMAIN, LocalTime.of(11, 0)));
        service.confirmerRdv(id);
        service.annulerRdv(id);
        assertEquals(4, rdvRepository.verrous);
    }

    public void testRendezVousAConfirmerSansLesConfirmesNiLesAnnules() {
        Long aConfirmer = planifier(1L, DEMAIN, LocalTime.of(10, 0)).data().getId();
        service.confirmerRdv(planifier(2L, DEMAIN, LocalTime.of(11, 0)).data().getId());
        service.annulerRdv(planifier(2L, DEMAIN, LocalTime.of(12, 0)).data().getId());

        List<RendezVousAConfirmer> liste = service.getRendezVousAConfirmer();

        assertEquals(1, liste.size());
        assertEquals(aConfirmer.longValue(), liste.getFirst().rendezVousId());
    }

    /** MySQL arrêté : l'erreur remonte sous son propre type, pour que l'écran propose « Réessayer ». */
    public void testBaseArreteeSignaleeALEcran() {
        TransactionManager baseArretee = new JdbcTransactionManager(
                () -> DriverManager.getConnection("jdbc:mysql://127.0.0.1:1/arretee?connectTimeout=2000", "x", "x"));
        service = new RendezVousServiceImpl(rdvRepository, new FakePatientRepository(),
                new SansIndisponibilite(), baseArretee);
        try {
            planifier(1L, DEMAIN, LocalTime.of(10, 0));
            fail("Une panne de la base n'est pas un refus métier");
        } catch (BaseIndisponibleException attendue) {
            assertEquals(BaseIndisponibleException.MESSAGE, attendue.getMessage());
        }
    }

    // ---- Faux repositories en mémoire ----

    /** Transaction en mémoire : exécute directement le traitement, sans connexion. */
    private static final TransactionManager SANS_BASE = new TransactionManager() {
        @Override public <T> T executeInTransaction(TransactionCallback<T> action) {
            try {
                return action.execute(null);
            } catch (RuntimeException e) {
                throw e;
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
        }
    };

    private static final class SansIndisponibilite implements IndisponibiliteRepository {
        @Override public Indisponibilite save(Indisponibilite i) { throw new UnsupportedOperationException(); }
        @Override public List<Indisponibilite> findChevauchant(LocalDateTime debut, LocalDateTime fin) { return List.of(); }
        @Override public Indisponibilite findById(Long id) { return null; }
        @Override public void deleteById(Long id) { throw new UnsupportedOperationException(); }
    }

    private static final class FakeRdvRepository implements RendezVousRepository {
        final Map<Long, RendezVous> rdvs = new HashMap<>();
        long sequence = 1;
        int verrous;

        @Override public List<RendezVousAConfirmer> findAConfirmer(LocalDate depuis) {
            return rdvs.values().stream()
                    .filter(r -> "PLANIFIE".equals(r.getStatut()) && !r.getDateRendezVous().isBefore(depuis))
                    .map(r -> new RendezVousAConfirmer(r.getIdRendezVous(), r.getPatientId(), "Nom", "Prenom",
                            null, r.getDateRendezVous(), r.getHeureRendezVous()))
                    .toList();
        }
        @Override public void verrouillerPlanning(Connection cn) { verrous++; }
        @Override public RendezVous save(RendezVous r, Connection cn) { return save(r); }
        @Override public void update(RendezVous r, Connection cn) { update(r); }
        @Override public RendezVous findById(Long id, Connection cn) { return findById(id); }
        @Override public List<RendezVous> findActifsDuJour(LocalDate d, Connection cn) { return findActifsDuJour(d); }

        @Override public RendezVous save(RendezVous rdv) {
            rdv.setIdRendezVous(sequence++);
            rdvs.put(rdv.getIdRendezVous(), copie(rdv));
            return rdv;
        }
        @Override public void update(RendezVous rdv) { rdvs.put(rdv.getIdRendezVous(), copie(rdv)); }
        @Override public RendezVous findById(Long id) {
            RendezVous r = rdvs.get(id);
            return r == null ? null : copie(r);
        }
        @Override public List<RendezVous> findActifsDuJour(LocalDate date) {
            List<RendezVous> result = new ArrayList<>();
            for (RendezVous r : rdvs.values()) {
                if (r.getDateRendezVous().equals(date)
                        && !"ANNULE".equals(r.getStatut()) && !"ABSENT".equals(r.getStatut())) {
                    result.add(copie(r));
                }
            }
            return result;
        }
        @Override public List<RendezVousDuJour> findAgendaDuJour(LocalDate date) { return List.of(); }
        @Override public long compterRendezVous(LocalDate d, LocalDate f) { return 0; }
        @Override public long compterPatientsRecus(LocalDate d, LocalDate f) { return 0; }
        @Override public long compterRendezVousDuJour(LocalDate date) { return 0; }

        private static RendezVous copie(RendezVous r) {
            return new RendezVous(r.getIdRendezVous(), r.getPatientId(), r.getDateRendezVous(),
                    r.getHeureRendezVous(), r.getStatut());
        }
    }

    private static final class FakePatientRepository implements PatientRepository {
        private final Map<Long, Patient> patients = new HashMap<>();

        void add(Long id, boolean archive) {
            patients.put(id, Patient.builder().id(id).nom("Nom" + id).prenom("Prenom").archive(archive).build());
        }

        @Override public Patient findById(Long id) { return patients.get(id); }
        @Override public Patient save(Patient patient) { throw new UnsupportedOperationException(); }
        @Override public Patient save(Patient patient, Connection connection) { throw new UnsupportedOperationException(); }
        @Override public List<Patient> findAll() { return new ArrayList<>(patients.values()); }
        @Override public void update(Patient patient) { throw new UnsupportedOperationException(); }
        @Override public void updateArchiveStatus(Long id, boolean archive) { throw new UnsupportedOperationException(); }
        @Override public List<Patient> searchByNomOrTelephone(String searchTerm) { return List.of(); }
        @Override public PageResult<Patient> searchPage(String searchTerm, int page, int pageSize) {
            return new PageResult<>(List.of(), page, pageSize, 0);
        }
    }
}
