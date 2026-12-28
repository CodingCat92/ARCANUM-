# Aetherion · Versione Android 0.2.0

**Capitolo I · La pagina mancante** · [Guida di gioco](avventura.md) · [Installazione](../README.md) · [Versione precedente](fase-1.md)

L’obiettivo del $85 del dossier è verificare un percorso giocabile completo su una porzione del mondo. La prova inizia in **Oggi** e termina con una scelta nella Sala degli Indici. L’allenamento è disponibile anche con l’agenda vuota. La spedizione con conseguenze si apre al primo completamento premiato.

## Dall’agenda alla storia

| Prima | Ora |
|---|---|
| Ritratto e saldo in Oggi | Il capitolo indica l’obiettivo attuale. Si può parlare con Livia, raggiungere la mappa, avviare un allenamento o riprendere uno scontro sospeso. |
| Premio numerico | Il completamento può far crescere una statistica, restituire mana e assegnare ingredienti. Il gufo riceve il 20% dell’esperienza reale. L’annullamento rettifica le risorse. |
| Scheda dei valori | Il tocco su ciascuno degli otto attributi apre la spiegazione del suo effetto. Lo Zaino mostra scorte, durabilità, rischio e protezioni. |
| Materiali in attesa di utilizzo | Sono disponibili due elementi, due forme e due rune per otto formule. Il Grimorio conserva gli incantesimi creati. Si possono preparare e usare due tipi di pozioni. |
| Combattimento descritto nel quaderno | Un Raschiatore e un Custode a tre fasi condividono il Cortile. Il giocatore si muove, mira, para, schiva, attacca e può interrompere il tempo per preparare un’azione. |
| Progressione personale | La vittoria restituisce la Pagina del Primo Nome. Il gioco conserva la scelta del suo destino. Le ripetizioni non duplicano la pagina. |

| Oggi | Agenda | Il Cortile |
|:---:|:---:|:---:|
| ![Attività completata e abitudine in corso](aetherion/oggi.webp) | ![Mese e giorno selezionato](aetherion/agenda.webp) | ![Preparazione della spedizione](aetherion/cortile.webp) |
| **Alchimia** | **Zaino** | **Famiglio** |
| ![Ingredienti e pozioni](aetherion/alchimia.webp) | ![Bacchetta e scorte](aetherion/zaino.webp) | ![Nox nel profilo](aetherion/famiglio.webp) |

## Direzione artistica e interazione

Le immagini sono illustrazioni originali generate per ARCANUM. Quattro tavole del quaderno iniziale sono state adattate al gioco. I nuovi materiali comprendono una carta di Aetherion, il ritratto di Livia, il Cortile vuoto, una tavola trasparente per i combattenti e due tavole per le icone. I file sono distribuiti in [WebP](../app/src/main/res/drawable-nodpi).

- In **Regno** tocca un luogo, usa lo zoom, trascina la carta ingrandita o scegli una destinazione dall’elenco.
- Le 32 icone raffigurano attributi, risorse, comandi e luoghi. Titoli in Cinzel e testi narrativi in Noto Serif sono incorporati nell’app. Le licenze [Cinzel](../app/src/main/res/raw/cinzel_license.txt) e [Noto Serif](../app/src/main/res/raw/noto_license.txt) sono incluse nel pacchetto.
- [CombatArt](../app/src/main/java/it/arcanum/CombatArt.kt) usa tre pose per ciascuna delle quattro figure. Il movimento, le traiettorie e gli effetti dipendono dallo stato della simulazione. La scena è bidimensionale. La fluidità dell’animazione dei personaggi è limitata dal numero di pose.
- La simulazione procede a passi fissi di 1/60 s, con un obiettivo di circa 30 aggiornamenti visivi al secondo. **Eco** decodifica il fondale a 627 × 627 anziché 1.254 × 1.254 e riduce gli effetti decorativi. **Movimento ridotto** è indipendente dalla scelta del fondale. I controlli e i testi restano a risoluzione nativa. Entrambi i profili usano le stesse regole.
- Il pacchetto è silenzioso. Il dossier richiede di attendere l’approvazione del materiale sonoro.

## Regole e salvataggi

Il modulo [domain](../domain/src/main/kotlin/it/arcanum/domain) separa il tempo dell’agenda dal tempo della battaglia. [Combat](../domain/src/main/kotlin/it/arcanum/domain/Combat.kt) calcola movimenti, consumi, attacchi, danni ed esiti. [Expeditions](../domain/src/main/kotlin/it/arcanum/domain/Expeditions.kt) applica le variazioni rispetto al salvataggio confermato. I premi per le vittorie dipendono dalle XP reali nette delle ultime 168 ore.

