# MiaouLink AI — Android MVP

**État :** première base Android native bilingue (français / anglais), prévue pour un prototype commercial. Ce dépôt est un MVP fonctionnel côté interface et capture audio, pas encore un produit prêt à être publié sur Google Play.

## Ce que contient cette version

- Application Android native en Kotlin + Jetpack Compose.
- Interface française et anglaise via les ressources Android (`values/` et `values-fr/`). La langue suit la langue de l'application / du système Android.
- Capture de 6 secondes en PCM mono 16 kHz et sauvegarde WAV dans le stockage privé de l'application.
- Extraction acoustique simple : niveau RMS, taux de passage par zéro et estimation approximative de hauteur par autocorrélation.
- Descriptions prudentes : vocalisation tonale possible, son grave continu, son bruité, enregistrement trop faible ou non classé.
- Historique local, lecture et suppression des échantillons.
- Dictée optionnelle via le service de reconnaissance vocale configuré sur Android.
- Génération locale de trois signaux synthétiques doux (jeu, attention, calme) et une action « pause » sans son.
- Aucune permission INTERNET, aucun SDK publicitaire et aucun service d'analyse inclus dans ce MVP.

## Limites scientifiques — à conserver dans toute communication marketing

MiaouLink AI ne traduit pas le langage des chats. Le moteur actuel est une analyse acoustique heuristique : il ne déduit ni intention, ni émotion, ni besoin. Les descriptions peuvent être fausses en présence de bruit, de distance, de réverbération ou de plusieurs animaux.

La fonction « Répondre » ne produit pas une phrase féline. Elle convertit une phrase ou un choix de l'utilisateur en un signal sonore synthétique expérimental. Aucun résultat scientifique ne garantit qu'un chat comprenne ces signaux. Ils doivent être utilisés à faible volume, sous surveillance, avec renforcement positif, et arrêtés au moindre signe d'inconfort.

Ne pas présenter les catégories, les signaux ni le produit comme un traducteur certifié ou comme un outil de diagnostic vétérinaire.

## Ouvrir et compiler

### Prérequis

- Android Studio récent compatible avec Android Gradle Plugin 9.6.
- JDK 17 ou supérieur compatible avec l'IDE.
- Android SDK Platform 36 (Android 16).
- Accès réseau lors de la première synchronisation Gradle pour télécharger les dépendances.

### Android Studio

1. Décompresser le dossier `MiaouLinkAI`.
2. Dans Android Studio, choisir **Open** et sélectionner le dossier `MiaouLinkAI` (celui qui contient `settings.gradle.kts`).
3. Laisser Gradle synchroniser les plugins et dépendances.
4. Installer la plateforme Android 16 / API 36 depuis le SDK Manager si elle n'est pas déjà présente.
5. Brancher un téléphone Android réel, activer le débogage USB et lancer la configuration `app`.
6. Pour générer un APK de débogage : **Build > Build Bundle(s) / APK(s) > Build APK(s)**.

Sous Windows, `BUILD_WINDOWS.bat` lance la compilation si Gradle 9.9.3 est installé et accessible dans `PATH`.

Le projet est configuré avec AGP **9.6.0**, Gradle **9.9.3**, Kotlin intégré à AGP avec le plugin Compose **2.5.0**, Compose BOM **2026.12.00**, `compileSdk 36` et `targetSdk 36`.

Un wrapper Gradle n'est pas inclus dans cette archive. Android Studio peut synchroniser le projet avec sa distribution Gradle configurée. Pour générer un wrapper local, depuis le dossier du projet avec Gradle 9.9.3 installé, exécuter :

```bash
gradle wrapper --gradle-version 9.9.3
```

Puis compiler avec :

```bash
gradle :app:assembleDebug
gradle :app:bundleRelease
```

### Test audio

Tester impérativement sur un téléphone physique avec microphone. La capture audio doit être validée sur différents modèles et dans plusieurs environnements. La documentation Android précise que l'émulateur Android ne permet pas de tester correctement l'enregistrement microphone.

## Architecture

```text
app/src/main/
├── AndroidManifest.xml
├── java/com/miaoulink/ai/
│   ├── MainActivity.kt
│   ├── audio/
│   │   ├── AcousticAnalyzer.kt
│   │   ├── AudioCapture.kt
│   │   ├── CatCueGenerator.kt
│   │   ├── LocalAudioPlayer.kt
│   │   └── WavFile.kt
│   ├── data/
│   │   ├── RecordingEntry.kt
│   │   └── RecordingRepository.kt
│   └── ui/
│       ├── MiaouLinkApp.kt
│       └── theme/Theme.kt
└── res/
    ├── values/strings.xml
    └── values-fr/strings.xml
```

## Données et confidentialité

- Les fichiers WAV et leur historique sont stockés dans l'espace privé de l'application.
- L'application ne possède pas la permission `INTERNET` et n'envoie pas les enregistrements à un serveur.
- L'utilisateur peut lire et supprimer ses échantillons depuis l'historique.
- La dictée est une fonction distincte qui ouvre le service de reconnaissance vocale Android configuré par l'utilisateur. Le traitement éventuel de l'audio par ce service dépend de son fournisseur et de ses paramètres. Cela doit être expliqué dans la politique de confidentialité et dans la fiche Google Play.
- `allowBackup=false` empêche la sauvegarde Android automatique de ces données par le mécanisme de sauvegarde de l'application.

Avant publication, héberger une politique de confidentialité publique à partir du fichier `PRIVACY_POLICY_TEMPLATE.md`, compléter les coordonnées du responsable et vérifier la fiche **Data safety** en fonction du comportement final et des fournisseurs de dictée réellement testés.

## Données d'entraînement — interdiction de supposer une licence commerciale

Aucun jeu de données tiers n'est embarqué dans cette archive. La base CatMeows (Université de Milan / Zenodo) est utile pour la recherche, mais la licence indiquée pour le jeu de données est CC BY-NC 4.0. Ne pas l'utiliser pour entraîner une version commerciale sans obtenir au préalable une autorisation commerciale écrite du titulaire des droits. Voir `DATASET_AND_MODEL_ROADMAP.md`.

## Avant Google Play

Voir `PLAY_STORE_CHECKLIST.md`. Le code cible déjà API 36, mais une compilation réussie ne garantit pas l'acceptation Google Play. Il reste notamment à tester les permissions, préparer une version signée AAB, publier la politique de confidentialité, compléter Data safety et effectuer les tests requis par le compte Play Console.

## Identifiant de l'application

L'identifiant actuel est `com.miaoulink.ai`. Vérifier sa disponibilité et le figer avant la première publication. Une fois publiée, l'application doit conserver cet identifiant pour ses mises à jour.

## Compilation APK avec GitHub Actions

Le dépôt inclut `.github/workflows/android.yml`. Après avoir envoyé le projet sur GitHub, ouvre **Actions → Android APK and Release → Run workflow**. À la fin, télécharge l'artefact `MiaouLinkAI-Android-*`.

Pour générer un APK Release signé et un AAB signé, configure les quatre secrets décrits dans [`RELEASE_SIGNING.md`](RELEASE_SIGNING.md). Sans ces secrets, seul l'APK Debug est directement installable ; l'APK Release reste non signé.
