# ARCANUM · Rapporto della versione 0.1.0

**Fase 1 · Build per prove interne** · [Guida all’uso](uso-fase-1.md) · [Avvio e compilazione](../README.md)

La prima versione Android copre il ciclo descritto al §84 del Master 4.0. Si può creare un impegno reale, completarlo, leggere l’effetto sul personaggio, riaprirlo e recuperare l’archivio. I dati restano sul telefono. Le verifiche su un Galaxy A54 fisico rimangono aperte.

## Registro delle modifiche

| Modulo | Implementazione | Confine attuale |
|---|---|---|
| 1A · Archivio | Room v1 con quattro tabelle. Attività, avanzamento dell’occorrenza, profilo e registro vengono aggiornati nella stessa transazione. Una lettura a freddo lascia intatte le righe invariate. | Un profilo per installazione. Il modello in memoria comprende l’intera cronologia. |
| 1B · Agenda | Oggi con ritratto statico, Agenda con quattro viste, Rituali, Profilo e Impostazioni. Creazione rapida, checklist, note, tag, progetto, ricerca, archiviazione e duplicazione. | Le sottoattività sono passaggi della checklist. Progetto è un campo di raggruppamento. |
| 1B · Progressione | Otto statistiche, XP, livello corrente e massimo storico, oro, essenza, mana, corruzione, quattro difficoltà, anteprima e registro. | Solo economia legata agli impegni. Le formule restano provvisorie. |
| 1C · Scadenze | Ricorrenze, spostamento di una singola data, fasce di silenzio, posticipo, canali locali, sospensioni e recupero dei vincoli scaduti. | Gli allarmi dipendono dal sistema. Le penalità vengono calcolate alla successiva riconciliazione, anche alla riapertura. |
| 1D · Recupero | Copia cifrata locale con password, verifica preliminare, aggiunta della sola agenda, sostituzione integrale e azzeramento con conferma. | Formato v1, massimo 16 MiB per copia. Senza password il file non è recuperabile. |

## Decisioni tecniche

**D01 · Architettura adottata per la prova.** L’autorizzazione copre lo sviluppo della Fase 1 e la pubblicazione su GitHub. Il modulo [domain](../domain/src/main/kotlin/it/arcanum/domain) è Kotlin/JVM indipendente da Android. `Engine.apply` riceve lo stato, un comando e il tempo in millisecondi, quindi restituisce lo stato risultante. [Store](../app/src/main/java/it/arcanum/Store.kt) serializza i comandi provenienti sia dall’interfaccia sia dalle notifiche. Pubblica lo stato solo dopo la transazione Room. Il profilo include preferenze e sospensioni. I soli identificativi di consegna temporanei rimangono separati in SharedPreferences per evitare di riproporre gli avvisi già mostrati.

**D02 · Regole di prova.** Un’attività nuova parte facoltativa, al grado II e con priorità bassa. La difficoltà iniziale è Arcimago. Il motore applica le fasce giornaliere alla somma degli XP lordi e accredita la differenza tra i totali prima e dopo l’azione. Gli XP del singolo premio vengono troncati all’intero, le perdite vengono arrotondate all’intero più vicino e la corruzione cambia dopo ciascun esito. Lo storno conserva il massimo livello storico e un nuovo completamento recupera il valore della ricevuta originaria. Una spesa già effettuata può lasciare una rettifica da compensare con gli accrediti successivi. La taratura definitiva rimane aperta.

**Identità e scadenze.** Ogni occorrenza è identificata dall’ID della voce e dalla data originaria. Il fuso è salvato nell’impegno. La riprogrammazione mantiene la chiave e la modifica della checklist conserva solo le corrispondenze univoche. Due azioni contemporanee sulla stessa voce producono un unico accredito. I promemoria anticipati di un periodo futuro consentono il posticipo. Il comando di completamento diventa disponibile all’apertura del periodo.

**Dati personali.** Il manifest non richiede Internet. I file locali usano lo spazio privato dell’app e sono esclusi dal backup automatico Android. Il database Room non ha una seconda cifratura applicativa. La copia manuale usa AES-256-GCM e PBKDF2-HMAC-SHA256 con 600.000 iterazioni, sale e nonce casuali. La destinazione è scelta nel selettore di documenti Android e può dipendere da un fornitore esterno. Per mantenere ogni copia offline scegliere una cartella locale. L’app rifiuta una singola riga JSON oltre 1 MiB durante la transazione, per evitare una successiva lettura impossibile su Android.

## Verifiche automatiche

Ambiente Linux, JDK 17, Android SDK 36, Build Tools 35.0.0. Il wrapper usa Gradle 8.13 con verifica SHA-256. I test Android sono eseguiti con Robolectric, API 34. La prova della schermata principale usa il rendering nativo di Robolectric, lingua italiana, dimensioni simulate di 411 × 891 dp e densità xhdpi.

