# Base de demonstration DentalSoft

Cette installation utilise un conteneur et un volume propres au projet Compose
`dentalsoft-demo`. La base de travail habituelle reste sur son port initial.
Le port local de demonstration est `127.0.0.1:3309`.

Depuis le dossier du projet, avec Docker Desktop demarre :

```powershell
.\scripts\preparer-demo.ps1
docker compose --env-file .env.demo -f docker-compose.demo.yml up -d --wait --wait-timeout 120
java "-Ddentalsoft.config=application.demo.properties" -jar .\target\DentalSoft.jar
```

Le JAR doit avoir ete compile avec le code courant (`docker compose --profile build run --rm build`).
Les fichiers `.env.demo` et `application.demo.properties` sont generes localement
et ignores par Git. Le script conserve le meme secret MySQL lors d'une nouvelle
execution ; conserver ces fichiers avec le volume de demonstration.

## Donnees et comptes

Au premier demarrage uniquement, MySQL execute le schema complet, le seed courant,
puis `database/demo/catalogue_e2e.sql`. Les actes `DEMO - Soin conservateur` et
`DEMO - Extraction` coutent 400 et 450 MAD : quantite 1 de chaque pour 850 MAD.
Les RDV historiques du seed sont dates de novembre ; le scenario de presentation
creera un nouveau patient et un RDV a la date de presentation.

| Identifiant | Mot de passe applicatif | Role |
| --- | --- | --- |
| medecin | Medecin123! | Medecin |
| secretaire | Secretaire123! | Secretaire |
| admin | Admin123! | Administrateur |
| inactif | Inactif123! | Compte inactif, connexion refusee |

Ces mots de passe sont ceux des comptes fictifs du seed ; ils sont distincts du
secret MySQL genere.

## Arret et reprise

```powershell
docker compose --env-file .env.demo -f docker-compose.demo.yml stop
docker compose --env-file .env.demo -f docker-compose.demo.yml up -d --wait
```

Les donnees sont conservees. Ne pas utiliser `down -v` pour un arret ordinaire.

## Migrations

Une installation neuve utilise le schema complet ; les scripts incrementaux de
`database/migrations` ne doivent pas etre rejoues sur cette base neuve.
La migration cabinet conserve le numero V10 ; son ancien doublon V8 a ete retire.
Les complements Houda sont renommes V11 pour eviter le doublon de V10.
Sur une ancienne base, un script deja applique ne doit pas etre rejoue au seul
motif de son renommage : les ALTER TABLE correspondants ne sont pas idempotents.

## Recette et presentation

La recette automatique utilise une autre base, `dentalsoft_recette_test`, dans le
conteneur de demonstration. Les patients et factures de presentation sont conserves.

```powershell
.\scripts\tester-recette.ps1
```

Voir [le bilan de recette](../tests/recette-achraf-2026-12-24.md) pour les controles et leurs limites.

Parcours manuel : secretaire cree le patient et son RDV, enregistre l'arrivee ;
medecin passe en cours, cree la consultation, saisit l'observation et ajoute les
deux actes DEMO (400 + 450), puis cloture ; secretaire genere et valide la facture
de 850 MAD, previsualise et encaisse 850 ; verifier le recu, le reste nul et les indicateurs.
Lors d'une repetition hors horaires, utiliser un RDV fictif du jour prepare en amont,
sans affaiblir le refus de reservation dans le passe.
