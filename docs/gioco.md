# ARCANUM · La pagina mancante

**Game Design Document e guida al mondo** · Fase 0 · Proposta per la prima esperienza ad Aetherion

> Dalla finestra della biblioteca si vede il quadrante del cortile. La lancetta più lunga avanza di una tacca. Su tutti i libri aperti scompare la stessa parola. Livia passa il dito sul frontespizio del registro degli apprendisti.
>
> «Qui c'era il mio nome. Posso vivere senza vederlo scritto. Il guaio è che il Custode ha già dimenticato chi deve lasciar passare.»

L'apprendista riaccende una riga di quel registro con un'azione reale. Può chiudere il libro e tornare ai suoi impegni, oppure usare ciò che ha guadagnato per prepararsi ad attraversare il cortile. La prima avventura deve dimostrare entrambe le possibilità.

### Come leggere il progetto

- **Confermato nel dossier**. Android, italiano, giocatore singolo offline, produttività con progressione, mondo illustrato in 2D, azione in tempo reale con decisione tattica, difficoltà iniziale Arcimago. Il protagonista sopravvive. Le perdite virtuali e la morte del famiglio hanno conseguenze persistenti. La storia può finire e l'agenda resta utilizzabile.
- **Riferimento provvisorio**. Costi, probabilità, curve ed effetti numerici derivano dal Master 4.0, dall'Economy Bible 1.0 e dal Combat Design consolidato. Per i calcoli e le divergenze si veda [l'analisi economica](economia.md). Per le garanzie di salvataggio e le verifiche Android si veda [il progetto tecnico](tecnica.md).
- **Proposta da provare**. Le scene, i dialoghi, le regole mancanti, i personaggi aggiuntivi, gli ingredienti e i valori specifici dell'incontro nelle sezioni seguenti servono a rendere la prova riproducibile. Nessuna scena o funzione descritta qui è già implementata.

Riferimenti di lettura nel dossier consolidato del 27 dicembre 2026, pp. 5–8, 9–12 e 48–51. I numeri di pagina nelle sezioni seguenti si riferiscono allo stesso volume.

## 1. Una giornata, due ritmi

**Obiettivo di prodotto**. Chi ha pochi secondi deve poter organizzare la giornata con un titolo e un tocco di conferma. Chi si ferma per giocare deve riconoscere il risultato di una scelta reale nella prossima decisione tattica. La difficoltà misura il rischio scelto nel gioco. L'app evita giudizi sulla persona, richieste di prove e messaggi colpevolizzanti.

### Primo ingresso

1. **Apri Oggi** è sempre disponibile. Chi salta il prologo ritrova il tutorial dal Regno. Le impostazioni possono essere completate in un secondo momento, senza account, connessione o permessi obbligatori.
2. **Crea il profilo**. Nome, varianti di capelli e mantello su una stessa silhouette, orientamento magico, aree della vita. La scelta iniziale suggerisce rune, senza bloccare altre scuole. Nox è il nome suggerito per il solo gufo astrale della prova. Si possono cambiare nome e dettaglio del piumaggio, oppure rinviare la scelta del compagno. Le specie aggiuntive richiedono animazioni e prove dedicate.
3. **Scegli il rischio**. Arcimago è preselezionato. Prima del primo impegno vincolante la scheda mostra perdita prevista, scadenza, grazia e protezioni. I cambi di difficoltà valgono per il futuro. L'assistenza ai comandi è indipendente da Adepto, Magister, Arcimago, Hardcore o da un futuro profilo personalizzato.
4. **Crea una prima attività**. Il solo titolo basta. La data e il vincolo sono scelte distinte. Si richiede il permesso per le notifiche nel momento in cui l'utente imposta un avviso. Se lo nega, l'agenda conserva la scadenza e indica la disponibilità effettiva degli avvisi.
5. **Scopri il Regno**. Dopo il primo completamento appare un invito discreto e rinviabile. Livia parla di una riga riapparsa, senza leggere titoli, note, allegati o contenuto del diario. La campagna non crea impegni reali a insaputa dell'utente.

### Cinque destinazioni

| Destinazione | Primo gesto utile | Informazione che deve sopravvivere al ritorno |
|---|---|---|
| Oggi | Aggiungere, spuntare, rinviare o annullare | Prossimo evento, avvisi, avanzamento dell'attività, riepilogo della variazione e accesso allo storico |
| Agenda | Cambiare giorno, prenotare un intervallo o spostare un'occorrenza | Data, vista, fuso, attività senza orario, carico giornaliero e conflitti |
| Personaggio | Aprire statistiche, inventario o famiglio | Valori correnti, massimo storico, condizioni, cause degli effetti e azioni di recupero |
| Magia | Scegliere Forgia degli Incantesimi, ricettario o laboratorio | Bozza, componenti posseduti, costo di creazione, costo d'uso e motivo di ogni indisponibilità |
| Regno | Selezionare una località o riprendere la spedizione | Ultimo luogo sicuro, stato della storia, esplorazione, rischio e scontro eventualmente in pausa |

La creazione rapida resta raggiungibile dalle schermate operative. Il menu del profilo offre scorciatoie a inventario, famiglio, statistiche, diario, traguardi, impostazioni e notifiche. **Oggi immersivo** include ritratto, livello, XP, risorse, corruzione e salute del famiglio. **Oggi essenziale** mette in primo piano la lista e lascia i dettagli di gioco a richiesta. Entrambi usano gli stessi dati. Agenda e concentrazione offrono silenzio o ambienza non musicale facoltativa. Nessuna fanfara accompagna il completamento.

### Dove finisce un impegno reale

