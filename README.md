# DoudouFlix Mobile

Application Android DoudouFlix en Jetpack/Compose Multiplatform, construite sur le moteur
`android-reference/library` (mêmes API providers que CloudStream) avec enrichissement
Stremio/Cinemeta comme l'application desktop.

## Fonctionnalités

- Dépôts d'extensions `.cs3` (3rabi عربي par défaut, ajout/suppression de dépôts)
- Installation, mise à jour, désactivation, désinstallation et rechargement des extensions
- Chargement réel des providers via `PathClassLoader` (AnimeRift, Aflaam, Anime3rb, WeCima...)
- Recherche multi-providers en parallèle + recherche Stremio/Cinemeta
- Détails provider (épisodes, synopsis, poster, backdrop, favoris)
- Résolution des sources vidéo et sous-titres, sélection qualité
- Lecteur Media3/ExoPlayer (MP4, HLS, DASH, sous-titres, paysage, reprise/historique)
- Téléchargements hors-ligne (MP4 direct + HLS) et lecture locale
- Bibliothèque locale du téléphone via MediaStore (permission READ_MEDIA_VIDEO)
- Stremio/Cinemeta : catalogues réels (populaires/nouveautés), métadonnées et artworks
- Gestion des addons Stremio dans les Réglages
- Ma Liste + historique de lecture
- Compose Hot Reload (variante `composeHotReload`)

## Prérequis

- JDK 21
- Android SDK (`ANDROID_HOME`, plateformes/build-tools Android 36, plateforme 36)
- Sous-module `android-reference` initialisé

```powershell
git clone --recurse-submodules https://github.com/Teemo789/Doudouflix-Mobile.git
cd DoudouFlix-Mobile
```

## Commandes

```powershell
# APK debug installable
.\gradlew.bat :assembleDebug

# Lancer sur l'émulateur avec hot reload (reload manuel via :reload)
.\gradlew.bat :hotRun

# Session hot reload avec watcher automatique (sauvegarde = reload)
.\hot-reload.ps1
```

Émulateur de développement : `LesLions_Android_14` (Android 14, API 34, x86_64).

## Hot Reload

Le plugin `org.jetbrains.compose.hot-reload` crée la variante `composeHotReload`.
Les modifications de corps de méthodes sont appliquées à chaud. Comme sur Android/ART,
l'ajout de classes, méthodes, champs ou signatures nécessite un redémarrage de la session
(`:hotRun`).

## Licence

GPL-3.0 — voir [LICENSE](LICENSE) et [NOTICE](NOTICE).
