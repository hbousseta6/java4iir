# Identité visuelle de Dental Soft

![Planche de marque](planche-marque.png)

## L'idée

Le symbole est une **molaire dessinée d'un trait souple**, avec une **courbe cuivre** qui part du creux de la dent.
Le vert foncé donne le sérieux d'un outil médical, le cuivre apporte la chaleur d'un cabinet.
Le tracé vient du logo choisi par l'équipe. Le nom est écrit dans la même police que ce logo, Marcellus.

- Nom : **Dental Soft**, en deux mots.
- Slogan : **Smarter Dental Care.** avec le point final. Il apparaît à la connexion et dans « À propos »,
  pas sur chaque écran.

## Quel fichier utiliser

Les fichiers vectoriels sont dans `src/main/resources/images/marque/`. L'application les dessine directement.

| Besoin | Fichier |
| --- | --- |
| Logo principal | `logo-vertical.svg` (et `-blanc` sur fond foncé) |
| Logo horizontal (barre du haut, documents) | `logo-horizontal.svg` (et `-blanc` sur fond foncé) |
| Logo avec le slogan | `logo-horizontal-slogan.svg`, `logo-vertical-slogan.svg` (et `-blanc`) |
| Symbole seul | `symbole.svg` (et `-blanc`) |
| Une seule couleur (tampon, fax, gravure) | `logo-horizontal-monochrome.svg`, `logo-vertical-monochrome.svg`, `symbole-monochrome.svg` |
| Icône de l'application, 40 px et plus | `icone-app.svg` |
| Icône de 16 à 32 px, favicon | `icone-app-petite.svg` : symbole plus grand et trait plus épais |
| Fond de l'écran de connexion | `symbole-filigrane.svg` |

Les images PNG (documents, présentations), `favicon.ico` et `favicon-32.png` (raccourci Windows, futur site web)
sont dans ce dossier.

## Règles

- Laisser autour du logo un espace vide au moins égal à la moitié de la largeur du symbole.
- Largeur minimale : 96 px pour le logo horizontal, 16 px pour l'icône.
- Ne pas étirer, incliner, ajouter une ombre ou un dégradé, ni changer les couleurs.
- Le logo garde ses couleurs dans tous les thèmes. Seul le fond décide entre la version foncée et la version blanche.

## Couleurs

| Nom | HEX | Usage |
| --- | --- | --- |
| Nuit | `#0F3D44` | Couleur principale : dent du symbole, titres, icônes |
| Action | `#0C7C88` | Boutons principaux, menu actif, liens, contour du champ actif |
| Action, survol | `#095F6A` | Bouton principal sous la souris |
| Cuivre | `#B9785A` | Courbe du symbole, filet des documents. Pas pour du texte. |
| Cuivre clair | `#DD9F80` | Courbe du symbole sur fond foncé |
| Brume | `#E1F2F4` | Pastilles, en-têtes de tableau, survol |
| Fond | `#F5F8F9` | Fond des écrans |
| Gris clair | `#EDF1F3` | Lignes des tableaux |
| Bordure | `#DAE4E7` | Cartes et champs |
| Texte | `#0B2E38` | Texte courant |
| Texte secondaire | `#56707A` | Sous-titres et légendes |
| Blanc | `#FFFFFF` | Cartes, texte sur les boutons |

Le texte blanc sur « Action » a un contraste de 4,9 (la norme WCAG AA demande 4,5).
Dans le code : `ThemeApp.TURQUOISE`, `Charte`, `Theme` et `Marque`.

## Typographie

| Usage | Police | Taille |
| --- | --- | --- |
| Nom dans le logo | Marcellus (licence OFL), tracé dans le SVG | |
| Titre d'écran | Manrope Bold | 24 à 30 |
| Grands chiffres | Manrope Bold | 20 et plus |
| Titre de carte | Manrope Bold | 16 |
| Texte, menus, tableaux | Inter | 14 |
| Informations secondaires | Inter | 12 |

Les polices sont livrées avec l'application dans `src/main/resources/fonts/` (licence libre OFL, texte joint).
Ce sont des versions réduites aux caractères latins, renommées « Inter DS » et « Manrope DS ». Les autres caractères,
l'arabe par exemple, viennent des polices du système. Dans le code : `Typographie`.