| Caso | Comportamento proposto | Conseguenza |
|---|---|---|
| Attività libera senza scadenza | Da iniziare → In corso → Completata. Si può completare anche direttamente | Un solo accredito. Nessuna penalità per l'attesa |
| Attività facoltativa scaduta | Rimane visibile come in ritardo. Si può riprogrammare, completare o archiviare | Nessun malus |
| Vincolo esplicito | Riepilogo prima della conferma. La grazia include l'ultimo istante indicato. A parità di orario prevale l'azione confermata | Un solo insuccesso per occorrenza se il termine trascorre senza completamento, sospensione valida o proroga |
| Rinvio | L'utente sceglie occorrenza, successive o intera serie e vede le eccezioni coinvolte | Il rinvio valido conserva l'identità. Cambiare data non cancella una conseguenza già maturata |
| Sospensione per impedimento | Singola attività, abitudine, categoria o tutte le penalità temporali per un intervallo | Nessun premio per lavoro non svolto. Le occorrenze coperte sono neutre per la serie. Restano le conseguenze belliche già registrate |
| Fallita → svolta in ritardo | Lo storico distingue la scadenza mancata dall'effettiva esecuzione. Si può segnalare un errore temporale | La semplice annotazione tardiva non paga di nuovo. Una correzione motivata ricalcola il saldo con una compensazione visibile |
| Completamento errato | «Annulla» riapre la stessa occorrenza e mostra quali movimenti devono essere compensati | Si conserva la traccia dell'operazione originaria. Una spesa dipendente già avvenuta richiede la regola di compensazione del progetto economico |
| Archiviazione, eliminazione o copia | Archivio consultabile, eliminazione esplicita con riepilogo, copia della struttura senza esiti | Nessun duplicato di premi, serie, sospensioni o eccezioni già liquidate |

**Grimorio delle missioni**. La scheda estesa raccoglie descrizione, note, tag, categoria, priorità, grado, date, durate, avvisi multipli, frequenza, statistiche, grazia, anteprima dei saldi, allegati locali e storico. Una voce di checklist misura l'avanzamento. Se le sottoattività hanno un premio, va esplicitata la quota del totale per evitare il doppio conteggio al completamento del progetto. Ricerca, filtri, ordinamento e selezione multipla includono un riepilogo prima delle modifiche di serie.

**Rituali e agenda**. «Leggere 20 pagine il martedì e il sabato» può ricevere due registrazioni da 8 e 12 pagine nello stesso giorno. La prima mostra 8/20. La seconda chiude l'occorrenza e accredita una volta. Una terza registrazione aggiorna il totale. Il calendario distingue serie consecutive e cumulative, pause ed eccezioni. Per obiettivi settimanali, mensili o personalizzati conta la finestra scelta. L'agenda usa viste giorno, settimana, mese e cronologia, eventi di più giorni e blocchi di tempo. Collegare un appuntamento a un'attività evita di ricompensare due volte lo stesso lavoro.

**Promemoria**. «Più tardi» sposta l'avviso, «Riprogramma» modifica l'impegno. «Completata» dalla notifica segue le stesse verifiche della spunta in app. Canali, riepiloghi mattutini e serali, fasce di silenzio e avvisi narrativi sono configurabili. L'app segnala se Android consente solo una consegna approssimativa. Una notifica mancata non costituisce prova di mancato svolgimento.

**Clessidra Arcana e diario**. Le sessioni libere o a intervalli prevedono pause brevi e lunghe, ripristino e tempo effettivo. Il timer può essere collegato all'attività. Nella prova il premio si ottiene solo completando l'attività, senza generare XP a ogni riavvio del timer. Diario, ricerca, esportazione e protezione locale facoltativa restano distinti dai registri economici. Le analisi separano tempo e abitudini reali da livelli e risorse virtuali. Il mentore locale propone interventi motivati, per esempio suddividere un carico eccessivo, e non legge il diario per applicare penalità.

Fonti · §§ 8–15, 48–52, 60–65, pp. 12–16, 33–35, 38–40. Per l'audio prevalgono le pp. 5–7 e il volume IV.

## 2. La pagina mancante, dall'agenda al cortile

**Premessa del mondo**. L'Aether nasce dalla conoscenza, dalla volontà e dalle azioni degli abitanti. Oblivion ha spezzato il Cristallo Originario. L'Accademia di Aetherion accoglie il protagonista, capace di trasformare le azioni della vita reale in energia magica. La ricerca dei frammenti conduce al confronto con Oblivion e al rango di Arcimago.

**Idea di regia**. Il primo sintomo locale è un indice di biblioteca che perde un nome alla volta. Il Custode protegge ancora l'accesso al deposito del Cristallo. Ora che i nomi spariscono, respinge chiunque. Il giocatore deve spezzare il sigillo evocato dal Custode e restituire un nome al registro. L'obiettivo del combattimento spiega il funzionamento della Frattura.

| Momento | Interazione | Cosa cambia nel salvataggio |
|---|---|---|
| 1 · Sala degli Indici | Livia mostra una riga vuota. Si può selezionare «Conosco già il percorso» | Il prologo risulta visto o saltato. La mappa resta consultabile |
| 2 · Oggi | Completare un'azione personale a scelta, in questo esempio «Leggere un capitolo» | Accredito, progressione della statistica e prima fornitura giornaliera. La condizione di storia riconosce anche un primo completamento già avvenuto |
| 3 · Laboratorio | Dal banco runico si assembla, nomina e prepara una magia. Dal calderone si sceglie tra cura e mana | Ogni creazione consuma una sola volta le risorse indicate. Le bozze sono gratuite |
| 4 · Mappa di Aetherion | Ingrandire e spostare la mappa oppure aprire l'elenco dei tre luoghi. Selezionare Cortile del Quadrante | Compare la scheda del rischio. L'accesso richiede il primo completamento valido. Eventuali rinvii riportano al punto di partenza |
| 5 · Cortile | Scegliere carico e partecipazione del gufo, leggere i rischi e confermare. Affrontare il Raschiatore, poi il Custode d'Ossidiana | Un solo scontro a due ondate. L'intervallo consente di riprendere fiato senza ripristinare consumi o assegnare premi |
| 6 · Esito | Vittoria, ritirata volontaria o sconfitta | Unico rendiconto. Gli insuccessi lasciano accessibili l'agenda e la preparazione. La vittoria rende leggibile la Pagina del Primo Nome |
| 7 · Sala degli Indici | Scegliere come conservare la pagina oppure rimandare la decisione | Una scelta persistente e una voce di archivio. Il nuovo testo si può rileggere. «Torna a Oggi» non genera un compito |

