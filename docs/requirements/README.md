# Requirements — android-pomodoro-screensaver

**Target version:** v0.1.0

**State:** baseline

The *what* of the project, one file per requirement (`docs/process/docs.md` §1). The *how* is in `docs/design/`. Every change of scope or behavior is recorded here before updating backlog and implementation (`docs/PROCESS.md` §3, `docs/process/docs.md`). List the requirements with `python3 .agents/tools/backlog.py docs`; read only the files you need.

| File | Content |
| --- | --- |
| `README.md` | goal, actors, scope of the open version, requirement areas |
| `glossary.md` | terms used in requirements, backlog and code |
| `acceptance.md` | release acceptance of the open version |
| `REQ-<AREA>-NNN.md` | one requirement; copy `_TEMPLATE.md` |

## Goal

Lavorare con la tecnica del Pomodoro senza prendere in mano il telefono e senza fare rumore in ufficio. Il telefono in carica sulla scrivania (Pixel 11 Pro) mostra come salvaschermo di sistema un timer Pomodoro interattivo: si avvia, si mette in pausa e si salta una fase con pulsanti sullo schermo, e a fine fase lo schermo lampeggia finché non lo si tocca, con un suono solo se attivato.

Successo per v0.1.0: l'utente imposta il salvaschermo sul Pixel, completa una giornata di pomodori usando solo lo schermo del telefono in carica, vede quanti pomodori ha completato e installa e aggiorna l'app dall'APK firmato su GitHub Releases.

## Actors

- **Utente:** l'unico utente, il proprietario del telefono, che lavora alla scrivania con il telefono in carica; avvia, mette in pausa e salta le fasi, conferma la fine di una fase e attiva o disattiva il suono, dal salvaschermo o da «Personalizza».
- **Sistema Android:** avvia il salvaschermo quando il telefono è in carica e inattivo, e lo chiude quando l'utente sblocca il telefono, scollega il caricatore, preme Indietro o Home o arriva una chiamata.

## Scope

### In scope for v0.1.0

- Salvaschermo di sistema (Daydream) interattivo con il timer a schermo intero (`REQ-DREAM-001`).
- Immagine del salvaschermo nell'elenco dei salvaschermi di Android, diversa tra app ufficiale e app di debug (`REQ-DREAM-005`).
- Disposizione adatta all'orientamento verticale e orizzontale (`REQ-DREAM-003`).
- Ciclo Pomodoro fisso: lavoro 25', pausa breve 5', pausa lunga 15' dopo il quarto pomodoro (`REQ-TIMER-001`).
- Pulsanti visibili Avvia/Pausa, Salta fase e Suono on/off (`REQ-DREAM-001`, `REQ-TIMER-003`, `REQ-ALERT-002`).
- Schermata delle impostazioni dell'app aperta da «Personalizza» nelle impostazioni del salvaschermo di Android, con l'opzione Suono on/off (`REQ-DREAM-004`).
- Pausa automatica alla chiusura del salvaschermo e stato persistente su disco (`REQ-TIMER-002`).
- Avviso di fine fase con lampeggio dello schermo fino al tocco, suono di notifica opzionale e disattivato all'inizio (`REQ-ALERT-001`, `REQ-ALERT-002`).
- Breve animazione di transizione alla conferma della fine di un pomodoro (`REQ-ALERT-003`).
- Contatore dei pomodori completati nel giorno, azzerato a mezzanotte (`REQ-TIMER-004`).
- Protezione dello schermo dal burn-in (`REQ-DREAM-002`).
- Interfaccia in inglese e italiano (`REQ-NFR-001`), icona dell'app (`REQ-NFR-006`), app di debug accanto all'app ufficiale (`REQ-NFR-007`).
- Distribuzione come APK release firmato su GitHub Releases, con pre-release dell'ultimo `main` (`REQ-NFR-005`), licenza Apache-2.0 (`REQ-NFR-004`).

### Out of scope for v0.1.0

Do not introduce these without first updating the requirements and the backlog:

- Durate delle fasi e numero di pomodori per ciclo configurabili; opzioni diverse dal Suono on/off nella schermata delle impostazioni.
- Avvio o uso del timer fuori dal salvaschermo (app, notifica, tile, widget, servizio in background): a salvaschermo chiuso il timer è in pausa.
- Vibrazione a fine fase; suoni diversi dal suono di notifica predefinito.
- Statistiche e storico dei pomodori oltre il contatore del giorno.
- Account, sincronizzazione, rete, telemetria.
- Pubblicazione su Google Play o altri store; supporto mirato a dispositivi diversi dal Pixel di riferimento.

## Areas

Functional requirement IDs: `REQ-<AREA>-NNN`; non-functional: `REQ-NFR-NNN`. Areas used in this project:

| Area | Meaning |
| ---- | ------- |
| `TIMER` | ciclo Pomodoro, pausa e ripresa, salto di fase, persistenza dello stato, contatore del giorno |
| `DREAM` | salvaschermo di sistema interattivo e sua presentazione |
| `ALERT` | avviso di fine fase: lampeggio, suono, animazione di transizione |
| `NFR` | non-functional requirements |
