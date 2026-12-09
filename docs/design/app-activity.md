# App dal launcher

Il timer è anche un'app normale (`REQ-APP-001`): `TimerActivity`, nel modulo `:app`, è la voce del launcher e mostra lo stesso timer del salvaschermo con la stessa interfaccia Compose.

## Timer condiviso con il salvaschermo

- `TimerHost` (`TimerHost.kt`) contiene quello che `PomodoroDream` e `TimerActivity` condividono: `openSession` legge da `TimerStore` lo stato salvato (`PomodoroTimer.restore`, quindi una fase salvata in corso torna in pausa), il contatore del giorno e le scelte di suono, animazioni e durata del lampeggio, e crea la `TimerSession` che salva nello stesso `TimerStore`; `runSession` chiama `tick` ogni 100 ms e segnala l'inizio e la fine del lampeggio per la luminosità; `SessionScreen` mostra la sessione con `PomodoroScreen` e le sue `ScreenActions`. L'interfaccia, gli avvisi, le animazioni e la protezione dal burn-in sono quindi quelli del salvaschermo (`dream-service.md`), senza copie.
- Stato, contatore del giorno, ultima animazione mostrata e scelte stanno in un solo file di preferenze (`data-model.md`): ciò che l'app salva lo legge il salvaschermo alla sua apertura e viceversa, quindi un pomodoro completato nell'app conta, nel contatore del giorno e in tutto ciò che la `TimerSession` salva, come uno completato nel salvaschermo.
- App e salvaschermo non sono mai in primo piano insieme: quando uno si apre, l'altro è già stato chiuso o lo sarà subito, e ogni chiusura mette in pausa e salva. Se l'apertura legge lo stato prima che la chiusura dell'altro l'abbia scritto, trova l'ultimo secondo salvato con la fase in corso e lo mostra in pausa (`restore`), cioè lo stesso stato.

## Pulsante delle impostazioni

- Solo l'app, non il salvaschermo, mostra il pulsante con tre puntini (`SettingsControl`, icona `ic_more_vert`, descrizione «Impostazioni», `action_settings`) che apre `SettingsActivity`, la stessa schermata di «Personalizza» (`dream-service.md`). `TimerActivity` passa l'azione a `SessionScreen` come `onSettings`, che arriva a `PomodoroScreen` in `ScreenActions.onSettings`; il Dream la lascia nulla e il pulsante non c'è.
- È un comando come Suono e Salta fase: icona da 32 dp in un'area di tocco da 56 dp, nel colore dei testi, dentro il blocco dei contenuti, quindi attenuato e spostato con esso dalla protezione dal burn-in; non c'è a fase terminata, nel lampeggio e nella transizione, quando il tocco è quello dello schermo intero.
- Posizione: angolo in alto a destra (lato finale) del blocco, lontano dagli angoli in basso e dai comandi. In verticale, con il pulsante, il blocco occupa tutto lo spazio entro i margini e la colonna resta centrata. In orizzontale il pulsante sta accanto al tempo, in alto a destra, e uno spazio uguale a sinistra tiene centrato il tempo, che quindi è un po' più piccolo che nel salvaschermo; lo spazio resta anche a pulsante nascosto, così nulla si sposta.
- Aprire le impostazioni nasconde l'app: `onPause` mette in pausa la fase e salva lo stato come all'uscita, e tornando indietro la ripresa rilegge stato e scelte con `openSession`.

## Ciclo di vita

- A ogni ripresa (lifecycle `RESUMED`) l'Activity legge di nuovo lo stato con `openSession`, perché il salvaschermo o «Personalizza» possono averlo cambiato mentre era nascosta, e la sessione scorre finché resta in primo piano; fino alla prima lettura lo schermo è nero, dopo resta la sessione precedente finché la nuova non è pronta.
- `onPause` (Indietro, Home, cambio di app, schermo spento, chiamata, avvio del salvaschermo) chiama `TimerSession.onClosed`, come `onDreamingStopped` nel salvaschermo: la fase in corso va in pausa, la transizione si chiude e lo stato si salva; il ciclo dei tick si ferma con il lifecycle. Si usa `onPause` e non `onStop` perché è il primo segnale che l'app lascia il primo piano.
- Rotazione, cambio di tema chiaro/scuro e gli altri cambi di configurazione elencati in `android:configChanges` non ricreano l'Activity: Compose ricompone la stessa schermata nel nuovo orientamento (`REQ-DREAM-003`) e la fase non si ferma.
- Nessun servizio, notifica o permesso: con l'app nascosta e il salvaschermo chiuso nessuna fase scorre.

