# SPIKE-002 — Sostituzione del salvaschermo con l'orologio di sistema in poca luce

- **Date:** 2026-12-04
- **Outcome:** Partial — la sostituzione è la «Modalità Luce scarsa» di SystemUI: l'utente può disattivarla dalle impostazioni del salvaschermo, l'app non può impedirla con API pubbliche.
- **Requirements:** REQ-DREAM-001

## Questions

1. In quali condizioni il sistema sostituisce il salvaschermo Pomodoro con `LowLightClockDreamService` e poi con `DozeService`?
2. L'utente può disattivare la sostituzione dalle impostazioni del Pixel, e come (percorso esatto e chiave di impostazione)?
3. L'app può evitare o ritardare la sostituzione con API pubbliche e senza permessi aggiuntivi (attributi del `DreamService`, luminosità dello schermo, flag di finestra)?
4. Quale comportamento adottare, e con quali aggiornamenti a requisiti, design e backlog?

## Findings

Prove fatte il 2026-12-04 sul Pixel 11 Pro (`google/grizzly/grizzly:17/CD1A.261005.003/16262255`, API 37) in carica via USB, con l'app di debug (`com.totocastaldi.android.pomodoro.debug`) scelta come salvaschermo (`screensaver_components`), con i log `DreamController`, `DreamPlaylistUpdater` e `dumpsys dreams`. Il codice di SystemUI citato è quello dell'APK installato sul telefono (`SystemUIGoogle.apk`), letto con `dexdump` e `aapt2`.

### 1. Condizioni della sostituzione

**Il meccanismo.** È la funzione «Modalità Luce scarsa» (*Low light mode*) di SystemUI, nel pacchetto `com.android.systemui.lowlight`:

- `LowLightBehaviorCoreStartable` calcola «poca luce» combinando: schermo acceso, telefono collegato all'alimentazione (`BatteryInteractor.isPluggedIn`), telefono inattivo e non in doze (in Dream, con la schermata di blocco o addormentato, e nessuna transizione di doze), e il sensore di luce ambientale «Auto Brightness» (`com.google.sensor.auto_brightness`) letto da `AmbientLightModeMonitor` con un algoritmo di antirimbalzo (`LightSensorEventsDebounceAlgorithm`, modo `AMBIENT_LIGHT_MODE_DARK`).
- Quando la condizione è vera e la funzione è attiva, l'azione `LowLightClockDreamAction` abilita `LowLightClockDreamService` e chiede al `DreamManager` la modalità di luce ambientale: la *playlist* dei salvaschermi diventa il solo orologio notturno e il `DreamController` avvia `LowLightClockDreamService` con reason `'playlist changed'`, poi ferma il Dream scelto con reason `'stop previous dream'`.
- Quando la luce torna, la playlist torna al salvaschermo scelto e il sistema avvia una **nuova istanza** del Dream Pomodoro (reason `'playlist changed'`).

**Riproduzione.** SystemUI offre un comando di shell che forza lo stato «poca luce» senza oscurare la stanza (non richiede root):

```bash
adb shell cmd statusbar low-light enable   # forza la poca luce
adb shell cmd statusbar low-light disable  # forza la luce
adb shell cmd statusbar low-light clear    # torna al sensore
```

Con il Dream di debug avviato dal timeout dello schermo (`reason='power manager request'`), `low-light enable` produce in meno di 0,1 s:

```text
22:30:25.273 DreamPlaylistUpdater: Notifying listeners for with playlist DreamPlaylist{mDreams=[DreamItem[UI di sistema,{com.android.systemui/com.android.systemui.lowlightclock.LowLightClockDreamService}]], mActiveIndex=0}
22:30:25.275 DreamController: Starting dream: name=ComponentInfo{com.android.systemui/com.android.systemui.lowlightclock.LowLightClockDreamService}, ... reason='playlist changed'
22:30:25.322 DreamController: Stopping dream: name=ComponentInfo{com.totocastaldi.android.pomodoro.debug/com.totocastaldi.android.pomodoro.PomodoroDream}, ... reason='stop previous dream'
```

`dumpsys dreams` mostra poi `mCurrentDream=DreamRecord{... name=ComponentInfo{com.android.systemui/com.android.systemui.lowlightclock.LowLightClockDreamService} ...}`. Con `low-light disable` (o `clear` con luce sufficiente):

