# Changelog

All notable changes to this project are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and the project follows [Semantic Versioning](https://semver.org/). Entries are written in the project language and reference the backlog item ID. Each section is generated from the backlog when the version closes (`backlog changelog`); `[Unreleased]` stays empty, and `backlog changelog` shows the open version.

## [Unreleased]

## [0.3.0] - 2026-12-09

### Added

- il timer si apre anche come app dal launcher, a schermo intero, con lo stesso pomodoro del salvaschermo (US-022)
- pulsante con tre puntini nell'app che apre le impostazioni di Personalizza (US-023)
- con la rotazione automatica disattivata, un'icona di rotazione nell'app gira la schermata quando giri il telefono (US-024)
- animazione «Si torna al lavoro» alla fine di una pausa; con il lampeggio a tempo parte da sola e il pomodoro resta fermo (US-026)

### Changed

- con una durata del lampeggio a tempo, alla fine del lampeggio di un pomodoro parte da sola l'animazione e la pausa resta ferma (US-025)

### Fixed

- la pre-release next si aggiorna anche quando nessuna versione è aperta, come dopo ogni rilascio (BUG-003)

## [0.2.0] - 2026-12-08

### Added

- Da «Personalizza» si sceglie l'animazione di fine pomodoro: Anelli o la nuova Bevi un bicchiere d'acqua. (US-011)
- animazione di fine pomodoro «Alzati e fai stretching», da scegliere in «Personalizza» (US-012)
- animazione di fine pomodoro «Riposa gli occhi», con un occhio animato e l'invito a guardare lontano (US-013)
- da «Personalizza» si sceglie la durata del lampeggio di fine fase: fino al tocco, 5, 15, 30 o 60 secondi (US-015)

### Changed

- Comandi del salvaschermo a sola icona, ambra se il suono è attivo; in orizzontale fase e contatore al centro (US-014)
- da «Personalizza» si scelgono più animazioni di fine pomodoro, mostrate a caso e mai due volte di fila (US-016)
- la fase si avvia e si mette in pausa toccando le cifre del tempo, al posto del pulsante Avvia/Pausa (US-017)
- il salvaschermo mostra fase, ciclo e pomodori di oggi con icone al posto delle scritte (US-018)
- Anche un tocco sull'icona della fase avvia la fase, la mette in pausa e la riprende. (US-019)

## [0.1.0] - 2026-12-08

### Added

- salvaschermo con timer Pomodoro (lavoro 25', pause 5' e 15') con Avvia/Pausa, in pausa e conservato alla chiusura (US-001)
- a fine fase lo schermo lampeggia finché lo tocchi, con suono di notifica opzionale (pulsante Suono on/off) (US-002)
- pulsante Salta fase che termina la fase corrente e avvia subito la successiva, senza contare il pomodoro saltato (US-003)
- contatore dei pomodori completati oggi, mostrato come fila di icone a forma di pomodoro, azzerato alla mezzanotte locale (US-004)
- breve animazione di transizione quando si conferma la fine di un pomodoro, interrompibile con un tocco (US-005)
- protezione dal burn-in: contenuti attenuati, schermo meno luminoso e spostamento graduale di pochi pixel ogni minuto (US-006)
- icona dell'app con pomodoro e timer, su sfondo scuro; l'app di debug ha lo stesso disegno su sfondo viola (US-007)
- in orizzontale il tempo riempie la parte alta dello schermo, con fase, contatore e pulsanti in una sola riga (US-008)
- schermata delle impostazioni da «Personalizza» nel salvaschermo, con il suono di fine fase on/off (US-009)
- anteprima del timer nell'elenco dei salvaschermi di Android, al posto del riquadro grigio (US-010)
- documentazione di base del progetto: requisiti, design iniziale e backlog della v0.1.0 (TEC-001)
- APK release firmato su GitHub Releases, con la pre-release next sempre aggiornata all'ultimo main (TEC-003)

### Fixed

- in verticale l'etichetta «Salta fase» si legge per intero; i tre pulsanti hanno l'icona sopra e l'etichetta sotto (BUG-001)
