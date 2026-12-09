# REQ-ALERT-004 — Scelta dell'animazione di fine pomodoro

**State:** Active

L'utente sceglie dalla schermata aperta da «Personalizza» (`REQ-DREAM-004`) quali animazioni di transizione il salvaschermo può eseguire a fine pomodoro: una o più, mai nessuna (l'ultima selezionata non si può deselezionare). La scelta è salvata su disco e vale dalla successiva apertura del salvaschermo. Finché l'utente non sceglie, anche dopo l'aggiornamento da una versione senza scelta, è selezionata la sola **Anelli**.

A ogni fine pomodoro il salvaschermo esegue una sola animazione. Se ne è selezionata una, è sempre quella; se ne sono selezionate più di una, è scelta a caso tra le selezionate, con la stessa probabilità, esclusa l'ultima mostrata: la stessa animazione non si vede mai due volte di fila, neppure se tra le due il salvaschermo è stato chiuso. Un'animazione interrotta da un tocco conta come mostrata.

Animazioni disponibili:

- **Anelli:** anelli che crescono dal centro fino oltre i bordi dello schermo.
- **Bevi un bicchiere d'acqua:** un bicchiere d'acqua stilizzato animato, con l'invito a bere, per aiutare a mantenersi idratati.
- **Alzati e fai stretching:** una figura stilizzata che si alza e si allunga, con l'invito ad alzarsi e fare stretching.
- **Riposa gli occhi:** un occhio stilizzato animato, con l'invito a guardare lontano.

Ogni animazione rispetta `REQ-ALERT-003` e mostra che il pomodoro è completato; dopo la conferma con un tocco mostra anche che la pausa è avviata, mentre dopo la conferma automatica alla fine di un lampeggio a tempo (`REQ-ALERT-001`), quando la pausa resta ferma, non lo mostra.
