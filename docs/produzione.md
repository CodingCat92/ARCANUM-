# ARCANUM · Produzione e registro di progetto

**Fase 0 · Edizione 01**

La domanda della prima prova è precisa. Dopo aver completato un impegno reale, l’apprendista può preparare una magia, affrontare il Custode e tornare all’agenda senza duplicare premi o perdite, anche se Android interrompe il processo?

## 1. Decisioni e fonti

Base di progetto del 27 dicembre 2026, 150 pagine. La numerazione riguarda il dossier originale, distinto dal quaderno di revisione. Il dossier e le sue registrazioni rimangono separati da questo pacchetto.

| Riferimento | Decisione vigente | Applicazione proposta |
|---|---|---|
| Registro, pp. 5–8 | Precedenza alle scelte esplicite più recenti | Distinguere le nuove ipotesi dai requisiti confermati |
| Master Prompt 4.0, pp. 9–52 | Android offline, italiano, Arcimago, produttività quotidiana e RPG d’azione tattico 2D | Un solo archivio, una porzione di Aetherion e un incontro in due ondate |
| Economy Bible 1.0, pp. 53–78 | Parametri di riferimento provvisori | Verificare premi, fallimenti e recuperabilità con gli stessi ingressi |
| CDD consolidato, pp. 79–83 | Decisioni in tempo reale, azioni anticipate e sospensione | Pausa completa, passo logico di 60 aggiornamenti/s, disegno a 30 FPS |
| Audio 1.1, pp. 84–95 | Camera Arcana, pianoforte protagonista. In agenda ambienza o silenzio | Tenere separate le approvazioni delle tre tracce, la produzione definitiva e la prova sul telefono |
| Archivi, pp. 96–150 | Conservare la storia progettuale | I requisiti 3D e di combattimento esclusivamente a turni sono superati |

### Registro delle scelte da approvare

| ID | Quando | Decisione proposta | Verifica che può modificarla |
|---|---|---|---|
| D01 | Prima di scrivere codice | Autorizzare la Fase 1 con Kotlin, Compose e Room. Tenere il dominio separato | Risoluzione reale delle dipendenze, creazione offline e ripristino |
| D02 | Prima delle transazioni | Arrotondare per occorrenza, aggiornare la corruzione dopo ogni esito, stabilire la priorità ordinaria predefinita e convalidare gli storni | Quattro varianti cronologiche in [confronto-regole.csv](confronto-regole.csv), annullamento dopo una spesa e prova a saldo zero |
| D03 | Prima della scena 2D | Confrontare libGDX e SurfaceView sullo stesso percorso. Usare verticale per le schermate Android e orizzontale per l’arena | Contesto grafico, consumo, controlli con una mano, leggibilità e ripresa |
| D04 | Prima della produzione grafica | Validare scala, direzione, numero di varianti, tre segnali e palette funzionale del quaderno | Identificazione dei rischi in movimento ridotto, in scala di grigi e con ingrandimento |
| D05 | Prima della produzione audio | Dare un giudizio separato su Fiamma v2, Biblioteca v1 e Rituale v2 | Identità, brillantezza, fatica da ripetizione, spazio per gli avvisi |
| D06 | Dopo il primo incontro | Validare durata della Frattura, intervalli di difesa, costi, probabilità di perdita e traiettorie | Completamento senza magia equipaggiata, senza gufo e senza suoni |
| D07 | Prima dell’espansione | Stabilire requisiti minimi, prestazioni ammissibili e numero di contenuti | Rapporti del dispositivo fisico, criticità di accessibilità, carico artistico e recupero dei dati |

Il profilo grafico definitivo, la modalità a 60 FPS e i limiti tecnici richiedono misure. Le opzioni economiche e tattiche ulteriori restano separate. La produzione estesa e la distribuzione richiedono decisioni successive.

## 2. Sequenza di lavoro e criteri di uscita

Le stime indicano giornate persona di lavoro effettivo. Riguardano un piccolo gruppo con esperienza in Android e grafica 2D e disponibilità di un dispositivo di prova. Presuppongono una lingua, nessun servizio remoto, un solo set di personaggi e un giro di correzioni. Non includono produzione musicale, attese esterne, dispositivi da acquistare o pubblicazione. Le prime prove devono ridurre l’incertezza della stima.