## Rotazione con la rotazione automatica disattivata

- La logica Android della rotazione sta in `RotationSuggester`, un `DefaultLifecycleObserver` che l'Activity crea e che segue il suo ciclo di vita; `TimerActivity` ne mostra solo lo stato (`suggesting`) con `RotationButton` e gli passa il tocco (`accept`).
- Con la rotazione automatica di Android attiva (`Settings.System.ACCELEROMETER_ROTATION` = 1, osservata con un `ContentObserver`) l'Activity ha `requestedOrientation` `UNSPECIFIED` e segue il telefono come il salvaschermo; attivarla annulla anche una rotazione scelta con il suggerimento.
- Con la rotazione automatica disattivata la schermata resta nell'orientamento del sistema. Mentre l'app è in primo piano (`onResume`–`onPause`) un `OrientationEventListener` legge l'inclinazione del telefono e la passa a `RotationSuggestion`, logica pura con l'orologio monotono di `TimerHost`: l'inclinazione diventa la rotazione dello schermo corrispondente (il quarto di giro più vicino, con 15° di isteresi oltre la metà, la precedente con il telefono piatto); quando cambia ed è diversa da quella attuale dello schermo (`display.rotation`) il suggerimento compare per `SUGGESTION_TIMEOUT` (5 s), poi scompare e non ricompare finché il telefono non cambia di nuovo orientamento. Non si suggerisce mai la rotazione capovolta; il suggerimento scompare anche se il telefono torna nell'orientamento dello schermo.
- Il suggerimento è `RotationButton`: un pulsante tondo grigio scuro da 48 dp con l'icona `ic_screen_rotation` che oscilla di un quarto di giro, visibile anche sul bianco del lampeggio, con la descrizione «Ruota lo schermo» (`action_rotate`). Sta in basso a destra, sopra `SessionScreen` e solo nell'Activity, non nel salvaschermo: in verticale a 24 dp dall'angolo, sotto la colonna centrata; in orizzontale nella riga dei comandi, a sinistra di Salta fase a 16 dp, più dello spostamento massimo dal burn-in. Non copre tempo, fase e comandi, né il pulsante con tre puntini, in alto a destra (`RotationButtonTest`).
- Il tocco imposta `requestedOrientation` sull'orientamento del telefono (`PORTRAIT`, `LANDSCAPE` o `REVERSE_LANDSCAPE`), che resta finché un altro suggerimento accettato non lo cambia, la rotazione automatica non viene attivata o l'Activity non viene chiusa. La rotazione non ricrea l'Activity (`configChanges`), quindi non tocca la `TimerSession`.

## Finestra

- Schermo intero immersivo: barre di stato e di navigazione nascoste con `WindowInsetsControllerCompat` (`BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE`, un trascinamento dal bordo le mostra per poco), finestra da bordo a bordo, anche sotto il foro della fotocamera (`windowLayoutInDisplayCutoutMode` `always`): `PomodoroScreen` tiene i contenuti fuori dal foro come nel salvaschermo.
- Tema `Theme.Pomodoro.Timer`: `Theme.DeviceDefault.NoActionBar` con sfondo nero, così all'apertura non compare un lampo chiaro.
- `FLAG_KEEP_SCREEN_ON` per tutto il tempo in cui l'app è visibile: lo schermo non si spegne e, con lo schermo acceso, il salvaschermo non parte da solo.
- Luminosità: fuori dal lampeggio `screenBrightness` = 0,05 (`DIMMED_BRIGHTNESS`, la luminosità attenuata del display del Pixel di riferimento, `brightnessDim` in `dumpsys display`), durante il lampeggio `BRIGHTNESS_OVERRIDE_FULL`; nell'Activity si impostano direttamente in `window.attributes`.

## Manifest e icona

- `TimerActivity` è esportata con l'intent filter `MAIN`/`LAUNCHER` e l'etichetta `@string/app_name`: «Pomodoro» nella release, «Pomodoro debug» nella build debug.
- L'icona del launcher è `@mipmap/ic_launcher` con lo strato monocromatico `drawable/ic_launcher_monochrome.xml` per le icone a tema (`configuration.md`).
