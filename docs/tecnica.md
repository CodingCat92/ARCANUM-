# ARCANUM · Progetto tecnico Android

**Fase 0 · Proposta da valutare**

Il riferimento è il Master Prompt 4.0, §§ 8–15, 25–29 e 60–93. Per gli importi valgono le ipotesi dell’audit economico. Per suono e memoria audio prevale il volume IV, §§ 10–15. Le verifiche sui materiali pubblicati sono riportate al § 2. Le prove su telefono sono ancora da eseguire.

La scelta da decidere è come far convivere due usi molto diversi dello stesso dispositivo. Chi apre Oggi con pochi secondi a disposizione deve poter completare una missione anche dopo un’interruzione dell’arena. Chi rientra in arena deve ritrovare la partita ferma e la ricompensa accreditata una volta sola. Questi due casi guidano la separazione fra interfacce, simulazione e archivio.

## 1. Decisione architetturale proposta

Adottare **Kotlin e Jetpack Compose per le schermate Android**, Room per lo stato persistente e una simulazione Kotlin/JVM indipendente. Per l’arena propongo di provare per primo **libGDX in una Activity dedicata**, avviata solo all’ingresso in scena. Conservare il disegno su SurfaceView come alternativa misurabile sulla stessa simulazione. La scelta del renderer resta reversibile fino al collaudo.

| Criterio | Kotlin + libGDX | Godot 4 Compatibility | Canvas nativo e SurfaceView |
|---|---|---|---|
| Oggi, testo adattivo e TalkBack | Compose senza avvio del gioco | Se anche l’agenda usa il motore, occorre verificare la semantica dei controlli e il costo di avvio | Stesso vantaggio di Compose |
| Android e persistenza | Room e servizi Android nello stesso processo | Plugin Android o inserimento del motore in una vista nativa. Occorrono contratti fra linguaggi e cicli di vita | API dirette e sola piattaforma Android |
| Arene e contenuti | Atlas, SpriteBatch, caricamento asset, input e viewport disponibili | Editor di scene, animazioni 2D e strumenti per gli artisti più estesi | Disegno e input disponibili. Vanno costruiti gestione degli atlas, ordinamento, cache, particelle e strumenti di ispezione |
| Test del regolamento | Test JVM senza GPU | Se la logica è in GDScript servono anche test del motore. Mantenerla in Kotlin richiede passaggi attraverso il plugin | Test JVM identici alla prima opzione |
| Rischio da dimostrare | Librerie native per ABI, superficie GL e cadenza dei fotogrammi | Peso base, tempi, plugin e coerenza del salvataggio tra motore e Android | Costo di sviluppo degli strumenti e tempi di disegno a carico elevato |
| Quando preferirlo | Più arene future e riuso sistematico di sprite ed effetti | Produzione affidata soprattutto all’editor di scene, con integrazione Android collaudata | Arena contenuta, benefici misurati di semplicità, peso o consumo |

**Come convalidare la scelta dopo il via libera.** Portare lo stesso replay, lo stesso atlas e gli stessi comandi su libGDX e SurfaceView. Usare sullo stesso A54 una prova breve per escludere problemi di avvio, perdita del contesto, input, accessibilità o duplicazione delle operazioni. Portare i candidati idonei alla prova prolungata del § 8. Se Canvas soddisfa gli stessi limiti con meno dipendenze e senza richiedere un motore grafico artigianale, preferirlo per il primo rilascio. Se entrambi falliscono, identificare il collo di bottiglia prima di estendere il confronto a Godot. Nessun sistema di gioco deve dipendere dal vincitore della prova.

**Fattibilità sull’A54.** Una sola scena alla volta, tre avversari comuni oppure un boss, circa venti proiettili e nessuna simulazione 3D rendono plausibile puntare a 30 FPS. La quantità di pixel ridisegnati più volte, le copie delle texture, la memoria dei decoder e la stabilità termica possono limitare il risultato anche con pochi personaggi. Il modello di riferimento SM-A546B ha, secondo il dossier, Exynos 1380, Mali-G68 MP5 e schermo 1080 × 2340 fino a 120 Hz. La disponibilità effettiva di RAM, la versione Android, lo spazio e le condizioni del singolo telefono restano da rilevare. La frequenza del pannello non decide la frequenza del gioco.

## 2. Verifiche svolte e dipendenze

### Ambiente osservato

| Controllo eseguito | Esito | Conseguenza |
|---|---|---|
| Sistema e strumenti Java | Linux x86-64, runtime OpenJDK 21.0.13. Nessun compilatore javac nel percorso o nella directory dei binari del runtime | Per la build occorrerà un JDK completo |
| Percorso dei comandi e cartelle usuali | Nessun gradle, kotlinc, sdkmanager, adb, aapt2 o emulator trovato. Nessun SDK configurato nelle variabili Android | Il wrapper Gradle e i plugin del progetto potranno fornire Gradle e il compilatore Kotlin. SDK, piattaforme e strumenti Android andranno predisposti |
| Motore alternativo | Godot 4.7.2 per Linux disponibile. Nessun modello di esportazione trovato nella cartella utente standard | Disponibilità dell’editor accertata. Esportazione Android da provare |
| Cataloghi Maven | Metadati delle coordinate sotto consultati su Google Maven e Maven Central | Possibile definire una matrice candidata. Grafo completo e build da verificare |
| Backend Android libGDX | Letti manifest dell’AAR, sorgenti Android e libreria nativa ARM64 pubblicati | Esiti circoscritti ai file indicati sotto |

Nessuna dipendenza è stata installata. Non sono stati prodotti pacchetti, eseguiti test applicativi o raccolte misure sul Galaxy A54.

### Matrice candidata per la prima prova

Queste versioni individuano un insieme riproducibile da provare, senza attribuirgli lo stato di configurazione definitiva. Il gruppo di versioni di AndroidX Compose è gestito dalla distinta delle dipendenze, o BOM.