```text
22:32:17.905 DreamPlaylistUpdater: ... DreamPlaylist{mDreams=[DreamItem[Pomodoro debug,{com.totocastaldi.android.pomodoro.debug/com.totocastaldi.android.pomodoro.PomodoroDream}]], mActiveIndex=0}
22:32:17.907 DreamController: Starting dream: name=ComponentInfo{com.totocastaldi.android.pomodoro.debug/com.totocastaldi.android.pomodoro.PomodoroDream}, ... reason='playlist changed'
22:32:18.111 DreamController: Stopping dream: name=ComponentInfo{com.android.systemui/com.android.systemui.lowlightclock.LowLightClockDreamService}, ... reason='stop previous dream'
```

Il Pomodoro che torna è una nuova istanza: la fase che scorreva è «In pausa» (`onDreamingStopped` l'ha messa in pausa e salvata, come da design). La sostituzione avviene allo stesso modo con la fase in corso, in pausa e a fase terminata (lampeggio a piena luminosità).

**Il passaggio a `DozeService`.** Non riprodotto con la poca luce forzata: con `low-light enable` e timeout dello schermo di 60 s, per 5 minuti `dumpsys dreams` ha mostrato sempre `LowLightClockDreamService` e `dumpsys power` `mWakefulness=Dreaming`, senza nessuna riga di `DozeService`. `DozeService` è il componente di doze del sistema (`getDozeComponent()` in `dumpsys dreams`), che parte quando il telefono passa allo stato `Dozing`; nel codice di SystemUI la condizione di poca luce richiede «non in doze», quindi il doze è un passo successivo della gestione di energia, non della modalità Luce scarsa. L'unico modo osservato di arrivarci è il comportamento `NO_DREAM` (`low_light_display_behavior=3`), in cui il sistema chiude il Dream e va in `Dozing` per timeout. Il passaggio osservato al buio reale è oggetto della verifica manuale dell'item (sotto, *Limits*).

### 2. Disattivazione da parte dell'utente

Sì. Percorso sul Pixel (in italiano): **Impostazioni › Display e tocco › Salvaschermo › Modalità Luce scarsa › «Usa la modalità Luce scarsa»** (off). La voce «Modalità Luce scarsa» è in fondo alla pagina del salvaschermo, sotto l'elenco dei salvaschermi, con il riepilogo «On/L'orologio notturno verrà visualizzato quando l'ambiente è buio». La pagina del salvaschermo si apre anche con `adb shell am start -a android.settings.DREAM_SETTINGS`. In inglese: *Screen saver › Low light mode › Use low light mode*.

Chiavi (`Settings.Secure`, nascoste: non sono nell'SDK pubblico):

| Chiave | Valori | Assente |
| --- | --- | --- |
| `low_light_display_behavior_enabled` | `1` attiva, `0` disattiva | attiva (default del Pixel) |
| `low_light_display_behavior` | `2` orologio notturno (`LOW_LIGHT_DREAM`), `3` nessun salvaschermo (`NO_DREAM`) | orologio notturno |

Verificato sul telefono: spegnere l'interruttore scrive `low_light_display_behavior_enabled=0`, riaccenderlo `1`; con `0`, `low-light enable` non sostituisce più il Dream Pomodoro (nessuna riga `playlist changed`, `mCurrentDream` resta `PomodoroDream`). Con `low_light_display_behavior=3` il sistema chiude il Dream (`reason='finished self'`) e lascia andare lo schermo in sospensione per timeout: il timer sparisce comunque. Dalle impostazioni si sceglie solo «Orologio notturno» (`low_light_display_behavior_entries`), quindi l'unica scelta utile per l'utente è spegnere l'interruttore.

Lo stesso si ottiene da computer con `adb shell settings put secure low_light_display_behavior_enabled 0`. Il comando `cmd statusbar low-light-behavior disable` invece non ferma la sostituzione forzata da `low-light enable` e non scrive impostazioni: non serve all'utente.

### 3. Cosa può fare l'app

No, con API pubbliche e senza permessi aggiuntivi l'app non può impedire né ritardare la sostituzione.

- **Attributi del `DreamService`.** L'SDK API 37 espone per i Dream solo `setInteractive`, `setFullscreen`, `setScreenBright`, `finish`/`wakeUp` e, nei metadati, `showClockAndComplications`: nessuno riguarda la modalità Luce scarsa. La decisione è di SystemUI, che cambia la playlist del `DreamManager` e ferma il Dream da fuori (`'stop previous dream'`): il Dream non riceve una richiesta che possa rifiutare.
- **Luminosità e flag di finestra (prototipo).** Il Dream di debug ha già lo stato più luminoso possibile: a fase terminata alterna sfondo bianco pieno e nero con `screenBrightness = BRIGHTNESS_OVERRIDE_FULL` e `isScreenBright = true` (`dream-service.md`). Il sensore «Auto Brightness» usato da SystemUI è stato letto (`dumpsys sensorservice`, ultimi 10 eventi, uno al secondo) con il lampeggio a piena luminosità e poi con la fase in corso sullo schermo nero attenuato: 31,7–37,2 lux contro 32,8–43,4 lux, cioè la stessa luce della stanza. La luce dello schermo non entra nella misura, quindi illuminare lo schermo non cambia la decisione. Forzando la poca luce durante il lampeggio a piena luminosità il Dream è stato sostituito come negli altri casi. Non è servito codice nuovo: il prototipo è il lampeggio dell'app di debug, che non è stato modificato.
- **Impostazioni.** Scrivere `low_light_display_behavior_enabled` da app richiede `WRITE_SECURE_SETTINGS` (permesso di sistema, concedibile solo via `adb pm grant`): escluso dalla domanda, e l'utente dovrebbe comunque usare `adb`, che basta già a scrivere l'impostazione direttamente.
- **Accorgersene.** L'app vede solo `onDreamingStopped`, uguale a una chiusura qualunque; il salvataggio dello stato a ogni chiusura già evita di perdere la fase. Al ritorno della luce il Pomodoro riparte da solo, in pausa.

## Limits, costs and risks

- La poca luce reale non è stata prodotta da remoto: le prove usano `cmd statusbar low-light enable`, che salta solo il sensore e passa per la stessa azione (`LowLightClockDreamAction`) e per lo stesso log del caso osservato (`'playlist changed'`). La soglia in lux del modo `DARK` non è stata misurata.
- Il comportamento è di SystemUI Google su Android 17 (build `CD1A.261005.003`): può cambiare con gli aggiornamenti del Pixel, comprese le chiavi nascoste `low_light_display_behavior*`.
- A ogni sostituzione la fase in corso va in pausa: con l'orologio notturno attivo, in una stanza buia il Pomodoro non è utilizzabile.

## Recommendations

Da concordare con l'utente:

- **Comportamento:** nessun aggiramento nell'app; si documenta la sostituzione come limite del sistema e si indica all'utente come spegnere la «Modalità Luce scarsa» se usa il Pomodoro con poca luce.
- **README:** nella sezione di installazione e uso, un passo «Se la stanza è buia, spegni Impostazioni › Display e tocco › Salvaschermo › Modalità Luce scarsa, altrimenti il sistema sostituisce il Pomodoro con il proprio orologio e mette in pausa la fase».
- **Design:** in `docs/design/dream-service.md` (Avvio e chiusura) una riga: con la Modalità Luce scarsa attiva, in poca luce SystemUI sostituisce il Dream con `LowLightClockDreamService` (la chiusura arriva come `onDreamingStopped`, la fase va in pausa) e al ritorno della luce avvia una nuova istanza del Dream.
- **Requisiti:** nessun nuovo requisito; eventualmente una nota in `REQ-DREAM-001` sul limite del sistema.
- **Backlog:** un item di documentazione (`TEC`, P2, v0.1.0) per README e design; nessun item di codice.

## Sources

- SystemUI del Pixel 11 Pro (`/system_ext/priv-app/SystemUIGoogle/SystemUIGoogle.apk`): classi `com.android.systemui.lowlight.LowLightBehaviorCoreStartable`, `...lowlight.data.repository.LowLightSettingsRepositoryImpl`, `...lowlight.shell.LowLightShellCommand`, `...lowlight.shell.LowLightBehaviorShellCommand`, `...lowlightclock.LowLightClockDreamAction`.
- Impostazioni del Pixel (`/system_ext/priv-app/SettingsGoogle/SettingsGoogle.apk`): `res/xml/low_light_mode_settings.xml`, stringhe `screensaver_settings_low_light_mode`, `low_light_display_behavior_main_switch_title`.
- Riferimento API Android: [DreamService](https://developer.android.com/reference/android/service/dreams/DreamService).