| Ordine | Risultato da ottenere | Prova di uscita | Giornate |
|---|---|---|---:|
| 1A | Ambiente Android, moduli app e dominio, database, operazioni atomiche | Creare un’attività offline. Riaprire, completare e stornare due volte lo stesso comando, ottenendo un solo effetto netto | 8–12 |
| 1B | Oggi, checklist, progetti, abitudini, agenda, profilo, economia e impostazioni | Ricorrenze distinte. L’utente vede le conseguenze prima del vincolo. Navigazione accessibile e modalità essenziale | 14–22 |
| 1C | Avvisi, canali, sospensione e riconciliazione | Cambio d’ora, permessi negati, riavvio e completamento concorrente da notifica | 6–10 |
| 1D | Esportazione, ripristino, migrazioni e regressioni | Recupero dei dati personali anche separato, archivio integro dopo un’interruzione e nessun rendimento duplicato | 10–16 |
| 2A | Simulazione, confronto renderer, comandi, collisioni, due ondate e pausa | Stessa registrazione di ingressi, stessi esiti e avvisi leggibili nei due profili | 20–32 |
| 2B | Mappa, storia, banco, due ricette, inventario minimo, Nox e rischi | Dall’attività al rientro. Prove di morte, maledizione e perdita con possibilità di ripresa | 14–22 |
| 2C | Produzione del catalogo 2D ridotto | Silhouette, pose, fondali e segnali qualificati, verifiche di origine e uso | 17–30 |
| 2D | Accessibilità, prove prolungate, energia, interruzioni e correzioni | Rapporto reale con configurazione, misure e limiti. Nessuna espansione finché restano difetti di integrità | 14–22 |

La Fase 1 richiede indicativamente 38–60 giornate, la Fase 2 altre 65–106. Se si modifica la quantità di animazioni, la compatibilità Android o l’estensione della prova, occorre rivedere il conto. Le dipendenze impediscono di dividere semplicemente il totale per il numero di persone.

**Lavori successivi.** In Fase 3 espandere equipaggiamenti, magia, reazioni, forgia, alchimia, maledizioni, cura, resurrezione e dungeon dopo aver verificato interazioni e salvataggi. In Fase 4 aggiungere progressivamente campagna, regioni, missioni libere, Ordini, Torre, Serra, Mercato, Magia Proibita, eventi astronomici, Sala delle Reliquie e Giardino delle Anime. In Fase 5 completare Clessidra, diario, statistiche estese, mentore locale, traguardi, widget, accessibilità e audio approvato. In Fase 6 preparare firma, APK, AAB, sorgenti, distinta delle dipendenze e licenze, procedure di compilazione e report. Calendari esterni e assistenza AI online sono facoltativi e separati dall’uso offline.

## 3. Asset e criteri di produzione 2D

### Concept prodotti per la revisione

I quattro PNG della cartella concept sono stati generati per questa proposta con lo strumento di generazione immagini di OpenAI. Il [manifest](manifest-concept.csv) contiene dimensioni effettive, origine e impronta dei file. Sono studi statici destinati al confronto. Prima di distribuirli occorre controllare condizioni d’uso e attribuzioni, approvare l’identità visiva e produrre risorse separate. Nessuna esclusività o licenza di pubblicazione è attestata qui.

| Studio | Intenzione | Decisione da prendere |
|---|---|---|
| [Aetherion](concept/aetherion.png) | Cornice scura del chiostro, cristallo sospeso e torri illuminate | Quanto contrasto mantenere tra la città distante e i luoghi selezionabili |
| [Apprendista e Nox](concept/nox.png) | Profilo riconoscibile, punto luce sul fermaglio, piumaggio chiaro | Leggibilità del volto a 48 dp, separazione delle varianti e riduzione delle finiture |
| [Laboratorio](concept/laboratorio.png) | Rune, mortaio e ampolle con sagome diverse | Zone interattive con etichette equivalenti in elenco |
| [Cortile](concept/cortile.png) | Meridiana, pavimento aperto, anelli del Custode e ombre d’appoggio | Ricostruire sfondo privo di personaggi, piano di gioco e attori separati. Testare la prospettiva a tre quarti |

### Percorso proposto per un asset

