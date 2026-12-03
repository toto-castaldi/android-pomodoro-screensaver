# Test strategy

| Livello | Dove | Cosa prova | Quando |
| --- | --- | --- | --- |
| Test unitari JVM | `:timer` `src/test/kotlin`, e logica pura di `:app` in `app/src/test/kotlin` | ciclo, transizioni, pausa e ripresa, salto, contatore e mezzanotte, con orologio e fuso orario iniettati; calcolo dello spostamento anti burn-in | closing gate (`AGENTS.md` §6) |
| Test strumentali | `app/src/androidTest/kotlin`, sul Pixel di riferimento | persistenza dello stato su disco, interfaccia Compose del salvaschermo (pulsanti, testi) | negli item che toccano persistenza o interfaccia |
| Verifica manuale | Pixel di riferimento in carica, app di debug | salvaschermo reale avviato dal sistema o da `adb`, lampeggio, suono e modalità silenziosa, animazione, burn-in | ogni comportamento visibile; i controlli che solo l'utente può fare diventano manual check |

- I test di `:timer` non usano `Thread.sleep` né tempo reale: usano un orologio finto.
- Per le verifiche manuali la build di debug può abbreviare le durate delle fasi; la build release usa sempre 25'/5'/15'. Il meccanismo è definito da `TEC-002`.
- Non si dichiara verificato sul dispositivo un comportamento provato solo con test JVM.
