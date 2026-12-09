# REQ-TIMER-001 — Ciclo Pomodoro

**State:** Active

Il timer alterna fasi di **lavoro** di 25 minuti e **pause brevi** di 5 minuti; dopo il quarto pomodoro del ciclo la pausa è una **pausa lunga** di 15 minuti, dopo la quale il ciclo ricomincia dal primo pomodoro. Le durate e il numero di pomodori per ciclo sono fissi.

Alla prima apertura, senza uno stato salvato, il timer è fermo sul primo pomodoro del ciclo con il tempo pieno e parte solo con il comando Avvia. Una fase in corso conta il tempo reale trascorso, non i fotogrammi mostrati: il tempo rimasto non deriva quando l'interfaccia rallenta o salta aggiornamenti.

Quando il tempo di una fase arriva a zero, la fase è **terminata**: il timer si ferma in attesa di conferma mostrando la fase successiva, e il tempo della fase successiva parte solo quando l'utente conferma con un tocco sullo schermo; la conferma avvia subito la fase successiva. Con un lampeggio a tempo (`REQ-ALERT-001`), alla fine del lampeggio la fine è confermata da sola, per il lavoro e per la pausa, e la fase successiva si mostra ferma, a tempo pieno, finché l'utente non la avvia con il comando Avvia: nessuna fase parte mai senza un tocco. L'avviso che accompagna l'attesa è descritto in REQ-ALERT-001 e REQ-ALERT-002.
