# Guide rapide : envoyer MiaouLink AI sur GitHub

1. Connecte-toi sur https://github.com et crée un dépôt **MiaouLinkAI**.
2. Laisse le dépôt vide (ne coche pas README, licence ou `.gitignore`, car ils existent déjà).
3. Décompresse l'archive et ouvre le dossier `MiaouLinkAI`.
4. Dans GitHub, choisis **Add file → Upload files** et dépose le contenu du dossier, y compris le dossier caché `.github`.
5. Clique sur **Commit changes**.
6. Ouvre l'onglet **Actions** et autorise les workflows si GitHub le demande.
7. Sélectionne **Android APK and Release**, puis **Run workflow**.
8. À la fin, ouvre l'exécution terminée et télécharge l'artefact `MiaouLinkAI-Android-*`.
9. Pour une Release signée, suis `RELEASE_SIGNING.md` avant de lancer le workflow.

## Si le dossier .github n'apparaît pas
Certains explorateurs masquent les dossiers commençant par un point. Active l'affichage des fichiers cachés et vérifie que `.github/workflows/android.yml` a bien été envoyé.

## Sécurité
Ne téléverse jamais le fichier keystore `.jks` ni les mots de passe dans le dépôt. Utilise uniquement les GitHub Actions secrets.

## Correction Android SDK

Le workflow utilise `android-actions/setup-android@v4`. N'ajoute pas le paquet SDK obsolète `tools` : les outils en ligne de commande (`sdkmanager`, etc.) sont fournis par l'action. Le workflow installe séparément `platform-tools`, `platforms;android-36` et `build-tools;36.0.0`.
