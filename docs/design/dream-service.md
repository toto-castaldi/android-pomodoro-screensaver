# DreamService

Il salvaschermo è un solo `DreamService` interattivo del modulo `:app`, che ospita l'interfaccia Compose.

## Hosting di Compose

- Il servizio implementa `LifecycleOwner` (`LifecycleRegistry`), `SavedStateRegistryOwner` (`SavedStateRegistryController`) e `ViewModelStoreOwner` (`ViewModelStore`), perché `DreamService` non li fornisce e `ComposeView` li richiede.
- `onCreate`: `performAttach()` e `performRestore(null)` del saved state, evento `ON_CREATE`.
- `onAttachedToWindow`: `isInteractive = true`, `isFullscreen = true`, i tre owner impostati sulla `window.decorView`, poi `setContentView(ComposeView)`.
- `onDreamingStarted`: eventi `ON_START` e `ON_RESUME`; `onDreamingStopped`: `ON_PAUSE` e `ON_STOP`; `onDestroy`: `ON_DESTROY` e `viewModelStore.clear()`.
- Ogni apertura del salvaschermo è una nuova istanza del servizio: saved state e `ViewModel` valgono per una sola sessione; lo stato del timer vive nello storage privato dell'app (`data-model.md`).

## Avvio e chiusura

- All'avvio (`onDreamingStarted`) il Dream legge lo stato salvato e mostra la fase, in pausa se era in corso.
- Alla chiusura (`onDreamingStopped`, che arriva per Indietro, Home, tasto di accensione, sblocco, caricatore scollegato e `finish()`) la fase in corso va in pausa e lo stato si salva. `onWakeUp` non arriva in tutti i casi e non si usa come segnale.
- La morte del processo non produce callback: lo stato si salva anche a ogni comando e transizione di fase.
- L'overlay di SystemUI sopra il Dream intercetta lo scorrimento verso l'alto (bouncer, chiude il Dream) e verso il basso (area notifiche); i tocchi e gli altri gesti arrivano all'interfaccia. Le icone di stato dell'overlay restano visibili in alto anche a schermo intero.

## Manifest

Servizio con `android:permission="android.permission.BIND_DREAM_SERVICE"`, `android:exported="true"`, intent filter `android.service.dreams.DreamService` (categoria `DEFAULT`) e metadati `android.service.dream` che puntano a un XML `<dream android:showClockAndComplications="false" />`. Il nome nell'elenco dei salvaschermi è l'`android:label` del servizio.

## Luminosità

- Fuori dall'avviso la luminosità dipende da `isScreenBright`: `true` mantiene la luminosità del sistema, `false` attenua lo schermo.
- Durante il lampeggio la finestra del Dream imposta `screenBrightness = BRIGHTNESS_OVERRIDE_FULL`, e alla fine `BRIGHTNESS_OVERRIDE_NONE`. Dopo aver assegnato `window.attributes` si chiama `window.windowManager.updateViewLayout(window.decorView, attributes)`, perché `DreamService` non inoltra da solo la modifica degli attributi della finestra.
