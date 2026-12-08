# Changelog

All notable changes to this project are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and the project follows [Semantic Versioning](https://semver.org/). Entries are written in the project language and reference the backlog item ID. Each section is generated from the backlog when the version closes (`backlog changelog`); `[Unreleased]` stays empty, and `backlog changelog` shows the open version.

## [Unreleased]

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
