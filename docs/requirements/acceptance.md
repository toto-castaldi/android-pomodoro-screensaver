# Release acceptance

Criteri della v0.2.0, verificati sul Pixel di riferimento:

- da «Personalizza» si sceglie ognuna delle animazioni di `REQ-ALERT-004` e, alla conferma della fine di un pomodoro, il salvaschermo mostra quella scelta, in verticale e in orizzontale;
- con più animazioni selezionate, a ogni fine pomodoro se ne vede una a caso tra quelle, mai la stessa due volte di fila;
- la scelta resta dopo la chiusura del salvaschermo e il riavvio del telefono;
- in verticale e in orizzontale i comandi sono sole icone, con il suono a sinistra, colorato solo se attivo, e fase e contatore al centro;
- un tocco sulle cifre del tempo o sull'icona della fase avvia, mette in pausa e riprende la fase, e non c'è un pulsante Avvia/Pausa;
- il salvaschermo non mostra scritte: un'icona dice se la fase è di lavoro o di pausa e se il timer è fermo, quattro pomodori colorati o grigi dicono a che punto è il ciclo e un numero quanti pomodori sono stati completati oggi;
- da «Personalizza» si sceglie la durata del lampeggio di fine fase: con un tempo scelto il lampeggio si ferma da solo e la fase attende il tocco, con Fino al tocco continua fino alla conferma;
- l'APK release della v0.2.0 aggiorna la v0.1.0 conservando stato e opzioni; l'animazione resta quella con gli anelli e il lampeggio dura fino al tocco finché l'utente non li cambia.
