# Modules

Moduli logici del progetto, ciascuno un modulo Gradle. Gli item possono essere classificati con l'ID del modulo; gli item trasversali non hanno modulo.

| ID | Nome | Responsabilità | Posizione | Dipendenze ammesse |
| --- | --- | --- | --- | --- |
| `MOD-001` | app | Applicazione Android: `DreamService` del salvaschermo, Activity del timer aperta dal launcher, interfaccia Compose, schermata delle impostazioni, avviso visivo e sonoro, animazioni, protezione burn-in, persistenza dello stato su disco, risorse (testi, icone). | `:app` (`app/`) | `MOD-002` |
| `MOD-002` | timer | Logica pura del ciclo Pomodoro: fasi, durate, transizioni, pausa e ripresa, salto di fase, contatore dei pomodori del giorno; il tempo arriva da un orologio iniettato. Nessuna dipendenza da Android. | `:timer` (`timer/`) | nessuna |

`:timer` non dipende da `:app` né da API Android, così la sua logica si verifica con test JVM in memoria.
