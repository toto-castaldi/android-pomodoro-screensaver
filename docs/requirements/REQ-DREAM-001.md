# REQ-DREAM-001 — Salvaschermo interattivo con il timer

**State:** Active

L'app fornisce un salvaschermo di sistema (Daydream) selezionabile nelle impostazioni del salvaschermo di Android. Il salvaschermo è interattivo: i tocchi sui suoi elementi non lo chiudono. Mostra a schermo intero il tempo rimasto della fase in formato `mm:ss`, il tipo di fase (lavoro, pausa breve, pausa lunga), la posizione del pomodoro nel ciclo (per esempio 2 di 4) e lo stato in pausa quando il timer è fermo.

Un pulsante visibile **Avvia/Pausa** avvia una fase ferma, mette in pausa una fase in corso e la riprende; la sua icona indica l'azione che esegue.

I comandi del salvaschermo sono sole icone, senza testo, con l'etichetta come descrizione per l'accessibilità. Avvia/Pausa e Salta fase (`REQ-TIMER-003`) servono solo ad agire: sono icone pure, senza sfondo né bordo, e il loro colore neutro non cambia mai con lo stato del timer. Solo Suono on/off (`REQ-ALERT-002`) usa il colore, per indicare uno stato.

Il salvaschermo si chiude con i gesti di sistema (Indietro, Home) e negli altri casi in cui il sistema lo chiude.
