# Invariants and consistency

Regole che devono sempre valere; quelle del ciclo stanno in `:timer` e sono coperte dai suoi test JVM.

- Sequenza del ciclo: `WORK(1) → SHORT_BREAK → WORK(2) → SHORT_BREAK → WORK(3) → SHORT_BREAK → WORK(4) → LONG_BREAK → WORK(1)`. Salta fase segue la stessa sequenza.
- Il tempo rimasto non è mai negativo né superiore alla durata della fase, e dipende solo dal tempo trascorso dell'orologio iniettato mentre la fase è `RUNNING`.
- Con salvaschermo chiuso e app dal launcher non visibile nessuna fase scorre: ogni chiusura del salvaschermo e ogni uscita dell'app dal primo piano porta `RUNNING` in `PAUSED` prima del salvataggio (`:app`).
- Salvaschermo e app dal launcher sono lo stesso timer: leggono e scrivono lo stesso stato salvato e non scorrono mai insieme.
- Una fase `FINISHED` passa alla successiva solo con `confirm`, mai per il tempo che passa; unica eccezione, con un lampeggio a tempo, la fine del lampeggio, che porta la fase successiva (pausa o lavoro) in `PAUSED` a tempo pieno (`REQ-ALERT-001`): nessuna fase parte mai da sola.
- Nuovo giorno, nuovo ciclo (REQ-TIMER-005): quando la data locale è successiva a quella dell'ultima attività (fase in corso o comando dell'utente) e nessuna fase è `RUNNING`, il timer è sul primo pomodoro in `PAUSED` a tempo pieno, all'apertura come alla mezzanotte locale a salvaschermo o app aperti; una fase `RUNNING` a mezzanotte non si interrompe. Il ritorno al primo pomodoro non cambia il contatore del giorno né le opzioni.
- Il contatore del giorno aumenta di uno solo quando una fase `WORK` arriva a zero, mai per `skip` né per le pause; conta nella data locale in cui il pomodoro è completato e vale zero in ogni altra data.
- Il suono non suona mai se `soundEnabled` è `false`, né quando il sistema silenzierebbe una notifica.
- Il lampeggio non supera i tre lampi al secondo.
- L'app non apre connessioni di rete.
