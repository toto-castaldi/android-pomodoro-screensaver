# REQ-ALERT-005 — Animazione di transizione a fine pausa

**State:** Active

Quando la fine di una pausa (breve o lunga) è confermata, prima di mostrare il pomodoro di lavoro successivo il salvaschermo esegue una breve animazione di transizione dedicata, di non più di cinque secondi: un pomodoro stilizzato che rientra sullo schermo, crescendo e muovendosi, con la scritta «Si torna al lavoro», e che muove i contenuti su tutta l'area dello schermo. È una sola e non si sceglie da «Personalizza»: le animazioni selezionabili (`REQ-ALERT-004`) valgono solo per la fine di un pomodoro.

L'animazione segue le stesse regole di quella di fine pomodoro (`REQ-ALERT-003`): con la conferma con un tocco il tempo del pomodoro parte con la conferma, durante l'animazione; con la conferma da sola, alla fine di un lampeggio a tempo (`REQ-ALERT-001`), l'animazione parte da sola e il pomodoro resta fermo, a tempo pieno, finché l'utente non lo avvia con il comando Avvia (`REQ-DREAM-001`). L'animazione non lampeggia, non produce suoni e un tocco durante l'animazione la interrompe e mostra subito il pomodoro, senza avviarlo se è fermo.
