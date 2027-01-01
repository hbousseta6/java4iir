# Recette consultations et facturation - 24/12/2026

Référence de départ : `8cfab6f` sur `feat/achraf`, après la PR #33.
Changements vérifiés : contrôleur Consultation, raccordement IoC/navigation,
charte de l'écran Consultation et tests intermodules.

## Résultats

| Contrôle | Résultat |
| --- | --- |
| Compilation avec Java 25 et suite existante | 228 tests, 0 échec, 0 erreur ; JAR construit |
| Recette contrôleurs/services/MySQL | 10 tests réussis dans `dentalsoft_recette_test` sur 3309 |
| Patient + dossier, RDV, arrivée, passage en cours | Créés par les services réels ; mêmes identifiants conservés |
| Facturation des interventions 400 + 450 | 850 MAD, facture validée, paiement intégral, reste 0 |
| Encaissements et indicateurs | Variation de caisse +850 MAD ; rapport financier cohérent ; consultation comptée |
| Consultation clôturée | Observation et ajout/suppression d'intervention refusés ; données conservées |
| Doublon de consultation | Refusé ; une seule consultation pour le RDV |
| Nouvelle génération d'une facture existante | Même ID et numéro ; aucune nouvelle facture ni consommation de séquence |
| Facture soldée | Encaissement supplémentaire refusé ; un seul paiement de 850 MAD |
| Droits médicaux | Secrétaire : lecture, liste, modification et clôture refusées |
| Droits financiers | Médecin : consultation autorisée, génération/validation/annulation/encaissement refusés |
| Catalogue modifié après validation | Tarif changé de 400 à 999 ; interventions et facture conservées à 850 |
| Protection SQL des montants figés | Modifications du total et des lignes refusées par MySQL |
| Paiement partiel | 300 payés, reste 550 ; doublon et dépassement refusés ; solde de 550 accepté |
| Annulation après paiement partiel | Refusée ; paiements conservés |
| Réimpression | Deux rendus du même document ; nombre de factures inchangé |
| Consultation EN_COURS / VALIDEE en Swing | Observation et boutons activés/désactivés selon le statut |
| Charte | Consultation utilise Charte/ElementsVue ; interventions déjà harmonisées ; facture conservée |
| Rendu Swing | Consultation contrôlée à 960 et 1080 px ; facture à 1180 px ; aucun bouton hors cadre |

Les tests MySQL passent par les vrais contrôleurs, services et repositories. Ils
utilisent des patients, actes et RDV fictifs propres à chaque test. Les RDV de
recette sont placés sur des journées futures libres ; le scénario manuel du jour
a été vérifié séparément avec Achraf. Aucun effacement de la base de démonstration.

Le rendu de facture est testé en mémoire par le même `Printable` que l'impression.
La sortie vers une imprimante physique reste à vérifier sur le poste de soutenance.
La recette automatique ne remplace pas la dernière répétition manuelle sur le JAR livré.

## Rejouer

Prérequis : Docker Desktop, base de démonstration démarrée sur 3309 et Java local 25 ou plus.

```powershell
.\scripts\tester-recette.ps1
```

Le script compile et lance les tests unitaires avec Java 25 dans Docker, puis lance
les dix tests MySQL avec le Java local. La configuration `application.recette.properties`
est générée depuis la configuration de démonstration et reste ignorée par Git.
La préparation est réutilisable ; elle ne purge pas les données des exécutions précédentes.

## Livraison et relecture

| Ticket / action | État technique | Suite |
| --- | --- | --- |
| SCRUM-147 : ConsultationController | Réalisé et vérifié via IoC et recette MySQL | Relecture puis mise à jour Jira |
| SCRUM-148 : FactureController | Déjà intégré dans main par PR #33 | Conserver le contrat |
| SCRUM-144 : charte des écrans | Consultation harmonisée ; facture et interventions contrôlées | Faire confirmer le périmètre des « 3 écrans » par la relectrice |
| SCRUM-152 : versions SQL uniques | Réalisé dans 8cfab6f ; V2 à V11 uniques | Fusionner ce commit et les changements présents par PR |
| Relecture facturation | Preuves prêtes | Hiba Rachki |
| Relecture IoC / consultations | Preuves prêtes | Hiba Bousseta |
| Gel et soutenance | Version locale testée | Dernière répétition, Jira et accord de l'équipe |

Vérification Git du 24/12 : `origin/main` pointe sur `3b27f65` ; `8cfab6f`
est présent sur `origin/feat/achraf` et pas encore sur `origin/main`.
Les modifications préexistantes de l'IDE et du commentaire de FacturationServiceImpl
ont été conservées et ne font pas partie de cette intervention.
