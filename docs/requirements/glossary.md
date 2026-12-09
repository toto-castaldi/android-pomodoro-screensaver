# Glossary

Terms used consistently in requirements, backlog and code.

- **Salvaschermo (Daydream, dream):** la funzione di sistema di Android che mostra un'app a schermo intero quando il telefono è in carica e inattivo; nel codice è un `DreamService`.
- **Salvaschermo interattivo:** salvaschermo i cui tocchi arrivano all'interfaccia dell'app invece di chiuderlo.
- **Fase:** intervallo di tempo del ciclo, di tipo *lavoro*, *pausa breve* o *pausa lunga* (code: `Phase`, `PhaseType.WORK`, `SHORT_BREAK`, `LONG_BREAK`).
- **Pomodoro:** una fase di lavoro di 25 minuti.
- **Ciclo:** quattro pomodori, ciascuno seguito da una pausa breve tranne il quarto, seguito dalla pausa lunga; poi il ciclo ricomincia.
- **Posizione nel ciclo:** il numero (da 1 a 4) del pomodoro corrente o di quello appena concluso nel ciclo.
- **In corso / in pausa:** una fase il cui tempo scorre / è fermo; il comando *Avvia/Pausa*, il tocco sulle cifre del tempo o sull'icona della fase, passa dall'uno all'altro.
- **Fase terminata (in attesa di conferma):** stato in cui il tempo di una fase è arrivato a zero e il timer aspetta il tocco dell'utente per avviare la fase successiva; con un lampeggio a tempo, l'attesa finisce da sola con il lampeggio e la fase successiva resta ferma.
- **Conferma:** il tocco sullo schermo che ferma l'avviso di fine fase e avvia la fase successiva.
- **Avviso di fine fase:** il lampeggio dello schermo, più il suono se attivo, durante l'attesa di conferma; il lampeggio dura fino alla conferma o per il tempo scelto dall'utente.
- **Animazione di fine pomodoro (animazione di transizione):** la breve animazione che segue la conferma della fine di un pomodoro, data dal tocco o da sola alla fine di un lampeggio a tempo, prima di mostrare la pausa.
- **Animazione di fine pausa:** la breve animazione dedicata, non selezionabile, che segue la conferma della fine di una pausa, data dal tocco o da sola alla fine di un lampeggio a tempo, prima di mostrare il pomodoro successivo.
- **Salta fase:** comando che termina subito la fase corrente senza avviso e avvia la successiva.
- **Pomodoro completato:** pomodoro il cui tempo è arrivato a zero; un pomodoro saltato non è completato.
- **Contatore del giorno:** numero dei pomodori completati nella data locale corrente.
- **Storico:** il numero di pomodori completati in ogni data locale, conservato sul telefono.
- **Burn-in:** segno permanente lasciato su uno schermo OLED da pixel accesi a lungo nella stessa posizione.
- **App ufficiale / app di debug:** l'app installata dall'APK release firmato e la build di debug con identificativo `.debug`, che convivono sul Pixel di riferimento.
- **Pixel di riferimento:** il Pixel 11 Pro dell'utente, su cui si verificano i comportamenti visibili.
