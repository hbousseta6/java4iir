package ma.dental_ops;

import junit.framework.TestCase;
import ma.dental_ops.common.enums.PeriodeAgenda;
import ma.dental_ops.common.enums.StatutUtilisateur;
import ma.dental_ops.common.security.AccesRefuseException;
import ma.dental_ops.common.security.Session;
import ma.dental_ops.domain.Indisponibilite;
import ma.dental_ops.domain.Patient;
import ma.dental_ops.domain.RendezVous;
import ma.dental_ops.domain.Utilisateur;
import ma.dental_ops.dto.PageResult;
import ma.dental_ops.dto.RendezVousAConfirmer;
import ma.dental_ops.dto.RendezVousDTO;
import ma.dental_ops.dto.RendezVousDuJour;
import ma.dental_ops.dto.RendezVousRequestDTO;
import ma.dental_ops.dto.ResponseDTO;
import ma.dental_ops.dto.agenda.AgendaJour;
import ma.dental_ops.dto.agenda.DeclarationIndisponibilite;
import ma.dental_ops.dto.agenda.IndisponibiliteDto;
import ma.dental_ops.dto.agenda.IndisponibiliteRequest;
import ma.dental_ops.repository.api.IndisponibiliteRepository;
import ma.dental_ops.repository.api.PatientRepository;
import ma.dental_ops.repository.api.RendezVousRepository;
import ma.dental_ops.service.api.IndisponibiliteValidator;
import ma.dental_ops.service.implementation.AgendaServiceImpl;
import ma.dental_ops.service.implementation.IndisponibiliteValidatorImpl;
import ma.dental_ops.service.implementation.RendezVousServiceImpl;
import ma.dental_ops.service.shared.exception.ValidationException;

import ma.dental_ops.service.shared.transaction.TransactionCallback;
import ma.dental_ops.service.shared.transaction.TransactionManager;

import java.sql.Connection;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/** US-04 : CA-15 (agenda par période) et CA-16 (indisponibilités). */
public class AgendaServiceTest extends TestCase {