Le tre destinazioni hanno un nome, uno stato testuale e un motivo per ogni blocco. Il Regno ricorda il percorso sulla mappa. La sala è un fondale narrativo, il laboratorio una scena operativa. Solo il cortile richiede movimento libero a tre quarti. L'obiettivo di prova è completare il tratto di gioco in una breve sessione, interrompibile in ogni passaggio.

### Il primo bilancio dell'apprendista

Profilo di livello 1, statistiche a 10, nessuna maledizione, nessuna XP nei sette giorni precedenti, difficoltà Arcimago. La lettura è di grado III, priorità **Bassa** (×1,00), senza serie, con corruzione zero. L'esempio assume due pozioni curative iniziali e nessuna spesa diversa da quelle indicate.

| Operazione | XP correnti | Oro | Essenza | Mana | Altra conseguenza |
|---|---:|---:|---:|---:|---|
| Ingresso | 0 | 100 | 20 | 100/100 | Nox ha 100 HP e 0 XP |
| Completamento | 40 | 112 | 24 | 100/100 | Sapienza 10, avanzamento 4/20. Nox ottiene 8 XP aggiuntive. Una fornitura |
| Creazione di Filo di brace | 40 | 24 | 10 | 100/100 | La magia ora compare nel Grimorio |
| Preparazione della pozione di mana | 40 | 8 | 10 | 100/100 | Una nuova ampolla. Restano una goccia e una foglia |
| Primo lancio | 40 | 8 | 10 | 74/100 | Consumo anche di 40 Risonanza |
| Uso della pozione di mana | 40 | 8 | 10 | 100/100 | Si recuperano 26 MP dei 30 possibili |
| Vittoria senza altri lanci | 52 | 83 | 25 | 100/100 | Pagina del Primo Nome, una sola volta |

La proposta assegna 2 MP per punto crescita base. A serbatoio pieno gli 8 MP della lettura non si accumulano. Ripetendo il caso con 74 MP iniziali si arriva a 82. I 4 punti crescita avanzano un contatore, senza portare Sapienza a 14. A parità di livello il boss offre nominalmente 100 XP, 75 oro e 15 essenza. Il margine bellico è 30% di 40, cioè 12 XP. Il comune funge da prima ondata, senza un secondo bottino. La pagina è un premio narrativo distinto e non assegna XP supplementari.

Fonti · §§ 4–7, 17–19, 28, 85, pp. 10–12, 17–19, 25, 48, 54–59, 67, 82–83. Fornitura, conversione di mana, ricette ed esito unico a due ondate sono proposte di prova.

## 3. Magia e alchimia

La Forgia degli Incantesimi compone gli effetti. Il laboratorio prepara consumabili. La Forgia Arcana, dedicata a riparazioni ed equipaggiamenti, ha una funzione separata. Il primo allestimento riunisce banco runico e calderone sul medesimo fondale.

### Comporre un incantesimo

Si selezionano elemento, forma, modificatore e catalizzatore. Nella prova il catalizzatore è l'essenza già inclusa nel prezzo di creazione. Il banco evidenzia rune mancanti, incompatibilità, potenza disponibile, saldi prima e dopo, costo per lancio e comportamento previsto. Confermando, la magia entra nel Grimorio con un nome scelto dall'utente. Il tutorial usa la stessa procedura. Si può rinominare senza ricreare l'incantesimo.

| Esempio | Combinazione | Potenza Q su 28 | Oro / essenza | MP / Risonanza | Scelta tattica |
|---|---|---:|---:|---:|---|
| Filo di brace | Fuoco 4 + Dardo 8 + Potenza 10 | 22 | 88 / 14 | 26 / 40 | Tiro diretto per la prima fase |
| Sfera d'inverno | Ghiaccio 5 + Sfera 12 + Efficienza 6 | 23 | 92 / 14 | 22 / 41 | Proiettile più largo per la seconda fase |
| Luna di vetro | Ghiaccio 5 + Sfera 12 + Potenza 10 | 27 | 108 / 17 | 30 / 46 | Supera l'oro iniziale. La lettura ne rende possibile la creazione |

I tre esempi sono **alternative**. Con le risorse di una sola lettura si può preparare una di queste formule. Il primo catalogo propone due elementi, due forme e due modificatori, quindi otto combinazioni da verificare. Per esempio, con Creatività 5 il budget scende a 24 e Luna di vetro resta visibile ma inutilizzabile. Nessun costo scatta aprendo l'anteprima. Una modifica strutturale richiede una nuova validazione. Rimborsi di scomposizione, potenziamenti, compatibilità ulteriori e nuovi catalizzatori attendono una regola economica dedicata.

La **Magia della Conoscenza** rivela proprietà, la **Volontà** sostiene le difese, la **Vita** cura, l'**Immaginazione** trasforma le forme, l'**Equilibrio** purifica e il **Coraggio** favorisce interruzioni. Queste specializzazioni proposte orientano i futuri alberi di sblocco. La Magia Proibita attraversa le scuole. Prima di ogni uso ad alto rischio occorrerà indicare cosa si perde, probabilità e protezioni, inclusi i rischi per il compagno. Resta fuori dalla prova iniziale.

### Due ricette, una scelta di spesa

