# Ludothèque

Jeu de cartes à collectionner pour Android où **chaque carte est un vrai jeu Steam**.
On ouvre des paquets de 5 cartes, on complète son album, puis on affronte l'ordinateur
dans un duel de quiz : reconnaître ses jeux à partir de leur description.

> Projet de partiel Android : 100 % Kotlin, 100 % Jetpack Compose.
> Captures d'écran : `docs/captures/` (à venir).

## Installation

- Android Studio 2026.2 ou plus récent (il embarque le JDK 25 utilisé par Gradle).
- Cloner le dépôt, l'ouvrir dans Android Studio, attendre la synchronisation Gradle, puis lancer `app`.
- `minSdk` 26 (Android 8.0).

En ligne de commande :

```
./gradlew assembleDebug          # compile l'application
./gradlew testDebugUnitTest      # tests unitaires (JVM)
./gradlew connectedDebugAndroidTest   # tests de la base Room (émulateur lancé)
```

## Règles du jeu

_À compléter (phase 6)._

## Architecture

MVVM : écrans Compose → ViewModels (`StateFlow`) → repositories → API (Retrofit) et base Room.

| Dossier | Rôle |
| --- | --- |
| `data/local` | Base Room : `entity/` (tables), `dao/` (requêtes), `LudothequeDatabase` |
| `data/remote` | API Retrofit (`SteamSpyApi`, `SteamStoreApi`) et leurs `dto/` (JSON) |
| `data/mapper` | Conversions DTO → Entity → modèle métier |
| `data/repository` | Seule couche qui touche aux API et aux DAO ; renvoie des `Result` |
| `domain` | Kotlin pur : `model/` (GameCard, Rarity) et `rules/` (CardRules) |
| `di` | Modules Hilt : base, réseau, repositories |
| `ui/navigation` | Routes, barre du bas, graphe de navigation |
| `ui/theme` | Couleurs clair / sombre, typographie |
| `ui/components` | Composables réutilisables |

### Base de données (`ludotheque.db`)

| Table | Contenu |
| --- | --- |
| `games` | Le catalogue SteamSpy (1 000 jeux) : cache hors ligne, rareté, puissance |
| `owned_cards` | L'album : une ligne par jeu possédé, `quantity` pour les doublons |
| `player` | Une seule ligne (id 1) : pièces, dernier paquet gratuit, dernière synchro |
| `duel_results` | Historique des duels |

## Sources de données

- **SteamSpy** (`request=all`) : les 1 000 jeux les plus possédés. Les propriétaires sont des
  **estimations** de SteamSpy, pas des chiffres officiels de Valve. Limite : 1 appel par minute ;
  l'application ne le rappelle qu'une fois toutes les 24 h.
- **Store Steam** (`appdetails`) : description et image, appelé seulement pour les cartes obtenues.

## Choix techniques

_À compléter (phase 6)._

## Tests et couverture

_À compléter (phase 6)._

## Organisation Git

- `main` : version rendue ; `develop` : intégration ; `feature/<phase>` : une branche par phase.
- Chaque phase arrive dans `develop` par une pull request relue par l'autre membre.
