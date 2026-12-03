# SPIKE-001 — Compose in un DreamService interattivo su API 37

- **Date:** 2026-12-03
- **Outcome:** Positive — una UI Compose Material 3 gira in un `DreamService` interattivo sul Pixel 11 Pro (API 37), i tocchi arrivano ai pulsanti, i callback di avvio e chiusura sono affidabili e la luminosità piena si forza dalla finestra del Dream.
- **Requirements:** REQ-DREAM-001, REQ-DREAM-002, REQ-TIMER-002, REQ-ALERT-001

## Questions

1. Come ospitare una UI Compose in un `DreamService` (lifecycle, saved state e ViewModel store owner) su API 37?
2. Con `setInteractive(true)` i tocchi sui pulsanti arrivano alla UI senza chiudere il salvaschermo? Quali eventi lo chiudono comunque (Indietro, Home, scollegamento del caricatore, sblocco, chiamata)?
3. Quali callback del `DreamService` segnalano l'avvio e la chiusura del salvaschermo, per mettere in pausa il timer e salvarne lo stato?
4. Come si mantiene lo schermo acceso a luminosità piena durante il lampeggio (`setScreenBright`, `setFullscreen`) e un lampeggio a schermo intero è visibile in una stanza illuminata?
5. Come si seleziona e si avvia il salvaschermo sul Pixel 11 Pro e come lo si avvia da `adb` per i test?

## Ambiente della prova

- Pixel 11 Pro (`grizzly`), Android 17, API 37 (`google/grizzly/grizzly:17/CD1A.261005.003/16262255:user/release-keys`), collegato via USB e in carica via USB, telefono con blocco schermo.
- Prototipo usa-e-getta fuori dal repository (non unito): un modulo `:app` con un solo `DreamService` e una UI Compose con tre pulsanti (contatore, lampeggio, `finish()`), log di tutti i callback. Toolchain uguale a android-git-pull: AGP 9.5.3, Kotlin 2.4.21, Compose BOM 2026.11.01, lifecycle 2.11.1, core-ktx 1.19.1, compileSdk 37.2, min/targetSdk 37, JDK 21.
- Installato solo come app di debug `com.totocastaldi.android.pomodoro.debug`, disinstallata alla fine; le impostazioni del telefono cambiate per la prova sono state ripristinate. L'app ufficiale non era installata e non è stata toccata.

## Findings

### 1. Compose nel DreamService

Funziona. `ComposeView` richiede che la radice della finestra abbia un `LifecycleOwner`, un `SavedStateRegistryOwner` e (per `viewModel()`) un `ViewModelStoreOwner`; `DreamService` non ne fornisce nessuno, quindi il servizio li implementa da sé:

```kotlin
class PomodoroDream : DreamService(), LifecycleOwner, SavedStateRegistryOwner, ViewModelStoreOwner {
    private val lifecycleRegistry = LifecycleRegistry(this)
    private val savedStateController = SavedStateRegistryController.create(this)
    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val savedStateRegistry get() = savedStateController.savedStateRegistry
    override val viewModelStore = ViewModelStore()

    override fun onCreate() {
        super.onCreate()
        savedStateController.performAttach()
        savedStateController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        isInteractive = true
        isFullscreen = true
        window.decorView.setViewTreeLifecycleOwner(this)
        window.decorView.setViewTreeSavedStateRegistryOwner(this)
        window.decorView.setViewTreeViewModelStoreOwner(this)
        setContentView(ComposeView(this).apply { setContent { /* UI */ } })
    }

    override fun onDreamingStarted() { super.onDreamingStarted(); /* ON_START, ON_RESUME */ }
    override fun onDreamingStopped() { /* ON_PAUSE, ON_STOP */; super.onDreamingStopped() }
    override fun onDestroy() { /* ON_DESTROY */; viewModelStore.clear(); super.onDestroy() }
}
```

Osservato sul Pixel: `viewModel()`, `rememberSaveable` e `LifecycleEventEffect` funzionano senza errori; `ON_RESUME` arriva alla composizione subito dopo `onDreamingStarted`, `ON_PAUSE` con `onDreamingStopped`, `ViewModel.onCleared` con `onDestroy`.

Ogni apertura del salvaschermo crea una nuova istanza del servizio e ogni chiusura la distrugge: il saved state (`performRestore(null)`) e il `ViewModelStore` vivono solo per una sessione del Dream. Non servono a conservare il timer tra una sessione e l'altra: lo stato va scritto nello storage privato dell'app.

### 2. Tocchi ed eventi di chiusura

Con `isInteractive = true` i tocchi arrivano ai pulsanti Compose e il salvaschermo resta aperto (due tocchi consecutivi sul pulsante contatore, nessuna chiusura). Il Dream si mostra anche sopra la schermata di blocco (telefono bloccato) e i tocchi funzionano anche lì.

Sopra il Dream c'è il `DreamOverlayService` di SystemUI, che osserva i gesti e ne ruba alcuni:

