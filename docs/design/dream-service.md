# DreamService

Il salvaschermo è un solo `DreamService` interattivo del modulo `:app`, che ospita l'interfaccia Compose.

## Hosting di Compose

- Il servizio implementa `LifecycleOwner` (`LifecycleRegistry`), `SavedStateRegistryOwner` (`SavedStateRegistryController`) e `ViewModelStoreOwner` (`ViewModelStore`), perché `DreamService` non li fornisce e `ComposeView` li richiede.
- `onCreate`: `performAttach()` e `performRestore(null)` del saved state, evento `ON_CREATE`.
- `onAttachedToWindow`: `isInteractive = true`, `isFullscreen = true`, i tre owner impostati sulla `window.decorView`, poi `setContentView(ComposeView)`.
- `onDreamingStarted`: eventi `ON_START` e `ON_RESUME`; `onDreamingStopped`: `ON_PAUSE` e `ON_STOP`; `onDestroy`: `ON_DESTROY` e `viewModelStore.clear()`.
- Ogni apertura del salvaschermo è una nuova istanza del servizio: saved state e `ViewModel` valgono per una sola sessione; lo stato del timer vive nello storage privato dell'app (`data-model.md`).

## Avvio e chiusura

- Alla creazione (`onCreate`) il Dream legge lo stato salvato (`TimerStore`, `data-model.md`) e crea la `TimerSession`; finché la lettura non finisce lo schermo è nero. Mostra la fase, in pausa se era in corso. Mentre il Dream è avviato (lifecycle `STARTED`) un ciclo chiama `tick` ogni 100 ms: il tempo viene dall'orologio, non dai tick.
- Alla chiusura (`onDreamingStopped`, che arriva per Indietro, Home, tasto di accensione, sblocco, caricatore scollegato e `finish()`) la fase in corso va in pausa e lo stato si salva. `onWakeUp` non arriva in tutti i casi e non si usa come segnale.
- Con la «Modalità Luce scarsa» del Pixel attiva (lo è per default), in poca luce SystemUI sostituisce il Dream con il proprio orologio notturno, `LowLightClockDreamService`. La chiusura arriva come `onDreamingStopped`, uguale alle altre: la fase in corso va in pausa e lo stato si salva. Al ritorno della luce il sistema avvia una nuova istanza del Dream, che mostra la fase in pausa. L'app non può impedirlo con API pubbliche e non lo aggira; il README dice all'utente come spegnere la modalità. Dettagli: [SPIKE-002](../spikes/SPIKE-002-orologio-poca-luce.md).
- La morte del processo non produce callback: lo stato si salva anche a ogni comando e transizione di fase e, mentre una fase scorre, a ogni secondo mostrato; dopo la morte del processo si riparte in pausa dall'ultimo secondo mostrato.

## Interfaccia

