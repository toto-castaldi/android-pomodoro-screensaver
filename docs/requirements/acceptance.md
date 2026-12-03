# Release acceptance — v0.1.0

The version can be closed only when:

- Sul Pixel di riferimento, con l'app ufficiale installata dall'APK release firmato di GitHub Releases, il salvaschermo *Pomodoro* si seleziona nelle impostazioni del salvaschermo e parte con il telefono in carica.
- Un ciclo completo si esegue usando solo lo schermo del salvaschermo: Avvia, quattro pomodori con le loro pause brevi e la pausa lunga, con il lampeggio a ogni fine fase fermato da un tocco che avvia la fase successiva e l'animazione di transizione dopo ogni pomodoro confermato.
- Pausa, ripresa e Salta fase funzionano dai pulsanti visibili; un pomodoro saltato non aumenta il contatore del giorno, uno completato sì.
- Con il suono disattivato (stato iniziale) la fine di una fase non produce alcun suono; con il suono attivato suona una volta il suono di notifica, salvo modalità silenziosa o Non disturbare.
- Chiudendo il salvaschermo (sblocco o caricatore scollegato) con una fase in corso e riaprendolo più tardi, anche dopo un riavvio del telefono, la fase è in pausa con lo stesso tempo rimasto e il contatore del giorno è invariato.
- Dopo la mezzanotte locale il contatore del giorno riparte da zero.
- Durante un'ora di salvaschermo i contenuti si spostano periodicamente su sfondo nero.
- L'APK della versione si installa come aggiornamento dell'APK della pre-release `next` precedente, conservando stato e scelta del suono, e l'app di debug convive con l'app ufficiale con nome e icona distinti.
- I testi dell'interfaccia compaiono in italiano con il telefono in italiano e in inglese con il telefono in inglese.
- Il closing gate di `AGENTS.md` §6 passa su `main` e il `README.md` presenta il progetto con screenshot reali e link alle release.