La prima attività reale completata nel giorno assegna, come proposta, due gocce di rugiada, una foglia di salvia stellata e un fiore di vetroluna. La fornitura è una sola per profilo e giornata contabile. Questi ingredienti comuni hanno così una fonte garantita, indipendente dalle estrazioni casuali.

| Ricetta | Ingredienti e oro | Effetto proposto | Cosa mostra il comando |
|---|---|---|---|
| Pozione curativa minore | 1 goccia + 1 foglia + 10 oro | +25 HP al mago o, previa selezione esplicita, al gufo vivo | Bersaglio e salute dopo l'uso |
| Pozione di mana | 1 goccia + 1 fiore + 16 oro | +30 MP fino al massimo | Mana effettivo recuperato, per esempio +26 da 74/100 |

Dopo Filo di brace restano 24 oro. Le due ricette insieme ne richiedono 26. L'utente può investire in una sola ampolla o conservare il denaro. A salute o mana già al massimo l'uso è disabilitato con spiegazione. Le combinazioni prive di ricetta conservano gli ingredienti. All'accettazione si scalano quantità e oro e si aggiunge la pozione in un'unica operazione. Si può saltare l'animazione. Scoperte rischiose, fallimenti alchemici, Serra e produzione avanzata arrivano dopo questa prova.

Fonti · §§ 20–24, 40–42, pp. 19–22, 30–31, 59–62, 81.

## 4. Cortile del Quadrante

Si entra da sud. Al centro, il disegno di una meridiana divide il pavimento. Le arcate sul fondo e le colonne ai bordi suggeriscono profondità. Nessuna colonna copre il personaggio. Il giocatore deve poter percorrere l'intero anello esterno senza incontrare un ostacolo invisibile. L'ombra sotto i piedi indica la posizione utile ai colpi. La parte alta dell'alabarda e le ali del gufo non allargano arbitrariamente le zone colpibili.

### Regole della prova

- **Tempo**. Si propone una simulazione di 60 aggiornamenti al secondo con disegno a 30 FPS. Le finestre sono espresse in tempo simulato. La Sospensione Astrale congela completamente il combattimento, compresi attacchi, proiettili, danni periodici, rigenerazione e recuperi. La variante al 5% richiederebbe una regola aggiuntiva per evitare vantaggi durante la selezione. Per la prova si preferisce lo stesso arresto completo per tutti.
- **Comandi**. Movimento, attacco, parata, schivata, aggancio e Grimorio. Nell'assetto assistito si possono invertire i lati, agganciare il bersaglio, sostituire il trascinamento con passi direzionali, leggere l'attacco in pausa e scegliere una risposta prima della ripresa. L'alternativa testuale annuncia, per esempio, «Affondo verso sud. Spazio libero a est e a ovest». I tempi e le perdite economiche restano gli stessi.
- **Ordine**. In pausa si seleziona una sola azione o si annulla. Alla ripresa si ricontrollano bersaglio, risorse, stato e disponibilità. Il costo diventa effettivo all'avvio dell'azione valida. Un lancio già partito che manca il bersaglio resta pagato. Uno rifiutato prima della partenza conserva le risorse. Se l'app viene coperta, al ritorno lo scontro resta fermo finché l'utente sceglie «Riprendi».
- **Vigore**. Si parte con 100. Parata 10, schivata 20, eventuale scatto 15. Il recupero proposto è 12/s dopo un intervallo senza spese. La camminata e il colpo base rimangono disponibili a zero. La schivata sposta fuori dalla traiettoria. Nella prova non è necessario affidarsi a fotogrammi invisibili di invulnerabilità.
- **Risonanza**. Da 0 a 100 nello scontro. Un colpo a segno dà 9, una parata efficace 8 o perfetta 15, una schivata riuscita 5, un'interruzione 12. Una singola azione genera il premio più alto applicabile una volta sola. La crescita attiva candidata di 2,5/s vale esclusivamente durante un pericolo effettivo. Una parata perfetta e tre colpi garantiscono almeno 42, sufficienti a lanciare Filo di brace. Una parata normale e quattro colpi ne danno 44.
- **Leggibilità**. Ogni attacco attraversa preparazione, blocco della direzione, esecuzione e recupero. Il segnale delimita l'area prima dell'impatto. Una volta fissato il bersaglio, la traiettoria è stabile. Si può evitare ogni attacco a piedi se ci si muove dal primo segnale. Audio, colore e vibrazione sono rinforzi. Profilo Eco, silenzio e movimento ridotto conservano contorni, simboli e voce testuale del pericolo.

### Prima ondata · Raschiatore

Un piccolo costrutto da biblioteca raccoglieva le sbavature d'inchiostro. Ha cominciato a raccogliere anche le lettere. La lama piatta da raschietto, visibile di profilo, distingue la sua direzione di carica. Entra da nord e si arresta a distanza. Sul pavimento compare una corsia bordata, larga quanto il colpo. Quando i due bordi si uniscono, scatta lungo la traccia e si ferma prima del muro.

Il primo segnale sospende facoltativamente la prova per spiegare parata e uscita laterale. Una difesa riuscita apre il suggerimento sul Vigore. Il recupero lungo del costrutto permette di provare l'attacco base. La sua sconfitta fa rotolare l'ultima lettera al centro del quadrante. Si chiude la prima ondata. HP, MP, consumi, Vigore e Risonanza passano alla seconda. Se il mago cade prima di questo punto, si applica il rischio da nemico comune.

### Seconda ondata · Custode d'Ossidiana

Il Custode indossa un'armatura d'ossidiana. Gli anelli della sfera armillare che gli fa da testa indicano quale sigillo sta evocando. L'alabarda funziona come una lancetta. Le sue incisioni ripetono i segni del pavimento. Il bestiario conserva attacchi già osservati e debolezze scoperte. Nella modalità guidata mostra la risposta suggerita fin dal primo incontro.

