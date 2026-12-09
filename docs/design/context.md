# Context and main flows

Il sistema è una sola app Android sul Pixel di riferimento, senza server né rete. Gli attori sono l'utente e il sistema Android, che avvia e chiude il salvaschermo. Il timer è anche un'app aperta dal launcher, che condivide con il salvaschermo stato e interfaccia.

```mermaid
flowchart LR
  U[Utente] -- tocchi --> D[DreamService interattivo]
  U -- apre dal launcher, tocchi --> P[TimerActivity]
  A[Sistema Android] -- avvia / chiude --> D
  D -- comandi e orologio --> T[":timer (macchina a stati)"]
  P -- comandi e orologio --> T
  T -- stato --> D
  T -- stato --> P
  D <-- stato salvato --> S[(Storage privato dell'app)]
  P <-- stato salvato --> S
  D -- suono opzionale --> N[Suono di notifica di sistema]
  P -- suono opzionale --> N
```

## Flussi principali

1. **Avvio del salvaschermo.** Il sistema avvia il Dream (telefono in carica e inattivo, o avvio manuale). Il Dream legge lo stato salvato; senza stato, il timer è fermo sul primo pomodoro a 25:00. Una fase salvata in corso si presenta in pausa.
2. **Lavoro.** L'utente tocca Avvia: la fase scorre; Pausa la ferma, Avvia la riprende; Salta fase avvia subito la successiva.
3. **Fine fase.** A zero la fase è terminata: lo schermo lampeggia (con il suono, se attivo) e mostra la fase successiva. Un tocco ferma l'avviso e avvia la fase successiva; dopo un pomodoro di lavoro segue l'animazione di transizione mentre la pausa scorre già.
4. **Chiusura.** Il sistema chiude il Dream (Indietro, Home, sblocco, caricatore scollegato, chiamata): la fase in corso va in pausa e lo stato si salva su disco.
5. **App dal launcher.** L'utente apre l'app dal launcher: il timer a schermo intero legge lo stesso stato salvato e si usa come il salvaschermo; quando l'app non è più visibile la fase in corso va in pausa e lo stato si salva.
6. **Burn-in.** Fuori dall'avviso, i contenuti su sfondo nero si spostano periodicamente di pochi pixel.

Dettagli del `DreamService` (hosting di Compose, callback, luminosità): `dream-service.md`; dell'app dal launcher: `app-activity.md`.
