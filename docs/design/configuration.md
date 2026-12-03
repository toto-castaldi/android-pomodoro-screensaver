# Configuration and local runtime

- **Prerequisiti di sviluppo:** JDK 21, Android SDK con `ANDROID_HOME` impostato (o `sdk.dir` in `local.properties`, fuori dal repository) e licenze accettate; Gradle solo tramite il wrapper. `adb` e il Pixel di riferimento servono per test strumentali e verifiche manuali.
- **Pixel di riferimento:** Pixel 11 Pro collegato via USB con il debug USB attivo; al primo collegamento si accetta sul telefono la chiave `adb` della macchina (finché non è accettata `adb devices` lo mostra `unauthorized`).
- **Toolchain bloccata:** JDK, compileSdk, minSdk, targetSdk, Android Gradle Plugin, Kotlin, ktlint, detekt e tutte le dipendenze in `gradle/libs.versions.toml`; Gradle e checksum in `gradle/wrapper/gradle-wrapper.properties`. Versioni esatte definite da `TEC-002`.
- **Struttura Gradle:** moduli `:app` e `:timer` come in `modules.md`; sorgenti in `src/main/kotlin`, test JVM in `src/test/kotlin`, test strumentali in `src/androidTest/kotlin`.
- **Package e identificativi:** package base e `applicationId` della release `com.totocastaldi.android.pomodoro`; la build debug ha `applicationIdSuffix ".debug"` e nome "Pomodoro debug" nel launcher e nell'elenco dei salvaschermi.
- **Configurazione d'ambiente:** nessuna per l'app. La configurazione di firma della release è definita da `TEC-003`.
- **Avvio del salvaschermo per le prove:** senza root `cmd dreams` non è disponibile; il Dream reale parte allo scadere del timeout dello schermo con il telefono in carica. Prima si leggono e poi si ripristinano i valori originali di:
  - `secure screensaver_components` = `com.totocastaldi.android.pomodoro.debug/<classe del DreamService>`, `secure screensaver_enabled` = `1`, `secure screensaver_activate_on_sleep` = `1`;
  - `secure screensaver_restrict_to_writeless_charging` = `0` (sul Pixel di riferimento vale `1`: salvaschermo solo in carica wireless);
  - `global stay_on_while_plugged_in` = `0` ("Resta attivo" delle opzioni sviluppatore impedisce il timeout);
  - `system screen_off_timeout` = `15000` (minimo del sistema `10000`);

  poi `adb shell input keyevent KEYCODE_WAKEUP` e attesa del timeout; `adb shell dumpsys dreams` mostra il Dream attivo (`mIsPreviewMode=false`). L'anteprima delle impostazioni del salvaschermo (`android.settings.DREAM_SETTINGS`, pulsante occhio) parte subito ma chiude il Dream al primo tocco e non è adatta alle prove di interazione. `dumpsys battery unplug` / `reset` simula lo scollegamento del caricatore.
- **Pubblicazione:** release di versione e pre-release `next` su GitHub Releases, script definiti da `TEC-003`.