Lo schema Room rimane alla versione 1. L’oggetto `World` legge anche il profilo precedente privo del campo `adventure`. Al primo ricalcolo le ricevute già presenti alimentano la progressione di Nox e le scorte senza ripagare gli impegni. La versione precedente dell’app potrebbe non leggere copie create dalla 0.2.0.

Il gioco salva durante i cambi di fase, al consumo di risorse, alla variazione della salute, alla sospensione e a intervalli di circa un secondo di simulazione. Dopo una chiusura improvvisa possono mancare gli ultimi istanti. La battaglia riparte ferma. Un aggiornamento arrivato in ritardo non deve annullare una perdita di salute di Nox o assegnare un secondo bottino.

## Prove automatiche

Ambiente Linux, JDK 17, Gradle 8.13, Android SDK 36, Build Tools 35.0.0. Robolectric usa Android simulato API 34. Le immagini del percorso sono acquisite da [MainActivityTest](../app/src/test/java/it/arcanum/MainActivityTest.kt) in italiano a 411 × 891 dp, xhdpi, con dati di prova.

| Suite | Casi superati | Copertura |
|---|---:|---|
| Dominio Kotlin | 59/59 | 19 sulle date, 11 sull’economia, 17 sull’avventura e 12 sulla simulazione del combattimento |
| App Android, variante debug | 47/47 | Interfaccia, agenda, notifiche, combattimento, Forgia, alchimia, dati locali e copie cifrate |
| App Android, variante release | 47/47 | Stessi casi applicativi eseguiti sulla seconda variante |

Le suite coprono 106 casi distinti, senza errori o casi saltati. I test delle varianti usano le classi compilate. L’APK ottimizzato è stato controllato separatamente. Lint riporta zero errori e 14 avvisi, di cui 13 sugli aggiornamenti delle dipendenze e uno sull’uso di KTX.

- Il percorso di interfaccia parte dal prologo, crea, completa, riapre e completa di nuovo un impegno. Verifica anche il passaggio da Agenda a Rituali, Profilo, Magia e Regno. Entra in allenamento, sferra un colpo, sospende la partita e conferma la ritirata.
- [AdventureStoreTest](../app/src/test/java/it/arcanum/AdventureStoreTest.kt) ricrea un profilo senza il nuovo campo, verifica la migrazione e riapre un combattimento con un proiettile in volo. Arriva alla vittoria e verifica l’unicità di esito e premio. La prova viene eseguita sia in memoria sia chiudendo e riaprendo il database su disco.
- [CombatScreenTest](../app/src/test/java/it/arcanum/CombatScreenTest.kt) verifica l’arrivo di un salvataggio in ritardo, l’aggiornamento della salute del gufo e l’annullamento di un comando selezionato chiudendo il menu. [CombatUiTest](../app/src/test/java/it/arcanum/CombatUiTest.kt) include il ripristino in orizzontale con grafica Eco.
- [MagicUiTest](../app/src/test/java/it/arcanum/MagicUiTest.kt) verifica creazione, annullamento, rinomina e scorte. Il video di anteprima separato mostra la schermata di combattimento con input automatizzati e orologio simulato. Non è una misura delle prestazioni del telefono.

### Pacchetto di prova

L’APK ottimizzato pesa 7.345.426 byte. Il pacchetto Android è `it.arcanum`, versione 0.2.0, codice 2, SDK minimo 26 e target 36. La verifica con apksigner e zipalign conferma firma v2 e allineamento. Il certificato di prova coincide con quello della 0.1.0 e i permessi sono invariati. Lo ZIP contiene il solo APK. La firma di prova è riservata alla distribuzione interna.

SHA-256 dell’APK consegnato

`1095a2dae55ae60ab31c8eb8962836b66f144754e095698159db340b569432ff`

## Verifiche ancora aperte

Non è stato collegato un Galaxy A54. Sono da misurare su telefono il tempo di avvio, la fluidità e la latenza dei comandi, la temperatura, la memoria e i consumi durante 20 minuti di gioco, oltre agli avvisi con le restrizioni energetiche di Samsung. La verifica della firma e della compatibilità dei dati non sostituisce una prova d’installazione su quel dispositivo.

Per il collaudo fisico, esportare prima una copia cifrata. Installare l’aggiornamento sopra la 0.1.0, aprire un impegno già completato e confrontare il saldo. Eseguire due sessioni da 20 minuti, una per profilo grafico, alternando Regno, Magia, Profilo e arena. Durante la seconda ondata portare l’app in background, ruotare il telefono, riprendere, poi provare una chiusura forzata e verificare l’ultimo salvataggio. Registrare tempi dei fotogrammi e memoria per ciascuna sessione. Controllare infine l’esito e il ripristino della copia su un profilo di prova.

Questa versione comprende una regione e un capitolo con un’arena ripetibile. Le altre regioni, gli ulteriori dungeon, il commercio e la resurrezione del famiglio rimangono nel piano delle fasi successive.
