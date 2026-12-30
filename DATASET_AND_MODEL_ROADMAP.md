# Données et feuille de route du moteur IA

## État réel du moteur actuel

La version 1.0.0 du projet n'embarque aucun modèle d'apprentissage profond. Elle calcule quelques descripteurs simples sur le signal PCM :

- RMS (niveau moyen du signal) ;
- taux de passage par zéro ;
- estimation grossière de hauteur par autocorrélation.

Une règle heuristique associe ces mesures à une catégorie acoustique prudente. Elle n'est pas entraînée, n'est pas validée scientifiquement et ne permet pas de prédire un besoin ou une émotion.

## Données possibles

### CatMeows — Université de Milan / Zenodo

Référence : https://zenodo.org/records/4008297

Cette ressource de recherche contient des miaulements enregistrés dans différents contextes. La licence indiquée est CC BY-NC 4.0 (usage non commercial). **Ne pas intégrer, redistribuer ou utiliser ces fichiers dans un modèle commercial sans autorisation commerciale distincte et écrite.** Vérifier directement la notice de dépôt, ses conditions et les éventuels droits complémentaires avant tout usage.

### Collecte propriétaire

La voie recommandée pour une offre commerciale est de créer une base audio propre avec consentement explicite des propriétaires :

1. définir un protocole d'enregistrement cohérent (microphone, distance, durée, environnement) ;
2. demander un consentement distinct pour l'analyse, le stockage et l'éventuelle utilisation pour l'entraînement ;
3. associer des métadonnées de contexte observables (repas, jeu, interaction, repos, transport, toilettage) sans présenter ces contextes comme une vérité sur l'intention du chat ;
4. séparer les chats entre entraînement, validation et test afin d'éviter les fuites d'identité ;
5. conserver une catégorie « inconnu / ambigu » ;
6. faire évaluer le protocole par un spécialiste du comportement félin et publier les limites du modèle.

## Prochaine architecture recommandée

```text
AudioRecord (PCM mono)
        |
        v
Prétraitement + contrôle qualité
        |
        v
Log-Mel spectrogram / embeddings audio
        |
        v
Classifieur multi-label entraîné sur données licenciées
        |
        +--> type de vocalisation probable
        +--> contexte acoustique probable
        +--> score de qualité / incertitude
        |
        v
Interface avec avertissement et option "je ne sais pas"
```

Pour Android, le modèle final pourra être exporté en TensorFlow Lite / LiteRT ou en ONNX Runtime Mobile après benchmark. Le choix doit être fait à partir de la taille, de la latence, des performances sur appareils de milieu de gamme et des licences de toutes les dépendances.

## Validation minimale avant toute promesse produit

- Évaluation indépendante sur des chats jamais vus pendant l'entraînement.
- Mesures par classe : précision, rappel, F1, matrice de confusion et calibration.
- Vérification des performances selon les microphones, races, âges et environnements, sans supposer que l'échantillon initial est représentatif.
- Tests de robustesse au bruit et aux enregistrements multiples.
- Étude longitudinale avant d'activer une personnalisation par chat.
- Relecture par un vétérinaire comportementaliste ou un spécialiste du comportement félin.

## Communication produit permise à ce stade

Préférer : « analyse acoustique expérimentale », « caractéristiques sonores détectées », « signal de jeu synthétique ».

Éviter : « traduit les miaulements », « sait ce que votre chat veut », « parle le langage des chats », ou toute promesse de précision non validée.