| Fase e soglia indicativa | Segnale leggibile | Azione e risposta | Punto debole proposto |
|---|---|---|---|
| I · Il guardiano, sopra due terzi degli HP | Alabarda orizzontale, due bordi paralleli e freccia verso il bersaglio | Affondo rettilineo. Passo laterale o parata frontale. Dopo il colpo la punta resta incastrata | Fuoco ×1,50 sul sigillo esposto. Ghiaccio neutro |
| II · Il copista, fra uno e due terzi | Un anello si allarga sul pavimento. Un settore aperto ha il simbolo di una porta | Spazzata ad arco. Camminare verso l'apertura o uscire dall'anello. L'arma ricade per alcuni istanti | Ghiaccio ×1,50. Fuoco neutro. Una parata precisa sull'affondo successivo incide il sigillo |
| III · Il nome perduto, ultimo terzo | Tre tacche convergono su una runa centrale. Un disco tratteggiato fissa l'ultima posizione dell'apprendista | Interrompere il rituale colpendo la runa o uscire dal disco. Dopo ogni rituale ricompare l'affondo | Entrambi gli elementi neutri. L'interruzione apre la via alla Frattura |

Ogni cambio di fase annulla i pericoli precedenti, mostra il nuovo simbolo e concede una ripresa senza danno inevitabile. Il primo colpo successivo richiede una preparazione completa. Le soglie si attraversano una volta sola. Un colpo conclusivo risolve l'esito prima di avviare altre transizioni. Nessun bottino intermedio.

**Ipotesi di messa a punto da sottoporre a prova**. Raschiatore con 60 HP e resistenza magica 10, Custode con 360 HP e resistenza magica 25. I due terzi del Custode corrispondono a 240 HP, l'ultimo terzo a 120. Primo riferimento per gli annunci di affondo, spazzata e rituale rispettivamente 1,2 s, 1,8 s e 2 s. A 60 aggiornamenti/s sono 72, 108 e 120 passi. Le traiettorie e le distanze dovranno garantire una via di uscita anche dai bordi. Se l'area proposta la impedisce, si restringe l'area o si prolunga l'annuncio.

**Frattura Runica**. Proposta per la prima prova del boss con tre segmenti di Integrità. Un colpo su debolezza, una parata perfetta o un'interruzione ne rimuove uno, al massimo uno per azione. Per chi parte senza mana, anche il colpo base sul sigillo esposto dopo un attacco evitato rimuove un segmento una volta per apertura. A zero si interrompe l'azione del Custode e si apre per 4 s la vulnerabilità ×1,50. L'azione che apre la finestra non beneficia del bonus. Il Custode recupera poi i tre segmenti e resta immune a nuove interruzioni fino alla fine della sua prossima sequenza annunciata. Attraversare una soglia di fase durante la Frattura rinvia la transizione alla sua conclusione, salvo vittoria.

**Un colpo verificabile**. Per Filo di brace si propone danno base 28. Con potenza magica 20, resistenza magica 25 e senza critico, il danno neutro è (28 + 0,6 × 20) × 100/125 = 32. Diventa 48 sulla debolezza al fuoco e 72 se la Frattura è già attiva. Con critico, il prodotto 1,50 × 1,50 × 1,75 supera il tetto 3,50. Il danno si ferma a 112. Si applica una sola difesa per colpo. L'eventuale immunità elementale prevale sul danno minimo. Un bersaglio colpito con precisione visiva non subisce un secondo tiro casuale per decidere se è stato raggiunto.

La versione successiva potrà introdurre stati temporanei, compatibilità, reazioni elementali, Convergenza con il famiglio e Apoteosi. Le loro durate e condizioni di accumulo restano aperte. Le maledizioni persistenti hanno un proprio orologio. Le risorse tattiche temporanee scompaiono all'esito della spedizione.

### Uscire dallo scontro

| Esito | Stato risultante |
|---|---|
| Vittoria | Si salvano il bottino ammesso, la prima vittoria, lo stato della pagina e le risorse rimaste. Ripetere lo scontro è una missione libera. Si può ottenere soltanto il premio ordinario ancora ammesso |
| Ritirata | La conferma riepiloga consumi, ferite e rinuncia al bottino. Proposta senza penalità aggiuntiva. Nessun avanzamento della storia e nessun ripristino delle risorse spese |
| Sconfitta | Il protagonista torna alla Sala degli Indici. Si conserva lo storico, si applica una sola penalità per l'ondata raggiunta e si mostra il recupero disponibile. Il mago può ripartire dopo la convalescenza |
| Interruzione di sistema | Il gioco attende la ripresa. Chiudere l'app non equivale a ritirarsi. Il salvataggio conserva fase, azioni già impegnate, posizioni, pericoli, tempi residui e consumi. Nessun nuovo tiro di perdita al riavvio |

Fonti · §§ 25–29, 62–63, pp. 23–26, 39, 79–83. Geometria dell'incontro, tempi, statistiche dei nemici e gestione delle transizioni sono proposte da verificare. Rimangono da fissare danni fisici, velocità, parata perfetta, recuperi ed eventuali invulnerabilità. Per ogni attacco, la prova assistita senza audio deve poter raggiungere la zona sicura prima dell'impatto.

## 5. Perdere e ricominciare

### Prima del rischio

Prima della partenza si vedono le due fasce di rischio, gli oggetti vulnerabili, condizioni del gufo descritte in parole semplici e l'eventuale protezione. **Arcimago contro un boss** comporta, in caso di sconfitta, −15% oro, −3% XP con limite al costo del prossimo livello, +10 corruzione e −30 durabilità. La prima ondata usa −5% oro, −1% XP, +3 corruzione e −10 durabilità. Se il Custode sconfigge il mago si applica soltanto la riga del boss.

