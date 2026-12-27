# ARCANUM · The Art of Becoming

**Android · Fase 1 · 0.1.0 di prova** · [Guida in italiano](docs/uso-fase-1.md) · [Risultati dei test e limiti](docs/fase-1.md)

ARCANUM è un’agenda offline in cui ogni impegno completato contribuisce alla crescita di un personaggio. Per provarla apri **Oggi**, crea «Leggere un capitolo» e spunta la casella. In **Profilo** trovi il premio. Riaprendo l’attività, il registro conserva sia l’accredito sia lo storno.

| Oggi | Agenda | Profilo |
|:---:|:---:|:---:|
| ![Attività di oggi e progressione del personaggio](docs/schermate/oggi.png) | ![Vista mensile e impegni del giorno scelto](docs/schermate/agenda.png) | ![Livello e statistiche](docs/schermate/profilo.png) |

Schermate della build di prova acquisite con Robolectric su Android simulato, API 34. Gli esempi sono dati di test. Al primo avvio l’agenda è vuota.

## Cosa puoi fare

- Creare attività, appuntamenti, checklist e abitudini misurabili. Consultare il giorno, la settimana, il mese o l’elenco. Cercare per testo, progetto o tag.
- Scegliere ricorrenze, fuso, notifiche locali e orari di silenzio. Riprogrammare una singola data e sospendere i vincoli durante un’assenza.
- Seguire XP, livelli, otto statistiche, risorse e corruzione. Accettare una scadenza vincolante solo dopo averne visto il rischio.
- Usare un profilo senza account e senza connessione. Esportare una copia cifrata e ripristinare l’intero archivio oppure aggiungere solo le voci mancanti.

**Prima di disinstallare** esporta la copia da **Impostazioni → Dati locali** e custodisci la password. La disinstallazione elimina i dati locali. La firma di debug serve per le prove. Il progetto RPG, le animazioni, l’alchimia, i combattimenti e l’audio sono descritti nel quaderno delle fasi successive.

## Compilazione

Servono JDK 17 e Android SDK con Platform 36 e Build Tools 35.0.0. Apri la cartella principale in Android Studio oppure configura `ANDROID_HOME` e usa il wrapper incluso. La prima compilazione e il primo avvio dei test Robolectric scaricano dipendenze.

```sh
./gradlew :domain:test :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
```

Su Windows usa `gradlew.bat`. L’APK di prova per Android 8.0 o successivo si trova in `app/build/outputs/apk/debug/app-debug.apk`. Per installarlo su un telefono collegato con debug USB autorizzato usa `adb install -r app/build/outputs/apk/debug/app-debug.apk`. Un aggiornamento richiede la stessa firma della versione già installata. Il repository esclude le chiavi.

- [Dominio Kotlin](domain/src/main/kotlin/it/arcanum/domain) · Modello, ricorrenze, difficoltà, premi, penalità e annullamenti. I test si eseguono con `./gradlew :domain:test`.
- [App Android](app/src/main/java/it/arcanum) · Compose, Room, notifiche, importazione ed esportazione. [Schema v1](app/schemas/it.arcanum.ArcanumDb/1.json).

## Documentazione di progetto · Fase 0

Il quaderno e le specifiche seguenti fotografano la progettazione iniziale. Per lo stato del codice e le decisioni successive consulta il [registro della Fase 1](docs/fase-1.md).

1. Apri il [quaderno illustrato in PDF](docs/ARCANUM-Fase-0.pdf). Gli esempi di utilizzo sono alle pagine 6–14 e le decisioni aperte a pagina 27.
2. Per leggere le specifiche su telefono, estrai il pacchetto e apri [il volume di approfondimento](docs/specifiche.html) nel browser. Include i quattro documenti indicizzati. Le tabelle ampie scorrono orizzontalmente.
3. Per modificare il quaderno sono disponibili la [versione HTML](docs/progetto.html) e il [foglio di stile](docs/progetto.css). Il formato di stampa è orizzontale 4∶3, con sfondi attivi, margini a zero e una tavola per pagina. Conservare la struttura delle cartelle per le illustrazioni e i font.

Le pagine HTML sono documenti statici. Le schermate di Android e dell’arena sono proposte visive. Tutti i dati degli esempi sono fittizi.

## Specifiche modificabili

| Documento | Contenuto |
|---|---|
| [Gioco e mondo](docs/gioco.md) | Produttività, racconto, tre luoghi di Aetherion, scontro, pozioni, personaggi, mortalità e prove del percorso |
| [Economia e rischio](docs/economia.md) | Formule, esempi verificati, varianti, conseguenze di lungo periodo e possibilità di recupero |
| [Progetto tecnico](docs/tecnica.md) | Confronto delle tre architetture, vincoli e relazioni dei dati, notifiche, salvataggi, dipendenze, prove sul Galaxy A54 |
| [Produzione e decisioni](docs/produzione.md) | Registro, priorità, stime, cataloghi grafico e sonoro, provenienza e controlli effettuati |

## Dati e verifiche

- [Tre profili in Arcimago](docs/verifica-profili.csv) · 1.095 righe. Ricostruzione delle pp. 71–72 della Game Economy Bible per 365 giorni a profilo.
- [Confronto fra quattro regole](docs/confronto-regole.csv) · 1.460 righe. Stesso profilo Equilibrato, con diverse regole di arrotondamento, aggiornamento della corruzione e priorità.
- [Manifest delle quattro illustrazioni](docs/manifest-concept.csv) e [misure delle cinque demo allegate al dossier](docs/misure-demo.csv). I CSV sono in UTF-8, con punto e virgola come separatore e virgola decimale.
- La consultazione locale usa [Noto Serif e Noto Sans](docs/font/LICENZA-NOTO.txt). Il PDF di riferimento, i suoi MP3 e i file di lavoro esterni non sono inclusi. La licenza dei font riguarda soltanto quei materiali.
