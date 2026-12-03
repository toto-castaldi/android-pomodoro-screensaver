# Technical design — android-pomodoro-screensaver

**Target version:** v0.1.0

The *how* of the project, one file per topic (`docs/process/docs.md` §2). Requirements are in `docs/requirements/`. Items reference a topic as `design/<topic>` (the file `docs/design/<topic>.md`). Topics grow with the items that introduce or change design choices; relevant decisions with meaningful alternatives go into `docs/adr/`. List the topics with `python3 .agents/tools/backlog.py docs`; read only the files you need.

Add a topic by copying `_TEMPLATE.md` to `<topic>.md` (lowercase kebab-case); split a topic that covers more than one subject.

## Initial architectural decisions

| Decision | Choice | Rationale |
| -------- | ------ | --------- |
| Piattaforma | App Android nativa in Kotlin, solo per il Pixel di riferimento: minSdk = targetSdk = suo API level | Uso personale su un solo dispositivo; nessun costo di compatibilità con versioni precedenti. Stessa toolchain di android-git-pull. |
| Punto di ingresso | Un `DreamService` interattivo (`setInteractive(true)`, schermo intero) è l'unica interfaccia; nessuna Activity principale nel launcher oltre a quanto serve all'icona | Il prodotto è il salvaschermo: niente timer fuori dal Dream in v0.1.0. |
| Interfaccia | Jetpack Compose Material 3, ospitato nel `DreamService` | Stessa base di android-git-pull; la fattibilità in un Dream è verificata da SPIKE-001. |
| Moduli | `:app` (Android) e `:timer` (Kotlin puro), `:timer` non dipende da `:app` (`modules.md`) | La logica del ciclo, che contiene le regole di dominio, si verifica con test JVM veloci e deterministici. |
| Tempo | `:timer` è una macchina a stati pura che riceve il tempo da un orologio iniettato; il tempo rimasto si calcola dal tempo trascorso, non contando i tick | Precisione indipendente dal frame rate e test senza attese reali. |
| Timer fuori dal Dream | Nessun servizio in background: alla chiusura del Dream la fase va in pausa e lo stato si salva su disco | Requisito `REQ-TIMER-002`; niente notifiche, permessi o servizi in foreground. |
| Avviso | Solo visivo per impostazione predefinita (lampeggio a schermo intero, al massimo 3 lampi/s); suono di notifica di sistema opzionale tramite `RingtoneManager`/attributi di notifica, che rispetta silenzioso e Non disturbare | Uso in ufficio; soglia dei 3 lampi al secondo per non rischiare effetti fotosensibili. |
| Rete | Nessun permesso `INTERNET`, nessuna dipendenza di analisi | `REQ-NFR-003`. |
| Distribuzione | APK release firmato su GitHub Releases, pre-release `next` dell'ultimo `main`; app di debug `.debug` accanto all'ufficiale | Come android-git-pull; `REQ-NFR-005`, `REQ-NFR-007`. |

## Open decisions

Decisions still to be closed and the backlog items that will close them:

- Come ospitare Compose nel `DreamService` (owner di lifecycle, saved state e ViewModel), quali callback usare per pausa e salvataggio, come forzare luminosità piena durante il lampeggio e come avviare il Dream da `adb` — `SPIKE-001`.
- Versioni esatte della toolchain e struttura Gradle, meccanismo per abbreviare le fasi nella sola build di debug — `TEC-002`.
- Formato e meccanismo di persistenza dello stato del timer e del contatore (DataStore o SharedPreferences, serializzazione) e frequenza dei salvataggi mentre una fase è in corso — `US-001`.
- Colori, frequenza e luminosità del lampeggio — `US-002`.
- Disegno dell'animazione di transizione — `US-005`.
- Ampiezza, periodo e forma dello spostamento anti burn-in, livello di attenuazione — `US-006`.
- Firma della release, conservazione della chiave e script di pubblicazione — `TEC-003`.