| Area | Riferimenti controllati | Verifica da chiudere |
|---|---|---|
| Compilazione | JDK 17, Gradle 8.13, Android Gradle Plugin 8.13.2, compileSdk 36 | La tabella AGP 8.13 riporta Gradle 8.13, JDK 17 e API fino a 36.1. Rivalutare il target richiesto dal canale di distribuzione alla data di rilascio |
| Kotlin | Plugin Kotlin e Compose Compiler 2.3.20, KSP 2.3.6, coroutines-android 1.10.2 | Compatibilità dichiarata di Kotlin con AGP e Gradle consultata. Provare generazione Room e build con ottimizzazione R8 |
| Interfaccia | Compose BOM 2025.10.01, Material 3 1.4.0, activity-compose 1.11.0, navigation-compose 2.9.5, core-ktx 1.17.0 | Contrasto, accessibilità, navigazione e ripristino dello stato |
| Dati e lavoro differibile | room-runtime e room-compiler 2.8.4, datastore-preferences 1.2.0, work-runtime-ktx 2.11.0 | Migrazioni, regole temporali e riavvio. AlarmManager appartiene al sistema Android |
| Arena | gdx, gdx-backend-android e gdx-platform 1.14.2, gdx-jnigen-loader 2.5.2 | Inclusione delle librerie native per ogni ABI distribuita e verifica del pacchetto |
| Alternativa | Godot 4 Compatibility | Licenza MIT del motore. Mantenere anche avvisi e attribuzioni delle sue dipendenze se selezionato |

I metadati Maven consultati dei componenti applicativi e dei plugin elencati dichiarano **Apache 2.0**. Inventariare separatamente JDK, SDK, strumenti di build, dipendenze transitive, font e asset. Prima di distribuire conservare testi delle licenze, avvisi applicabili, origini, versioni, impronte dei file ed eventuali modifiche. Usare versioni bloccate e verificare la distinta finale dei componenti inclusi in ciascun pacchetto.

**Tre riscontri specifici sulla versione 1.14.2**

1. Il manifest del backend Android dichiara il livello API minimo 21 e OpenGL ES 2.0 richiesto. Il minimo dell’app dipenderà dall’intero insieme delle dipendenze e dai dispositivi collaudati.
2. Nella libreria libgdx.so del pacchetto arm64-v8a, i tre segmenti ELF di caricamento letti con readelf hanno allineamento 0x4000, pari a 16 KiB. Restano da controllare tutte le altre librerie, l’allineamento nel pacchetto finale e l’avvio su un sistema a pagine da 16 KiB.
3. Nei sorgenti AndroidGraphics i metodi setForegroundFPS e setVSync hanno corpo vuoto. Per limitare il consumo provare il disegno su richiesta sincronizzato con il display, verificando i ridisegni causati dagli eventi touch. A 60 Hz l’obiettivo di 30 FPS corrisponde a un fotogramma ogni due aggiornamenti, a 120 Hz ogni quattro. Misurare i fotogrammi realmente presentati. Con frequenza variabile governare la cadenza con i tempi di presentazione.

### Fonti direttamente consultate