«In caso di sconfitta, la bacchetta integra rischia di andare perduta nell'8% dei casi. Con la protezione il rischio scende al 2,4%.» Il caso usa corruzione zero e durabilità 100 prima del colpo. Il sorteggio riguarda al massimo un oggetto vulnerabile. Un oggetto integro prima dello scontro che sopravvive alla perdita di 30 durabilità rimane a 70. Se il suo valore è 120 oro, ripararlo costa 15 oro. A durabilità zero è inutilizzabile ma riparabile. Un oggetto distrutto esce dalla dotazione e rimane nello storico.

### Dal primo malus alla redenzione

**Caso separato dalla lettura**. Un impegno di grado III dichiarato vincolante scade senza esito. Alla fine della grazia, in Arcimago e senza protezioni, il modello sottrae 32 XP, 10 oro e 3 punti crescita dalla statistica associata, aggiungendo 5 punti di corruzione. Da 15 si passa a 20. Si propone di usare questo ingresso in Contaminazione per mostrare la prima maledizione, **Chronos I**. La scheda ne mostra causa, azioni interessate, −25% XP temporale e un percorso di rimozione con tre missioni puntuali distinte. La lettura libera senza orario non rientra tra le missioni temporali.

Per la prova Chronos scatta una volta per episodio. Scendere sotto 20 e risalire mentre è ancora attiva non crea una copia. Dopo tre completamenti puntuali la scheda si chiude anche se la corruzione non è ancora a zero. L'evoluzione dei gradi e l'interazione con le altre undici maledizioni richiedono un test separato.

| Corruzione | Stadio | Conseguenza progettuale |
|---|---|---|
| Da 0 a meno di 20 | Purezza Arcana | Nessuna nuova maledizione ambientale automatica |
| Da 20 a meno di 40 | Contaminazione | Prima maledizione. Si leggono i costi e il percorso di uscita |
| Da 40 a meno di 60 | Oscuramento | Inizia il danno periodico al gufo secondo la tabella specifica. Da bilanciare il decadimento di oro e mana |
| Da 60 a meno di 80 | Corruzione Profonda | Perdite di statistiche e aggravamento del rischio per il compagno |
| Da 80 a meno di 100 | Decadenza | Deterioramento degli oggetti e blocchi magici da circoscrivere |
| 100 | Eclissi Arcana | Un evento per episodio, maledizione maggiore e Via della Redenzione. Il meccanismo si riarma solo tornando sotto 60 |

Il danno al gufo parte da 40 secondo le pp. 29 e 67. Il riepilogo generale di p. 64 cita il rischio a 60, soglia alla quale il danno sale da 2 a 5 HP base al giorno. La prima entrata in Eclissi sottrae il 10% dell'oro, il 5% dell'XP entro il limite previsto, 2 punti da due statistiche, 20 durabilità e 15 HP al famiglio. Occorre stabilire prima della prova quali statistiche colpire e quali protezioni applicare. Le quattro ambientazioni di prosperità, contaminazione, decadenza ed eclissi usano variazioni dello stesso fondale. Le scadenze conservano leggibilità costante.

**Via di uscita proposta**. Con zero oro, zero mana, attrezzatura persa e compagno assente restano possibili le attività reali. Lo sportello dell'Accademia propone un incarico di recupero facoltativo collegato a un'azione scelta dalla persona. Al primo completamento valido dà accesso a una bacchetta di servizio priva di valore di scambio se manca ogni strumento utilizzabile. Un riposo in Accademia ripristina una soglia minima di salute prima di ripartire. Il percorso deve consentire un colpo base e l'uscita dall'arena senza consumi obbligatori. Ricostruire il materiale, sciogliere maledizioni e ridurre la corruzione rimangono obiettivi distinti. La ripetizione del recupero non concede premi narrativi o materiali rivendibili.

### Nox, gufo astrale

Nome, ritratto, variante, identità, livello, esperienza, salute, energia, affinità, corruzione, resistenza, abilità e cronaca seguono il compagno tra le scene. Valori candidati iniziali di 100 HP, 100 energia, 20 affinità, resistenza magica 10, livello 1 e corruzione zero. Ogni livello aggiunge 5 HP massimi. La quota aggiuntiva del 20% delle XP reali non sottrae nulla al mago. Il contributo della partecipazione agli scontri va bilanciato a parte.

- **In viaggio**. Nox accompagna il mago o resta al riparo. Si propone una segnalazione della runa esposta con le ali e un comando di protezione indiretto. L'indicatore sul pavimento resta autonomo anche senza Nox. Un intervento che lo espone al danno mostra il rischio prima della conferma. Nessun controllo diretto del volo.
- **Ferito**. La scheda mostra HP, cause, prossimo deterioramento e cure possibili. A 25 HP o meno compare un avviso discreto. Con corruzione 75 ed Empatia 20, la perdita giornaliera candidata è 5 × 0,90 = 4,5 HP. Da 100, sette giorni senza cure portano a 68,5. Si mantengono le frazioni tra gli aggiornamenti.
- **In pericolo**. Per verificare la mortalità usare un profilo di prova con 4,5 HP, corruzione 75, Empatia 20 e nessuna protezione aggiuntiva. Al prossimo deterioramento si arriva a zero. In una seconda prova una pozione da 25 HP somministrata prima del danno lascia il gufo a 25 HP. Riaprire l'app non applica una seconda perdita per lo stesso intervallo. La sospensione temporale fa vedere esattamente quali effetti copre.
- **Morto**. Si spegne la costellazione delle ali. Un memoriale conserva nome, data, livello, imprese e ricordi. Il gufo non interviene più, neppure dopo riavvio o cura ordinaria. La storia prevede una via praticabile in solitaria. La prima prova può limitarsi alla scheda commemorativa. Il Giardino delle Anime illustrato arriva con l'espansione del mondo.
- **Seconda Alba**. Il rituale successivo richiede livello 20, 3.000 oro, 400 essenza, una Lacrima della Fenice, un Cristallo dell'Anima, tre Fiori dell'Eternità, sette missioni di redenzione e una congiunzione fantastica di 72 ore. Si propone una fonte garantita per ciascun ingrediente tramite imprese selezionabili e ripetibili per il rituale, senza dipendere da un'estrazione. Il medesimo compagno ritorna con −20% XP, −10% affinità, metà degli HP massimi ricalcolati e un quarto dell'energia. Ogni ritorno successivo aggiunge 1.500 oro e 200 essenza al costo precedente. Le abilità rispettano i nuovi prerequisiti.

