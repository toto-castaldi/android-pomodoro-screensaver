# Pomodoro Screensaver

Un timer Pomodoro che vive nel salvaschermo di Android. Metti il telefono in carica sulla scrivania: il salvaschermo mostra il tempo rimasto, con i pulsanti Avvia/Pausa, Salta fase e Suono on/off. A fine fase lo schermo lampeggia finché non lo tocchi, senza fare rumore in ufficio.

- Ciclo classico: 25 minuti di lavoro, 5 di pausa breve, 15 di pausa lunga ogni 4 pomodori.
- Avviso silenzioso a lampeggio, suono di notifica solo se lo attivi.
- Contatore dei pomodori completati oggi.
- Sfondo nero e contenuti in lento movimento per proteggere lo schermo OLED.
- Nessuna rete, nessuna telemetria. Interfaccia in inglese e italiano.

## Stato

In sviluppo verso la prima versione, v0.1.0: il progetto è definito (requisiti in [`docs/requirements/`](docs/requirements/), design in [`docs/design/`](docs/design/)), c'è lo scaffold dell'app con un salvaschermo segnaposto. Le modifiche per versione sono in [`CHANGELOG.md`](CHANGELOG.md).

Dispositivo di riferimento: Pixel 11 Pro. L'app è distribuita come APK firmato su [GitHub Releases](https://github.com/toto-castaldi/android-pomodoro-screensaver/releases), non negli store: la pre-release `next` contiene sempre l'APK dell'ultimo `main` e si installa con `adb install -r`.

## Sviluppo

Prerequisiti: JDK 21, Android SDK con `ANDROID_HOME` impostato, `adb` e un telefono con il debug USB per le prove sul dispositivo. Il backlog del progetto si consulta con Python 3.10+:

```bash
python3 .agents/tools/backlog.py status
```

Build e verifiche, solo tramite il Gradle wrapper:

```bash
./gradlew ktlintCheck detekt :app:lintDebug   # stile, analisi statica, testi e traduzioni
./gradlew testDebugUnitTest                   # test unitari JVM
./gradlew assembleDebug                       # APK di debug in app/build/outputs/apk/debug/
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

APK release firmato e ottimizzato, con la chiave del progetto configurata nella proprietà Gradle `pomodoro.signing` (vedi [`docs/design/configuration.md`](docs/design/configuration.md)):

```bash
./gradlew assembleRelease                     # app/build/outputs/apk/release/app-release.apk
scripts/publish-prerelease.sh                 # pre-release "next" con l'APK dell'ultimo main
scripts/publish-release.sh v0.1.0             # release di una versione chiusa, note da CHANGELOG.md
```

L'app di debug (`com.totocastaldi.android.pomodoro.debug`, "Pomodoro debug") si installa accanto all'app ufficiale e ha fasi abbreviate per le prove. L'app non ha una voce nel launcher: il salvaschermo si sceglie in Impostazioni › Display › Salvaschermo.

## Licenza

[Apache-2.0](LICENSE).
