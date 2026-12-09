# REQ-APP-001 — Timer come app dal launcher

**State:** Active

L'app ha una voce nel launcher di Android, con la sua icona (`REQ-NFR-006`), che apre il timer a schermo intero come un'app normale, anche con il telefono non in carica. La schermata dell'app mostra gli stessi contenuti del salvaschermo, con la stessa disposizione in verticale e in orizzontale (`REQ-DREAM-001`, `REQ-DREAM-003`), e offre gli stessi comandi: Avvia/Pausa, Salta fase (`REQ-TIMER-003`), Suono on/off (`REQ-ALERT-002`) e la conferma della fase terminata (`REQ-TIMER-001`). A fine fase dà lo stesso avviso del salvaschermo (`REQ-ALERT-001`, `REQ-ALERT-002`, `REQ-ALERT-003`), con le opzioni scelte da «Personalizza» (`REQ-DREAM-004`), e usa la stessa protezione dal burn-in (`REQ-DREAM-002`).

Solo la schermata dell'app, e non il salvaschermo, mostra anche un pulsante con tre puntini che apre la schermata delle impostazioni di «Personalizza» (`REQ-DREAM-004`), con le stesse opzioni e la voce Statistiche. Aprendo le impostazioni l'app non è più visibile e la fase in corso va in pausa; tornando indietro si ritrova il timer con le scelte fatte nelle impostazioni.

Il timer dell'app e quello del salvaschermo sono lo stesso timer: fase, posizione nel ciclo, tempo rimasto, stato, contatore del giorno (`REQ-TIMER-004`) e storico (`REQ-STATS-001`) sono condivisi, e un pomodoro completato nell'app conta come uno completato nel salvaschermo.

Mentre la schermata dell'app è visibile, lo schermo resta acceso. Quando l'app non è più visibile (Indietro, Home, cambio di app, schermo spento, chiamata in arrivo, avvio del salvaschermo) una fase in corso va in pausa e lo stato è salvato su disco, come alla chiusura del salvaschermo (`REQ-TIMER-002`): non ci sono servizi in background né notifiche.

I testi sono in inglese e italiano (`REQ-NFR-001`). L'app non richiede permessi né connessioni di rete per questa schermata.
