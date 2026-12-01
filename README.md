# Ludothèque

Jeu de cartes à collectionner pour Android où **chaque carte est un vrai jeu Steam**.
On ouvre des paquets de 5 cartes pour compléter son album, puis on affronte l'ordinateur
dans un duel de quiz : reconnaître ses propres jeux à partir de leur description.

> Projet de partiel Android : 100 % Kotlin, 100 % Jetpack Compose, aucun layout XML.

| Accueil | Boutique | Album | Duel |
| --- | --- | --- | --- |
| ![Accueil](docs/captures/accueil.png) | ![Boutique](docs/captures/boutique.png) | ![Album](docs/captures/album.png) | ![Duel](docs/captures/duel.png) |

_(Captures prises sur l'émulateur, en mode clair.)_

## Installation

**Prérequis :** Android Studio 2026.2 ou plus récent (il embarque le JDK 25 utilisé par Gradle),
Android SDK 37.1 (Android Studio le propose au premier build). Téléphone ou émulateur Android 8.0+ (`minSdk` 26).

1. Cloner le dépôt : `git clone <adresse du dépôt>`
2. L'ouvrir dans Android Studio (**File → Open**) et attendre la synchronisation Gradle.
3. Lancer la configuration `app` sur un émulateur ou un téléphone.

Au premier lancement, l'application télécharge le catalogue (connexion Internet nécessaire).
Ensuite, l'album, le détail des cartes et les duels fonctionnent hors ligne.

## Règles du jeu

### Rareté — selon la popularité
Le catalogue SteamSpy contient les 1 000 jeux les plus possédés, classés du plus possédé au moins possédé.
Plus un jeu est populaire, plus sa carte est rare.

| Rareté | Rang | Part du catalogue |
| --- | --- | --- |
| Légendaire | 1 à 20 | 2 % |
| Épique | 21 à 100 | 8 % |
| Rare | 101 à 350 | 25 % |
| Commune | 351 à 1 000 | 65 % |

### Puissance — selon les avis Steam
`puissance = pourcentage d'avis positifs`, bornée entre 10 et 100 (10 si le jeu n'a aucun avis).
Un petit jeu adoré peut donc être une Commune très puissante.

### Pièces et paquets
- 100 pièces au départ, **un paquet gratuit par jour**, un paquet supplémentaire coûte **100 pièces**.
- Un paquet = 5 jeux tirés au hasard ; un jeu déjà possédé devient un doublon (« x2 » dans l'album).
- Si le Store Steam ne répond pas pour une seule carte, **rien n'est débité et rien n'est ajouté**.

### Duel contre l'ordinateur
1. Le joueur choisit 3 cartes de son album ; l'ordinateur reçoit 3 jeux du catalogue.
2. 5 questions : « Quel jeu correspond à cette description ? » (le nom du jeu est masqué).
   4 propositions, dont 3 leurres pris dans l'album du joueur.
3. Bonne réponse : le joueur marque la puissance de la carte. À chaque question, l'ordinateur
   a une chance sur deux de marquer la puissance d'une de ses cartes.
4. Victoire : **+100 pièces**. Défaite ou égalité : **+30 pièces**.

Les valeurs se règlent à un seul endroit : `domain/rules/CardRules.kt` et `domain/rules/DuelEngine.kt`.

## Architecture

MVVM simple, en un seul module, sans couche « UseCase » :

```
Écrans Compose  ──observent──▶  ViewModels (StateFlow<UiState>)
                                      │ appellent
                     ┌────────────────┴───────────────┐
                Repositories                    Règles du jeu (Kotlin pur)
        (CatalogRepository,                CardRules, PackDrawer,
         CollectionRepository,             QuestionGenerator, DuelEngine
         PlayerRepository)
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

| Dossier (`app/src/main/java/com/ludotheque/`) | Rôle |
| --- | --- |
| `data/remote` | API Retrofit (`SteamSpyApi`, `SteamStoreApi`) et leurs `dto/` (JSON) |
| `data/local` | Base Room : `entity/` (tables), `dao/` (requêtes), `LudothequeDatabase`, `TransactionRunner` |
| `data/mapper` | Conversions DTO → Entity → modèle métier, décodage HTML des descriptions |
| `data/repository` | Interfaces + implémentations des trois repositories |
| `domain/model` | Modèles métier : `GameCard`, `Rarity`, `Question`, `DuelState`… |
| `domain/rules` | `CardRules`, `PackDrawer`, `QuestionGenerator`, `DuelEngine` |
| `di` | Modules Hilt : base, réseau, repositories, horloge et hasard |
| `ui/navigation` | `Routes`, barre du bas, `AppNavHost` |
| `ui/theme` | Couleurs clair / sombre, typographie, couleurs des raretés |
| `ui/components` | `GameCardView`, `RarityStamp`, `LoadingState`, `ErrorState` |
| `ui/home`, `ui/shop`, `ui/album`, `ui/detail`, `ui/duelsetup`, `ui/duel` | Les 6 écrans et leurs ViewModels |

### Base de données (`ludotheque.db`)

| Table | Contenu |
| --- | --- |
| `games` | Le catalogue SteamSpy (1 000 jeux) : rareté, puissance, description et image une fois la carte obtenue |
| `owned_cards` | L'album : une ligne par jeu possédé, `quantity` pour les doublons |
| `player` | Une seule ligne (id 1), créée avec la base : pièces, dernier paquet gratuit, dernière synchro |
| `duel_results` | Historique des duels (bilan de l'accueil) |

## Sources de données

| API | Utilisation | Limites | Comment l'application les respecte |
| --- | --- | --- | --- |
| [SteamSpy](https://steamspy.com/api.php) `request=all` | Catalogue des 1 000 jeux les plus possédés | API non officielle ; propriétaires **estimés** par SteamSpy (pas des chiffres de Valve) ; 1 appel par minute | Catalogue gardé dans Room ; nouvel appel **au plus une fois toutes les 24 h** ; si l'appel échoue, l'ancien catalogue est conservé |
| Store Steam `appdetails` | Description en français et image de chaque carte | API non documentée, nombre d'appels limité | Appelée **seulement pour les 5 cartes d'un paquet**, jamais pour tout le catalogue ; résultat gardé dans Room |

Chaque requête porte l'en-tête `User-Agent: Ludotheque/1.0 (projet etudiant)`.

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
./gradlew testDebugUnitTest            # 67 tests unitaires (JVM)
./gradlew jacocoTestReport             # rapport : app/build/reports/jacoco/jacocoTestReport/html/index.html
./gradlew connectedDebugAndroidTest    # 4 tests de la base Room (émulateur ou téléphone branché)
```

**Couverture des tests unitaires : 65 % des lignes** (JaCoCo, variante debug).
Sont exclus du calcul : le code généré (Hilt, Room, `R`, `BuildConfig`, `ComposableSingletons`),
les écrans `*Screen.kt` et le thème.

| Testé | Comment |
| --- | --- |
| `CardRules`, `PackDrawer`, `QuestionGenerator`, `DuelEngine` | JUnit, `Random(seed)` pour un hasard reproductible |
| Mappers et lecture du JSON réel | JUnit |
| `CatalogRepository`, `CollectionRepository`, `PlayerRepository` | Mockito (API et DAO simulés) |
| Les 6 ViewModels | Fakes écrits à la main + `MainDispatcherRule` (`StandardTestDispatcher`) |
| Requêtes SQL (doublons, paiement, paquet gratuit) | Base Room en mémoire sur émulateur |

## Organisation Git

- `main` : version stable, celle qui est rendue.
- `develop` : intégration des phases.
- `feature/<nom>` : une branche par phase, fusionnée dans `develop` par une pull request relue par l'autre membre.

| Phase | Branche | Contenu |
| --- | --- | --- |
| 0 | `feature/setup` | Projet, thème, navigation, base Room |
| 1 | `feature/data-layer` | API Steam, mappers, `CardRules`, synchronisation du catalogue |
| 2 | `feature/card-ui` | Fiche de carte, tampon de rareté, états de chargement et d'erreur |
| 3 | `feature/shop` | Ouverture de paquet, Accueil, Boutique |
| 4 | `feature/album` | Album et Détail |
| 5 | `feature/duel` | Préparation du duel et duel |
| 6 | `feature/tests-readme` | Couverture JaCoCo, README, vérifications finales |

### Répartition du travail

| Membre | Rôle |
| --- | --- |
| _Prénom Nom_ | _À compléter_ |
| _Prénom Nom_ | _À compléter_ |
