# ARCANUM · The Art of Becoming

Un’agenda Android in italiano che alimenta un’avventura fantasy illustrata in due dimensioni. Un capitolo letto può procurare le risorse per creare un incantesimo. Una sconfitta in cortile modifica il personaggio e lascia intatto il calendario.

**Fase 0 · Edizione 01 per revisione.** Il progetto segue il §93 del Master Prompt 4.0. Questa consegna contiene documentazione, illustrazioni di studio e calcoli. La scrittura del codice e la generazione di una build Android attendono autorizzazione.

## Da dove iniziare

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

## Prossimo traguardo proposto

Dopo l’autorizzazione, avviare la Fase 1 con Kotlin, Compose e Room. La prima verifica è creare un’attività offline, riavviare, completare la stessa occorrenza da due ingressi, poi annullare. Deve rimanere una sola ricevuta di accredito e una sola rettifica. Il confronto tra libGDX e SurfaceView riguarda la Fase 2.

La decisione finale sul renderer, le metriche sul telefono e le versioni musicali sono ancora aperte. Le verifiche matematiche e documentali non attestano prestazioni, esattezza degli allarmi o compatibilità di una build.