- In verticale, colonna centrata: schermo nero con tipo di fase, tempo rimasto `mm:ss` (secondi arrotondati per eccesso: `00:00` solo a tempo scaduto), posizione «Pomodoro n di 4», il contatore del giorno (una fila di icone a forma di pomodoro, una per ogni pomodoro completato oggi; oltre 8 una sola icona seguita da «× N»; riga di altezza fissa anche vuota; descrizione di accessibilità «N pomodori completati oggi» da risorsa plurale), «In pausa» quando il timer è fermo, e sotto la riga dei comandi (`ControlRow`, larga al più 400 dp, `CONTROL_ROW_MAX_WIDTH`): Suono on/off a sinistra, Avvia/Pausa e Salta fase a destra; le azioni dello schermo arrivano a `PomodoroScreen` in un `ScreenActions`.
- Comandi, uguali nei due orientamenti: icone da 32 dp senza testo, sfondo né bordo, in un'area di tocco da 56 dp (`CONTROL_SIZE`), con l'etichetta come descrizione di accessibilità: l'azione per Avvia/Pausa (icona play o pausa), lo stato attuale per Suono on/off, «Salta fase». Il colore è quello dei testi, qualunque sia lo stato del timer; solo l'altoparlante del suono attivo è ambra `#FFA726` (`SOUND_ON_COLOR`), attenuata come tutto il blocco (Protezione dal burn-in).
- Disposizione (`REQ-DREAM-003`): `PomodoroScreen` sceglie dalle dimensioni disponibili (larghezza maggiore dell'altezza = orizzontale); ruotare ricompone la stessa schermata e non tocca la `TimerSession`. In orizzontale `LandscapeContent` mostra in alto il tempo, alla dimensione più grande che entra in larghezza e in altezza (misurata con cifre di pari larghezza; il testo occupa solo l'altezza delle cifre), e sotto una sola riga: Suono on/off a sinistra; al centro tipo di fase con lo stato («Lavoro · In pausa»; a fase terminata «Prossima: <fase> · Tocca per iniziare»), posizione nel ciclo e contatore; Avvia/Pausa e Salta fase a destra. Il gruppo centrale è centrato sullo schermo intero anche con il foro della fotocamera su un lato, e si rimpicciolisce tutto insieme se lo spazio tra i comandi non basta; il tempo è centrato nello spazio fuori dal foro.
- I contenuti stanno fuori dal foro della fotocamera sui lati (`WindowInsets.displayCutout`, solo orizzontale: in verticale non cambia nulla); avviso e animazione di transizione coprono tutto lo schermo, foro compreso.
- Salta fase (`REQ-TIMER-003`): `TimerSession.skip` chiama `PomodoroTimer.skip`, che da una fase in corso o in pausa avvia subito la successiva del ciclo in corso a tempo pieno, senza lampeggio, suono né animazione di transizione, e salva lo stato; il pulsante non c'è a fase terminata.
- Una fase terminata mostra «Prossima: <fase>» con la durata piena della fase successiva e «Tocca per iniziare», senza pulsanti; un tocco in qualunque punto dello schermo è la conferma e avvia la fase successiva.
- Avviso di fine fase: finché la fase è terminata, lo schermo intero alterna sfondo bianco pieno (testo nero) e nero normale (testo bianco), 500 ms ciascuno, cioè un lampo al secondo (`FLASH_HALF_PERIOD`). Lo stato `FINISHED` è salvato su disco, quindi alla riapertura il lampeggio riprende.
- Animazione di transizione (`REQ-ALERT-003`): il tocco che conferma la fine di un pomodoro di lavoro avvia subito la pausa e apre nella `TimerSession` una transizione che dura `TRANSITION_DURATION` (4 s) dell'orologio iniettato; `TimerUi.transition` è vero finché l'orologio non la supera (controllato a ogni `tick`) o finché un nuovo tocco (`confirm`) non la chiude, mostrando subito la pausa. La conferma della fine di una pausa non apre transizioni; la chiusura del Dream la chiude e non è salvata su disco. Durante la transizione `TransitionAnimation` copre lo schermo nero: tre anelli rosso pomodoro crescono dal centro fino oltre gli angoli, sfalsati, con opacità che sale e scende in modo continuo (al massimo 0,6), mentre l'icona di spunta, «Pomodoro completato» e «Pausa avviata» salgono dal bordo inferiore a quello superiore con dissolvenza in entrata e in uscita: i pixel accesi si spostano su tutto lo schermo, senza lampi né suono e senza luminosità forzata.

## Protezione dal burn-in

- Fuori dall'avviso e dall'animazione di transizione (`REQ-DREAM-002`), il blocco dei contenuti sta su nero puro con opacità `DIMMED_CONTENT_ALPHA` (0,6: grigio chiaro, circa il 60% del bianco, comandi compresi) e si sposta con un `Modifier.offset` sul blocco intero, senza cambiare la disposizione interna.
- `BurnInShift` sceglie ogni `BURN_IN_INTERVAL` (60 s) un offset casuale entro ±`MAX_BURN_IN_SHIFT_DP` (8 dp) su ciascun asse, distante almeno `MIN_BURN_IN_STEP_DP` (2 dp) dal precedente e in una direzione (uno di otto settori da 45°) diversa da quella dello spostamento precedente. Lo spostamento è animato in `BURN_IN_MOVE_DURATION` (2 s). Il generatore casuale è un parametro di `PomodoroScreen` (`burnInRandom`), così i test usano un seme fisso.
- Il blocco resta interamente nello schermo a ogni offset: il contenitore che lo centra ha un margine `BURN_IN_MARGIN` pari allo spostamento massimo (8 dp) su ogni lato, quindi il blocco non è mai più largo o più alto dello schermo meno 16 dp, nemmeno quando la riga dei comandi lo allarga fino al limite in verticale. Il margine interno della colonna è 16 dp, così la distanza a riposo dai bordi resta 24 dp (`CONTENT_PADDING`); lo stesso margine vale per l'avviso di fine fase, che ha la stessa disposizione.
- L'offset vive nella composizione del `PomodoroScreen`: a ogni apertura del salvaschermo riparte dal centro.

