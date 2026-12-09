# REQ-ALERT-001 — Avviso visivo di fine fase

**State:** Active

Quando una fase (lavoro o pausa) termina, lo schermo del salvaschermo lampeggia a schermo intero, alternando lo sfondo con un colore chiaro e ben visibile e alla luminosità piena, per richiamare l'attenzione senza produrre suoni. Il lampeggio non supera i tre lampi al secondo. Il salvaschermo mostra la fase successiva che partirà.

Il lampeggio dura fino al tocco oppure per il tempo che l'utente sceglie dalla schermata aperta da «Personalizza» (`REQ-DREAM-004`): **Fino al tocco**, 5, 15, 30 o 60 secondi. La scelta è salvata su disco e vale dalla successiva apertura del salvaschermo; finché l'utente non sceglie, la durata è Fino al tocco.

Un tocco sullo schermo, in qualunque punto, ferma l'avviso e avvia subito la fase successiva (REQ-TIMER-001). Trascorso il tempo scelto senza un tocco, il lampeggio si ferma da solo e:

- alla fine di una pausa, la fase resta terminata in attesa di conferma: il salvaschermo mostra, fermi, gli stessi contenuti dell'avviso, con la protezione di `REQ-DREAM-002`, e il tocco avvia la fase successiva come durante il lampeggio;
- alla fine di un pomodoro di lavoro, la fine è confermata da sola ma la pausa non parte: il salvaschermo esegue l'animazione di transizione (`REQ-ALERT-003`) e poi mostra la pausa ferma, a tempo pieno, come una fase in pausa, che parte con il comando Avvia (`REQ-DREAM-001`).

Se il salvaschermo si chiude prima della conferma, alla riapertura la fase è ancora terminata in attesa di conferma e il lampeggio riparte, per l'intera durata scelta.