1. Definire ID, funzione e dimensione minima. Per esempio, il Custode deve essere distinguibile dal Raschiatore per gli anelli e la linea dell’alabarda. Provare la sagoma in nero.
2. Approvare una posa guida. Testare a tre quarti con punto d’appoggio in basso al centro. La posizione del personaggio nel mondo segue il centro fra i piedi. Allineare il gufo alla proiezione dell’ombra, con quota solo visiva. Conservare il pivot anche dopo il ritaglio dei bordi.
3. Separare fondale, piano di gioco, attori, indicatori e primo piano. Effetti e HUD rispettano l’area di avviso. Il campo condiviso è 16∶9, l’estensione laterale del display 19,5∶9 è illustrata. Nessun avversario può colpire da una zona nascosta.
4. Per il mago prevedere riposo, cammino, attacco, lancio, parata, schivata, colpo ricevuto e sconfitta non letale. Per Nox prevedere riposo, volo, attacco, danno, protezione e stato critico. Il Raschiatore richiede preparazione, corsa, recupero, reazione e arresto. Per il Custode aggiungere le tre preparazioni, il sigillo, la Frattura, la transizione e la resa. L’impatto dipende dalla simulazione. Mantenere 6–10 pose per ciclo semplice a 8–12 immagini al secondo, da rivedere per gli attacchi.
5. Con 8 pose per movimento, le 64 immagini del protagonista da 192 × 192 px entrano in una pagina 2048² con margini di 2 px. Per il boss da 384 px, lo stesso margine consente 5 × 5 immagini a pagina. Calcolare prima le pagine necessarie, poi provare se conviene separare braccia, anelli e sigillo. Liberare gli atlanti precedenti al cambio scena. Una pagina RGBA da 2048² pesa 16 MiB in memoria prima delle copie.
6. Esportare sorgenti trasparenti in PNG e fondali in WebP o JPEG da confrontare. Nome suggerito per un fotogramma «act_custode_affondo_se_004_v01.png». Registrare variante, frame, pivot nel canvas originale, dimensioni, scena, atlante, licenza, impronta, revisore e stato. Verificare filtri, trasparenze, bordi e movimento sul telefono.
7. Collaudare a 960 × 540 e 1280 × 720 interni, su schermo lungo, con movimento ridotto e in scala di grigi. Verificare che un cambio d’abito non sposti il punto di collisione e che i cerchi sul pavimento corrispondano alle aree di attacco. Lo sfondo della schermata Oggi resta statico.

### Tipografia e interfaccia

Le tavole usano Noto Sans e Noto Serif. I font originali sono inclusi con [licenza e attribuzioni](font/LICENZA-NOTO.txt) della distribuzione fonts-noto-core. Cornici, segno grafico e icone sono disegni vettoriali della documentazione. Prima di scegliere la tipografia definitiva confrontare leggibilità, accenti italiani e numeri su dispositivo.

- Testo operativo 16 sp, dettagli 14 sp, narrazione 18 sp, titoli 28 sp. Test al 100%, 150% e 200%. Interlinea di riferimento 1,4–1,5. Icone da 24 dp con bersagli da 48 dp, margine pagina 16 dp, passo 4 dp. Raggio 12 dp e bordo 1 dp. Aumentare l’altezza prima di troncare un titolo.
- La scheda comunica stato e azione successiva. Nella vista mese, data selezionata e giorno corrente hanno contorni diversi. La vista elenco offre le stesse azioni. Il menu preserva focus e posizione. Nei dialoghi di perdita si leggono quantità, causa e possibilità di protezione prima della conferma.
- Un avviso usa triangolo, nome e rimedio. Il focus usa un bordo da 2 dp. Una barra contiene anche valore corrente e limite. Tocco ripetuto in salvataggio senza nuova operazione. Transizione proposta di 120–180 ms, sostituita da cambio immediato con movimento ridotto.
- Per i contrasti del quaderno si è calcolata la luminanza relativa sRGB sui campioni pieni. Su blu arcano l’oro raggiunge 5,84∶1, la pergamena 10,16∶1 e il viola 2,42∶1. Il viola originale è decorativo. Le informazioni richiedono testo chiaro, simbolo e forma. Verificare contrasto effettivo sulle immagini dopo ogni variazione della superficie.

## 4. Catalogo audio per la revisione

La linea di riferimento è Camera Arcana con pianoforte, viola, violoncello e celesta. Il flauto resta complementare. Tenere spazio tra le frasi e consentire al pianoforte di tacere durante i segnali tattici. Nessuna musica o fanfara negli strumenti di produttività. Nessuna nuova musica o effetto è stato prodotto. Le [misure delle cinque copie di ascolto](misure-demo.csv) provengono dai file del dossier. Le valutazioni artistiche riportate appartengono al dossier.

| ID in progetto | Scena | Forma da produrre dopo approvazione |
|---|---|---|
| MUS-001 | La Fiamma Interiore, menu e prologo | 60–90 s, tema luminoso, pianoforte cantabile. Valutare v2 separatamente |
| MUS-002 | La Biblioteca delle Ombre, Accademia | 60–90 s, pause naturali, colore di v1. Confermare la vicinanza alla resa finale |
| MUS-003 | Il Rituale dell’Oblio, scontro e Custode | 60–90 s, alternanza piano e archi, percussioni sporadiche. Valutare v2 separatamente |
| AMB-001 | Biblioteca | 45–60 s di pioggia e fruscio irregolare. Silenzio sempre disponibile |
| AMB-002 | Torre, se il budget lo consente | 45–60 s di camino e legno. Rinviare l’ambiente della Serra |

### Inventario di effetti