| Evento (provato con `adb shell input`) | Effetto | Callback ricevuti |
| --- | --- | --- |
| Tocco su un pulsante | arriva alla UI, il Dream resta aperto | `dispatchTouchEvent`, `onClick` |
| Indietro (`KEYCODE_BACK`) | chiude | `onDreamingStopped`, `onDetachedFromWindow`, `onDestroy` (niente `onWakeUp` né `dispatchKeyEvent`) |
| Home (`KEYCODE_HOME`) | chiude | `onWakeUp`, `onDreamingStopped`, `onDetachedFromWindow`, `onDestroy` |
| Tasto di accensione (`KEYCODE_POWER`) | chiude, il telefono passa al Doze | `onWakeUp`, `onDreamingStopped`, … |
| Scorrimento verso l'alto (da qualunque punto) | l'overlay lo ruba, apre il bouncer: chiude (è il primo passo dello sblocco) | `onWakeUp`, `onDreamingStopped`, … |
| Scorrimento verso il basso (dall'alto o dal centro) | l'overlay lo ruba, apre l'area notifiche; il Dream resta | nessuno |
| Scorrimento dal bordo destro | arriva alla UI | nessuno |
| Caricatore scollegato (simulato con `dumpsys battery unplug`) | chiude | `onWakeUp`, `onDreamingStopped`, … |
| `finish()` dal codice | chiude | `onDreamingStopped`, … |
| Reinstallazione dell'APK (`adb install -r`) | il processo muore | **nessuno** |

Non provati, perché non si simulano da `adb` senza root: chiamata in arrivo, sblocco con impronta o volto durante il Dream, scollegamento reale del cavo. Sono verifiche manuali (vedi Limiti).

In **anteprima** (pulsante occhio nelle impostazioni del salvaschermo) il comportamento è diverso: qualunque tocco viene rubato dall'overlay e chiude l'anteprima, e `isScreenBright` resta `false`. L'anteprima non serve a provare l'interattività.

### 3. Callback di avvio e chiusura

- **Avvio:** `onAttachedToWindow` (configurazione della finestra e `setContentView`), poi `onDreamingStarted`, che è il punto in cui leggere lo stato salvato e mostrare la fase (in pausa).
- **Chiusura:** `onDreamingStopped` arriva in tutti i casi provati, con o senza `onWakeUp` prima (Indietro non lo invoca), ed è il punto in cui mettere in pausa la fase e salvare lo stato su disco. `onWakeUp` non è affidabile come unico segnale. Seguono `onDetachedFromWindow` e `onDestroy`.
- Se il processo muore (reinstallazione, kill del sistema) non arriva nessun callback: per non perdere lo stato serve anche un salvataggio durante la fase (alle transizioni e ai comandi), non solo alla chiusura.

### 4. Luminosità e lampeggio

- `isScreenBright = true` (default di `DreamService`) evita che il Dream si attenui; non porta la luminosità al massimo: con la luminosità automatica resta il valore scelto dal sistema (0,043 nella stanza della prova). `isScreenBright = false` attenua lo schermo, utile per `REQ-DREAM-002`.
- Per la luminosità piena serve `WindowManager.LayoutParams.screenBrightness = BRIGHTNESS_OVERRIDE_FULL` sulla finestra del Dream. **Su `DreamService` assegnare `window.attributes` non basta**: `onWindowAttributesChanged` di `DreamService` non inoltra la modifica e il valore non arriva al window manager. Funziona chiamando anche `window.windowManager.updateViewLayout(window.decorView, lp)`. Con questo `dumpsys display` mostra `Display Brightness=0.6` (1450 nit, il massimo senza la modalità alta luminosità), `mBrightnessReason=override(...DreamActivity)`; con `BRIGHTNESS_OVERRIDE_NONE` torna alla luminosità automatica.
- `isFullscreen = true` nasconde le barre di sistema, ma l'overlay di SystemUI mostra comunque in alto a destra le icone di stato (per esempio la sveglia), anche con `android:showClockAndComplications="false"` nei metadati del Dream.
- Il lampeggio del prototipo (sfondo bianco e nero, 250 ms ciascuno, 2 lampi al secondo) è stato animato con una `LaunchedEffect` e `delay`; schermo e Dream restano accesi per tutta la durata. La visibilità in una stanza illuminata non si misura da `adb`: è una verifica manuale.

### 5. Selezione e avvio

- **Sul telefono:** Impostazioni › Display › Salvaschermo (`adb shell am start -a android.settings.DREAM_SETTINGS`): «Usa il salvaschermo» attivo, scelta del salvaschermo nella griglia (il nome è l'`android:label` del servizio), «Mostra quando: Durante la ricarica». Il salvaschermo parte quando lo schermo si spegne per inattività con il telefono in carica; il tasto di accensione porta invece al Doze, senza Dream.
- **Attenzione:** sul Pixel di riferimento l'impostazione `secure screensaver_restrict_to_writeless_charging` vale `1`: il salvaschermo parte solo in carica **wireless**. Con la carica via USB serve disattivare la restrizione nelle impostazioni del salvaschermo (o `settings put secure screensaver_restrict_to_writeless_charging 0`).
- **Da `adb`:** `cmd dreams start-dreaming` richiede root (`SecurityException: Must be root`) e `am start -n com.android.systemui/.Somnambulator` non avvia nulla. Il modo affidabile senza root è lasciare scadere il timeout dello schermo con il telefono in carica:

  ```bash
  adb shell settings put secure screensaver_components com.totocastaldi.android.pomodoro.debug/<classe del DreamService>
  adb shell settings put secure screensaver_enabled 1
  adb shell settings put secure screensaver_activate_on_sleep 1
  adb shell settings put secure screensaver_restrict_to_writeless_charging 0
  adb shell settings put global stay_on_while_plugged_in 0   # "Resta attivo" delle opzioni sviluppatore
  adb shell settings put system screen_off_timeout 15000     # minimo del sistema: 10000
  adb shell input keyevent KEYCODE_WAKEUP                    # il Dream parte dopo il timeout
  adb shell dumpsys dreams | grep -A3 Dreamland              # mName = componente, mIsPreviewMode=false
  ```

  Funziona anche con la schermata di blocco attiva. I valori originali vanno letti prima (`settings get`) e ripristinati dopo la prova. L'anteprima delle impostazioni (pulsante occhio) avvia il Dream senza attese ma in modalità anteprima, non adatta ai tocchi (Finding 2).

## Limits, costs and risks

- Verifiche manuali non fatte, da fare con il salvaschermo reale sul Pixel: visibilità del lampeggio a schermo intero a luminosità piena in una stanza illuminata; chiusura del Dream con una chiamata in arrivo; sblocco con impronta durante il Dream; scollegamento reale del cavo (provato solo simulato).
- I gesti rubati dall'overlay di SystemUI (scorrimento verso l'alto e verso il basso) dipendono dalla versione di SystemUI del Pixel (osservati il 2026-12-03, Android 17 CD1A.261005.003) e possono cambiare con gli aggiornamenti.
- L'inoltro mancante di `onWindowAttributesChanged` è un comportamento interno di `DreamService`: se un aggiornamento lo correggesse, la chiamata esplicita a `updateViewLayout` resterebbe innocua.
- La reinstallazione dell'APK durante un Dream uccide il processo senza `onDreamingStopped`: nei test strumentali e nelle prove manuali lo stato salvato è quello dell'ultimo salvataggio.

## Recommendations

- Design (`docs/design/dream-service.md`): il `DreamService` implementa `LifecycleOwner`, `SavedStateRegistryOwner` e `ViewModelStoreOwner` e li imposta sulla `decorView` prima di `setContentView(ComposeView)`; `isInteractive` e `isFullscreen` in `onAttachedToWindow`; lettura dello stato in `onDreamingStarted`, pausa e salvataggio in `onDreamingStopped`; luminosità piena dell'avviso con `screenBrightness` più `updateViewLayout`.
- `TEC-002`: tenere la toolchain del prototipo (sopra); dipendenze `lifecycle-runtime-ktx`, `lifecycle-viewmodel-compose`, `lifecycle-runtime-compose` e `savedstate` (transitiva) oltre a Compose; nel manifest il servizio con `android.permission.BIND_DREAM_SERVICE`, `exported="true"`, l'intent filter `android.service.dreams.DreamService` e i metadati `android.service.dream` con `showClockAndComplications="false"`; nessuna Activity necessaria per il Dream.
- `US-001`: salvare lo stato anche alle transizioni e ai comandi, non solo in `onDreamingStopped`, perché la morte del processo non dà callback; considerare in UI che lo scorrimento verso l'alto chiude il salvaschermo e quello verso il basso apre le notifiche.
- `US-002`: usare il meccanismo di luminosità verificato e restare sotto i 3 lampi al secondo; la visibilità in una stanza illuminata è la verifica manuale dell'item.
- `US-006`: `isScreenBright = false` (o `screenBrightness` basso) per l'attenuazione fuori dall'avviso; lo spostamento anti burn-in non può coprire le icone di stato dell'overlay di SystemUI.
- Test strumentali: l'avvio del Dream reale si fa con il timeout dello schermo (Finding 5), salvando e ripristinando le impostazioni del telefono; l'anteprima non è adatta ai test di interazione.

## Sources

- Android Developers, `DreamService`: https://developer.android.com/reference/android/service/dreams/DreamService
- Android Developers, `WindowManager.LayoutParams.screenBrightness`: https://developer.android.com/reference/android/view/WindowManager.LayoutParams#screenBrightness
- AndroidX, `setViewTreeLifecycleOwner` / `setViewTreeSavedStateRegistryOwner` / `setViewTreeViewModelStoreOwner`: https://developer.android.com/reference/kotlin/androidx/lifecycle/package-summary
- Prove sul Pixel 11 Pro del 2026-12-03: `adb logcat -s SpikeDream`, `dumpsys dreams`, `dumpsys display`, `dumpsys power`, `dumpsys window windows`.
