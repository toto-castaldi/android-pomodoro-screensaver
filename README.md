# Pomodoro Screensaver

Un timer Pomodoro che vive nel salvaschermo di Android. Metti il telefono in carica sulla scrivania: il salvaschermo mostra il tempo rimasto, con i pulsanti Avvia/Pausa, Salta fase e Suono on/off. A fine fase lo schermo lampeggia finché non lo tocchi, senza fare rumore in ufficio.

- Ciclo classico: 25 minuti di lavoro, 5 di pausa breve, 15 di pausa lunga ogni 4 pomodori.
- Avviso silenzioso a lampeggio, suono di notifica solo se lo attivi.
- Contatore dei pomodori completati oggi.
- Sfondo nero e contenuti in lento movimento per proteggere lo schermo OLED.
- Nessuna rete, nessuna telemetria. Interfaccia in inglese e italiano.

## Stato

In sviluppo verso la prima versione, v0.1.0: il progetto è definito (requisiti in [`docs/requirements/`](docs/requirements/), design in [`docs/design/`](docs/design/)), il codice Android non c'è ancora. Le modifiche per versione sono in [`CHANGELOG.md`](CHANGELOG.md).

Dispositivo di riferimento: Pixel 11 Pro. L'app sarà distribuita come APK firmato su [GitHub Releases](https://github.com/toto-castaldi/android-pomodoro-screensaver/releases), non negli store.

## Sviluppo

Prerequisiti: JDK 21, Android SDK con `ANDROID_HOME` impostato, `adb` e un telefono con il debug USB per le prove sul dispositivo. Il backlog del progetto si consulta con Python 3.10+:

```bash
python3 .agents/tools/backlog.py status
```

I comandi di build e di verifica arriveranno con lo scaffold del progetto.

## Licenza

[Apache-2.0](https://www.apache.org/licenses/LICENSE-2.0).
