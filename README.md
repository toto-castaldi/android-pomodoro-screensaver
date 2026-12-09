<p align="center">
  <img src="docs/images/icon.svg" alt="Icona di Pomodoro Screensaver" width="128" height="128">
</p>

<h1 align="center">Pomodoro Screensaver</h1>

<p align="center">
  Un timer Pomodoro che vive nel salvaschermo di Android: metti il telefono in carica sulla scrivania e lavori a cicli di 25 minuti, con un avviso che lampeggia invece di suonare.
</p>

<p align="center">
  <a href="LICENSE"><img src="https://img.shields.io/github/license/toto-castaldi/android-pomodoro-screensaver" alt="Licenza Apache-2.0"></a>
  <a href="https://github.com/toto-castaldi/android-pomodoro-screensaver/releases/latest"><img src="https://img.shields.io/github/v/release/toto-castaldi/android-pomodoro-screensaver?sort=semver" alt="Ultima release"></a>
</p>

<p align="center">
  <img src="docs/images/cycle.gif" alt="Fine di un pomodoro con il telefono in orizzontale: lo schermo lampeggia, un tocco avvia la pausa breve" width="640">
</p>

## Cosa fa

Il salvaschermo mostra il tempo rimasto e, senza scritte, l'icona della fase (un computer portatile per il lavoro, una tazza di caffè per la pausa), grigia e con accanto due barre quando il timer è fermo, e i quattro pomodori del ciclo, colorati quelli già passati e grigi gli altri, con accanto il numero dei pomodori completati oggi. I comandi sono due icone: Suono on/off a sinistra, ambra quando il suono è attivo, e Salta fase a destra. Un tocco sulle cifre del tempo o sull'icona della fase avvia la fase, la mette in pausa e la riprende. Con il telefono in orizzontale il tempo è grande quanto lo schermo, leggibile da lontano; in verticale i contenuti sono in colonna. A fine fase lo schermo lampeggia finché non lo tocchi, o per il tempo che scegli, senza fare rumore in ufficio; il tocco avvia subito la fase successiva.

- Ciclo classico: 25 minuti di lavoro, 5 di pausa breve, 15 di pausa lunga dopo il quarto pomodoro.
- Avviso silenzioso a lampeggio (al massimo tre lampi al secondo); suono di notifica solo se lo attivi, mai quando il telefono è silenziato.
- Alla fine di ogni pomodoro una breve animazione, anche come promemoria per bere, sgranchirsi o riposare gli occhi: scegli tu quali vedere.
- Alla fine di ogni pausa un pomodoro che rientra sullo schermo: «Si torna al lavoro».
- Contatore dei pomodori completati oggi (per esempio «× 6»), che riparte a mezzanotte.
- Sfondo nero e contenuti in lento movimento per proteggere lo schermo OLED.
- Lo stesso timer si apre anche come app dal launcher, quando il telefono non è in carica: stesso pomodoro, stessi comandi, schermo intero.
- Con salvaschermo e app chiusi il timer è in pausa: nessun servizio in background, nessuna notifica.
- Nessuna rete, nessuna telemetria. Interfaccia in inglese e italiano.

In orizzontale:

| In corso | In pausa | Fine fase (lampeggio) |
| --- | --- | --- |
| ![Pomodoro di lavoro in corso, in orizzontale: icona del portatile piena e due pomodori su quattro colorati](docs/images/running.png) | ![Pomodoro di lavoro in pausa, in orizzontale, con il suono attivo: icona del portatile grigia con accanto due barre](docs/images/paused.png) | ![Fine del pomodoro: lo schermo lampeggia in attesa di un tocco, con la tazza della pausa che verrà](docs/images/flashing.png) |

In verticale:

<p align="center">
  <img src="docs/images/portrait.png" alt="Pomodoro di lavoro in corso, in verticale, con le icone del suono a sinistra e di Salta fase a destra" width="300">
</p>

Le animazioni di fine pomodoro:

| Anelli | Bevi un bicchiere d'acqua |
| --- | --- |
| ![Animazione Anelli: anelli rossi che crescono dal centro, con «Pomodoro completato» e «Pausa avviata»](docs/images/animation-rings.png) | ![Animazione Bevi un bicchiere d'acqua: un bicchiere con cannuccia che si svuota, tra bolle d'acqua](docs/images/animation-water.png) |

| Alzati e fai stretching | Riposa gli occhi |
| --- | --- |
| ![Animazione Alzati e fai stretching: una figura stilizzata che si allunga, tra frecce verso l'alto](docs/images/animation-stretch.png) | ![Animazione Riposa gli occhi: un occhio stilizzato con l'invito a guardare lontano, tra punti di luce](docs/images/animation-eyes.png) |

Screenshot e animazione sono catturati da un Pixel 11 Pro, il dispositivo di riferimento; quelli del timer sono ritagliati sui contenuti.

## Installazione

L'app non è negli store: è distribuita come APK firmato su [GitHub Releases](https://github.com/toto-castaldi/android-pomodoro-screensaver/releases).

