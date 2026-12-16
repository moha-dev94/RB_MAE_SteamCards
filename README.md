# Steam Cards

Jeu de cartes à collectionner pour Android où **chaque carte est un vrai jeu Steam**.
On ouvre des paquets de 5 ou 10 cartes pour compléter son album, puis on affronte l'ordinateur
dans un duel de quiz : reconnaître ses propres jeux à partir de leur description.

| Accueil | Boutique | Album | Duel |
| --- | --- | --- | --- |
| ![Accueil](docs/captures/accueil.png) | ![Boutique](docs/captures/boutique.png) | ![Album](docs/captures/album.png) | ![Duel](docs/captures/duel.png) |

_(Captures prises sur l'émulateur, en mode clair.)_

## Installation

**Prérequis :** Android Studio 2026.2 ou plus récent (il embarque le JDK 25 utilisé par Gradle),
Android SDK 37.1 (Android Studio le propose au premier build). Téléphone ou émulateur Android 8.0+ (`minSdk` 26).

1. Cloner le dépôt : `git clone https://github.com/moha-dev94/RB_MAE_SteamCards.git`
2. L'ouvrir dans Android Studio (**File → Open**) et attendre la synchronisation Gradle.
3. Lancer la configuration `app` sur un émulateur ou un téléphone.

À chaque lancement, l'application affiche la page de connexion (voir « Compte » plus bas).
Au premier lancement, elle télécharge ensuite le catalogue (connexion Internet nécessaire).
Ensuite, l'album, le détail des cartes et les duels fonctionnent hors ligne.

## Fonctionnalités

| Écran | Ce qu'on y fait |
| --- | --- |
| Connexion | Se connecter, ou créer son compte si le nom est libre (hors décompte des 6 écrans) |
| Accueil | Voir son solde, ses paquets gratuits restants, la taille de l'album et le bilan des duels |
| Boutique | Ouvrir un paquet gratuit, un paquet Classique (5 cartes) ou un Grand paquet (10 cartes), avec animation |
| Album | Parcourir sa collection : filtre par rareté, recherche, tri, progression par rareté |
| Détail | Voir une carte en grand, sa description, l'ouvrir sur Steam, revendre un doublon |
| Préparation du duel | Choisir 3 cartes de son album |
| Duel | Répondre à 5 questions contre l'ordinateur et gagner des pièces |

L'application suit le thème clair ou sombre du téléphone et fonctionne hors ligne une fois le catalogue téléchargé.
En cas d'erreur réseau, un message et un bouton « Réessayer » s'affichent, sans perte de pièces.

## Règles du jeu

### Rareté — selon la popularité
Le catalogue SteamSpy contient les 5 000 jeux les plus possédés, classés du plus possédé au moins possédé.
Plus un jeu est populaire, plus sa carte est rare.

| Rareté | Rang | Part du catalogue |
| --- | --- | --- |
| Légendaire | 1 à 100 | 2 % |
| Épique | 101 à 500 | 8 % |
| Rare | 501 à 1 750 | 25 % |
| Commune | 1 751 à 5 000 | 65 % |

Les seuils sont des pourcentages du catalogue (`CardRules`) : changer le nombre de pages garde les mêmes proportions.

### Puissance — selon les avis Steam
`puissance = pourcentage d'avis positifs`, bornée entre 10 et 100 (10 si le jeu n'a aucun avis).
Un petit jeu adoré peut donc être une Commune très puissante.

### Pièces et paquets
- **500 pièces** au départ.
- **5 paquets gratuits toutes les 10 minutes** : le stock repasse à 5 à chaque nouvelle tranche de 10 minutes (10:00, 10:10, 10:20…).
- **Paquet Classique** : 5 cartes pour **100 pièces**. **Grand paquet** : 10 cartes pour **180 pièces**.
- Les cartes sont tirées au hasard dans le catalogue ; un jeu déjà possédé devient un doublon (« x2 » dans l'album).
- Si le Store Steam ne répond pas pour une seule carte, **rien n'est débité et rien n'est ajouté**.

### Album et doublons
- Filtre par rareté, recherche par nom, tri (popularité, nom, puissance, rareté) et progression de la collection par rareté.
- Un doublon peut être revendu depuis le détail de la carte (le dernier exemplaire ne se vend jamais) :

| Rareté | Prix de revente |
| --- | --- |
| Commune | 10 pièces |
| Rare | 25 pièces |
| Épique | 60 pièces |
| Légendaire | 150 pièces |

### Duel contre l'ordinateur
1. Le joueur choisit 3 cartes de son album ; l'ordinateur reçoit 3 jeux du catalogue.
2. 5 questions : « Quel jeu correspond à cette description ? » (le nom du jeu est masqué).
   4 propositions, dont 3 leurres pris dans l'album du joueur (complétés par le catalogue s'il en manque).
3. Bonne réponse : le joueur marque la puissance de la carte. À chaque question, l'ordinateur
   a une chance sur deux de marquer la puissance d'une de ses cartes.
4. Victoire : **+150 pièces**. Défaite ou égalité : **+50 pièces**.

Les valeurs se règlent à un seul endroit : `domain/rules/CardRules.kt` et `domain/rules/DuelEngine.kt`.

### Compte
- Page de connexion avec un nom (20 caractères maximum) et un mot de passe (non vide).
- Si le nom est libre, le compte est créé ; sinon, le mot de passe doit correspondre.
- Le mot de passe n'est jamais enregistré : seule son empreinte SHA-256 est stockée (table `account`).
- Limite connue : l'album, les pièces et les duels ne sont pas encore séparés par compte ; tous les comptes
  d'un même téléphone partagent la même partie.

## Architecture

MVVM simple, en un seul module, sans couche « UseCase » :

```
Écrans Compose  ──observent──▶  ViewModels (StateFlow<UiState>)
                                      │ appellent
                     ┌────────────────┴───────────────┐
                Repositories                    Règles du jeu (Kotlin pur)
        (CatalogRepository,                CardRules, PackDrawer,
         CollectionRepository,             QuestionGenerator, DuelEngine,
         PlayerRepository,                 AccountRules
         AccountRepository)
                     │
        ┌────────────┴────────────┐
   API (Retrofit)              Room (DAO)

Hilt fournit chaque couche à la suivante.
```

- Les **écrans** ne connaissent que leur ViewModel ; chaque écran est découpé en `XxxRoute`
  (récupère le ViewModel et son état) et `XxxScreen` (sans état, avec `@Preview` clair et sombre).
- Les **ViewModels** ne connaissent que les repositories et les règles du jeu.
- Seuls les **repositories** touchent aux API et à Room ; les erreurs réseau y sont attrapées
  et renvoyées sous forme de `Result`.
- Les **règles du jeu** sont en Kotlin pur (aucun import Android) : elles se testent sur le PC.

| Dossier (`app/src/main/java/com/steamcards/`) | Rôle |
| --- | --- |
| `data/remote` | API Retrofit (`SteamSpyApi`, `SteamStoreApi`) et leurs `dto/` (JSON) |
| `data/local` | Base Room : `entity/` (tables), `dao/` (requêtes), `SteamCardsDatabase`, `TransactionRunner` |
| `data/mapper` | Conversions DTO → Entity → modèle métier, décodage HTML des descriptions |
| `data/repository` | Interfaces + implémentations des quatre repositories (catalogue, collection, joueur, compte) |
| `domain/model` | Modèles métier : `GameCard`, `Rarity`, `Question`, `DuelState`, `PackPayment`… |
| `domain/rules` | `CardRules`, `PackDrawer`, `QuestionGenerator`, `DuelEngine`, `AccountRules` |
| `di` | Modules Hilt : base, réseau, repositories, horloge et hasard |
| `ui/navigation` | `Routes`, barre du bas, `AppNavHost` |
| `ui/theme` | Couleurs clair / sombre, typographie, couleurs des raretés |
| `ui/components` | `GameCardView`, `RarityStamp`, `LoadingState`, `ErrorState` |
| `ui/home`, `ui/shop`, `ui/album`, `ui/detail`, `ui/duelsetup`, `ui/duel` | Les 6 écrans principaux et leurs ViewModels |
| `ui/login` | Page de connexion et son ViewModel (hors décompte des 6 écrans, comme le prévoit le sujet) |

### Base de données (`steamcards.db`, version 3)

| Table | Contenu |
| --- | --- |
| `games` | Le catalogue SteamSpy (5 000 jeux) : rareté, puissance, description et image une fois la carte obtenue |
| `owned_cards` | L'album : une ligne par jeu possédé, `quantity` pour les doublons |
| `player` | Une seule ligne (id 1), créée avec la base : pièces, paquets gratuits pris dans la tranche de 10 minutes en cours, dernière synchro |
| `duel_results` | Historique des duels (bilan de l'accueil) |
| `account` | Comptes : nom et empreinte SHA-256 du mot de passe |

Les migrations `MIGRATION_1_TO_2` (nouveau système de paquets gratuits) et `MIGRATION_2_TO_3` (table `account`)
mettent la base à jour sans perdre l'album ni les pièces.

## Sources de données

| API | Utilisation | Limites | Comment l'application les respecte |
| --- | --- | --- | --- |
| [SteamSpy](https://steamspy.com/api.php) `request=all` | Catalogue des 5 000 jeux les plus possédés (5 pages de 1 000) | API non officielle ; propriétaires **estimés** par SteamSpy (pas des chiffres de Valve) ; 1 appel par minute | La 1re page suffit pour jouer ; les 4 suivantes arrivent en arrière-plan, **61 s** entre deux pages. Catalogue gardé dans Room ; nouvel appel **au plus une fois toutes les 24 h** ; si l'appel échoue, l'ancien catalogue est conservé |
| Store Steam `appdetails` | Description en français et image de chaque carte | API non documentée, nombre d'appels limité | Appelée **seulement pour les cartes d'un paquet** (une fois par jeu, même en double), jamais pour tout le catalogue ; résultat gardé dans Room |

Il n'y a pas de cache HTTP : c'est Room qui sert de cache, ce qui permet aussi de jouer hors ligne.

Chaque requête porte l'en-tête `User-Agent: SteamCards/1.0 (projet etudiant)`.

## Choix techniques

| Choix | Pourquoi |
| --- | --- |
| **Jetpack Compose + Material 3** | Interface déclarative en Kotlin, dark mode natif avec deux `ColorScheme`. |
| **MVVM + `StateFlow`** | L'état de l'écran survit à la rotation ; l'écran ne fait qu'afficher l'état et remonter les clics. |
| **State hoisting (`Route` / `Screen`)** | Les `XxxScreen` sans état se prévisualisent et se réutilisent sans ViewModel. |
| **Hilt** | Chaque classe reçoit ses dépendances au lieu de les créer : on peut les remplacer dans les tests. |
| **Room** | Cache hors ligne, requêtes vérifiées à la compilation, `Flow` qui met l'écran à jour tout seul, transactions. |
| **Transactions « tout ou rien »** | Ouverture de paquet et fin de duel : jamais de pièces débitées sans cartes, ni de pièces sans historique. |
| **Retrofit + OkHttp + kotlinx.serialization** | Appels `suspend` lisibles, un seul client partagé, JSON lu dans des data class. |
| **Coroutines (`suspend`)** | Le réseau et la base ne bloquent pas l'écran ; les fiches du Store sont demandées une par une. |
| **Coil** | Chargement et cache des images de cartes en une ligne (`AsyncImage`). |
| **`Clock` et `Random` injectés** | Les tests fixent la date et le hasard : un duel se rejoue à l'identique. |
| **Fakes plutôt que mocks pour les ViewModels** | Un faux repository en mémoire se lit comme du code normal ; Mockito sert pour les API et les DAO. |

## Tests et couverture

```
./gradlew testDebugUnitTest            # 97 tests unitaires (JVM)
./gradlew jacocoTestReport             # rapport : app/build/reports/jacoco/jacocoTestReport/html/index.html
./gradlew connectedDebugAndroidTest    # 4 tests de la base Room (émulateur ou téléphone branché)
```

**Couverture des tests unitaires : 20 % des instructions sur l'ensemble du code** (JaCoCo, variante debug).
Ce total compte aussi l'interface Compose et le code généré (Hilt, Room), que les tests unitaires n'exécutent pas.
Sur la logique, la couverture est de 77 à 96 % : `domain.model` 96 %, `domain.rules` 93 %, `data.mapper` 88 %, `data.repository` 77 %.

| Testé | Comment |
| --- | --- |
| `CardRules`, `PackDrawer`, `QuestionGenerator`, `DuelEngine`, `AccountRules` | JUnit, `Random(seed)` pour un hasard reproductible |
| Mappers et lecture du JSON réel | JUnit |
| `CatalogRepository`, `CollectionRepository`, `PlayerRepository`, `AccountRepository` | Mockito (API et DAO simulés) |
| Les ViewModels (6 écrans + connexion) | Fakes écrits à la main + `MainDispatcherRule` (`StandardTestDispatcher`) |
| Requêtes SQL (doublons, paiement, paquet gratuit) | Base Room en mémoire sur émulateur |

## Organisation Git

- `main` : version stable, celle qui est rendue.
- `develop` : intégration des premières phases.
- `feature/<nom>` : une branche par fonctionnalité ; les évolutions sont fusionnées dans `main` par pull request.

| Phase | Branche | Contenu |
| --- | --- | --- |
| 0 | `feature/setup` | Projet, thème, navigation, base Room |
| 1 | `feature/data-layer` | API Steam, mappers, `CardRules`, synchronisation du catalogue |
| 2 | `feature/card-ui` | Fiche de carte, tampon de rareté, états de chargement et d'erreur |
| 3 | `feature/shop` | Ouverture de paquet, Accueil, Boutique |
| 4 | `feature/album` | Album et Détail |
| 5 | `feature/duel` | Préparation du duel et duel |
| 6 | `feature/tests-readme` | Couverture JaCoCo, README, vérifications finales |

| Pull request | Branche | Contenu |
| --- | --- | --- |
| #1 | `feature/ameliorations` | Catalogue de 5 000 jeux, animations, 5 paquets gratuits toutes les 10 min, recherche et tri de l'album, revente des doublons |
| #2 | `feature/login` | Page de connexion |
| #3 | `feature/ui-mobile` | Refonte mobile de l'interface (Grand paquet, duel façon quiz) |
| #4 | `docs/readme-coherent` | README à jour avec les règles actuelles |

## Équipe

Projet réalisé par **Mohamed-Amine ENNADIFI** et **Rafael BAUCHIERE**.

| Membre | Contributions principales |
| --- | --- |
| Mohamed-Amine ENNADIFI | Architecture, couche de données (API, Room, repositories), ouverture de paquet, album, duel, tests, documentation |
| Rafael BAUCHIERE | Catalogue de 5 000 jeux, animations, paquets gratuits, revente des doublons, page de connexion, refonte de l'interface |
