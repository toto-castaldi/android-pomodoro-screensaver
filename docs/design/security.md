# Security and observability

- Nessun dato personale oltre allo stato del timer, al contatore e alla scelta del suono, salvati nello storage privato dell'app. Nessun account, credenziale o token.
- Nessun permesso `INTERNET` né SDK di analisi, crash reporting o pubblicità (`REQ-NFR-003`); il manifest unito dell'APK release si controlla a ogni nuova dipendenza.
- Il `DreamService` è esportato solo con il permesso `android.permission.BIND_DREAM_SERVICE`, così che solo il sistema possa legarlo.
- Log: solo diagnostica di sviluppo con `android.util.Log`, senza dati superflui; nessun log in un file.
- Chiave di firma della release, sue password e file di proprietà della firma fuori dal repository e ignorati da git; dettagli definiti da `TEC-003`.
