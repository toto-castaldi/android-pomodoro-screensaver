# REQ-STATS-001 — Storico dei pomodori

**State:** Active

L'app conserva sul telefono, senza limite di tempo, quanti pomodori sono stati completati in ogni data locale, con le stesse regole del contatore del giorno (`REQ-TIMER-004`). Lo storico comincia con il contatore presente sul telefono all'aggiornamento da una versione senza storico, se c'è, con la sua data; per i giorni precedenti non ci sono dati. Lo storico sopravvive alla chiusura del processo, al riavvio del telefono e all'aggiornamento dell'app.
