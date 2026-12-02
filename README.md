# QrAlarm — Solution Journée

Automatisation de la création d'alarmes Android pour les réunions du jour à partir d'un QR Code généré localement dans le navigateur.

## Architecture

1. **Page web (`alarmes_jour.html`)** : saisie des réunions du jour au format 24h (`00`–`23`), application d'un rappel en minutes avant chaque réunion, sauvegarde locale (`localStorage`) et génération d'un QR Code contenant la liste JSON (`[{"h":...,"m":...,"t":"..."}]`).
2. **Application Android (`com.example.qralarm`)** : scan du QR Code via Google Code Scanner (ML Kit), création des alarmes non récurrentes en arrière-plan (`AlarmClock.ACTION_SET_ALARM` avec `EXTRA_SKIP_UI = true`) préfixées par `QrA `, accès rapide à l'application Horloge (`ACTION_SHOW_ALARMS`) pour gérer/supprimer les alarmes passées et affichage de l'historique des scans.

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
