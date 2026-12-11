<p align="center">
  <img src="docs/icon.png" width="112" alt="Icône de l'application PDF to TXT batch converter">
</p>

<h1 align="center">PDF to TXT batch converter</h1>

<p align="center">
  <b>Extraire le texte de fichiers PDF en fichiers TXT – hors ligne, par lots.</b><br>
  Hors ligne · Par lots · Arrière-plan · 11 langues
</p>

<p align="center">
  <a href="LICENSE"><img alt="License: Apache-2.0" src="https://img.shields.io/badge/License-Apache--2.0-blue"></a>
  <img alt="Android 7.0+" src="https://img.shields.io/badge/Android-7.0%2B-3DDC84">
  <a href="../../releases/latest"><img alt="Version 2.0" src="https://img.shields.io/badge/Version-2.0-success"></a>
  <img alt="No internet permission" src="https://img.shields.io/badge/Internet-not%20required-lightgrey">
</p>

<p align="center">
  <a href="README.md">English</a> ·
  <b>Français</b> ·
  <a href="README.de.md">Deutsch</a> ·
  <a href="README.ru.md">Русский</a> ·
  <a href="README.zh.md">中文</a> ·
  <a href="README.hi.md">हिन्दी</a>
</p>

---

**PDF → TXT** est une application Android qui extrait le texte intégré de fichiers PDF et l'enregistre en fichiers `.txt` UTF-8 – un fichier, plusieurs fichiers ou un dossier entier (sous-dossiers compris) en une fois. Tout se passe sur l'appareil : l'application n'a pas d'autorisation d'accès à internet.

**Téléchargement :** l'APK se trouve sur la [page des versions](../../releases/latest). Nécessite Android 7.0 ou plus récent.

## Captures d'écran

| Écran d'accueil | Conversion en cours | Paramètres |
|---|---|---|
| <img src="docs/screenshots/fr/1-main.png" width="260" alt="Écran d'accueil"> | <img src="docs/screenshots/fr/2-progress.png" width="260" alt="Conversion en cours"> | <img src="docs/screenshots/fr/3-settings.png" width="260" alt="Paramètres"> |

## Fonctionnalités

- Choisir des fichiers PDF ou un dossier source (sous-dossiers compris) et un dossier de destination.
- Les fichiers existants ne sont jamais écrasés : `Rapport.txt` devient `Rapport (2).txt`.
- **Barre de progression** avec pourcentage, temps écoulé et temps restant estimé ; la progression avance aussi page par page dans les gros PDF.
- **Fonctionne en arrière-plan** : une notification affiche la progression et le temps restant et propose un bouton d'annulation. Sur Android 15+, le système l'autorise jusqu'à 6 heures par jour ; si la limite est atteinte, le traitement s'arrête proprement avec un message.
- **Annuler** s'arrête entre deux pages ; **Réinitialiser** efface toutes les saisies et les résultats ; **Quitter** ferme l'application.
- **11 langues d'interface** : anglais, allemand, chinois mandarin, hindi, espagnol, français, arabe (de droite à gauche), bengali, portugais, russe et ourdou. La langue est choisie au premier démarrage et peut être changée dans les paramètres.
- **Journal de débogage** en fichier `.txt` (menu ⋮ → Journal de débogage) : afficher, partager, enregistrer ou supprimer.

Les scans constitués uniquement d'images ne contiennent pas de texte intégré ; ils nécessitent l'OCR et sont signalés comme tels. Les PDF protégés par mot de passe ne peuvent pas être lus sans le mot de passe.

## Confidentialité

- Pas d'autorisation internet, pas de statistiques, pas de publicité, pas de compte.
- Les fichiers sont ouverts via le sélecteur de fichiers d'Android (Storage Access Framework) ; l'application ne demande pas l'accès à tout le stockage.
- Le journal de débogage reste dans le stockage privé de l'application et ne quitte l'appareil que si vous le partagez ou l'enregistrez. Les sauvegardes de l'application sont désactivées.

## Journal de débogage

Le journal aide à trouver des erreurs. Il est écrit automatiquement pendant les 24 premières heures après l'installation, ensuite seulement pendant la première minute après chaque démarrage. Dans **Paramètres → Journal de débogage**, vous pouvez

- activer la journalisation immédiatement (jusqu'à la fermeture de l'application),
- définir les minutes après chaque démarrage, ou journaliser en permanence,
- ouvrir les journaux et les afficher, partager, enregistrer ou supprimer.

## Autorisations

| Autorisation | Utilisation |
|---|---|
| `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_DATA_SYNC` | Continuer la conversion quand l'application est en arrière-plan |
| `POST_NOTIFICATIONS` | Afficher la progression et un bouton d'annulation dans une notification (facultatif) |
| `WAKE_LOCK` | Garder le processeur actif pendant une conversion |

## Vérifier le téléchargement

Le fichier `SHA256SUMS.txt` de la page des versions contient la somme de contrôle SHA-256 de l'APK. L'APK est signé avec ce certificat (empreinte SHA-256) :

```
5C:FF:F7:5F:9D:D8:99:DF:5D:AB:B5:5E:80:EA:E6:4B:3B:22:79:4C:35:B9:81:E7:2D:8B:68:DB:F2:51:0F:BE
```

## Compiler depuis le code source

1. Ouvrir le dossier dans Android Studio (**File → Open**). Gradle Wrapper 8.11.1, Android Gradle Plugin 8.9.2, JDK 17 ou plus récent, Android SDK 35.
2. Choisir la variante `githubDebug` et appuyer sur **Run ▶**, ou dans un terminal :
   ```
   ./gradlew assembleGithubDebug
   ```
3. Pour une version signée, créer un fichier `github-signing.properties` dans le dossier du projet (ignoré par Git) avec `storeFile`, `storePassword`, `keyAlias` et `keyPassword`, puis lancer `./gradlew assembleGithubRelease`.
4. Tests : `./gradlew testGithubDebugUnitTest` (tests unitaires et vérifications de l'écran et des PDF avec Robolectric).

Technique : Java, vues du framework Android (sans AndroidX), PdfBox-Android ; `minSdk 24`, `targetSdk 35`.

## Licence

Licence Apache 2.0 – voir [LICENSE](LICENSE).

Composant tiers : [PdfBox-Android](https://github.com/TomRoush/PdfBox-Android) 2.0.27.0 (licence Apache 2.0), qui inclut Bouncy Castle (licence Bouncy Castle de type MIT).

---

*Les traductions de cette page ont été réalisées avec l'aide de l'IA.*
