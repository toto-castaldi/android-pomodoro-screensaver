# REQ-TIMER-005 — Nuovo ciclo a ogni giorno

**State:** Active

Ogni giorno locale del telefono comincia con un ciclo nuovo: quando la data locale non è più quella dell'ultima attività del timer e nessuna fase è in corso, il timer torna al primo pomodoro del ciclo, fermo, con il tempo pieno, e parte solo con il comando Avvia, come alla prima apertura (REQ-TIMER-001). L'**attività** è una fase in corso o un comando dell'utente (Avvia, pausa, conferma della fine di una fase, Salta fase).

Il ciclo riparte sia all'apertura del salvaschermo o dell'app dal launcher in un giorno successivo, sia alla mezzanotte locale a salvaschermo o app aperti, quando il timer è in pausa o una fase terminata attende la conferma: in questo caso l'avviso di fine fase si interrompe. Una fase in corso a mezzanotte non si interrompe: continua e termina normalmente, e il ciclo prosegue da lì. Il ritorno al primo pomodoro non cambia il contatore dei pomodori del giorno (REQ-TIMER-004) né le opzioni.
