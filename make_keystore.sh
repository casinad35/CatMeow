#!/bin/sh
# Crée VOTRE clé de signature. Sauvegardez le fichier et le mot de passe ; ne les publiez jamais.
keytool -genkeypair -v -keystore ../catmeow-release.jks -alias catmeow -keyalg RSA -keysize 4096 -validity 10000 &&
base64 -w0 ../catmeow-release.jks > ../catmeow-keystore-base64.txt
echo "Secrets GitHub : ANDROID_KEYSTORE_BASE64 (contenu du .txt), ANDROID_KEYSTORE_PASSWORD, ANDROID_KEY_ALIAS=catmeow, ANDROID_KEY_PASSWORD"
