# Requirements — android-pomodoro-screensaver

**Target version:** v0.3.0

**State:** baseline

The *what* of the project, one file per requirement (`docs/process/docs.md` §1). The *how* is in `docs/design/`. Every change of scope or behavior is recorded here before updating backlog and implementation (`docs/PROCESS.md` §3, `docs/process/docs.md`). List the requirements with `python3 .agents/tools/backlog.py docs`; read only the files you need.

| File | Content |
| --- | --- |
| `README.md` | goal, actors, scope of the open version, requirement areas |
| `glossary.md` | terms used in requirements, backlog and code |
| `acceptance.md` | release acceptance of the open version |
| `REQ-<AREA>-NNN.md` | one requirement; copy `_TEMPLATE.md` |

## Goal

Lavorare con la tecnica del Pomodoro senza prendere in mano il telefono e senza fare rumore in ufficio. Il telefono in carica sulla scrivania (Pixel 11 Pro) mostra come salvaschermo di sistema un timer Pomodoro interattivo: si avvia e si mette in pausa una fase toccando il tempo o l'icona della fase, la si salta con un pulsante sullo schermo, e a fine fase lo schermo lampeggia finché non lo si tocca o per il tempo scelto, con un suono solo se attivato.

Successo: l'utente imposta il salvaschermo sul Pixel, completa una giornata di pomodori usando solo lo schermo del telefono in carica, vede quanti pomodori ha completato e installa e aggiorna l'app dall'APK firmato su GitHub Releases.

## Actors

- **Utente:** l'unico utente, il proprietario del telefono, che lavora alla scrivania con il telefono in carica; avvia, mette in pausa e salta le fasi, conferma la fine di una fase e attiva o disattiva il suono, dal salvaschermo, dall'app aperta dal launcher o da «Personalizza», e da «Personalizza» sceglie le animazioni di fine pomodoro e la durata del lampeggio e guarda le statistiche.
- **Sistema Android:** avvia il salvaschermo quando il telefono è in carica e inattivo, e lo chiude quando l'utente sblocca il telefono, scollega il caricatore, preme Indietro o Home o arriva una chiamata.

## Scope

La v0.3.0 è dedicata alle statistiche dei pomodori completati e all'uso del timer come app normale, aperta dal launcher.

In scope:

- storico dei pomodori per giorno, conservato sul telefono senza limite (`REQ-STATS-001`);
- schermata Statistiche aperta da «Personalizza», con il grafico dei giorni della settimana (`REQ-STATS-002`, `REQ-DREAM-004`);
- totali per settimana, media, record e giorni consecutivi (`REQ-STATS-003`);
- pre-release `next` pubblicata anche senza una versione aperta (`REQ-NFR-005`);
- timer aperto come app dal launcher, con lo stesso stato del salvaschermo e in pausa quando l'app non è visibile (`REQ-APP-001`);
- impostazioni di «Personalizza», Statistiche comprese, aperte anche dal pulsante con tre puntini dell'app del launcher, non dal salvaschermo (`REQ-APP-001`, `REQ-DREAM-004`);
- nell'app del launcher, con la rotazione automatica disattivata, icona di rotazione che gira la schermata quando il telefono è girato (`REQ-APP-001`);
- con un lampeggio a tempo, alla fine del lampeggio di fine pomodoro animazione di transizione da sola e pausa mostrata ferma, da avviare con Avvia (`REQ-ALERT-001`, `REQ-ALERT-003`, `REQ-TIMER-001`);
- animazione di transizione dedicata anche a fine pausa e, con un lampeggio a tempo, alla fine del lampeggio di fine pausa transizione da sola e pomodoro mostrato fermo, da avviare con Avvia (`REQ-ALERT-001`, `REQ-ALERT-005`, `REQ-TIMER-001`).

Out of scope:

- statistiche nel salvaschermo;
- azzeramento, modifica, esportazione o sincronizzazione dello storico;
- statistiche delle pause, dei pomodori saltati o del tempo di lavoro parziale;
- timer che scorre con salvaschermo e app chiusi (servizio in background, notifica, tile, widget);
- opzioni e statistiche aperte dal salvaschermo.

## Areas

Functional requirement IDs: `REQ-<AREA>-NNN`; non-functional: `REQ-NFR-NNN`. Areas used in this project:

| Area | Meaning |
| ---- | ------- |
| `TIMER` | ciclo Pomodoro, pausa e ripresa, salto di fase, persistenza dello stato, contatore del giorno |
| `DREAM` | salvaschermo di sistema interattivo e sua presentazione |
| `APP` | timer usato come app normale, aperta dal launcher |
| `ALERT` | avviso di fine fase: lampeggio, suono, animazione di transizione |
| `STATS` | storico e statistiche dei pomodori completati |
| `NFR` | non-functional requirements |
