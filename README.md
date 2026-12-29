<img src="docs/identite-visuelle/logo-horizontal-slogan.png" alt="Dental Soft - Smarter Dental Care." width="420">

# Dental Soft (java4iir)

Application desktop (Swing) de gestion de cabinet dentaire, avec base de donnees MySQL.

## Prerequis

- [Docker Desktop](https://www.docker.com/products/docker-desktop/) installe et lance
- Un **JRE/JDK 25** en local pour lancer l'application (l'UI Swing s'affiche en natif, pas dans un conteneur)
- Un port disponible pour MySQL (3307 par défaut, configurable comme indiqué dans *Dépannage*).

### Configurer IntelliJ (a faire une seule fois)

Le projet est compile en Java 25 : IntelliJ doit utiliser un **JDK 25 ou plus recent**.

1. `File > Project Structure > Project` : **SDK** = un JDK 25+ (sinon `Add SDK > Download JDK`, version 25, Eclipse Temurin), **Language level** = *SDK default*.
2. `Modules > Dependencies` : **Module SDK** = *Project SDK*.
3. `Apply > OK`, puis panneau **Maven > Reload**.

### Configurer JDBC et les composants IoC

Au premier lancement, depuis la racine du projet, créez votre configuration locale avec PowerShell.

```powershell
if (!(Test-Path src/main/resources/application.properties)) {
    Copy-Item src/main/resources/application.properties.example src/main/resources/application.properties
}
```

Dans la copie, réglez `dataSource.url` sur le port publié par Docker et `dataSource.pass` sur le mot de passe configuré pour MySQL (les anciennes clés `DataSource.*` restent acceptées). Le fichier local est ignoré par Git. Les clés `repository.*`, `service.*` et `controller.*` indiquent les classes que le contexte instancie au démarrage.

L'application cherche `application.properties` dans cet ordre : chemin donné avec `-Ddentalsoft.config=...`, dossier courant, dossier du JAR, puis `src/main/resources` (lancement depuis IntelliJ).

## 1. Demarrer la base de donnees

```bash
docker compose up -d
```

Cela lance uniquement MySQL 8.4 (le service `build` est derriere un profil et n'est pas demarre par
cette commande) et execute automatiquement `src/main/resources/sql/schema.sql` puis `seed.sql`
(uniquement au premier demarrage). La base est accessible sur `127.0.0.1:3307`, comme attendu par
`src/main/resources/application.properties`.

Comptes de test crees par le seed :

| Login        | Mot de passe     | Role           | Actif |
|--------------|------------------|----------------|-------|
| medecin      | Medecin123!      | MEDECIN        | oui   |
| secretaire   | Secretaire123!   | SECRETAIRE     | oui   |
| admin        | Admin123!        | ADMINISTRATEUR | oui   |
| inactif      | Inactif123!      | SECRETAIRE     | non (connexion refusee) |

Pour tout repartir de zero (supprime les donnees et rejoue les scripts SQL) :

```bash
docker compose down -v
docker compose up -d
```

## 2. Compiler le projet

Pour que tout le monde compile avec exactement le meme JDK (25) et la meme version de Maven,
sans devoir les installer en local :

```bash
docker compose --profile build run --rm build
```

Le `.jar` est genere directement dans `target/` sur la machine (le dossier du projet est monte
dans le conteneur), comme pour un build local classique.

Pour verifier les versions utilisees par l'image :

```bash
docker compose run --rm build mvn -v
```

## 3. Lancer l'application

L'application est une UI Swing : elle se lance en natif sur la machine (pas dans Docker), et se
connecte a la base MySQL qui tourne dans le conteneur.

```bash
mvn exec:java "-Dexec.mainClass=ma.dental_ops.App"
```

ou via votre IDE, en executant directement la classe `App`.

### Lancer le JAR executable

`mvn -B clean package` (ou la commande Docker de l'etape 2) produit `target/DentalSoft.jar`, qui
contient deja ses dependances. La configuration de la base n'est **pas** dans le JAR : elle reste
dans un fichier `application.properties` place a cote.

```powershell
mkdir livraison
Copy-Item target/DentalSoft.jar livraison/
Copy-Item src/main/resources/application.properties.example livraison/application.properties
# adapter dataSource.url, dataSource.user et dataSource.pass dans livraison/application.properties
cd livraison
java -jar DentalSoft.jar
```

Pour utiliser un fichier place ailleurs :

```powershell
java -Ddentalsoft.config=C:\chemin\application.properties -jar DentalSoft.jar
```

## Versions des migrations

Les migrations incrementales ont des versions uniques de V2 a V12.
Le cabinet utilise `V10__cabinet.sql` : les anciens scripts V5/V8 du cabinet
correspondent au meme contenu et ne doivent pas etre rejoues s'ils ont deja ete appliques.
Les complements Houda utilisent `V11__complements_houda.sql` (ancien V10).
`V12__role_administrateur.sql` ajoute le role ADMINISTRATEUR et un premier compte `admin` :
sans cette migration, plus personne ne peut gerer les comptes sur une base existante.

Sur une base existante, executer uniquement les migrations manquantes, dans l'ordre
numerique, apres sauvegarde. Une installation neuve utilise directement
`src/main/resources/sql/schema.sql`, puis `seed.sql`.

## Identite visuelle

Logos, couleurs, polices et regles d'utilisation : [docs/identite-visuelle/README.md](docs/identite-visuelle/README.md).

## Demonstration isolee

Le guide [docs/demo/README.md](docs/demo/README.md) decrit la base de demonstration
sur le port 3309, sa configuration locale et les comptes fictifs. Cette base
dispose de son propre volume et d'un catalogue permettant le scenario a 850 MAD.

## Depannage
### Interventions, médicaments, ordonnances et certificats (US-09, US-10, US-11)

Sur une base déjà créée, exécuter une seule fois la migration
`database/migrations/V11__complements_houda.sql` (après V9). Elle ajoute la dent FDI / zone et
le libellé figé des interventions, l'état actif des médicaments, le nom figé des lignes
d'ordonnance, les dates d'émission et le statut BROUILLON / EMIS des certificats.
Les nouvelles installations reçoivent ces colonnes directement par le schéma.

### Consultations médicales (US-08)

Sur une base existante, exécuter une seule fois la migration
`database/migrations/V5__consultation_statut.sql` dans la base de l'application.
Les nouvelles installations utilisent directement le schéma actualisé.
Les consultations antérieures reçoivent le statut `EN_COURS`.

Ajouter cette ligne à votre `application.properties` local après la mise à jour.

```properties
service.consultation=ma.dental_ops.service.implementation.ConsultationServiceImpl
```

Se connecter comme médecin, ouvrir **Consultations médicales**, saisir un numéro
de dossier et charger son historique. Pour créer une consultation, saisir aussi
un numéro de RDV appartenant au patient de ce dossier. Sélectionner la consultation,
saisir puis enregistrer l'observation. Le bouton **Clôturer (VALIDEE)** rend
la consultation définitivement non modifiable. Le menu et les opérations
cliniques sont réservés au médecin.

Les tests JDBC `ConsultationRepositoryIT` exigent une base jetable nommée
`consultation_us08_test` et recréent uniquement leurs trois tables de test.
Pour les lancer, placer un `application.properties` dédié en premier dans le
classpath, suivi de `target/test-classes`, `target/classes`, JUnit et du pilote
MySQL, puis exécuter `junit.textui.TestRunner ma.dental_ops.ConsultationRepositoryIT`.


- **"Impossible de se connecter a la base de donnees"** : verifiez que le conteneur `mysql` tourne
  (`docker compose ps`) et qu'aucun autre service n'occupe deja le port `3307`.
- **Les comptes de test n'existent pas** : le volume MySQL existait deja avant l'ajout des scripts
  d'init. Faites `docker compose down -v` puis `docker compose up -d` pour repartir propre.
- **`Cannot compile module ... JVM target 25` / `UnsupportedClassVersionError`** : IntelliJ utilise un JDK trop ancien (ex. 17). Voir *Configurer IntelliJ* ci-dessus.
- **Port 3307 occupé**. Pour utiliser par exemple `3308`, publiez `3308:3306` dans votre configuration Compose locale et utilisez `jdbc:mysql://127.0.0.1:3308/dental_ops_db` dans votre `application.properties`. Vérifiez le port effectif avec `docker compose port mysql 3306` après le démarrage.
- **`Unknown column 'email'` ou table introuvable** : l'application parle a une ancienne base (souvent un MySQL local sur 3307, voir ci-dessus) ou a un ancien volume Docker : `docker compose down -v` puis `docker compose up -d`.
