# Checklist Google Play — MiaouLink AI

## Technique

- [x] `targetSdk = 36` (Android 16)
- [x] `compileSdk = 36`
- [x] Permission microphone demandée à l'exécution et à la demande
- [x] Pas de permission INTERNET dans ce MVP
- [x] Stockage des enregistrements dans l'espace privé de l'app
- [ ] Compiler et tester sur de vrais appareils Android 8+ (API 26+)
- [ ] Tester les refus et révocations de permission
- [ ] Tester les interruptions d'appel, écouteurs Bluetooth, audio focus et changement d'application
- [ ] Vérifier l'effacement réel des fichiers audio à la suppression
- [ ] Vérifier l'expérience de dictée sur les appareils ciblés et noter les fournisseurs rencontrés
- [ ] Tester mode sombre, tailles de police, TalkBack et écrans de petite taille
- [ ] Produire et tester un Android App Bundle (`.aab`) signé avec une clé de téléversement conservée en lieu sûr
- [ ] Vérifier la taille finale, les dépendances et les avertissements de sécurité

## Console Play

- [ ] Vérifier la disponibilité de l'identifiant `com.miaoulink.ai`
- [ ] Créer la fiche développeur et l'application dans Play Console
- [ ] Héberger une politique de confidentialité accessible publiquement en HTTPS
- [ ] Compléter précisément le formulaire Data safety, y compris la fonction de dictée et le service vocal réellement utilisé
- [ ] Déclarer la fonctionnalité microphone et expliquer son usage dans l'application
- [ ] Compléter la classification du contenu et les informations d'audience
- [ ] Préparer icône haute résolution, captures d'écran téléphone, description courte et description complète
- [ ] Ajouter une adresse de contact support
- [ ] Effectuer le test interne puis les tests exigés par Play Console pour le compte développeur
- [ ] Examiner les exigences locales de protection des données dans chaque pays ciblé

## Marketing et confiance

- [ ] Ne pas employer « traducteur de chat », « comprend exactement votre chat » ou des promesses équivalentes
- [ ] Décrire les résultats comme des observations acoustiques expérimentales
- [ ] Indiquer clairement que les signaux synthétiques ne sont pas du langage félin validé
- [ ] Inclure les avertissements de volume et de respect du comportement de l'animal dans la fiche et l'application
- [ ] Ne pas utiliser de données audio tierces sans licence commerciale vérifiée
