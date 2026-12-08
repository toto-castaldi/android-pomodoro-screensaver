# REQ-DREAM-001 — Salvaschermo interattivo con il timer

**State:** Active

L'app fornisce un salvaschermo di sistema (Daydream) selezionabile nelle impostazioni del salvaschermo di Android. Il salvaschermo è interattivo: i tocchi sui suoi elementi non lo chiudono. Mostra a schermo intero il tempo rimasto della fase in formato `mm:ss`, il tipo di fase (lavoro, pausa breve, pausa lunga), la posizione del pomodoro nel ciclo (per esempio 2 di 4) e lo stato in pausa quando il timer è fermo.

Il comando **Avvia/Pausa** è il tocco sulle cifre del tempo rimasto: avvia una fase ferma, mette in pausa una fase in corso e la riprende. Non ha un pulsante né un'icona, e le cifre non cambiano aspetto con lo stato del timer: che la fase è ferma lo dice l'indicazione dello stato in pausa. Per l'accessibilità il tempo è un comando, con l'azione che esegue (Avvia o Pausa) come descrizione. Un tocco sul resto dello schermo, fuori dai comandi, non ha effetto, salvo la conferma di una fase terminata (`REQ-TIMER-001`) e l'interruzione dell'animazione di transizione (`REQ-ALERT-003`).

Gli altri comandi del salvaschermo sono sole icone, senza testo, con l'etichetta come descrizione per l'accessibilità. Salta fase (`REQ-TIMER-003`) serve solo ad agire: è un'icona pura, senza sfondo né bordo, e il suo colore neutro non cambia mai con lo stato del timer. Solo Suono on/off (`REQ-ALERT-002`) usa il colore, per indicare uno stato.

Il salvaschermo si chiude con i gesti di sistema (Indietro, Home) e negli altri casi in cui il sistema lo chiude.
