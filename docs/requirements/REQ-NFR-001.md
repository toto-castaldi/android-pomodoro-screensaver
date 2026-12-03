# REQ-NFR-001 — Testi dell'interfaccia localizzabili

**State:** Active

Tutti i testi mostrati all'utente (pulsanti, etichette, descrizioni per l'accessibilità, nome del salvaschermo) stanno nelle string resources di Android, mai scritti direttamente nel codice, in inglese (lingua predefinita) e in italiano, con una traduzione italiana per ogni testo; la lingua segue quella del sistema. Verifica: i controlli statici del quality gate falliscono su un testo hard-coded o su una stringa senza traduzione italiana.