## Suono

- La scelta Suono on/off è una `SoundSetting` della `TimerSession` (predefinita off, salvata con `pref_sound_enabled`, `data-model.md`).
- La `TimerSession` chiama il suono una sola volta, al passaggio di una fase a `FINISHED` durante l'apertura; una fase già terminata alla riapertura non suona di nuovo.
- `NotificationSound` riproduce il suono di notifica predefinito (`RingtoneManager.TYPE_NOTIFICATION`) con `AudioAttributes` `USAGE_NOTIFICATION`, quindi sullo stream e al volume delle notifiche, solo se la suoneria è in modalità normale (`RINGER_MODE_NORMAL`) e Non disturbare lascia passare tutto (`INTERRUPTION_FILTER_ALL`); altrimenti non suona. Nessun permesso richiesto. Se il suono di notifica predefinito del telefono è «Nessuno» (`notification_sound` vuoto), il sistema non fa suonare le notifiche e neppure l'app suona: non c'è un suono di riserva.
- L'overlay di SystemUI sopra il Dream intercetta lo scorrimento verso l'alto (bouncer, chiude il Dream) e verso il basso (area notifiche); i tocchi e gli altri gesti arrivano all'interfaccia. Le icone di stato dell'overlay restano visibili in alto anche a schermo intero.

## Impostazioni da «Personalizza»

- L'attributo `android:settingsActivity` dell'XML `<dream>` indica `SettingsActivity` (nome completo della classe, senza package dell'app, così vale anche per l'app di debug): con il salvaschermo selezionato, le impostazioni di Android mostrano «Personalizza» e lo aprono (`REQ-DREAM-004`).
- `SettingsActivity` è una `ComponentActivity` con `SettingsScreen` in Compose (Material 3, colori dinamici, chiaro o scuro come il sistema): nessun timer, nessuna `TimerSession`. La sola riga è l'interruttore «Suono di fine fase».
- L'interruttore mostra il flusso `TimerStore.soundEnabled` e scrive con `TimerStore.saveSoundEnabled`, la stessa preferenza del pulsante del salvaschermo: segue quindi anche un cambio fatto dal salvaschermo mentre la schermata è aperta sotto di esso. Il salvaschermo legge la scelta alla sua apertura: mentre è aperto copre la schermata, che non può cambiarla.

## Manifest

Servizio con `android:permission="android.permission.BIND_DREAM_SERVICE"`, `android:exported="true"`, intent filter `android.service.dreams.DreamService` (categoria `DEFAULT`) e metadati `android.service.dream` che puntano a un XML `<dream>` con `android:showClockAndComplications="false"`, `android:settingsActivity` e `android:previewImage`. Il nome nell'elenco dei salvaschermi è l'`android:label` del servizio. L'immagine nell'elenco (`REQ-DREAM-005`) è l'`android:previewImage`, `@drawable/dream_preview` (disegno e sfondi in `configuration.md`): l'elenco la mostra in un quadrato dagli angoli arrotondati, con il pulsante di anteprima nell'angolo in alto a destra e, sul salvaschermo selezionato, «Personalizza» tra il 64% e l'88% circa dell'altezza; pomodoro e tempo stanno fuori da queste aree. `SettingsActivity` è esportata, senza intent filter (nessuna voce nel launcher).

## Luminosità

- Fuori dall'avviso `isScreenBright = false` (impostato in `onAttachedToWindow`) attenua lo schermo (`REQ-DREAM-002`); durante il lampeggio `isScreenBright = true`, insieme alla luminosità forzata.
- Durante il lampeggio (stato `FINISHED`, osservato con `snapshotFlow` mentre il Dream è avviato) la finestra del Dream imposta `screenBrightness = BRIGHTNESS_OVERRIDE_FULL`, e alla fine `BRIGHTNESS_OVERRIDE_NONE`. Dopo aver assegnato `window.attributes` si chiama `window.windowManager.updateViewLayout(window.decorView, attributes)`, perché `DreamService` non inoltra da solo la modifica degli attributi della finestra.
