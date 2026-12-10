# REQ-TIMER-002 — Pausa alla chiusura e stato persistente

**State:** Active

Quando il salvaschermo si chiude per qualsiasi motivo (Indietro, Home, sblocco del telefono, caricatore scollegato, chiamata in arrivo), o quando l'app aperta dal launcher non è più visibile (`REQ-APP-001`), una fase in corso va in pausa: il tempo trascorso con salvaschermo e app chiusi non viene contato. Alla riapertura, del salvaschermo o dell'app, nello stesso giorno, il timer mostra la stessa fase con lo stesso tempo rimasto, in pausa (in un giorno successivo il ciclo riparte dal primo pomodoro, REQ-TIMER-005), e la ripresa avviene con il comando Avvia; una fase terminata in attesa di conferma resta in attesa di conferma.

Lo stato del timer (fase, posizione nel ciclo, tempo rimasto, in corso/in pausa/in attesa di conferma) è salvato su disco e sopravvive alla chiusura del processo e al riavvio del telefono.