Gli ID corrispondono alla Audio Bible 1.1, pp. 89–91. P1 è la priorità tattica, P2 quella funzionale, P3 quella decorativa. Nella prima prova senza approvazione sonora si conservano soltanto i segnali visivi.

| Priorità | ID | Evento e suono | Segnale equivalente |
|---|---|---|---|
| P1 | 08 | Attacco annunciato, sfregamento breve | Corsia, varco o disco e nome dell’azione |
| P1 | 07 | Parata o schivata, attrito e soffio | Scudo o freccia con esito dopo la conferma |
| P1 | 09 | Frattura, cristallo che si apre | Sigillo spezzato e durata residua |
| P2 | 05, 06 | Lancio e impatto, impulso e risposta del materiale | Traiettoria, contatto, debolezza riconosciuta |
| P2 | 10 | Alchimia, vetro e bolle | Ampolla e nuovo saldo |
| P2 | 11 | Maledizione, legno che si torce una sola volta | Scheda di origine, durata e rimedio |
| P2 | 12 | Famiglio, breve richiamo | Stato di Nox e indicatore del comando |
| P2 | 13 | Risorsa pronta, impulso leggero al cambio di soglia | Comando abilitato e costo |
| P2 | 14, 15 | Vittoria o fase, accento unico. Sconfitta con coda smorzata | Cambio di fase o rendiconto unico |
| P2 | 03 | Livello, sigillo che si apre nell’area RPG | Livello e nuove capacità |
| P2 | 01 | Completamento, fruscio non musicale | Conferma visiva. In agenda l’effetto resta escluso salvo scelta separata |
| P3 | 02, 04 | Bottino e rune, cristallo o penna | Quantità e stato della runa. Nessun suono di gioco in agenda |

### Integrazione e collaudo futuri

Prevedere cinque controlli separati per master, musica, ambiente, effetti e interfaccia. Un flusso musicale e uno ambientale locali. Consentire due flussi musicali soltanto durante una dissolvenza di 0,6–1,5 s. Limitare a 4–8 effetti simultanei e riservare due posti ai P1. Aggregare effetti uguali a distanza di 80–150 ms senza sopprimere avvisi distinti. Dare precedenza ai P1 attenuando la sola musica di 4–6 dB. Sospensione Astrale con attenuazione in 150–250 ms, senza deformare l’audio.

Per le copie di distribuzione provare Ogg Vorbis, 96–128 kbps stereo per la musica, 48–64 kbps mono per gli ambienti, PCM mono per effetti brevi se la latenza lo richiede. Conservare i master fuori dall’APK. Per ogni versione servono ID, scena, data, origine, uso consentito, stato di approvazione, formato, canali, durata, frequenza, livelli, priorità, bus, varianti, inizio e fine del ciclo in campioni e battute, coda e impronta. Registrare composizione e diritti prima della distribuzione.

Dopo il consenso, confrontare su altoparlante, cuffie e mono. Verificare dieci ripetizioni, dieci passaggi di scena e otto effetti contemporanei. Annotare click, punti di stacco, latenza e affaticamento. Provare perdita del focus, chiamata, collegamento delle cuffie, modalità silenziosa e rientro dall’arena. Se resta una sola coda musicale in agenda, correggere la transizione. In background arrestare musica e ambiente, mantenendo separati gli avvisi Android.

## 5. Registro delle modifiche e stato delle verifiche

**Edizione 01** · Prima stesura a partire dal dossier consolidato. Aggiunti la storia della pagina, la prova a due ondate, la specifica delle transazioni, il confronto numerico dei regolamenti, quattro studi pittorici, schermate illustrative, schema delle dipendenze e piano di collaudo. Il repository di riferimento non conteneva file o commit alla prima lettura.

| Verifica | Esito dell’edizione 01 |
|---|---|
| Modello aggregato, tre profili | 1.095 righe confrontate con un secondo calcolo indipendente dei saldi, dei livelli, della salute e degli eventi. Coincidono |
| Quattro varianti del profilo Equilibrato | 1.460 righe. Al giorno 90 i quattro saldi XP sono 9.116, 9.029, 9.057 e 10.166 |
| Allegati audio | Cinque MP3 decodificati. Analisi EBU R128 su ciascuno, riportata in CSV con impronte SHA-256. Nessuna valutazione artistica aggiunta |
| Ambiente di lavoro | Controllati strumenti disponibili, metadati Maven e parti del backend libGDX. Dettagli nel progetto tecnico |
| App, notifiche, salvataggi, grafica in movimento, prestazioni sul Galaxy A54 | Prove future. Nessuna build Android generata |

La colonna sonora, l’uso finale delle illustrazioni e la pubblicazione su GitHub sono decisioni distinte. Prima di una pubblicazione controllare le condizioni di distribuzione dei singoli materiali.
