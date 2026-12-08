# REQ-TIMER-004 — Contatore dei pomodori del giorno

**State:** Active

Il salvaschermo mostra quanti pomodori sono stati completati nel giorno corrente, con un piccolo numero accanto ai pomodori del ciclo (per esempio «× 6»), assente finché non ce n'è nessuno. Un pomodoro è **completato** quando il tempo di una fase di lavoro arriva a zero; i pomodori saltati (REQ-TIMER-003) e le pause non contano. Il giorno è la data locale del telefono: il contatore riparte da zero alla mezzanotte locale, anche mentre il salvaschermo è aperto, e un pomodoro conta nel giorno in cui è stato completato. Il contatore è salvato su disco e sopravvive alla chiusura del processo e al riavvio del telefono.