- [Compatibilità AGP](https://developer.android.com/build/releases/agp-8-13-0-release-notes), [Kotlin e Gradle](https://kotlinlang.org/docs/gradle-configure-project.html), [Kotlin e R8](https://developer.android.com/build/kotlin-support).
- [Compose BOM](https://dl.google.com/dl/android/maven2/androidx/compose/compose-bom/2025.10.01/compose-bom-2025.10.01.pom), [Room](https://dl.google.com/dl/android/maven2/androidx/room/room-runtime/2.8.4/room-runtime-2.8.4.pom), [WorkManager](https://dl.google.com/dl/android/maven2/androidx/work/work-runtime-ktx/2.11.0/work-runtime-ktx-2.11.0.pom), [DataStore](https://dl.google.com/dl/android/maven2/androidx/datastore/datastore-preferences/1.2.0/datastore-preferences-1.2.0.pom).
- [Metadati del backend](https://repo.maven.apache.org/maven2/com/badlogicgames/gdx/gdx-backend-android/1.14.2/gdx-backend-android-1.14.2.pom), [sorgenti Android](https://repo.maven.apache.org/maven2/com/badlogicgames/gdx/gdx-backend-android/1.14.2/gdx-backend-android-1.14.2-sources.jar), [binario ARM64](https://repo.maven.apache.org/maven2/com/badlogicgames/gdx/gdx-platform/1.14.2/gdx-platform-1.14.2-natives-arm64-v8a.jar), [pagine da 16 KiB](https://developer.android.com/guide/practices/page-sizes), [licenze Godot](https://docs.godotengine.org/en/stable/about/complying_with_licenses.html).

## 3. Moduli e autorità dei dati

Tre moduli fisici bastano per rappresentare questa separazione. Per il primo traguardo ne bastano due. I moduli descritti sono proposte di progetto.

| Modulo | Dipendenze interne | Responsabilità |
|---|---|---|
| Dominio Kotlin/JVM | Nessuna | Tipi, regole temporali ed economiche, validatori, combattimento deterministico, contratti di lettura e scrittura. Riceve tempo e casualità come ingressi espliciti |
| App Android | Dominio, poi Arena | Compose, navigazione, stato osservabile, coordinamento dei comandi, Room, allegati, DataStore, backup, allarmi e servizi Android. Compone le dipendenze esplicitamente |
| Arena Android, dalla fase 2 | Dominio | Activity, adattamento degli input, caricamento scene, disegno, controlli accessibili e segnali sonori. Riceve le interfacce dal processo dell’app |

**Percorso di una modifica**

1. Oggi, la notifica, il lavoro differibile o l’arena inviano una richiesta con identità dell’operazione e dell’oggetto interessato.
2. Il coordinatore dell’app apre una transazione Room. Legge lo stato rilevante e la sua revisione, poi chiede al dominio di calcolare l’esito secondo il regolamento applicabile.
3. La transazione registra insieme fatti, effetti, ricevuta ed eventuali allarmi da ripianificare. In caso di errore nessuna di queste modifiche diventa visibile.
4. Le schermate ricevono lo stato aggiornato tramite Flow. Una coda persistente completa gli effetti esterni a Room, come cancellare un allarme. Un nuovo tentativo è sicuro.
5. Il renderer riceve un quadro immutabile dello scontro. Può interpolare una posizione senza alterare la posizione autorevole della simulazione.

**Confine di fiducia.** Una sola base Room contiene impegni, risorse, inventario, sessioni e ricevute. DataStore conserva preferenze di presentazione come profilo visivo, movimento e volumi. Difficoltà, fuso delle ricorrenze, versioni delle regole e condizioni del premio risiedono in Room. Nessun file di preferenze può riscrivere l’oro. Il livello corrente deriva dall’XP, il massimo storico è un fatto distinto. Il registro conserva le variazioni. Le viste statistiche e le cache sono ricostruibili.

## 4. Schema logico e vincoli

Identificatori locali stabili, creati offline. Le relazioni utente includono l’identità del profilo. Le chiavi esterne impediscono riferimenti tra profili e le revisioni crescono a ogni modifica confermata. Gli istanti assoluti sono in UTC con precisione in millisecondi, le date civili conservano il fuso IANA o la scelta esplicita di seguire il dispositivo. Importi interi e unità frazionarie a scala fissa evitano divergenze di arrotondamento.

### Archivio operativo della fase 1

| Entità e relazioni | Attributi e vincoli principali |
|---|---|
| Profilo → personaggio | Un personaggio per profilo. Nome, aspetto, orientamento, storico di difficoltà con inizio validità, versione regole e massimo livello raggiunto |
| Profilo → progetto → attività | Progetto facoltativo. Titolo, descrizione, note, origine personale o narrativa, categoria, priorità, grado, durata, date, grado di vincolo, grazia, previsione e stato. Le missioni narrative non diventano impegni personali automaticamente |
| Attività → sottoattività e checklist | Padre facoltativo, nessun ciclo. Posizione univoca per lista e stato per voce. Una voce non assegna automaticamente un premio indipendente |
| Attività ↔ tag e statistica | Associazioni univoche per coppia. Pesi delle statistiche validati nel totale. La quota distribuita non supera i punti guadagnati |
| Abitudine → periodo → registrazione | Frequenza, misura, obiettivo, sospensioni. Più misure per periodo, una sola maturazione della ricompensa al raggiungimento del requisito. Serie ricostruibili dai periodi |
| Appuntamento ↔ attività | Inizio e fine, eventi di più giorni e giornata intera con fine esclusiva. Un blocco di tempo pianifica il lavoro senza completarlo |
| Serie → occorrenza → eccezione | Identità univoca per serie e occorrenza originaria. Inizio e termine effettivi, eccezione di spostamento o esclusione, istante ultimo valido, stato e revisione. Anche la missione singola ha un’occorrenza |
| Occorrenza → promemoria → consegna | Molti anticipi o istanti assoluti. Identità per avviso, occorrenza e revisione della pianificazione. Un posticipo conserva il legame con la stessa attività |
| Sospensione → ambito | Inizio incluso, fine esclusa. Singola missione, abitudine, categoria o tutte le penali temporali. Intervalli sovrapposti uniti in lettura |
| Sessione focus → intervalli | Attività facoltativa, durata prevista, tempo attivo, pause, identificativo dell’avvio del dispositivo e stato. Una sola sessione attiva per profilo |
| Allegato → elemento personale | Identità opaca del file privato, tipo, dimensione e impronta. Collegamento separato per allegati esterni. Mai identificare un file a partire dal titolo digitato |
| Storico e diario | Data, testo, tag, protezione, cronologia. Diario completo in una fase successiva. Le annotazioni private non entrano nelle formule |
| Risorsa e statistica → saldo | Una riga per profilo e risorsa o statistica. XP, oro, mana, essenza, punti crescita e abilità distinti. Corruzione fra 0 e 100. Limiti e regole per statistiche personalizzate versionati |
| Operazione → movimenti | Causa, riferimento opaco, istante, sequenza, versione delle regole, valori prima e dopo, effetti secondari e riferimento all’eventuale rettifica. Identità dell’operazione unica |
| Coda di consegna e controllo del tempo | Esito atteso dell’allarme, revisione, tentativi e prossimo controllo. Ultimo intervallo riconciliato e operazioni periodiche già applicate |

Gli stati dell’attività sono da iniziare, in corso, completata, rinviata, sospesa, fallita e archiviata. Lo stato economico dell’occorrenza è separato. Archiviare un fatto già contabilizzato conserva la ricevuta. La cancellazione espressa dei dati personali rimuove anche note, allegati privati e indici di ricerca associati. Gli eventuali movimenti necessari all’integrità contabile restano privi di testo personale. La cancellazione dell’intero profilo elimina anche quelli.

### Estensione della fase 2 e del mondo

| Area | Entità e invarianti |
|---|---|
| Cataloghi locali | Versioni di regole, definizioni di statistiche, oggetti, componenti, ricette, abilità, nemici, incontri e regioni. Le versioni necessarie a una sessione aperta restano leggibili |
| Inventario e Forgia | Quantità impilabili per tipo e variante. Un ID per pezzo unico, proprietario, posizione, durabilità, stato, protezione e vincoli. Un pezzo distrutto non rientra in uso. Durabilità nulla conserva il diritto di riparazione se il pezzo esiste |
| Magia e alchimia | Incantesimo → revisioni → componenti ordinati, con formula e budget. Ricetta → ingredienti. Produzione → lotto, risultati ed eventuale scadenza. La sessione conserva la versione equipaggiata |
| Corruzione ed effetti | Istanza della maledizione, origine, intensità, decorrenza, periodicità, fine o cura e prossimo indice dovuto. Unicità per istanza e indice. L’Eclissi registra il proprio ciclo e si riarma solo sotto il 60% |
| Famiglio e memoriale | Identità persistente, progresso, HP, energia, affinità, corruzione, stato e ciclo vitale. Una morte per ciclo. Un rituale valido apre il ciclo successivo sullo stesso ID e lascia consultabile il memoriale precedente |
| Spedizione e scontro | Incontro, versione del catalogo, partecipanti, risorse impegnate, ultimo stato consistente e risultato. Una sessione attiva per profilo e un solo esito economico per spedizione iniziale |
| Progressione futura | Regione → luoghi e percorsi. Dungeon → stanze ed eventi. Missioni narrative, Ordini e reputazione, eventi astronomici, piante, serra, torre e arredi. Premi unici per profilo, definizione ed eventuale edizione |
| Storia e analisi | Imprese, titoli, reliquie, bestiario e memoriali conservano la data di acquisizione. Le aggregazioni temporali separano produttività, progressione RPG e battaglie |

**Indici da verificare su dati voluminosi.** Profilo, stato e scadenza per Oggi. Profilo e inizio per il calendario, con controllo sulla fine per gli eventi già iniziati. Stato e prossimo istante per avvisi ed effetti. Profilo, tipo di fonte e istante per l’XP mobile. Sessione e sequenza per i salvataggi. Ricerca testuale limitata ai campi autorizzati, con esclusione del diario protetto dagli indici in chiaro. Verificare i piani delle query prima di introdurre aggregati persistenti.

## 5. Contratti e integrità transazionale

### Operazioni persistenti

Ogni richiesta indica versione del contratto, profilo, identificativo dell’operazione, identità dell’oggetto, revisione attesa e parametri. Il coordinatore assegna istante di ricezione e ordine locale. Per le variazioni di stato conserva anche una **chiave di effetto**. Serve quando due sorgenti indipendenti assegnano due identificativi diversi alla medesima intenzione.

| Richiesta | Controllo nel dominio | Risposta e scritture indivisibili |
|---|---|---|
| Completa occorrenza | Occorrenza corrente e completabile. Verifica dell’eventuale diritto già maturato | Stato, ricevuta, premio effettivo, progressione, eventuale purificazione, avvisi da ritirare |
| Annulla completamento | Ricevuta originale attiva e rettifica ancora assente | Riapertura, movimento compensativo collegato e aggiornamento dei conteggi. Un secondo annullamento restituisce la ricevuta esistente |
| Riconcilia scadenza | Vincolo esplicito, termine superato, assenza di sospensione, stato compatibile, penale non già contabilizzata | Esito dell’occorrenza, perdita effettiva, eventuale protezione consumata e conseguenze derivate |
| Crea magia o pozione | Catalogo attivo, componenti compatibili, risorse libere, preventivo aggiornato | Addebito, consumo dei materiali, registrazione del prodotto e nuova revisione dello stato |
| Entra in arena | Nessuna altra sessione attiva, costi e rischio mostrati, equipaggiamento ancora disponibile | Sessione e stato iniziale, regole bloccate per lo scontro, risorse impegnate, identità del tentativo |
| Usa un oggetto | Sessione e sequenza valide, pezzo presente e utilizzabile | Consumo e stato della simulazione allo stesso punto. Un doppio invio non consuma il secondo oggetto |
| Risolvi spedizione | Esito generato dalla simulazione, ultimo stato valido e spedizione ancora aperta | Esito, eventuali perdite e premi, modifica dell’inventario, salute, memoriale se dovuto, liberazione degli impegni e chiusura |
| Celebra il rituale | Famiglio deceduto nel ciclo indicato, tutti i requisiti e costi disponibili | Consumo completo delle risorse e nuova condizione dello stesso famiglio. Se manca un requisito non si addebita nulla |

Il coordinatore restituisce ricevuta e revisione confermate, oppure un rifiuto motivato. Una richiesta identica già applicata riceve la stessa ricevuta. Lo stesso identificatore con parametri diversi è un conflitto. Con revisione superata si rilegge l’oggetto e si richiede nuova conferma se cambiano costo o rischio. Un errore di scrittura conserva l’ultimo stato confermato ed espone un’opzione per riprovare.

**Due completamenti contemporanei.** Un impegno ordinario scade alle 18 con dieci minuti di grazia. Due richieste di completamento, una dalla notifica e una da Oggi, sono ricevute alle 18:10:00.000. L’ultimo istante è valido e precede la valutazione della penale a parità di tempo. La chiave del premio identifica l’occorrenza e il relativo ciclo di completamento indipendentemente dall’interfaccia. A priorità base, senza serie, corruzione o riduzioni, entrambe le schermate leggono la stessa ricevuta di 40 XP, 12 oro, 4 essenza e 4 punti crescita. Dalle 18:10:00.001 il processo di riconciliazione trova l’occorrenza completata. Se l’elaborazione cambia l’ordine di arrivo, usare l’istante di ricezione registrato dal coordinatore e, se necessario, rettificare una valutazione prematura nel registro.

**Rettifica proposta.** Conservare l’esatto premio originario, inclusi arrotondamenti e fonti. Alla riapertura stornare ciò che è disponibile. Se 9 dei 12 ori erano già stati spesi e il saldo residuo è 3, addebitare 3 e registrare i 9 restanti come compensazione futura, limitata a quella risorsa. La stessa voce non può essere recuperata due volte. Un nuovo completamento della stessa occorrenza riattiva il diritto originario al netto di quanto ancora da compensare. Nell’esempio, se non vi sono stati altri accrediti, il nuovo saldo torna a 3 e i 9 pendenti sono estinti. Escludere materiali garantiti per il recupero, vietare saldi negativi e preservare oggetti e fatti già utilizzati in altre transazioni. Mostrare l’effetto prima della conferma. La correzione di un dato personale resta sempre disponibile, anche in assenza di risorse. Importi, limiti ed effetti a catena sono da validare con l’audit economico.

### Comandi durante lo scontro

- **Il passo candidato è di 60 aggiornamenti logici al secondo.** A 30 FPS il disegno rappresenta in media due aggiornamenti per immagine. L’input è ordinato per passo e sequenza. Posizioni, collisioni, esito di un colpo e durata degli stati dipendono dalla simulazione. La Frattura di quattro secondi occuperebbe 240 passi logici.
- Il dominio riceve movimento, attacco, schivata, parata, selezione, uso e conferma della ritirata. Emette stato dei partecipanti, attacchi annunciati, eventi confermati e risultati. I suoni di successo seguono la decisione logica. Una notifica Android può aprire l’agenda senza risolvere la battaglia.
- In Sospensione Astrale completa si arrestano passi, danno, rigenerazione e durata degli stati. L’elenco accessibile consente di scegliere bersaglio e azione. Alla ripresa si convalida la scelta una volta. Si scarta l’intervallo di tempo durante il quale il gioco è rimasto fermo.
- Un solo proprietario della sessione può produrre passi. Nel passaggio tra Activity, alla perdita del primo piano o del contesto GL si invalidano le richieste precedenti, si neutralizzano i tocchi mantenuti e si ricostruiscono gli asset a partire dagli ID. Il rientro mostra la pausa. Nessun recupero accelerato dei secondi trascorsi.
- Il salvataggio contiene versione, ID e revisione, passo, generatore casuale e posizione nella sequenza, fase del boss, attori, proiettili, indicatori di rischio, stati, timer, comandi accettati ed effetti già applicati. Conservare il precedente stato valido fino alla conferma del successivo. Niente riferimenti a texture o dispositivi audio.
- Salvare ai cambi di fase, al consumo di risorse, alle decisioni irreversibili, al passaggio in pausa e a intervalli brevi da misurare. Provare due secondi come intervallo massimo fra copie periodiche in condizioni ordinarie. In caso di arresto improvviso il movimento successivo all’ultima copia può andare perso. Gli effetti economici confermati devono sempre riapparire con la copia coerente. Se la scrittura fallisce sospendere le azioni irreversibili e rendere esplicito l’errore.
- Mantenere il carico di persistenza fuori dal thread grafico. Durante una scrittura critica il dominio conserva una barriera logica per le azioni dipendenti. L’animazione può proseguire senza annunciare un esito ancora incerto.

**Concorrenza con l’agenda.** Impegnare soltanto la dotazione necessaria allo scontro. Un’azione esterna che completa una missione può accreditare oro senza aspettare la fine della battaglia. Applicare gli esiti come variazioni sulle righe correnti. Sovrascrivere l’intero profilo con la vecchia copia della sessione farebbe perdere quell’accredito. Se nel frattempo cambia un requisito importante, come la disponibilità del famiglio, coordinare un punto di pausa e aggiornare lo scontro prima del comando successivo. I movimenti di risorse e la revisione della sessione interessata cambiano insieme.

## 6. Tempo civile e promemoria

### Orologi e riconciliazione

| Caso | Regola proposta | Esempio verificabile |
|---|---|---|
| Appuntamento con luogo e ora | Memorizzare data e ora locali, fuso dell’evento, istante risultante e decisione in caso di ambiguità | Un appuntamento fissato a Roma resta legato a Roma durante un viaggio |
| Abitudine alle 8 locali | Generare dal calendario nel fuso prescelto. La serie può seguire esplicitamente il dispositivo | Il passaggio all’ora legale conserva le 8. L’intervallo tra due giorni può essere di 23 ore |
| Ora mancante o ripetuta | Proporre lo spostamento in avanti della durata del salto o, se ambigua, la prima delle due occorrenze. Mostrare l’esito e consentire la scelta | A Roma le 02:30 del 29 marzo 2026 diventano le 03:30. Il 25 ottobre 2026 le 02:30 hanno due possibili offset ma un solo diritto al premio |
| Giornata intera o attività senza orario | Data civile, senza allarme implicito alla mezzanotte. Per una scadenza vincolante serve un termine visibile | Aggiungere una voce senza scadenza non genera una futura perdita automatica |
| XP giornaliera e finestra bellica | Fuso economico fissato all’inizio della giornata. Cambi efficaci dal giorno successivo. Finestra mobile proposta delle ultime 168 ore, aperta all’inizio e chiusa alla fine | Cambiare fuso non crea un secondo budget del giorno. Un accredito di 168 ore esatte esce dal conteggio |
| Focus e durata attiva | Tempo monotono che include il sonno del sistema sullo stesso avvio, meno le pause. Dopo il riavvio controllare il tempo civile e segnalare intervalli dubbi | Uno schermo spento non azzera la sessione. Una correzione di orologio non moltiplica le ricompense |
| Effetti periodici | Chiave per istanza e indice dovuto. Intervalli reali di 24 o 72 ore distinti dalle ricorrenze del calendario | Due riaperture consecutive non addebitano di nuovo lo stesso effetto |

Per una serie infinita generare solo una finestra utile di date, più le occorrenze passate ancora da riconciliare. Conservare l’identità originaria quando si rinvia una singola data. Con “questa e le successive” chiudere la vecchia regola e aprire la nuova dallo spartiacque concordato. Una modifica non riscrive il passato o ricrea premi per date già trattate.

Alla riapertura, al riavvio, dopo un cambio del fuso e prima di operazioni sensibili, elaborare in ordine gli intervalli maturati. Il cursore di avanzamento e gli effetti corrispondenti avanzano nella stessa transazione. Per lunghe assenze usare lotti ripetibili, con visualizzazione degli impegni anche durante l’elaborazione. Conservare l’ordine quando un effetto modifica il successivo, per esempio un cambiamento di corruzione prima del danno al famiglio.

Confrontare il tempo civile con quello monotono sullo stesso avvio. In caso di salto ambiguo o rientro con data inattendibile, mostrare il periodo da esaminare e sospendere le conseguenze irreversibili dubbie. Il ritorno indietro dell’orologio non riapre periodi già contabilizzati. L’app resta utilizzabile offline senza servizi di verifica esterni.

La sospensione esplicita per malattia o vacanza esclude gli obblighi indicati per il periodo coperto, senza completamenti, premi o recupero retroattivo delle penali escluse. La proposta di sospensione globale comprende il deterioramento temporale del famiglio. Conservare gli esiti bellici già maturati. La normale chiusura dell’app non attiva la sospensione.

### Pianificazione degli avvisi Android

1. **Al primo promemoria** spiegare il beneficio e chiedere il permesso di notifica da Android 13. Verificare anche l’abilitazione del canale. Se il permesso o il canale è disattivato, mostrare nell’agenda lo stato reale e offrire le impostazioni. Nessun effetto punitivo deriva dal rifiuto del permesso.
2. **Per una richiesta realmente puntuale** controllare l’accesso agli allarmi esatti da Android 12. Proporre SCHEDULE_EXACT_ALARM soltanto per gli avvisi scelti dall’utente che lo richiedono. Senza accesso, indicare il possibile ritardo, offrire un avviso approssimativo e mantenere il termine visibile nell’app.
3. **Per gli altri casi** usare allarmi non esatti e lavoro differibile per riordino, riconciliazione e manutenzione. Il minimo di 15 minuti per un lavoro periodico di WorkManager e le restrizioni del sistema ne impediscono l’uso come timer puntuale. Calcolare il prossimo istante civile di una ricorrenza invece di ripeterla ogni 24 ore.
4. **Per ogni consegna** associare un’azione esplicita e immutabile a profilo, avviso e revisione mediante identità distinta. I parametri accessori da soli non distinguono due PendingIntent. Convalidare l’occorrenza prima di pubblicare, completare o posticipare. Una notifica obsoleta apre il dettaglio aggiornato senza operare su un’altra data.
5. **Per il recupero** ricostruire gli allarmi dopo il riavvio e lo sblocco, il ripristino, l’aggiornamento dell’app, il cambio di ora o fuso e la nuova concessione dell’accesso esatto. Android può arrestare l’app e cancellare gli allarmi esatti futuri alla revoca. Verificare i permessi al ritorno in primo piano e ripianificare. Durante l’arresto forzato non promettere consegne.
6. **Per evitare duplicati** conservare in Room la pianificazione desiderata e la revisione. Se l’app si chiude dopo la registrazione nel sistema ma prima della conferma locale, ripetere la registrazione con la stessa identità. Per un avviso già mostrato, aggiornare la stessa notifica senza ripetere il suono. Raggruppare gli arretrati superati in un riepilogo.

Canali distinti per impegni e scadenze, focus, riepiloghi e avvisi del Regno. Le fasce di silenzio, le preferenze narrative, i controlli Android e il blocco schermo prevalgono sul contenuto decorativo. Consentire più promemoria, riepiloghi mattutini e serali, posticipo e completamento. Il posticipo di un avviso non estende automaticamente la scadenza. Su schermo bloccato oscurare i contenuti privati e richiedere lo sblocco per azioni sensibili. Nessuna notifica narrativa deve indurre senso di colpa.

Fonti Android per [allarmi e revoche](https://developer.android.com/develop/background-work/services/alarms), [permesso di notifica](https://developer.android.com/develop/ui/compose/notifications/notification-permission) e [lavoro differibile](https://developer.android.com/develop/background-work/background-tasks/persistent/getting-started/define-work).

## 7. Privacy, copie locali e recupero

L’applicazione principale opera in modalità aereo. Nessun accesso di rete, account, tracker o sincronizzazione è necessario al nucleo. Verificare il manifest risultante dopo l’unione delle dipendenze. Calendari di terzi e integrazioni di rete restano opzioni future. Non richiedere autorizzazioni per il calendario, l’intero archivio o sensori che la funzione attiva non usa.

Conservare il database e gli allegati importati nell’area privata del profilo Android. Se l’utente preferisce un collegamento esterno, gestire la revoca dell’accesso, il documento spostato e l’indisponibilità offline. Le fotografie, i titoli, le note e i percorsi dei documenti non entrano nei log tecnici. Prevedere sblocco del diario tramite biometria o credenziale del dispositivo, chiave locale in Android Keystore e ricerca protetta disponibile solo dopo lo sblocco.

| Passaggio | Condizione per procedere |
|---|---|
| Esportazione | Offrire copia completa o archivio dei soli dati personali. Selezione tramite il selettore documenti di sistema. Evidenziare che la destinazione scelta può appartenere a un fornitore cloud e offrire un percorso locale |
| Coerenza | Acquisire una revisione consistente delle tabelle con una lettura transazionale. Bloccare la rimozione dei file referenziati durante la copia. Evitare la semplice copia del file SQLite aperto, che può avere scritture nel registro WAL |
| Formato | Manifesto con versioni di formato, schema e catalogo, istante, perimetro, conteggi, identificativi dei file, dimensioni e impronte. Includere solo gli allegati scelti e segnalare quelli mancanti |
| Riservatezza | Proporre una copia portabile cifrata e autenticata con libreria mantenuta e passphrase dell’utente. Prevedere conferma della passphrase e avviso sull’impossibilità di recuperarla. Una chiave del solo dispositivo non basta per il trasferimento. Segnalare esplicitamente le esportazioni leggibili in chiaro |
| Validazione | Aprire la copia in area isolata. Controllare integrità, autenticità ove prevista, dimensioni espanse, percorsi autorizzati, relazioni, unicità, saldi e compatibilità di versione. Un archivio futuro o danneggiato lascia intatti i dati correnti |
| Anteprima e migrazione | Mostrare quantità, differenze, conflitti, conseguenze della sostituzione e allegati mancanti. Creare una copia di sicurezza dello stato attuale prima di migrazioni critiche. Provare il passaggio da ogni schema rilasciato senza ricreazione distruttiva |
| Attivazione | Sospendere scritture e notifiche obsolete, validare la nuova generazione di dati e allegati, quindi cambiare il riferimento alla generazione attiva con un passaggio recuperabile. Tenere quella precedente fino alla riapertura riuscita. Ricostruire allarmi e cache |
| Conferma | Riaprire e controllare conteggi e ricevute. Mostrare il riepilogo e consentire di tornare alla copia precedente se l’attivazione non si completa |

**Due modalità con conseguenze diverse.** La copia completa sostituisce uno stato coerente, inclusi registro e sessioni. Non sommare due economie. Per i soli dati reali, confrontare ID e versioni, lasciare scegliere sui conflitti e importare lo storico senza erogare premi retroattivi o addebitare penali. Le nuove scadenze future vengono attivate nella modalità scelta dall’utente. In caso di incompatibilità del salvataggio RPG, mantenere disponibile il percorso per recuperare i dati personali.

Disabilitare la copia cloud automatica dei dati privati ed escluderli esplicitamente dalle regole di estrazione e trasferimento previste per le diverse versioni Android. Verificare il trasferimento diretto tra telefoni Samsung. Su alcuni dispositivi la sola impostazione allowBackup non esclude quel canale. Alla cancellazione del profilo rimuovere anche indici, chiavi, avvisi, cache e copie interne. Informare che gli archivi già esportati restano nella destinazione scelta.

Fonti Android per [documenti e file](https://developer.android.com/training/data-storage/shared/documents-files), [migrazioni Room](https://developer.android.com/training/data-storage/room/migrating-db-versions), [backup di sistema](https://developer.android.com/identity/data/autobackup), [Keystore](https://developer.android.com/privacy-and-security/keystore) e [autenticazione locale](https://developer.android.com/identity/sign-in/biometric-auth).

## 8. Prestazioni e collaudo sul dispositivo

### Budget della prima arena

| Voce | Eco | Standard | Fluidità |
|---|---|---|---|
| Cadenza e intervallo grafico | 30 FPS, 33,33 ms | 30 FPS, 33,33 ms | 60 FPS, 16,67 ms su prova successiva |
| Superficie interna di riferimento | 960 × 540 | Fino a 1280 × 720 | Partire dalla configurazione che ha superato la prova |
| Particelle contemporanee | 30–60 | 80–150 | Conservare o ridurre in base alla misura |
| Livelli decorativi | Statici | Fino a 2–3 piani con movimento lieve | Conservare la leggibilità e limitare il costo |
| Ingressi, collisioni, pericoli, tempi | Invariati | Invariati | Invariati |

Sullo schermo lungo, mantenere il campo tattico interamente visibile e immutato. Riservare lo spazio aggiuntivo ai margini illustrati e ai comandi, rispettando fotocamera e aree di sistema. Evitare stiramento e ritaglio di attacchi. Testo e comandi restano alla risoluzione nativa. Con movimento ridotto eliminare parallax, scuotimenti e lampi intensi in ciascun profilo.

**Conto di memoria di esempio.** Una pagina RGBA 2048 × 2048 contiene 16 MiB. Due pagine da 2048 più due da 1024 richiedono 40 MiB. Due superfici colore 1280 × 720 a quattro byte per pixel aggiungono circa 7,03 MiB. La stessa coppia a 960 × 540 vale 3,96 MiB. Questi valori derivano dal numero di pixel ed escludono buffer di presentazione, memoria di profondità, copie CPU, livelli mipmap, driver, runtime, suono e UI. Non equivalgono al PSS del processo. Il passaggio da Standard a Eco riduce del 43,75% i pixel interni per passaggio.

Caricare solo la scena attiva, ridurre gli sfondi trasparenti sovrapposti, raggruppare il disegno per atlas rispettando l’ordine di profondità stabilito dal punto di appoggio dei personaggi, escludere fuori campo e riusare i contenitori di proiettili ed effetti. Evitare che la transizione mantenga contemporaneamente due scene complete. Le immagini del calendario non devono costringere a caricare l’atlas della battaglia.

| Misura | Obiettivo del dossier e proposta di lettura |
|---|---|
| Avvio e ingresso | Oggi utilizzabile entro 3 s da avvio a freddo. Arena controllabile entro 3 s con cache pronta. Rilevare a parte il primo ingresso assoluto |
| Fotogrammi | Almeno 95% degli intervalli di presentazione entro circa 33,33 ms dopo il riscaldamento, separatamente in Eco e Standard. Registrare la precisione del timer e la tolleranza tecnica prima della prova |
| Memoria | Fascia obiettivo di picco PSS 250–400 MB. Mirare al margine basso e trattare oltre 400 MB come soglia di revisione. Anche sotto soglia indagare una crescita persistente tra scene |
| Peso | Obiettivo 100–180 MB per il nucleo. Riportare AAB, APK per ABI, trasferimento, installazione e dati creati separatamente |
| Audio | 5–10 MB compressi desiderati, tetto provvisorio 20 MB. Memoria audio incrementale indicativa entro 12 MB. Da 4 a 8 effetti simultanei, 2 posti riservati ai segnali tattici |
| Inattività | Nessuna simulazione, decodifica o produzione continua di fotogrammi in background. Oggi e agenda statiche non attivano la superficie 2D |

### Sequenza di prova ripetibile

1. **Preparazione.** Annotare modello esatto, Android e One UI, RAM, spazio, data, build release, ABI, configurazione grafica, seed degli incontri, stato della batteria, temperatura ambiente, luminosità, refresh, risparmio energetico, connettività e alimentazione. Usare dati fittizi, condizioni iniziali comparabili e modalità aereo per la prova offline. Conservare una build profilabile equivalente per le tracce.
2. **Produttività.** Proporre dieci avvii per configurazione a processo chiuso, con archivio piccolo e con archivio sintetico di 10.000 occorrenze. Misurare prima visualizzazione e prima interazione utile con Macrobenchmark e tracce applicative. Riportare dati grezzi, mediana, 95° percentile e massimo. Controllare scorrimento, ricerca, pianificazione e assenza di caricamento GL.
3. **Arena.** Separare il riscaldamento, poi ripetere una sequenza controllata per almeno 20 minuti in ogni profilo Eco e Standard. Alternare l’ondata comune e quella del boss. Eseguire anche il caso limite di tre comuni oppure un boss, con venti proiettili e il massimo di effetti del profilo. Rilevare tempi di caricamento a cache fredda e calda.
4. **Cadenza.** Correlare tracce Perfetto, eventi della simulazione e tempi della superficie di gioco effettivamente presentata. Verificare che gli strumenti osservino anche la superficie OpenGL. I tempi delle sole viste Android possono ometterla. Riportare FPS medi, percentili 50, 95 e 99 dei tempi, percentuale entro soglia, stalli massimi e 1% low. Definire quest’ultimo come 1000 diviso la media in millisecondi dell’1% di intervalli più lenti. Separare le pause volontarie e i caricamenti e segnalare ogni intervallo escluso.
5. **Stabilità.** Registrare PSS con dumpsys meminfo alle tappe e con campionamento cadenzato, memoria nativa e grafica quando disponibili. Confrontare inizio e fine della prova, picchi, temperatura o stato termico esposto dal sistema, energia o variazione di carica. Segnalare granularità e limiti dei contatori disponibili. Un indicatore percentuale grossolano non basta per dedurre l’autonomia.
6. **Interruzioni.** Eseguire almeno dieci cicli Oggi → Regno → arena → Oggi per configurazione. Includere blocco schermo, rotazione, chiamata, perdita del focus audio, notifica con completamento, revoca dei permessi, perdita del contesto GL, rimozione del processo e ripresa. Confrontare ricevute e stato dell’arena. Tracciare memoria residua al ritorno a Oggi e numero di sessioni attive.
7. **Decisione.** In caso di calo persistente o avviso termico, interrompere la prova e lasciare raffreddare. Individuare il costo, ridurre prima risoluzione, texture residenti e particelle, poi ripetere lo stesso scenario. Provare Fluidità solo dopo Standard stabile. Se disponibili, ripetere le verifiche di base su un telefono meno potente e su tablet.

Per il suono adottare un solo coordinatore. In agenda interrompere ogni coda musicale, consentire solo ambienza facoltativa o silenzio. Rilasciare il focus all’uscita, rispettare la perdita temporanea o permanente e impedire riprese autonome in background. Dopo l’approvazione dei materiali misurare latenza dei segnali, riprodurre dieci cicli completi per loop e verificare cuffie, altoparlante mono, volume basso e gioco senza suono. In assenza di audio, contrassegnare queste prove come non eseguite.

Fonti per [misure di avvio](https://developer.android.com/topic/performance/benchmarking/macrobenchmark-metrics), [limiti delle misure di rendering](https://developer.android.com/topic/performance/issues/render), [ciclo di vita libGDX](https://libgdx.com/wiki/app/the-life-cycle) e [focus audio](https://developer.android.com/media/optimize/audio-focus).

### Scheda da compilare per ogni esecuzione

| Identificativo | Condizioni e percorso | Risultati da allegare |
|---|---|---|
| A54-O | Avvio e agenda | Serie degli avvii, tempi di utilizzo, PSS, eventuali blocchi |
| A54-E | Eco, 20 minuti dopo riscaldamento | Traccia, distribuzione dei tempi, 1% low, PSS, termica, carica |
| A54-S | Standard, stesso scenario | Stesse misure e differenze rispetto a Eco |
| A54-C | Almeno dieci cambi scena | Stato e memoria per passaggio, confronto ricevute, perdita del contesto |
| A54-F | Fluidità, solo se ammessa | Esito sui 16,67 ms e impatto su stabilità ed energia |

Ogni riga richiede ID della build, file di misura, condizioni, esito e motivazione. **Nessuna riga dispone ancora di misure.**

## 9. Criteri di accettazione e priorità dei rischi

| Prova pianificata | Criterio osservabile | Traguardo |
|---|---|---|
| Creare, duplicare, spostare e archiviare un’attività mentre l’app è offline | Identità distinte, stato e ordine conservati dopo riavvio. La duplicazione non eredita la ricevuta della fonte | Fase 1 |
| Ricevere due comandi da Oggi e notifica, annullare, spendere, ripetere | Ogni effetto ha una sola ricevuta valida. Rettifiche tracciabili, saldo disponibile non negativo | Fase 1 |
| Provare una serie nei due cambi d’ora, un viaggio, la modifica della singola data e di tutte le successive | Stessa occorrenza per il rinvio, nessun doppio vantaggio o addebito. La vista segnala il fuso | Fase 1 |
| Simulare la scadenza con e senza grazia, proroga, vincolo e sospensione. Riaprire due volte dopo assenza prolungata | Un solo esito economico per occorrenza. I periodi esclusi rimangono tali. Gli esiti dubbi sono verificabili | Fase 1 |
| Negare, concedere e revocare separatamente notifiche e allarmi esatti. Riavviare e provare Doze, posticipo e silenzio | Modalità effettiva visibile, promemoria ricostruiti quando consentito, nessuna duplicazione o falsa promessa di precisione | Fase 1 |
| Interrompere un’importazione, saturare lo spazio, usare una versione futura o una passphrase errata | Archivio precedente integro. Diagnosi leggibile. Possibilità di recuperare solo l’agenda da una copia personale valida | Fase 1 |
| Cambiare schema con esempi di tutte le versioni pubblicate, poi esportare e riaprire | Relazioni, contatori, allegati inclusi e ricevute coerenti. Nessuna cancellazione automatica | Prima di ogni aggiornamento |
| Verificare TalkBack, caratteri ingranditi, contrasto, orientamento, assenza di suono e movimento ridotto | Tutte le operazioni quotidiane e l’incontro assistito completabili senza segnali esclusivamente cromatici o acustici | Fasi 1–2 |
| Ripetere gli stessi input con profili diversi, interrompere durante la Frattura e tornare dopo un minuto | Stesso esito logico, passi e consumi invariati in pausa, un solo proprietario della sessione | Fase 2 |
| Tentare due usi dell’ultima pozione, arrestare il processo durante una perdita o al premio finale | Una sola spesa o perdita. Nessun bottino intermedio duplicato. Nessuna modifica indesiderata ai documenti personali | Fase 2 |
| Provare morte protetta e non protetta, riavviare e ripetere l’ultimo evento | Una sola transizione valida per ciclo vitale. Il memoriale conserva l’identità | Fase 2 |
| Verificare resurrezione, dungeon, eventi astronomici, Ordini e premi narrativi | Un solo rituale per ciclo e una sola ricompensa per evento. Stanza e percorso ripristinabili dopo interruzione | Fasi 3–4 |
| Confrontare profili economici a breve e lungo termine | Individuare stalli, inflazione e percorsi di recupero per costanza, rarità o abbondanza di attività, accumulo, sconfitte, magia proibita, lutto e ritorno | A ogni revisione delle regole |

**Risoluzione dei rischi in ordine di priorità**

1. Bloccare la distribuzione se una prova può perdere dati reali, duplicare perdite o impedire un ripristino valido. Conservare riproduzione, copia di prova e revisione del regolamento.
2. Correggere prima del gioco i promemoria obsoleti, l’interpretazione della grazia e gli errori di accessibilità delle azioni quotidiane. Una simulazione economica non dimostra l’affidabilità del sistema Android.
3. Prima di aumentare gli asset risolvere eventuali conflitti tra comando esterno e sessione attiva, perdita di contesto, cadenza irregolare o pressione termica. Se necessario ripetere il confronto dei renderer.
4. Prima di aggiungere regioni, tenere sotto controllo numero di combinazioni grafiche, versioni di catalogo, compatibilità dei salvataggi e provenienza dei materiali. Una nuova versione deve saper riaprire una sessione precedente o proporre una migrazione conservativa esplicita.

**Decisioni tecniche ancora aperte.** Confermare l’architettura candidata e il confronto tra renderer, la gestione dei tempi ambigui e degli storni, il formato di copia portabile e la politica di aggiornamento dei salvataggi. Dopo le misure stabilire requisiti minimi, profilo predefinito e disponibilità di Fluidità. Per la distribuzione separare le chiavi di prova da quelle di rilascio, custodirle fuori dal repository e definire proprietario, recupero e procedura di firma.