| Suite | Prove | Casi coperti |
|---|---:|---|
| EconomyTest | 11 | Gradi e difficoltà, soglie, fasce XP, debiti, serie, storni e storico |
| ScheduleTest | 19 | Ricorrenze, ora legale, date spostate, sospensioni, penali, modifiche e assenze |
| EditorTest e EditorUiTest | 9 | Comandi dell’editor, creazione, modifica con spunta conservata e accettazione del rischio |
| MainActivityTest | 1 | Avvio, creazione, spunta, riapertura, verifica del saldo e passaggio tra le quattro schede |
| RemindersPlanTest | 9 | Anticipi, fusi, quiete, grazia, allarmi da escludere e posticipo |
| RemindersAndroidTest | 6 | Notifiche private, autorizzazioni, riepilogo, allarmi approssimativi, riavvio simulato e comandi obsoleti |
| BackupTest | 5 | Recupero con password, errore di password, manomissione, file troncato e importazione parziale |
| StoreTest | 5 | Database chiuso e riaperto, due completamenti simultanei, ripristino, errore dell’allarme e scritture rifiutate |

La prova di integrità provoca intenzionalmente un errore SQL prima della scrittura nel registro. Riaprendo il database, profilo e avanzamento devono coincidere con lo stato precedente. Anche la sostituzione con una voce troppo grande deve lasciare leggibile la copia locale.

**65 prove distinte superate, nessun errore e nessuna prova saltata.** Sono stati verificati i 30 casi del dominio e i 35 dell’app. I 35 casi dell’app sono passati sia sulla variante debug sia sulla variante release. La schermata vuota per le prove isolate dell’editor viene registrata solo in Robolectric. Il comando eseguito è `./gradlew test :app:assembleDebug :app:assembleRelease :app:lintDebug --continue --max-workers=2`.

Android Lint ha segnalato zero errori e 14 avvisi. Sono suggerimenti sugli aggiornamenti disponibili e sull’uso di una funzione KTX. Per le ricevute delle notifiche viene controllato esplicitamente l’esito di `commit()`.

Entrambi gli APK sono stati compilati. La variante release rimane senza firma di distribuzione. L’APK di prova fornito separatamente usa la firma di debug. Il controllo con `apksigner` conferma la firma v2, `zipalign` conferma l’allineamento e `aapt` riporta il pacchetto `it.arcanum`, minimo API 26 e target API 36. La verifica del contenitore ZIP non rileva errori.

| APK di prova consegnato | Valore |
|---|---|
| Nome | `ARCANUM-0.1.0-debug.apk` |
| Dimensione | 24347314 byte |
| SHA-256 | `f93fdf938c1fe54d113f0fe4414abcb5b5467a5b2d608ae2f260c9e31045adb3` |

Per ripetere i controlli dalla radice del progetto usare il comando nel [README](../README.md). I risultati XML sono in `domain/build/test-results/test` e `app/build/test-results/testDebugUnitTest`. Le immagini di esempio vengono salvate in `app/build/reports/screens`. Le copie in [schermate](schermate) provengono dal test, senza ridisegno.

## Dipendenze e provenienza

Le versioni effettive sono dichiarate negli script [principale](../build.gradle.kts), [Android](../app/build.gradle.kts) e [dominio](../domain/build.gradle.kts). La tabella riassume le licenze dichiarate nei metadati Maven delle dipendenze principali.

| Componenti | Versione | Licenza dichiarata |
|---|---|---|
| Android Gradle Plugin, Kotlin e KSP | 8.13.2, 2.3.20 e 2.3.6 | Apache 2.0 |
| Compose BOM, Material 3 e Material Icons Extended | 2025.10.01, 1.4.0 e 1.7.8 | Apache 2.0 |
| Activity Compose, Core KTX, Lifecycle e Room | 1.11.0, 1.17.0, 2.9.4 e 2.8.4 | Apache 2.0 |
| Kotlinx Serialization JSON e Coroutines Android | 1.9.0 e 1.10.2 | Apache 2.0 |
| Robolectric e JUnit per i test | 4.16 e 4.13.2 | MIT ed EPL 1.0 |

Le illustrazioni statiche ART-001 e ART-004 provengono dagli studi generati per ARCANUM con OpenAI. I file dell’app coincidono per SHA-256 con quelli del [manifest della Fase 0](manifest-concept.csv). Noto Serif è incluso con [licenza SIL OFL](../app/src/main/res/raw/noto_license.txt), consultabile anche nelle impostazioni. Non sono presenti musica o effetti sonori. Prima di distribuire una release pubblica rimangono da rivedere le attribuzioni di tutte le dipendenze transitive e le condizioni definitive degli asset.

## Prove aperte e lavoro successivo

1. **Telefono fisico.** Nessun dispositivo risultava collegato ad ADB. Sul Galaxy A54 occorre misurare avvio, memoria, fluidità, consumi, font grandi e TalkBack. Verificare anche la consegna puntuale con schermo spento, risparmio energetico, riavvio, cambio di fuso e autorizzazioni revocate.
2. **Recupero.** Eseguire un ciclo di esportazione e ripristino tramite il selettore di documenti del telefono, con copia fuori dal dispositivo. Verificare interruzione del processo, archivio molto esteso e migrazioni prima di cambiare schema. La versione 1 non dispone di uno schema precedente da migrare.
3. **Produttività.** Restano da estendere sottoattività autonome, gestione dei progetti, operazioni multiple, allegati locali e widget. Il calendario è interno ad ARCANUM.
4. **Fase 2 e decisioni D03–D07.** Confrontare i motori di disegno, quindi verificare una porzione di Aetherion con avatar, famiglio, magia, alchimia e un’arena. Restano aperti controlli, grafica, bilanciamento e approvazione audio. La prova di carico da venti minuti appartiene a quella fase. Vedi il [piano di produzione](produzione.md).