- **[Ultima release](https://github.com/toto-castaldi/android-pomodoro-screensaver/releases/latest):** la versione stabile più recente.
- **[Pre-release `next`](https://github.com/toto-castaldi/android-pomodoro-screensaver/releases/tag/next):** l'APK dell'ultimo `main`, aggiornato a ogni modifica; si installa sopra l'ultima release.

Scarica il file `android-pomodoro-screensaver-<versione>.apk` e installalo in uno dei due modi:

- sul telefono, aprendo l'APK scaricato e consentendo l'installazione da origini sconosciute quando Android lo chiede;
- dal computer, con il debug USB attivo: `adb install -r android-pomodoro-screensaver-<versione>.apk` (`-r` aggiorna l'app conservando lo stato).

Le novità di ogni versione sono in [`CHANGELOG.md`](CHANGELOG.md).

### Impostare il salvaschermo

L'app è prima di tutto un salvaschermo:

1. Apri **Impostazioni › Display e tocco › Salvaschermo** e attiva **Usa il salvaschermo**.
2. In **Scegli un salvaschermo** seleziona **Pomodoro**, riconoscibile dal pomodoro con il tempo `25:00`.
3. In **Mostra quando** scegli **Durante la ricarica** (su alcuni Pixel il salvaschermo parte solo in carica wireless finché non si cambia questa opzione).
4. Metti il telefono in carica e lascia scadere il timeout dello schermo, oppure avvia l'anteprima dalle stesse impostazioni.

Da **Personalizza**, nella stessa schermata delle impostazioni, si scelgono le opzioni, che valgono dalla successiva apertura del salvaschermo:

- **Suono di fine fase**, che si attiva anche con l'icona dell'altoparlante nel salvaschermo;
- **Animazioni di fine pomodoro:** una o più tra **Anelli**, **Bevi un bicchiere d'acqua**, **Alzati e fai stretching** e **Riposa gli occhi**; con più animazioni, a ogni fine pomodoro se ne vede una a caso, mai la stessa due volte di fila;
- **Durata del lampeggio di fine fase:** **Fino al tocco**, 5, 15, 30 o 60 secondi; con una durata a tempo, finito il lampeggio parte da sola l'animazione e la fase successiva resta ferma a tempo pieno finché non tocchi il tempo o l'icona per avviarla.

Tocca le cifre del tempo, o l'icona della fase, per far partire il primo pomodoro e toccale di nuovo per metterlo in pausa. Se chiudi il salvaschermo, la fase va in pausa e alla riapertura la ritrovi ferma al tempo rimasto: tocca il tempo o l'icona per riprendere.

### Usarlo come app

L'icona **Pomodoro** nel launcher (anche con le icone a tema) apre lo stesso timer a schermo intero, anche con il telefono non in carica: stessa fase, stessi comandi, stesso contatore del giorno. Mentre l'app è aperta lo schermo resta acceso; quando la lasci (Indietro, Home, un'altra app, schermo spento o avvio del salvaschermo) la fase va in pausa e la ritrovi ferma, nell'app o nel salvaschermo. Le barre di sistema sono nascoste: trascina dal bordo dello schermo per vederle. Il pulsante con tre puntini in alto a destra apre le stesse opzioni di **Personalizza** (la fase in corso va in pausa); con Indietro torni al timer. Con la rotazione automatica di Android disattivata, girando il telefono compare per qualche secondo in basso a destra un'icona di rotazione: toccala per girare la schermata, come nel suggerimento di rotazione di Android.

### Se la stanza è buia

In una stanza buia il sistema sostituisce il Pomodoro con il proprio orologio notturno e la fase in corso va in pausa; quando torna la luce il Pomodoro ricompare, in pausa. L'app non può impedirlo: per evitarlo spegni **Impostazioni › Display e tocco › Salvaschermo › Modalità Luce scarsa** (in inglese **Screen saver › Low light mode**).

## Sviluppo

Prerequisiti: JDK 21, Android SDK con `ANDROID_HOME` impostato (o `sdk.dir` in `local.properties`) e la piattaforma Android 37, `adb` e un telefono con il debug USB per le prove sul dispositivo. Gradle si usa solo tramite il wrapper, che lo scarica al primo avvio insieme alle dipendenze. Dettagli in [`docs/design/configuration.md`](docs/design/configuration.md).

Verifiche (quality gate):

```bash
./gradlew ktlintCheck detekt :app:lintDebug   # stile, analisi statica, testi e traduzioni
./gradlew compileDebugKotlin                  # compilazione
./gradlew testDebugUnitTest                   # test unitari JVM
./gradlew assembleDebug                       # APK di debug in app/build/outputs/apk/debug/
```

Test strumentali sul telefono collegato e installazione dell'app di debug:

```bash
./gradlew connectedDebugAndroidTest
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

L'app di debug (`com.totocastaldi.android.pomodoro.debug`, "Pomodoro debug") si installa accanto all'app ufficiale e ha fasi abbreviate per le prove.

APK release firmato e ottimizzato, con la chiave del progetto configurata nella proprietà Gradle `pomodoro.signing`:

```bash
./gradlew assembleRelease                     # app/build/outputs/apk/release/app-release.apk
scripts/publish-prerelease.sh                 # pre-release "next" con l'APK dell'ultimo main
scripts/publish-release.sh vX.Y.Z             # release di una versione, note da CHANGELOG.md
```

Requisiti e design sono in [`docs/requirements/`](docs/requirements/) e [`docs/design/`](docs/design/).

## Licenza

[Apache-2.0](LICENSE).
