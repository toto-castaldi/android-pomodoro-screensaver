# Requirements — android-pomodoro-screensaver

**Target version:** v0.2.0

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

- **Utente:** l'unico utente, il proprietario del telefono, che lavora alla scrivania con il telefono in carica; avvia, mette in pausa e salta le fasi, conferma la fine di una fase e attiva o disattiva il suono, dal salvaschermo o da «Personalizza», e sceglie le animazioni di fine pomodoro e la durata del lampeggio da «Personalizza».
- **Sistema Android:** avvia il salvaschermo quando il telefono è in carica e inattivo, e lo chiude quando l'utente sblocca il telefono, scollega il caricatore, preme Indietro o Home o arriva una chiamata.

## Scope

La v0.2.0 è dedicata alle animazioni di fine pomodoro (l'utente sceglie quali vedere, e alcune sono un promemoria di benessere), alla durata del lampeggio di fine fase e a comandi del salvaschermo più essenziali.

In scope:

- scelta di una o più animazioni di fine pomodoro da «Personalizza», con scelta casuale tra quelle selezionate (`REQ-ALERT-004`, `REQ-DREAM-004`);
- animazione «Bevi un bicchiere d'acqua», oltre a quella con gli anelli, che resta la predefinita (`REQ-ALERT-004`);
- animazione «Alzati e fai stretching» (`REQ-ALERT-004`);
- animazione «Riposa gli occhi» (`REQ-ALERT-004`);
- comandi del salvaschermo razionalizzati: sole icone, suono a sinistra colorato se attivo, fase e contatore al centro (`REQ-DREAM-001`, `REQ-DREAM-003`, `REQ-ALERT-002`);
- avvio e pausa con il tocco sulle cifre del tempo o sull'icona della fase, al posto del pulsante (`REQ-DREAM-001`, `REQ-DREAM-003`);
- salvaschermo senza scritte: icona della fase, quattro pomodori del ciclo e numero dei pomodori del giorno (`REQ-DREAM-001`, `REQ-DREAM-003`, `REQ-TIMER-004`);
- durata del lampeggio di fine fase, fino al tocco o per un tempo scelto da «Personalizza» (`REQ-ALERT-001`, `REQ-DREAM-004`);

Out of scope:

- animazioni al posto del lampeggio o durante la pausa, e animazioni a fine pausa;
- scelta dell'animazione con un pulsante del salvaschermo;
- durata configurabile dell'animazione di fine pomodoro;
- animazioni create o importate dall'utente.

## Areas

Functional requirement IDs: `REQ-<AREA>-NNN`; non-functional: `REQ-NFR-NNN`. Areas used in this project:

| Area | Meaning |
| ---- | ------- |
| `TIMER` | ciclo Pomodoro, pausa e ripresa, salto di fase, persistenza dello stato, contatore del giorno |
| `DREAM` | salvaschermo di sistema interattivo e sua presentazione |
| `ALERT` | avviso di fine fase: lampeggio, suono, animazione di transizione |
| `NFR` | non-functional requirements |
