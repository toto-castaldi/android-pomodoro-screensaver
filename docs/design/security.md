# Security and observability

- Nessun dato personale oltre allo stato del timer, al contatore e alla scelta del suono, salvati nello storage privato dell'app. Nessun account, credenziale o token.
- Nessun permesso `INTERNET` né SDK di analisi, crash reporting o pubblicità (`REQ-NFR-003`); il manifest unito dell'APK release si controlla a ogni nuova dipendenza.
- Il `DreamService` è esportato solo con il permesso `android.permission.BIND_DREAM_SERVICE`, così che solo il sistema possa legarlo. `SettingsActivity` è esportata per le impostazioni di Android e `TimerActivity` per il launcher: nessuna delle due legge dati dall'intent, e cambiano opzioni e timer solo con un tocco dell'utente.
- Log: solo diagnostica di sviluppo con `android.util.Log`, senza dati superflui; nessun log in un file.
- Chiave di firma della release, sue password e file di proprietà della firma fuori dal repository (`~/Documents/android-pomodoro-screensaver/`, permessi solo dell'utente) e ignorati da git; la build legge solo il percorso dalla proprietà Gradle `pomodoro.signing` e non stampa le password (`configuration.md`, Build release).