Fonti · §§ 29–41, 47, 68, pp. 25–31, 33, 41, 62–69, 75–76, 82. Scelta di Chronos, protezione del gufo e percorso di emergenza sono ipotesi per la prova.

## 6. Guida al mondo e scrittura della campagna

### Il nome di chi non è ancora arrivato

Livia ha rilegato a mano il registro degli apprendisti. Riconosce ciascuna cucitura, persino quella di un volume che sostiene di non avere mai aperto. Quando la sfera del Custode si ferma, nell'ultimo anello rimane una striscia di carta. Il primo nome salvato appartiene a un'allieva che deve ancora varcare il portone.

> **Livia** · «Lo spazio sotto il suo nome è bianco. Nessun voto, nessuna data, neanche una macchia.»
>
> **Apprendista** · «Come fai a sapere che verrà?»
>
> **Livia** · «Non lo so. È per questo che le avevo lasciato il posto.»

La **Pagina del Primo Nome** è la prima traccia del Cristallo Originario. Il frammento di Aetherion resta da conquistare nel capitolo esteso. Il Custode rimane in piedi e abbassa l'alabarda. La porta si apre senza una scena di morte. La pagina è un oggetto narrativo unico, escluso dalle perdite di equipaggiamento e dalla vendita.

| Scelta in Sala | Conseguenza immediata | Memoria per il capitolo successivo |
|---|---|---|
| «Rimetti la pagina nel registro» | Nell'indice compare la prima iniziale. Livia ricuce il dorso | Si ritroverà la stessa iniziale nel libro dei prestiti a Sylvaris |
| «Lascia la pagina al Custode» | Un anello della sfera torna a muoversi. Il Custode conserva l'originale e l'archivio ne registra la copia | Il sigillo del Custode permetterà di riconoscere quella stessa iniziale su una pietra di confine |
| «Ne riparliamo» | L'archivio custodisce la pagina senza assegnarla | La decisione resta disponibile. Il bottino non viene liquidato di nuovo |

Entrambe le strade definitive conducono alla stessa pista e richiedono un'unica risorsa grafica con una variante. Cambiano testimone, testo del diario di viaggio e segno sulla mappa. Nessuna opzione conferisce un vantaggio economico permanente. La voce può essere riletta nell'archivio narrativo, separato dal diario personale.

### Regole di continuità

1. **L'Aether lascia tracce.** Ogni regione conserva le proprie in un supporto diverso. Ad Aetherion sono i nomi, a Sylvaris gli anelli degli alberi, a Cryosthal i suoni intrappolati nel ghiaccio. Recuperare un frammento restituisce alla regione un modo di ricordare.
2. **Oblivion designa sia l'entità sia la cittadella conclusiva.** Il testo operativo usa «l'entità Oblivion» per l'avversario e «Cittadella Perduta» per la destinazione. L'Eclissi Arcana è uno stato del personaggio. Un'eclissi nel calendario fantastico è un evento del mondo.
3. **La scuola suggerisce una soluzione.** Le missioni necessarie alla storia ammettono sempre una via indipendente da una scuola, dalla presenza del famiglio o da un singolo oggetto perdibile.
4. **Il racconto rispetta la vita privata.** Livia può osservare il ritorno della luce e spiegare una regola. Non cita il contenuto di un impegno reale né associa la difficoltà a un giudizio morale. Ogni suggerimento riporta una causa comprensibile e si può ignorare.
5. **La storia ricorda le conquiste.** L'accesso a un capitolo già concluso non viene cancellato dalla regressione del livello corrente. Titoli storici, reliquie e ricordi del gufo restano consultabili. I requisiti delle abilità attive vengono rivalutati.

### Sette regioni, la prima prova riguarda Aetherion

Nomi e ambienti di riferimento vengono dal § 6. I conflitti e gli oggetti seguenti sono spunti originali per il lavoro successivo. Non richiedono la produzione anticipata di sei mappe.

| Regione | Conflitto e prova | Traccia, risorsa o incontro |
|---|---|---|
| Aetherion · L'Accademia | Restituire i nomi al registro senza cancellare quelli ancora vuoti | Pagina del Primo Nome, vetroluna, Raschiatore e Custode d'Ossidiana |
| Sylvaris · La Foresta Eterna | Seguire un sentiero che ricompare soltanto dopo aver registrato una crescita | Anelli di corteccia, seme d'ambra, Cervo dei Cerchi. Introduce la Serra |
| Cryosthal · Le Terre del Gelo | Liberare una campana da un ghiacciaio senza spezzare le voci conservate all'interno | Eco di quarzo, Cantore di Brina. Introduce stanze con percorsi alternativi |
| Ignaroth · Il Regno delle Fiamme | Ricostruire il marchio degli artigiani su una fornace abbandonata | Ferro di cenere, Fabbra del Cratere. Approfondisce riparazioni e affissi |
| Astralis · Le Isole Celesti | Ricomporre una carta del cielo con costellazioni visibili in finestre diverse | Vetro siderale, Cartografa del Meridiano. Rende leggibile il calendario fantastico |
| Umbrael · Le Terre dell'Ombra | Identificare quale ricordo è stato offerto per proteggere la regione | Filo d'ombra, Notaio delle Soglie. Offre un percorso alternativo alla Magia Proibita |
| Oblivion · La Cittadella Perduta | Ricomporre il Cristallo lasciando spazio a nomi e azioni future | Confronto con l'entità, ritorno della prima pagina e decisione sul nuovo archivio |

