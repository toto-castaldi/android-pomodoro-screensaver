# Test strategy

| Livello | Dove | Cosa prova | Quando |
| --- | --- | --- | --- |
| Test unitari JVM | `:timer` `src/test/kotlin`, logica pura di `:app` in `app/src/test/kotlin`, regole detekt di `:detekt-rules` | ciclo, transizioni, pausa e ripresa, salto, contatore e mezzanotte, con orologio e fuso orario iniettati; calcolo dello spostamento anti burn-in; regole detekt del progetto | closing gate (`AGENTS.md` §6) |
| Test strumentali | `app/src/androidTest/kotlin`, sul Pixel di riferimento | persistenza dello stato su disco, interfaccia Compose del salvaschermo (pulsanti, testi), schermata delle impostazioni | negli item che toccano persistenza o interfaccia |
| Verifica manuale | Pixel di riferimento in carica, app di debug | salvaschermo reale avviato dal sistema o da `adb`, lampeggio, suono e modalità silenziosa, animazione, burn-in | ogni comportamento visibile; i controlli che solo l'utente può fare diventano manual check |

- I test di `:timer` non usano `Thread.sleep` né tempo reale: usano un orologio finto.
- `:timer` riceve le durate delle fasi come parametro (`PhaseDurations`), senza sapere quale build lo usa. `:app` le sceglie con il campo `BuildConfig.SHORT_PHASES`, `false` in `defaultConfig` e `true` solo nel buildType `debug`: l'app di debug usa durate abbreviate per le verifiche manuali (1' di lavoro, 20" di pausa breve, 40" di pausa lunga, `DEBUG_SHORT_PHASES`), la release sempre `PhaseDurations.STANDARD` (25'/5'/15'). Le durate di 25'/5'/15' si verificano con i test JVM, non sul dispositivo.
- I task del gate hanno il nome delle varianti Android: nei moduli JVM (`:timer`, `:detekt-rules`) `testDebugUnitTest` esegue `test` e in `:timer` `compileDebugKotlin` esegue `compileKotlin`, così `./gradlew testDebugUnitTest` esegue i test di tutti i moduli.
- Non si dichiara verificato sul dispositivo un comportamento provato solo con test JVM.
