# QrAlarm — Solution Journée

Automatisation de la création d'alarmes Android pour les réunions du jour à partir d'un QR Code généré localement dans le navigateur.

## Architecture

1. **Page web (`alarmes_jour.html`)** : saisie des réunions du jour au format 24h (`00`–`23`), application d'un rappel en minutes avant chaque réunion, sauvegarde locale (`localStorage`) et génération d'un QR Code contenant la liste JSON (`[{"h":...,"m":...,"t":"..."}]`).
2. **Application Android (`com.example.qralarm`)** : scan du QR Code via Google Code Scanner (ML Kit), création des alarmes non récurrentes en arrière-plan (`AlarmClock.ACTION_SET_ALARM` avec `EXTRA_SKIP_UI = true`) et affichage de l'historique des scans.

---

## Organisation sur GitHub

```text
QrAlarm/
├── app/
│   ├── src/
│   │   └── main/
│   │       ├── java/com/example/qralarm/MainActivity.kt
│   │       └── AndroidManifest.xml
│   ├── Releases/          # Optionnel : archives / APK locaux (non suivis si ignorés par Git)
│   └── build.gradle.kts
├── web/
│   └── alarmes_jour.html  # Page web génératrice de QR Code
├── build.gradle.kts
└── README.md
```

---

## Installation de l'application Android

### Prérequis
* Android Studio sur le poste de développement.
* Un appareil Android (ou un émulateur) avec les services Google Play.

### 1. Préparer le projet dans Android Studio
* Vérifiez que `app/src/main/AndroidManifest.xml` déclare les permissions et la caméra avant la balise `<application>` :

```xml
<uses-permission android:name="android.permission.CAMERA" />
<uses-permission android:name="com.android.alarm.permission.SET_ALARM" />
<uses-feature android:name="android.hardware.camera" android:required="true" />
```

* Vérifiez que `app/build.gradle.kts` (le fichier du module `:app`, pas celui à la racine) contient la dépendance du scanner :

```kotlin
implementation("com.google.android.gms:play-services-code-scanner:16.1.0")
```

* Cliquez sur **Sync Now** si Gradle le propose, puis vérifiez que `MainActivity.kt` utilise le package `com.example.qralarm` et le code Jetpack Compose.

### 2. Déployer sur le téléphone
* **Via câble USB :** activez les *Options pour les développeurs* puis le *Débogage USB* sur le téléphone, branchez-le, sélectionnez-le dans Android Studio et cliquez sur **Run 'app'**.
* **Via fichier APK :** passez par **Build > Build Bundle(s) / APK(s) > Build APK(s)** dans Android Studio, récupérez `app-debug.apk` dans `app/build/outputs/apk/debug/` (vous pouvez en archiver une copie dans `app/Releases/`), transférez-le sur le téléphone et lancez l'installation.

---

## Comment l'utiliser au quotidien

### Étape 1 — Saisir les réunions et générer le QR Code sur le PC
* Ouvrez `web/alarmes_jour.html` dans votre navigateur (soit en ouvrant le fichier localement depuis votre dépôt cloné/téléchargé, soit via GitHub Pages si vous l'avez activé).
* Indiquez le **rappel avant la réunion** en minutes (par exemple `5` minutes pour sonner 5 minutes avant l'heure prévue).
* Ajoutez vos créneaux du jour avec les listes déroulantes au format 24h (**heures `00` à `23`**, **minutes `00` à `59`**) et le libellé de la réunion ; l'heure calculée de l'alarme s'affiche automatiquement à droite de chaque ligne.
* Cliquez sur **+ Ajouter une réunion** pour chaque nouveau créneau ou sur **Tout effacer** pour repartir de zéro. Vos saisies sont conservées localement dans le navigateur (`localStorage`).
* Cliquez sur **Générer le QR Code** : le QR Code et la charge JSON correspondante (`[{"h":...,"m":...,"t":"..."}]`) apparaissent à l'écran.

### Étape 2 — Scanner le QR Code et créer les alarmes sur Android
* Ouvrez **QrAlarm** sur votre smartphone.
* Appuyez sur **Scanner le QR Code du jour** et autorisez l'accès à la caméra lors du premier scan si nécessaire.
* Cadrez le QR Code affiché sur l'écran du PC : Google Code Scanner lit le contenu et l'application enchaîne la création des alarmes non récurrentes via `AlarmClock.ACTION_SET_ALARM` avec `EXTRA_SKIP_UI = true`.
* Consultez le statut juste sous le bouton ainsi que la liste **Historique des scans** en bas d'écran pour vérifier l'heure du scan, le résumé des alarmes créées et le contenu JSON brut.

### Conseils pratiques
* **Test rapide :** programmez une réunion dans 2 ou 3 minutes avec un rappel court pour vérifier immédiatement que l'alarme apparaît bien dans l'application Horloge d'Android et sonne à l'heure attendue.
* **Passage minuit :** le calcul du décalage gère le passage avant minuit (par exemple un rappel de 10 minutes sur une réunion à `00:05` bascule proprement à `23:55`).
* **Réseau / CDN :** la page web charge `qrcode.min.js` depuis un CDN ; si un pare-feu d'entreprise bloque l'accès externe, un message d'erreur s'affiche sous le bouton de génération.
