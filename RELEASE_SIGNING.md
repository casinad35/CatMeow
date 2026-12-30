# Signature de la version Release

Le workflow GitHub Actions compile automatiquement :

- `app-debug.apk` : installable pour les tests, signé avec la clé de debug Android.
- `app-release-unsigned.apk` : APK Release non signé si aucun secret de signature n'est configuré.
- `app-release.apk` et `app-release.aab` : versions Release signées si les secrets ci-dessous sont configurés.

## 1. Créer une clé privée de signature (une seule fois)

Sur un ordinateur avec JDK installé :

```bash
keytool -genkeypair -v -keystore miaoulink-release.jks -keyalg RSA -keysize 2048 -validity 10000 -alias miaoulink
```

Conserve le fichier `.jks` et les mots de passe en lieu sûr. Ne les ajoute jamais au dépôt GitHub et ne les partage pas. Une perte de la clé peut compliquer les mises à jour de l'application publiée.

## 2. Encoder le fichier keystore en Base64

Linux/macOS/Git Bash :

```bash
base64 -w 0 miaoulink-release.jks
```

Sur macOS, si `-w 0` n'est pas accepté :

```bash
base64 miaoulink-release.jks | tr -d '\n'
```

## 3. Ajouter les GitHub Actions secrets

Dans le dépôt GitHub : **Settings → Secrets and variables → Actions → New repository secret**.

Créer exactement ces quatre secrets :

- `ANDROID_KEYSTORE_BASE64` : contenu Base64 du fichier `.jks`.
- `ANDROID_KEYSTORE_PASSWORD` : mot de passe du keystore.
- `ANDROID_KEY_ALIAS` : ici `miaoulink`.
- `ANDROID_KEY_PASSWORD` : mot de passe de la clé.

Ne jamais inscrire les mots de passe dans un fichier du projet, un commit, un ticket ou un message public.

## 4. Lancer la compilation

Ouvrir **Actions → Android APK and Release → Run workflow**. Les APK/AAB apparaissent dans **Artifacts** à la fin du workflow. Télécharger et conserver les artefacts signés et la clé de signature en lieu sûr.

## Important

- Sans secrets de signature, le workflow fournit l'APK Debug installable et un APK Release non signé. Un APK Release non signé n'est pas installable normalement.
- Avec les quatre secrets corrects, le workflow produit un APK Release signé et un AAB signé.
- Pour Google Play, l'AAB est généralement le fichier à téléverser. Active Play App Signing dans Play Console et conserve ta clé d'upload.
- Ce workflow ne publie rien automatiquement sur Google Play.
