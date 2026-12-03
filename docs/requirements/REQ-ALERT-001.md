# REQ-ALERT-001 — Avviso visivo di fine fase

**State:** Active

Quando una fase (lavoro o pausa) termina, lo schermo del salvaschermo lampeggia a schermo intero, alternando lo sfondo con un colore chiaro e ben visibile e alla luminosità piena, per richiamare l'attenzione senza produrre suoni. Il lampeggio non supera i tre lampi al secondo. Il salvaschermo mostra la fase successiva che partirà.

Il lampeggio continua finché l'utente tocca lo schermo, in qualunque punto: il tocco ferma l'avviso e avvia subito la fase successiva (REQ-TIMER-001). Se il salvaschermo si chiude durante il lampeggio, alla riapertura la fase è ancora terminata in attesa di conferma e il lampeggio riprende.
