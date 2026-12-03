# Configuration and local runtime

- **Prerequisiti di sviluppo:** JDK 21, Android SDK con `ANDROID_HOME` impostato (o `sdk.dir` in `local.properties`, fuori dal repository) e licenze accettate; Gradle solo tramite il wrapper. `adb` e il Pixel di riferimento servono per test strumentali e verifiche manuali.
- **Pixel di riferimento:** Pixel 11 Pro collegato via USB con il debug USB attivo; al primo collegamento si accetta sul telefono la chiave `adb` della macchina (finché non è accettata `adb devices` lo mostra `unauthorized`).
- **Toolchain bloccata:** JDK, compileSdk, minSdk, targetSdk, Android Gradle Plugin, Kotlin, ktlint, detekt e tutte le dipendenze in `gradle/libs.versions.toml`; Gradle e checksum in `gradle/wrapper/gradle-wrapper.properties`. Versioni esatte definite da `TEC-002`.
- **Struttura Gradle:** moduli `:app` e `:timer` come in `modules.md`; sorgenti in `src/main/kotlin`, test JVM in `src/test/kotlin`, test strumentali in `src/androidTest/kotlin`.
- **Package e identificativi:** package base e `applicationId` della release `com.totocastaldi.android.pomodoro`; la build debug ha `applicationIdSuffix ".debug"` e nome "Pomodoro debug" nel launcher e nell'elenco dei salvaschermi.
- **Configurazione d'ambiente:** nessuna per l'app. La configurazione di firma della release è definita da `TEC-003`.
- **Avvio del salvaschermo per le prove:** definito da `SPIKE-001`.
- **Pubblicazione:** release di versione e pre-release `next` su GitHub Releases, script definiti da `TEC-003`.
