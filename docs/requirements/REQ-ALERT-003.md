# REQ-ALERT-003 — Animazione di transizione a fine pomodoro

**State:** Active

Quando l'utente conferma con un tocco la fine di un pomodoro di lavoro, prima di mostrare la pausa il salvaschermo esegue una breve animazione di transizione, una di quelle selezionate dall'utente (`REQ-ALERT-004`), di non più di cinque secondi, che segnala il pomodoro completato e muove i contenuti su tutta l'area dello schermo. Il tempo della pausa parte con la conferma, durante l'animazione. Se invece la fine del pomodoro è confermata da sola, alla fine di un lampeggio a tempo (`REQ-ALERT-001`), l'animazione parte da sola e la pausa resta ferma, a tempo pieno, finché l'utente non la avvia con il comando Avvia (`REQ-DREAM-001`). L'animazione non lampeggia, non produce suoni e un tocco durante l'animazione la interrompe e mostra subito la pausa, senza avviarla se è ferma. Alla fine di una pausa il salvaschermo esegue invece l'animazione dedicata di `REQ-ALERT-005`.
