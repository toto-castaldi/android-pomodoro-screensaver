# AGENTS.md

## 0. Process

This project follows the shared process in [`docs/PROCESS.md`](docs/PROCESS.md); it says which files of `docs/process/` to read for each topic. Claude Code already has it in context through `CLAUDE.md` and does not read it again; other agents read it before doing any work.

This file contains only project-specific rules. Where it conflicts with `docs/PROCESS.md`, the process wins unless the deviation is listed in [Process overrides](#8-process-overrides).

At the start of every session run `python3 .agents/tools/backlog.py status`, then `show` for the relevant items. Read and change the backlog only through that CLI (`docs/PROCESS.md` §3).

## 1. Project

- **Name:** android-pomodoro-screensaver
- **Summary:** app Android nativa e open source (Apache-2.0), per uso personale, che mostra un timer Pomodoro come salvaschermo interattivo (Daydream) del telefono in carica sulla scrivania, e anche come app aperta dal launcher, con avviso di fine fase silenzioso a lampeggio. Dispositivo di riferimento: Pixel 11 Pro.
- **Current version:** see `python3 .agents/tools/backlog.py status`.
- **Requirements:** `docs/requirements/` · **Design:** `docs/design/` (one file each, list them with `python3 .agents/tools/backlog.py docs`; read only those you need)

## 2. Language

- **Project language:** Italian
- Project content (`docs/PROCESS.md` §2) is written in the project language.
- User-facing messages of the app are in English (default) and Italian, in localizable Android string resources, never hard-coded (`REQ-NFR-001`).
- Code identifiers and code comments: English.

## 3. Scope

The scope of the current version is defined in `docs/requirements/README.md`. Do not implement anything listed there as out of scope without first updating requirements and backlog and agreeing the scope change with the user.

- Il timer esiste solo nel salvaschermo e nell'Activity aperta dal launcher (`REQ-APP-001`), che condividono lo stesso stato: niente servizi in background, notifiche, tile o widget; con salvaschermo e app chiusi la fase è in pausa.
- Durate fisse 25'/5'/15', pausa lunga dopo 4 pomodori, non configurabili; le sole opzioni sono Suono on/off, dal salvaschermo o dalla schermata aperta da «Personalizza», e le animazioni di fine pomodoro e la durata del lampeggio di fine fase, solo da «Personalizza» (`REQ-DREAM-004`).
- Niente rete, store né vibrazione; distribuzione come APK release firmato su GitHub Releases.

## 4. Stack and architecture

Unless a different decision is recorded in the backlog and in the technical design:

- Kotlin su Android (JDK 21); minSdk e targetSdk = API level del Pixel 11 Pro di riferimento, nel version catalog (`docs/design/configuration.md`)
- Gradle (Kotlin DSL) solo tramite il wrapper, dipendenze nel version catalog
- Jetpack Compose (Material 3) ospitato in un `DreamService` interattivo
- Nessun database: stato del timer, contatore e scelta del suono nello storage privato dell'app (`docs/design/data-model.md`)
- JUnit (test unitari JVM), test strumentali Android sul dispositivo
- Runtime locale: Pixel 11 Pro collegato via USB con il debug USB di `adb` (`docs/design/configuration.md`)

Architecture and module boundaries: moduli `app` (`DreamService`, interfaccia Compose, avvisi, persistenza) e `timer` (macchina a stati pura del ciclo e del contatore, con orologio iniettato); `timer` non dipende da `app` né da Android. Details in `docs/design/modules.md`.

## 5. Domain rules

- Ciclo: lavoro 25', pausa breve 5' (dopo il 1°, 2° e 3° pomodoro), pausa lunga 15' dopo il 4°, poi si ricomincia.
- Il tempo rimasto dipende solo dal tempo trascorso mentre la fase è in corso, mai dal numero di aggiornamenti.
- Una fase terminata attende la conferma (tocco) e non passa mai da sola alla successiva; la conferma avvia subito la successiva. Eccezione: con un lampeggio a tempo, alla fine del lampeggio (di lavoro o di pausa) parte l'animazione di transizione e la fase successiva si mostra ferma, da avviare con Avvia: nessuna fase parte senza un tocco.
- Con salvaschermo e app chiusi nessuna fase scorre; lo stato è salvato su disco a ogni chiusura.
- Il contatore del giorno conta solo i pomodori di lavoro arrivati a zero (mai quelli saltati) e riparte da zero alla mezzanotte locale.
- Il suono è disattivato finché l'utente non lo attiva e non suona mai quando il sistema silenzierebbe una notifica.
- Il lampeggio non supera i tre lampi al secondo.

Full rules: `docs/design/invariants.md`.

## 6. Quality gate

Closing gate (`docs/PROCESS.md` §6):

```bash
./gradlew ktlintCheck detekt :app:lintDebug
./gradlew compileDebugKotlin
./gradlew testDebugUnitTest
./gradlew assembleDebug
```

Preparation: JDK 21 e Android SDK con `ANDROID_HOME` impostato (o `sdk.dir` in `local.properties`); il wrapper scarica Gradle e Gradle le dipendenze al primo avvio.

Integration and end-to-end suites: `./gradlew connectedDebugAndroidTest` (test strumentali in `src/androidTest/kotlin`) con il Pixel 11 Pro collegato via USB, sbloccato e visibile in `adb devices` (se è vuoto o mostra `unauthorized`, chiedere all'utente di collegarlo o di accettare la chiave `adb` sul telefono), negli item che toccano persistenza o interfaccia del salvaschermo; verifiche manuali con il salvaschermo reale sul Pixel in carica per i comportamenti visibili (lampeggio, suono, animazione, burn-in). Non dichiarare verificato sul dispositivo un comportamento provato solo con test JVM.

Durante test e prove sul Pixel tenere attivo «Resta attivo» (`adb shell settings put global stay_on_while_plugged_in 7`), così il telefono non si blocca, e a fine lavori rimettere il valore originale; con il lavoro parallelo lo attiva e lo ripristina l'orchestratore, non i singoli worker. Non cambiare mai le impostazioni di sicurezza del blocco schermo: se il telefono è bloccato, chiedere all'utente di sbloccarlo. Passi e prove con il salvaschermo reale: `docs/design/configuration.md` (Pixel sempre sbloccato).

Dopo ogni merge in `main` pushato, eseguire `scripts/publish-prerelease.sh`, che aggiorna la pre-release `next` di GitHub con l'APK di `main`, poi aggiornare l'app ufficiale sul Pixel con l'APK firmato di `next`, conservandone lo stato (`adb install -r`); se il Pixel non è collegato o l'installazione fallisce, riportarlo all'utente. Alla chiusura di una versione, dopo il push del suo tag, eseguire `scripts/publish-release.sh vX.Y.Z`, che pubblica la release con l'APK e le note della sezione di `CHANGELOG.md`. Se uno script fallisce, riportare il motivo all'utente. Dettagli: `docs/design/configuration.md` (Build release e pubblicazione).

Test strumentali e verifiche manuali sul Pixel usano solo l'app di debug (`com.totocastaldi.android.pomodoro.debug`), che convive con l'app ufficiale; l'app ufficiale (`com.totocastaldi.android.pomodoro`) non si disinstalla e non si sostituisce mai con una build di prova (niente `adb uninstall` né `pm clear` sul suo package). L'app di debug, prototipi degli spike compresi, resta installata sul Pixel alla fine di prove e spike, perché l'utente vi fa le verifiche manuali: non si disinstalla.

## 7. Definition of Done additions

In addition to `docs/PROCESS.md` §6:

- Il comportamento visibile è verificato sul Pixel 11 Pro e l'outcome dice come.
- Nessuna nuova dipendenza inclusa nell'app ha una licenza incompatibile con Apache-2.0, né apre connessioni di rete o richiede il permesso `INTERNET`.

## 8. Process overrides

None.

## 9. Security and configuration

- Never commit secrets. L'app non richiede configurazione d'ambiente; chiavi di firma, file di proprietà della firma, `local.properties` e keystore restano fuori dal repository.
- Do not log tokens, credentials or sensitive personal data.
- Nessun SDK di analisi e nessuna connessione di rete (`docs/design/security.md`).

## 10. Parallel work

Settings of `docs/PROCESS-PARALLEL.md`, which explains them. If `Shared claims` is `on`, read its §1 before working on an item; a worker of parallel work also reads the **Workers** list of its §2, and the orchestrator follows the `orchestrate` skill.

- **Shared claims:** `on`
- **Parallel work:** `on`
- **Workspace root:** `../android-pomodoro-screensaver-work`
- **Worker agent command:** `pi --approve`
