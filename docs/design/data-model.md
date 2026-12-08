# Data model

Modello concettuale in `:timer`; la forma fisica della persistenza è in [Persistenza](#persistenza).

- **PhaseType:** `WORK`, `SHORT_BREAK`, `LONG_BREAK`, con durata fissa 25', 5', 15' (`PhaseDurations`).
- **Phase:** `type` e `cyclePosition` (1–4, il pomodoro corrente o quello appena concluso: una pausa ha la posizione del pomodoro che la precede); `next()` dà la fase successiva del ciclo.
- **TimerState:** `phase` e `status`: `Running` (con l'istante di riferimento dell'orologio da cui scorre e il tempo rimasto a quell'istante), `Paused` (con il tempo rimasto), `Finished` (fase terminata in attesa di conferma; la fase successiva è `phase.next()`).
- **Clock:** orologio monotono iniettato (`now()`, tempo trascorso da un'origine arbitraria); in `:app` è `SystemClock.elapsedRealtime()`.
- **Calendario:** `java.time.Clock` iniettato (istante reale e fuso orario) che dà la data locale del contatore; in `:app` è l'ora di sistema nel fuso orario corrente del telefono, riletto a ogni chiamata.
- **DailyCount:** data locale (`LocalDate`) e numero di pomodori completati in quella data; letto per una data diversa da oggi vale zero (`on(day)`), un pomodoro completato in un'altra data riparte da uno (`plusOne(day)`); `DailyCount.NONE` senza pomodori. `PomodoroTimer` aumenta il contatore in `tick` quando una fase `WORK` passa a `FINISHED`, datandolo all'istante reale in cui il tempo è arrivato a zero (non a quello del tick), e dà `completedToday` per la data di oggi del calendario.
- **Preferences:** `soundEnabled` (predefinito `false`) e l'animazione di fine pomodoro (`PomodoroAnimation`, predefinita `RINGS`).
- **Comandi** di `PomodoroTimer`: `start`, `pause`, `confirm`, `tick` (leggono l'istante dall'orologio), `onDreamStopped` (porta `RUNNING` in `PAUSED`), `skip` (da `RUNNING` o `PAUSED` avvia subito `phase.next()` in `RUNNING` a tempo pieno senza contare il pomodoro; prima esegue `tick`, quindi una fase già arrivata a zero diventa `FINISHED`, conta se di lavoro, e attende `confirm`); `snapshot()` dà lo stato da salvare, `restore(saved, durations)` quello letto da disco.

Lo stato salvato su disco comprende `TimerState`, `DailyCount` e `Preferences`; la `TimerSession` riceve calendario, contatore letto e salvataggio in un `DailyCountSetting` e mostra il contatore di oggi in `TimerUi.completedToday`, ricalcolato a ogni tick (così si azzera alla mezzanotte locale anche a salvaschermo aperto); un `RUNNING` letto da disco senza un Dream attivo si tratta come `PAUSED`.

## Persistenza

- **DataStore Preferences** (`androidx.datastore:datastore-preferences`, Apache-2.0, nessuna rete), un solo file `pomodoro` nello storage privato dell'app (`files/datastore/pomodoro.preferences_pb`), aperto una volta per processo (`TimerStore.of`).
- **Chiavi del timer:** `timer_phase_type` (nome di `PhaseType`), `timer_cycle_position` (intero), `timer_status` (`PAUSED` o `FINISHED`), `timer_remaining_ms` (tempo rimasto in millisecondi, 0 per `FINISHED`).
- **Chiavi del contatore:** `count_date` (data locale ISO-8601 `yyyy-MM-dd`) e `count_value` (intero ≥ 0), lette all'apertura del Dream (`TimerStore.loadDailyCount`; senza valori validi `DailyCount.NONE`) e scritte da `TimerStore.saveDailyCount` a ogni aggiornamento, saltando un contatore uguale all'ultimo salvato, con le stesse regole di scrittura del timer.
- **Chiavi delle preferenze:** `pref_sound_enabled` (booleano; assente vale `false`), letta all'apertura del Dream (`TimerStore.loadSoundEnabled`) e scritta a ogni cambio dal pulsante Suono on/off o dalla schermata delle impostazioni, che la osserva con il flusso `TimerStore.soundEnabled` (`TimerStore.saveSoundEnabled`), con le stesse regole di scrittura del timer; `pref_pomodoro_animation` (id di `PomodoroAnimation`: `rings` o `water`; assente o sconosciuto vale `rings`), letta all'apertura del Dream (`TimerStore.loadAnimation`) e dal flusso `TimerStore.animation` nella schermata delle impostazioni, che la scrive (`TimerStore.saveAnimation`).
- Su disco non c'è mai `RUNNING`: una fase in corso si salva come `PAUSED` con il tempo mostrato a schermo (secondi arrotondati per eccesso), così alla riapertura, anche dopo la morte del processo, è in pausa con il tempo rimasto.
- Senza stato, o con uno stato non valido (tipo sconosciuto, posizione fuori dal ciclo), il timer parte da quello iniziale; un tempo rimasto oltre la durata della fase (durate diverse tra build) si riduce alla durata, un tempo zero è una fase `FINISHED`.
- Scritture: `TimerStore.save` salta uno stato uguale all'ultimo salvato e scrive in uno scope proprio del processo, una scrittura alla volta nell'ordine delle chiamate, così l'ultima vince anche se il Dream è distrutto subito dopo la chiusura.
