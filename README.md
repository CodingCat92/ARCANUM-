# ARCANUM · The Art of Becoming

**Android · Risonanza · 0.3.0 di prova** · [Guida di gioco](docs/avventura.md) · [Agenda e dati locali](docs/uso-fase-1.md) · [Novità e verifiche](docs/risonanza.md)

Qualcuno ha cancellato il nome di Livia da tutti i libri dell’Accademia. Per ritrovarlo, ricostruisci la prima riga del Registro con un impegno reale, prepara la tua magia e affronta il Custode d’Ossidiana. Il primo capitolo si gioca offline.

| L’Accademia | La Sala degli Indici | La mappa |
|:---:|:---:|:---:|
| ![Oggi al primo avvio](docs/risonanza/ingresso.webp) | ![Livia racconta la scomparsa del suo nome](docs/aetherion/livia.webp) | ![I tre luoghi di Aetherion](docs/aetherion/regno.webp) |
| **La Forgia** | **Il Cortile** | **Il personaggio** |
| ![Forgia di Filo di brace](docs/aetherion/magia.webp) | ![Un colpo contro il Raschiatore](docs/aetherion/duello.webp) | ![Gli otto attributi](docs/aetherion/profilo.webp) |

Schermate dell’app ottenute con Robolectric, API 34. Il personaggio e le attività nelle immagini sono dati di prova. Al primo avvio l’agenda è vuota.

## Risonanza · Novità della 0.3.0

- **[Il primo lume](docs/audio.md)** è il tema originale di ARCANUM. Apri **Regno** per ascoltarlo. In **Impostazioni → Suoni e musica** trovi l’anteprima, i volumi, la modalità notte e la pioggia facoltativa per l’agenda.
- **[Vincoli](docs/vincoli.md)** disponibili per attività, rituali e appuntamenti. Scegli data, ora, eventuale grazia e accetta le conseguenze prima di salvare.
- **[Oracolo](docs/risonanza.md)** in **Oggi → Oracolo → Pianifica con ChatGPT**. Condividi una richiesta con ChatGPT, ricevi il piano, verifica le variazioni e salvale insieme. Per un GPT personale o un assistente che usi l’API OpenAI è disponibile un [servizio HTTPS facoltativo](bridge/README.md) da configurare.

Il gioco e l’agenda rimangono utilizzabili senza rete. Android ora dichiara il permesso Internet per il collegamento diretto dell’Oracolo. Il download non include credenziali o un servizio attivo. La condivisione manuale permette di usare ChatGPT anche senza configurare un server.

## Prova il primo capitolo

- **Per giocare subito**, da Oggi tocca **Allenamento → Inizia lo scontro**. Tocca il pavimento per spostarti, usa **Colpo** e para quando si chiude il segnale di attacco. La clessidra ferma la battaglia. In allenamento puoi perdere senza consumare scorte o ferire il gufo.
- **Per seguire la storia**, scegli **Inizia la storia**. Crea e completa un’attività. Il primo impegno premiato del giorno fornisce ingredienti. In **Magia** combina elemento, forma e runa. Prepara la pozione e raggiungi il Cortile da **Regno**. In spedizione controlla il rischio prima di partire.
- **Per personalizzare l’avventura**, tocca le otto statistiche in **Profilo** per scoprirne gli effetti. Nello **Zaino** trovi l’equipaggiamento. In **Famiglio** puoi cambiare nome e piumaggio di Nox, scegliere il mantello e decidere se portare il gufo in spedizione.
- **Per organizzare gli impegni**, apri **Agenda** e passa tra giorno, settimana, mese ed elenco. In **Oggi** e **Agenda** trovi anche **Rituali**. Restano disponibili appuntamenti, promemoria locali, checklist, ricorrenze, sospensioni e copie cifrate.

## Aggiornamento e installazione

La versione richiede Android 8 o successivo. Prima di aggiornare, esporta una copia cifrata da **Impostazioni → Dati locali** e custodisci la password. Per mantenere i dati installa l’aggiornamento sopra la versione precedente con la stessa firma. Disinstallare l’app cancella i dati locali.

Su Samsung, salva lo ZIP in **Archivio → Download**, tocca **Estrai** e apri il file APK estratto. Se il visualizzatore segnala che l’anteprima è troppo grande, usa il pulsante di download del file. Installa soltanto il pacchetto della cui origine sei sicuro.

## Compilazione

Servono JDK 17, Android SDK Platform 36 e Build Tools 35.0.0. Configura `ANDROID_HOME` e usa il wrapper incluso. La prima esecuzione richiede una connessione per le dipendenze.

```sh
./gradlew :domain:test :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
./gradlew :app:testReleaseUnitTest :app:assembleRelease -PtestSignature=true
```

Su Windows usa `gradlew.bat`. Il primo comando genera `app/build/outputs/apk/debug/app-debug.apk`. Il secondo genera `app/build/outputs/apk/release/app-release.apk` ottimizzato con R8 e firmato con la chiave di debug locale. L’opzione `testSignature` serve per prove interne. Senza questa opzione il pacchetto release resta privo di firma. La chiave privata è esclusa dal repository. Una chiave generata su un altro computer ha una firma diversa.

- [Dominio Kotlin](domain/src/main/kotlin/it/arcanum/domain) · Regole di agenda ed economia, inventario, spedizioni e simulazione dello scontro.
- [App Android](app/src/main/java/it/arcanum) · Compose, Canvas 2D, Room, notifiche e backup. [Schema v1](app/schemas/it.arcanum.ArcanumDb/1.json).
- [Storico della Fase 1](docs/fase-1.md) · Prove della prima versione dell’agenda.
- [Storico della Fase 2](docs/fase-2.md) · Il primo capitolo di Aetherion.

## Documentazione di progetto · Fase 0

Il quaderno e le specifiche seguenti fotografano la progettazione iniziale. Per lo stato del codice e le decisioni successive consulta il [registro di Risonanza](docs/risonanza.md).

1. Apri il [quaderno illustrato in PDF](docs/ARCANUM-Fase-0.pdf). Gli esempi di utilizzo sono alle pagine 6–14 e le decisioni aperte a pagina 27.
2. Per leggere le specifiche su telefono, estrai il pacchetto e apri [il volume di approfondimento](docs/specifiche.html) nel browser. Include i quattro documenti indicizzati. Le tabelle ampie scorrono orizzontalmente.
3. Per modificare il quaderno sono disponibili la [versione HTML](docs/progetto.html) e il [foglio di stile](docs/progetto.css). Il formato di stampa è orizzontale 4∶3, con sfondi attivi, margini a zero e una tavola per pagina. Conservare la struttura delle cartelle per le illustrazioni e i font.

Le pagine HTML della Fase 0 sono documenti statici. Le schermate in quei documenti sono proposte visive. Tutti i dati degli esempi sono fittizi.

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
