# REQ-DREAM-001 — Salvaschermo interattivo con il timer

**State:** Active

L'app fornisce un salvaschermo di sistema (Daydream) selezionabile nelle impostazioni del salvaschermo di Android. Il salvaschermo è interattivo: i tocchi sui suoi elementi non lo chiudono. Mostra a schermo intero, senza scritte, il tempo rimasto della fase in formato `mm:ss`, l'icona della fase, i quattro pomodori del ciclo e il contatore del giorno (`REQ-TIMER-004`):

- **Icona della fase:** una per il lavoro e una per la pausa, la stessa per pausa breve e lunga. È piena quando la fase è in corso e grigia quando il timer è fermo; a timer fermo ha accanto l'icona dello stato in pausa (due barre). A fase terminata è quella della fase appena terminata, piena e senza l'icona dello stato in pausa, con il tempo fermo a `00:00`.
- **Pomodori del ciclo:** quattro icone a forma di pomodoro, colorate quelle dei pomodori del ciclo già passati, completati o saltati, e grigie quella del pomodoro in corso e quelle dei successivi. Un pomodoro arrivato a zero è già passato, anche in attesa di conferma; durante la pausa lunga sono tutte colorate e con il nuovo ciclo tornano tutte grigie.

Per l'accessibilità l'icona della fase ha come descrizione il tipo di fase (lavoro, pausa breve, pausa lunga) e lo stato del timer, o a fase terminata la fase appena conclusa e l'invito a toccare; i pomodori del ciclo hanno come descrizione la posizione nel ciclo (per esempio «Pomodoro 2 di 4»). Le animazioni di transizione (`REQ-ALERT-003`, `REQ-ALERT-005`) mantengono le loro scritte.

Il comando **Avvia/Pausa** è il tocco sulle cifre del tempo rimasto o sull'icona della fase, compreso lo spazio accanto riservato all'icona dello stato in pausa, anche quando questa non si vede: avvia una fase ferma, mette in pausa una fase in corso e la riprende. Non ha un pulsante né un'icona propri, e le cifre non cambiano aspetto con lo stato del timer: che la fase è ferma lo dicono l'icona della fase e quella dello stato in pausa. Per l'accessibilità il tempo e l'icona della fase sono comandi, con l'azione che eseguono (Avvia o Pausa) come descrizione del tocco; a fase terminata non lo sono. Un tocco sul resto dello schermo, fuori dai comandi, non ha effetto, salvo la conferma di una fase terminata (`REQ-TIMER-001`) e l'interruzione dell'animazione di transizione (`REQ-ALERT-003`, `REQ-ALERT-005`).

Gli altri comandi del salvaschermo sono sole icone, senza testo, con l'etichetta come descrizione per l'accessibilità. Salta fase (`REQ-TIMER-003`) serve solo ad agire: è un'icona pura, senza sfondo né bordo, e il suo colore neutro non cambia mai con lo stato del timer. Solo Suono on/off (`REQ-ALERT-002`) usa il colore, per indicare uno stato.

Il salvaschermo si chiude con i gesti di sistema (Indietro, Home) e negli altri casi in cui il sistema lo chiude.
