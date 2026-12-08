# REQ-STATS-003 — Riepilogo delle statistiche

**State:** Active

La schermata Statistiche (`REQ-STATS-002`) mostra, calcolati su tutto lo storico (`REQ-STATS-001`):

- **Totali per settimana:** i pomodori di ogni settimana, dalla più recente alla prima dello storico, comprese quelle a zero.
- **Media:** i pomodori al giorno, con un decimale, nei giorni con almeno un pomodoro.
- **Record:** il maggior numero di pomodori in un giorno, con la data; a pari numero la più recente.
- **Giorni consecutivi:** quanti giorni di fila, fino a oggi, hanno almeno un pomodoro, sabati e domeniche compresi; finché oggi non ne ha nessuno si conta fino a ieri.

Senza pomodori nello storico il riepilogo non si mostra.
