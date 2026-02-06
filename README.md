# GestioneSaldiEnti

Applicazione Java per la gestione dei saldi enti, la visualizzazione dei dettagli e la generazione delle comunicazioni in formato `.eml` con allegati CSV/PDF.

## Stack e Build

- Java 17
- Maven

## Dipendenze principali

- `org.xerial:sqlite-jdbc` (SQLite embedded)
- `javax.mail:mail` (generazione file `.eml`)
- `com.itextpdf:itext7-core` (generazione PDF)

Le dipendenze sono definite in `pom.xml`.

## Avvio

Classe principale:

```
com.stipendi.GestioneSaldiEnti
```

## Funzionalità principali

- Caricamento CSV con tracciato enti e importi
- Gestione elenco enti e relativi indirizzi email
- Visualizzazione saldi aggregati per ente
- Dettaglio per ente con nominativi e importi
- Generazione `.eml` con allegati CSV/PDF
- Menu di guida con immagine e testo

## Flusso dati

1. Caricamento CSV
1. Popolamento tabelle SQLite
1. Verifica email mancanti e richiesta inserimento
1. Visualizzazione riepilogo enti con totale importi
1. Generazione comunicazioni e allegati

## Database locale

Il database è `enti_db.sqlite` e viene creato alla prima esecuzione nella working directory.

Tabelle principali:

- `enti_saldi`  
  Campi: `ente`, `ente_descr`, `voce`, `matricola`, `nome`, `cod_fisc`, `importo`
- `email_enti`  
  Campi: `ente`, `email`
- `enti`  
  Campi: `ente`, `ente_descr`, `abilitato`
- `impostazioni`  
  Campi: `chiave`, `valore`

## File generati

- `email_<ENTE>.eml`
- `ente_<ENTE>.csv`
- `ente_<ENTE>.pdf`

I file vengono creati nella working directory.

## Note su email

- La generazione usa file `.eml` con header `X-Unsent`, quindi Outlook li apre come bozze da inviare.
- È supportata una lista di destinatari separati da virgola o `;`.

## Guida in-app

Nel menu `Guida` viene mostrata l’immagine `guida_estrapolazione_sign.png` caricata da `resources`, con testo descrittivo.

## Build Maven

```bash
mvn clean package
```

## Packaging

È configurato `maven-shade-plugin` per creare un jar eseguibile con manifest.

È presente `jpackage-maven-plugin` per creare un installer Windows.

## Configurazioni utili

- Mittente email: salvato in `impostazioni` con chiave `mittente_email`.
- Il titolo dell’app legge versione e nome dal manifest, con fallback su `pom.xml`.

## File rilevanti

- `src/main/java/com/stipendi/GestioneSaldiEnti.java`  
  Entry point, UI principale, import CSV, generazione email.
- `src/main/java/com/stipendi/DettagliEnteForm.java`  
  Finestra dettagli ente.
- `src/main/java/com/stipendi/GestioneEntiForm.java`  
  Gestione entità.
- `src/main/java/com/stipendi/ElencoMailForm.java`  
  Gestione indirizzi email enti.
- `src/main/java/com/stipendi/FileGenerator.java`  
  Generazione CSV/PDF.
- `src/main/java/com/stipendi/OutlookDeeplinkComposer.java`  
  Utility per compose link Outlook con body Base64.