**Svolta proposta**. L'accademia aveva tentato di scrivere il destino di ogni allievo per proteggerlo da Oblivion. Livia aveva rimosso la prima pagina per sottrarre almeno un futuro a quella decisione. La frattura del Cristallo ha trasformato l'assenza in un varco. Nel finale la pagina può tornare al centro del registro oppure essere affidata ai custodi delle regioni. Nei due epiloghi l'Accademia rimane aperta. Missioni libere, restauri, progressione e agenda continuano dopo i titoli.

### Espansioni che dipendono dalla prima prova

- **Spedizioni**. Il primo piccolo dungeon riutilizza il cortile, una biforcazione tra enigma e avversario, un riposo e una chiusura. Rischio, inventario della spedizione e stanza corrente devono essere recuperabili prima di consentire percorsi più lunghi.
- **Ordini**. Una proposta contrappone i Rilegatori, che privilegiano la protezione del sapere, ai Cartografi, che privilegiano l'esplorazione. Reputazione e cambio di affiliazione devono offrire specializzazioni reversibili. Le componenti di storia non possono dipendere da una scelta esclusiva.
- **Serra, Torre, Mercato**. Abitudini e tempo fanno maturare le piante. I materiali servono alla forgia. L'oro viene speso anche in manutenzione e arredi. La prima stanza della Torre espone traguardi storici. Prezzi e riciclo devono essere verificati prima di introdurre compravendita e smontaggio.
- **Calendario**. Congiunzioni e tempeste di Aether si calcolano offline. Le finestre sono annunciate, ricorrenti e consultabili in anticipo. Nessun ingrediente indispensabile richiede un accesso notturno. Gli eventi sono finzione esplicita, senza finta presenza di altri giocatori.
- **Famigli e memoria**. Fenice solare, drago d'ossidiana, volpe eterea e corvo dell'ombra arrivano dopo il collaudo del gufo. Sala delle Reliquie e Giardino delle Anime raccolgono gli eventi già salvati. Il ritorno di un famiglio conserva la traccia della sua morte precedente.

Le sei estensioni economiche delle pp. 76–77 restano da decidere. Lo stesso vale per controllo diretto del famiglio, levitazione, assetti, arene avanzate, gesti ed evocazioni ancestrali. Nessuna è necessaria a questa prima esperienza.

Fonti · §§ 5–7, 23–24, 28, 36–49, 86–90, pp. 11–12, 22–25, 29–33, 48–50, 76–77, 83.

## 7. Prove che decidono se ampliare il gioco

Queste sono verifiche pianificate. Le cifre nelle sezioni precedenti sono esempi calcolati. Per le misure fisiche su Galaxy A54 si applica il protocollo del [progetto tecnico](tecnica.md).

| Prova | Condizione di superamento |
|---|---|
| A · Agenda senza avventura | In modalità aereo e senza permesso notifiche si può saltare il prologo, creare con il solo titolo, spuntare, annullare e ritrovare la voce dopo riavvio senza aprire l'arena |
| B · Occorrenza e limiti | Con l'abitudine da 20 pagine, 8 + 12 + 1 produce 21 pagine e un solo accredito. Completamento e notifica simultanei non raddoppiano il premio. Il rinvio dell'avviso lascia invariata la scadenza |
| C · Primo bilancio | I saldi coincidono con la tabella della lettura. Ripetendo il caso con 74 MP iniziali si leggono 82 MP dopo il completamento. Due richieste simultanee per la stessa ampolla non consumano due volte la fornitura |
| D · Incanto e ripristino | Con Creatività 5 il banco spiega perché Q 27 è eccessivo. Con Creatività 10 ma oro 100 mostra il costo mancante. Una creazione valida sopravvive alla chiusura durante l'effetto visivo |
| E · Primo combattimento | Con avatar base, senza audio, con movimento ridotto e poi in modalità assistita si possono evitare i tre attacchi, aprire una Frattura e vincere senza dipendere dal gufo. Annotare i punti di errore prima di fissare i tempi |
| F · Pausa e transizione | Durante 60 s di pausa non cambia alcun tempo tattico. Un avviso dell'agenda continua a essere gestito. Riprendendo durante una transizione, il Custode non ripete la fase, il colpo o il premio |
| G · Tre esiti | Una vittoria finale, una ritirata in ciascuna ondata e una sconfitta in ciascuna ondata generano un solo rendiconto per prova. Una sconfitta con oggetto perduto, ripristinata da salvataggio, conserva la perdita. I documenti personali sono integri |
| H · Cronologia di Chronos | La missione vincolante di grado III porta la corruzione da 15 a 20. Si registra una maledizione. Riaprire non la duplica. Tre missioni puntuali distinte la rimuovono. Un compito libero scaduto non la riattiva |
| I · Morte e ripresa | I due casi da 4,5 HP producono rispettivamente morte persistente e 25 HP. La partita prosegue senza compagno. Quando sarà disponibile, la Seconda Alba dovrà recuperare la stessa identità |
| L · Autonomia e memoria | Si può ripartire senza oro, mana o equipaggiamento. La scelta sulla pagina rimane dopo una regressione, un altro scontro e il ripristino. La storia non genera attività vincolanti |

**Prima della produzione estesa** vanno esaminate la chiarezza della scheda di rischio, la possibilità di vincere senza una scuola specifica, la frequenza delle morti, il tempo necessario al recupero, la comprensione della Frattura e la sostenibilità tecnica. Se una di queste prove fallisce, si corregge la regola o la scena coinvolta prima di moltiplicare regioni e cataloghi.

Fonti · §§ 67–68, 73–82, 84–85 e 91–93, pp. 40–47 e 48–51.
