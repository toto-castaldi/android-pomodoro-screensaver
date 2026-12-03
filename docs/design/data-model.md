# Data model

Modello concettuale in `:timer`; la forma fisica della persistenza è definita da `US-001`.

- **PhaseType:** `WORK`, `SHORT_BREAK`, `LONG_BREAK`, con durata fissa 25', 5', 15'.
- **TimerState:**
  - `phaseType` e `cyclePosition` (1–4, il pomodoro corrente o quello appena concluso);
  - `status`: `RUNNING` (con l'istante di riferimento da cui scorre e il tempo rimasto a quell'istante), `PAUSED` (con il tempo rimasto), `FINISHED` (fase terminata in attesa di conferma, con la fase successiva già determinata).
- **DailyCount:** data locale (`LocalDate`) e numero di pomodori completati in quella data; letto per una data diversa da oggi vale zero.
- **Preferences:** `soundEnabled` (predefinito `false`).
- **Comandi:** `start`, `pause`, `skip`, `confirm`, `tick(now)`, `onDreamStopped` (porta `RUNNING` in `PAUSED`).

Lo stato salvato su disco comprende `TimerState`, `DailyCount` e `Preferences`; un `RUNNING` letto da disco senza un Dream attivo si tratta come `PAUSED`.