    /** Un lundi dans le futur, pour que les créneaux ne soient jamais « dans le passé ». */
    private static final LocalDate LUNDI = LocalDate.now().plusWeeks(2)
            .with(java.time.temporal.TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY));

    private MemoireRdv rdv;
    private MemoireIndispo indispos;
    private AgendaServiceImpl service;

    @Override
    protected void setUp() {
        rdv = new MemoireRdv();
        indispos = new MemoireIndispo();
        service = new AgendaServiceImpl(rdv, indispos, new IndisponibiliteValidatorImpl());
        connecter(StatutUtilisateur.MEDECIN);
        rdv.ajouter(LUNDI, LocalTime.of(9, 0), "PLANIFIE");
        rdv.ajouter(LUNDI, LocalTime.of(10, 0), "ANNULE");
        rdv.ajouter(LUNDI.plusDays(2), LocalTime.of(14, 0), "CONFIRME");
        rdv.ajouter(LUNDI.plusDays(7), LocalTime.of(9, 0), "PLANIFIE");
    }

    @Override
    protected void tearDown() {
        Session.getInstance().deconnecter();
    }

    private static void connecter(StatutUtilisateur role) {
        Session.getInstance().connecter(Utilisateur.builder().idUtilisateur(role == StatutUtilisateur.MEDECIN ? 3L : 2L)
                .statutUtilisateur(role).actif(true).build());
    }

    private static int compter(List<AgendaJour> jours) {
        return jours.stream().mapToInt(j -> j.rendezVous().size()).sum();
    }

    // ----- CA-15 -----

    public void testVueJourSemaineMois() {
        assertEquals(2, compter(service.getAgenda(PeriodeAgenda.JOUR, LUNDI)));
        assertEquals(3, compter(service.getAgenda(PeriodeAgenda.SEMAINE, LUNDI.plusDays(3))));
        List<AgendaJour> semaine = service.getAgenda(PeriodeAgenda.SEMAINE, LUNDI);
        assertEquals(LUNDI, semaine.get(0).date());
        assertEquals(LUNDI.plusDays(2), semaine.get(1).date());
    }

    public void testBornesDesPeriodes() {
        LocalDate mercredi = LUNDI.plusDays(2);
        assertEquals(LUNDI, AgendaServiceImpl.debutPeriode(PeriodeAgenda.SEMAINE, mercredi));
        assertEquals(LUNDI.plusDays(6), AgendaServiceImpl.finPeriode(PeriodeAgenda.SEMAINE, mercredi));
        assertEquals(1, AgendaServiceImpl.debutPeriode(PeriodeAgenda.MOIS, mercredi).getDayOfMonth());
        assertEquals(mercredi.lengthOfMonth(), AgendaServiceImpl.finPeriode(PeriodeAgenda.MOIS, mercredi).getDayOfMonth());
    }

    public void testLaSecretaireConsulteMaisNeDeclarePas() {
        connecter(StatutUtilisateur.SECRETAIRE);
        assertEquals(2, compter(service.getAgenda(PeriodeAgenda.JOUR, LUNDI)));
        try {
            service.declarerIndisponibilite(new IndisponibiliteRequest(
                    LUNDI.atTime(8, 0), LUNDI.atTime(12, 0), "Congrès"));
            fail("Seul le médecin déclare ses indisponibilités");
        } catch (AccesRefuseException attendue) {
            assertTrue(indispos.lignes.isEmpty());
        }
    }

    public void testSansSessionAucunAcces() {
        Session.getInstance().deconnecter();
        try {
            service.getAgenda(PeriodeAgenda.JOUR, LUNDI);
            fail("Aucun accès sans session");
        } catch (AccesRefuseException attendue) {
            // RG-03
        }
    }

    // ----- CA-16 -----

    public void testDeclarerSignaleLesRendezVousADeplacer() {
        DeclarationIndisponibilite d = service.declarerIndisponibilite(new IndisponibiliteRequest(
                LUNDI.atTime(8, 0), LUNDI.plusDays(3).atTime(0, 0), "  Congrès  "));

        assertNotNull(d.indisponibilite().id());
        assertEquals(Long.valueOf(3L), d.indisponibilite().medecinId());
        assertEquals("Congrès", d.indisponibilite().motif());
        // 9 h lundi et 14 h mercredi ; le rendez-vous annulé de 10 h n'est pas à déplacer.
        assertEquals(2, d.nombreADeplacer());
        assertEquals(1, service.listerIndisponibilites(PeriodeAgenda.SEMAINE, LUNDI).size());
    }

    public void testUnRendezVousQuiCommenceAvantLaPeriodeEstSignale() {
        // RDV 9 h - 9 h 30, indisponibilité à partir de 9 h 15 : ils se chevauchent.
        DeclarationIndisponibilite d = service.declarerIndisponibilite(new IndisponibiliteRequest(
                LUNDI.atTime(9, 15), LUNDI.atTime(9, 45), null));
        assertEquals(1, d.nombreADeplacer());
        assertNull(d.indisponibilite().motif());
    }

    public void testErreursParChamp() {
        try {
            service.declarerIndisponibilite(new IndisponibiliteRequest(
                    LUNDI.atTime(12, 0), LUNDI.atTime(8, 0), "x".repeat(300)));
            fail("Une ValidationException était attendue");
        } catch (ValidationException attendue) {
            assertEquals("La fin doit être après le début.",
                    attendue.getErreurs().get(IndisponibiliteValidator.CHAMP_FIN));
            assertTrue(attendue.getErreurs().containsKey(IndisponibiliteValidator.CHAMP_MOTIF));
            assertTrue(indispos.lignes.isEmpty());
        }
        try {
            service.declarerIndisponibilite(new IndisponibiliteRequest(null, null, null));
            fail("Une ValidationException était attendue");
        } catch (ValidationException attendue) {
            assertTrue(attendue.getErreurs().containsKey(IndisponibiliteValidator.CHAMP_DEBUT));
            assertTrue(attendue.getErreurs().containsKey(IndisponibiliteValidator.CHAMP_FIN));
        }
    }

    public void testPeriodePasseeRefusee() {
        LocalDateTime hier = LocalDateTime.now().minusDays(1);
        try {
            service.declarerIndisponibilite(new IndisponibiliteRequest(hier.minusHours(2), hier, null));
            fail("Une période passée doit être refusée");
        } catch (ValidationException attendue) {
            assertEquals("La période est déjà passée.", attendue.getErreurs().get(IndisponibiliteValidator.CHAMP_FIN));
        }
    }

    public void testUneIndisponibiliteBloqueLesNouveauxRendezVous() {
        service.declarerIndisponibilite(new IndisponibiliteRequest(
                LUNDI.plusDays(1).atTime(8, 0), LUNDI.plusDays(1).atTime(12, 0), "Formation"));
        RendezVousServiceImpl rendezVous = new RendezVousServiceImpl(rdv, new UnPatient(), indispos, SANS_BASE);

        ResponseDTO<RendezVousDTO> refuse = rendezVous.planifierRdv(
                new RendezVousRequestDTO(1L, LUNDI.plusDays(1), LocalTime.of(10, 0)));
        assertFalse(refuse.succes());
        assertEquals("Le médecin est indisponible sur ce créneau.", refuse.message());

        // 7 h 45 - 8 h 15 touche le début de l'indisponibilité : refusé aussi.
        assertFalse(rendezVous.planifierRdv(
                new RendezVousRequestDTO(1L, LUNDI.plusDays(1), LocalTime.of(8, 0))).succes());
        // L'après-midi reste libre.
        assertTrue(rendezVous.planifierRdv(
                new RendezVousRequestDTO(1L, LUNDI.plusDays(1), LocalTime.of(14, 0))).succes());
    }

    public void testSupprimerLibereLeCreneau() {
        DeclarationIndisponibilite d = service.declarerIndisponibilite(new IndisponibiliteRequest(
                LUNDI.plusDays(1).atTime(8, 0), LUNDI.plusDays(1).atTime(12, 0), null));
        service.supprimerIndisponibilite(d.indisponibilite().id());
        assertTrue(indispos.lignes.isEmpty());
        RendezVousServiceImpl rendezVous = new RendezVousServiceImpl(rdv, new UnPatient(), indispos, SANS_BASE);
        assertTrue(rendezVous.planifierRdv(
                new RendezVousRequestDTO(1L, LUNDI.plusDays(1), LocalTime.of(10, 0))).succes());
        try {
            service.supprimerIndisponibilite(999L);
            fail("Indisponibilité introuvable");
        } catch (IllegalArgumentException attendue) {
            assertEquals("Indisponibilité introuvable.", attendue.getMessage());
        }
    }

    // ----- dépôts en mémoire -----

    private static final class MemoireRdv implements RendezVousRepository {
        private final List<RendezVous> lignes = new ArrayList<>();
        private long sequence = 1;

        void ajouter(LocalDate date, LocalTime heure, String statut) {
            save(RendezVous.builder().patientId(1L).dateRendezVous(date).heureRendezVous(heure).statut(statut).build());
        }

        @Override public List<RendezVousAConfirmer> findAConfirmer(LocalDate depuis) { return List.of(); }
        @Override public void verrouillerPlanning(Connection cn) {  }
        @Override public RendezVous save(RendezVous r, Connection cn) { return save(r); }
        @Override public void update(RendezVous r, Connection cn) { update(r); }
        @Override public RendezVous findById(Long id, Connection cn) { return findById(id); }
        @Override public List<RendezVous> findActifsDuJour(LocalDate d, Connection cn) { return findActifsDuJour(d); }
        @Override public long compterRendezVous(LocalDate d, LocalDate f) { return 0; }
        @Override public long compterPatientsRecus(LocalDate d, LocalDate f) { return 0; }
        @Override public long compterRendezVousDuJour(LocalDate date) { return 0; }
        @Override public RendezVous save(RendezVous r) { r.setIdRendezVous(sequence++); lignes.add(r); return r; }
        @Override public void update(RendezVous r) { }
        @Override public RendezVous findById(Long id) {
            return lignes.stream().filter(r -> r.getIdRendezVous().equals(id)).findFirst().orElse(null);
        }
        @Override public List<RendezVous> findActifsDuJour(LocalDate date) {
            return lignes.stream().filter(r -> r.getDateRendezVous().equals(date)
                    && !"ANNULE".equals(r.getStatut()) && !"ABSENT".equals(r.getStatut())).toList();
        }
        @Override public List<RendezVousDuJour> findAgendaDuJour(LocalDate date) {
            return lignes.stream().filter(r -> r.getDateRendezVous().equals(date))
                    .map(r -> new RendezVousDuJour(r.getIdRendezVous(), r.getPatientId(), "Alami", "Sara",
                            r.getHeureRendezVous(), r.getStatut()))
                    .toList();
        }
    }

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

    private static final class MemoireIndispo implements IndisponibiliteRepository {
        private final List<Indisponibilite> lignes = new ArrayList<>();
        private long sequence = 1;

        @Override public Indisponibilite save(Indisponibilite i) { i.setIdIndisponibilite(sequence++); lignes.add(i); return i; }
        @Override public List<Indisponibilite> findChevauchant(LocalDateTime debut, LocalDateTime fin) {
            return lignes.stream().filter(i -> i.getDebut().isBefore(fin) && i.getFin().isAfter(debut)).toList();
        }
        @Override public Indisponibilite findById(Long id) {
            return lignes.stream().filter(i -> i.getIdIndisponibilite().equals(id)).findFirst().orElse(null);
        }
        @Override public void deleteById(Long id) { lignes.removeIf(i -> i.getIdIndisponibilite().equals(id)); }
    }

    private static final class UnPatient implements PatientRepository {
        @Override public Patient findById(Long id) { return Patient.builder().id(id).nom("Alami").prenom("Sara").archive(false).build(); }
        @Override public Patient save(Patient p) { return p; }
        @Override public Patient save(Patient p, Connection c) { return p; }
        @Override public List<Patient> findAll() { return List.of(); }
        @Override public void update(Patient p) { }
        @Override public void updateArchiveStatus(Long id, boolean archive) { }
        @Override public List<Patient> searchByNomOrTelephone(String terme) { return List.of(); }
        @Override public PageResult<Patient> searchPage(String terme, int page, int taille) { return null; }
    }
}
