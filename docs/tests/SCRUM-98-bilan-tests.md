# SCRUM-98 : campagne de tests BF / BNF et bilan

Deux campagnes : celle du **30/12/2026** (ci-dessous, à jour) et celle du **07/12/2026** (gardée pour l'historique).

## Campagne du 30/12/2026

Code testé : `main` (commit `4497fdf`) + compléments SCRUM-72, 92, 98, 105, 106 et 124.
Environnement : Linux, JDK 25, MySQL 8.0.46 (bases jetables), H2 2.2.220 en mémoire.
Les classes ont été compilées et lancées directement avec JUnit, sans Maven.

**Tous les tests automatiques passent. Les 7 échecs BNF-01 du 07/12 sont corrigés.**

| Tests | Exécutés | Réussis | Échoués |
|---|---|---|---|
| Automatiques sans base | 259 | 259 | 0 |
| Intégration (`*IT`, MySQL et H2) | 20 | 20 | 0 |
| Bout en bout BF / BNF (`CampagneBfBnfIT`) | 20 | 20 | 0 |
| **Total** | **299** | **299** | **0** |

### Ce qui a été ajouté depuis le 07/12

| Exigence | Ce qui est vérifié | Test | Résultat |
|---|---|---|---|
| BNF-01 | Chaque service refuse lui-même une action non autorisée | `CampagneBfBnfIT` | Conforme (était non conforme) |
| CA-18 / RG-05 | Deux réservations du même créneau au même instant, 20 fois : une seule acceptée | `testCA18DeuxReservationsSimultaneesUneSeuleAcceptee` | Conforme (échouait avant le verrou) |
| CA-30 / RG-10 | Deux paiements du solde au même instant : un seul accepté | `testCA30DeuxPaiementsSimultanesUnSeulAccepte` | Conforme |
| CA-12 | Le médecin voit le dossier complet, la secrétaire est refusée | `testCA12LeMedecinVoitLeDossierComplet` | Conforme |
| BF-36 | Factures filtrées par période et statut, total cohérent | `testBF36FacturesFiltreesEtPaginees` | Conforme |
| BNF performances | Recherche sur 1 000 patients < 2 s ; indicateurs d'activité < 3 s | `testBNFPerformancesRechercheEtTableauDeBord` | Conforme : 15 ms et 41 ms |
| MySQL arrêté | L'erreur est signalée à l'écran, qui propose « Réessayer » | `testBaseArreteeSignaleeALEcran` | Conforme |

### Limites connues

- La table `rendez_vous` n'a ni médecin, ni heure de fin, ni motif. L'agenda est commun au cabinet et un RDV dure
  toujours 30 min. Le verrou porte donc sur tous les médecins à la fois.
- « Réessayer » existe dans les écrans Rendez-vous et Caisse, pas encore dans la liste des patients.
- La performance est mesurée sur la base locale et sur les services, pas sur l'affichage des écrans.
- Les tests manuels M1 à M8 (partie 4) restent à faire.

---

## Campagne du 07/12/2026 (historique)

Campagne du 07/12/2026, branche `ihssan` (commit `eed395b` + charte SCRUM-143 de la liste des patients et du menu principal).
Environnement : Windows 11, JDK 25, MySQL 8.4 (conteneur jetable), H2 2.3.232 en mémoire.

## 1. Bilan

**Les fonctions testées marchent. BNF-01 n'est pas respectée : 6 services ne vérifient pas les droits.**

| Tests | Exécutés | Réussis | Échoués |
|---|---|---|---|
| Automatiques sans base (`mvn test`) | 127 | 127 | 0 |
| Intégration existants (`*IT`) | 19 | 19 | 0 |
| Bout en bout BF / BNF (`CampagneBfBnfIT`, nouveau) | 15 | 8 | 7 |
| **Total** | **161** | **154** | **7** |

Les tests manuels des écrans (partie 4) restent à faire.

## 2. Résultats par exigence

Seuls les numéros cités dans le code sont repris ici. **À compléter avec la liste officielle des BF / BNF du cahier des charges.**

| Exigence | Ce qui est vérifié | Tests | Résultat |
|---|---|---|---|
| BF-31 / CA-31 (US-14) | Facture de 850 MAD, paiement de 300, reste 550, puis solde | `CaisseServiceTest`, `CampagneBfBnfIT` | Conforme |
| PV-07 | Le médecin consulte la facturation mais n'encaisse pas | `CaisseServiceTest`, `FacturationServiceTest`, `CampagneBfBnfIT` | Conforme |
| **BNF-01** | Chaque service refuse lui-même une action non autorisée | `SecuriteDroitsTest`, `CampagneBfBnfIT` | **Non conforme** (partie 3) |
| BNF-03 / RG-01 (US-02) | Patient et dossier créés ensemble, ou aucun des deux | `PatientServiceTransactionTest`, `CampagneBfBnfIT` | Conforme |
| US-03 | Recherche, modification et archivage d'un patient | `PatientServiceModificationTest`, `PatientRepositorySearchPageIT`, `CampagneBfBnfIT` | Conforme |
| US-04 / CA-15, CA-16 | Agenda par période, indisponibilités | `AgendaServiceTest` | Conforme |
| US-05 / CA-18 | Rendez-vous sans chevauchement, créneau libéré après annulation | `RendezVousServiceTest`, `CampagneBfBnfIT` | Conforme |
| CA-01 | Connexion ; compte inactif ou mauvais mot de passe refusé | `AuthServiceTest`, `CampagneBfBnfIT` | Conforme |
| CA-02 / RG-03 | Aucun droit après déconnexion | `SecuriteDroitsTest` | Session conforme, mais voir BNF-01 |
| PV-09 | Mots de passe hachés (BCrypt, coût 12) | `BCryptPasswordEncoderTest` | Conforme |
| US-08 | Consultation liée au bon dossier, verrouillée après clôture | `ConsultationServiceTest`, `ConsultationRepositoryIT` | Conforme |
| US-09, US-10, US-11 | Actes, ordonnances, certificats | `HoudaIntegrationContextTest`, `HoudaModulesIT` | Conforme |
| US-18 / CA-04 à CA-07 | Comptes, rôles, paramètres du cabinet | `GestionComptesServiceTest`, `UtilisateurFormValidatorTest` | Conforme |
| Facturation | Numéros uniques, montants figés, annulation, accès simultanés | `FacturationServiceTest`, `FacturationRepositoryIT` | Conforme |
| File d'attente | Ordre d'arrivée, sortie de file | `FileAttenteServiceTest`, `FileAttenteRepositoryIT` | Conforme (droits : voir BNF-01) |
| Charges | Ajout, pagination, totaux | `ChargeServiceTest`, `ChargeRepositoryPaginationIT` | Conforme (droits : voir BNF-01) |

## 3. Anomalies : BNF-01

Les menus et boutons sont bien masqués selon le rôle, donc un utilisateur ne peut pas atteindre ces fonctions par les écrans prévus.
Mais le service répond sans vérifier la session ni le rôle, alors que BNF-01 l'exige.

| N° | Service | Constat | Droit à exiger | Gravité |
|---|---|---|---|---|
| A1 | `PatientServiceImpl.getDossierPourMedecin` | La secrétaire obtient le dossier médical | `GERER_DOSSIER_MEDICAL` | Haute |
| A2 | `ChargeServiceImpl` (lecture) | La secrétaire lit les charges | `GERER_CHARGES` | Haute |
| A3 | `PatientServiceImpl` (autres méthodes) | Répond sans session | `GERER_PATIENTS` | Moyenne |
| A4 | `RendezVousServiceImpl` | Répond sans session | `GERER_AGENDA` | Moyenne |
| A5 | `FileAttenteServiceImpl` | Répond sans session | `GERER_AGENDA` | Moyenne |
| A6 | `DashboardServiceImpl` | Répond sans session | `CONSULTER_TABLEAU_BORD` | Moyenne |
| A7 | `UtilisateurServiceImpl.findAll` | Liste les utilisateurs sans session | À décider : sert aussi à choisir le médecin référent | Moyenne |

Correction : appeler `Session.getInstance().exiger(Droit.…)` au début de chaque méthode, comme dans `AgendaServiceImpl`,
puis ouvrir une session dans les tests unitaires de ces services.

## 4. Tests manuels des écrans (à faire)

| N° | Compte | Action | Résultat attendu | Résultat |
|---|---|---|---|---|
| M1 | `secretaire` | Se connecter | Pas de section « Médical », ni charges, ni comptes | |
| M2 | `medecin` | Se connecter | Les 4 sections du menu sont visibles | |
| M3 | `secretaire` | Créer un patient sans nom, puis avec un nom | Erreur sous le champ, puis patient créé | |
| M4 | `secretaire` | Archiver ce patient, puis le modifier | Badge « Archivé », modification refusée | |
| M5 | `secretaire` | Placer deux rendez-vous sur le même créneau | Le second est refusé | |
| M6 | `secretaire` | Encaisser une partie d'une facture validée | Le reste à payer est mis à jour | |
| M7 | `medecin` | Ouvrir la Caisse | Lecture seule, pas de bouton « Encaisser » | |
| M8 | les deux | Se déconnecter | Retour à l'écran de connexion | |

## 5. Relancer la campagne

- Sans base : `mvn test`.
- `CampagneBfBnfIT` : créer une base jetable `campagne_test` avec `schema.sql` puis `seed.sql`
  (en remplaçant `dental_ops_db` par `campagne_test`), préparer un `application.properties` qui pointe dessus,
  puis lancer la classe avec `-Ddentalsoft.config=<ce fichier>`. Le test refuse toute autre base.
- Les autres `*IT` sur MySQL utilisent de la même façon `facturation_test`, `consultation_us08_test` et `houda_integration_test`.
- Les `*IT` sur H2 demandent un `application.properties` avec l'URL H2 écrite dans la classe de test.
