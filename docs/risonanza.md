# ARCANUM · Risonanza

**Guida Android 0.3.0** · [Musica](audio.md) · [Vincoli](vincoli.md) · [Collegamento per GPT privato](../bridge/README.md)

## Aggiornamento

La versione richiede Android 8 o successivo. Prima di aggiornare, esporta una copia cifrata da **Impostazioni → Dati locali** e custodisci la password. Su Samsung scarica lo ZIP, apri **Archivio → Download**, scegli **Estrai** e apri il file APK. Installa l’aggiornamento sopra la versione precedente. Se disinstalli ARCANUM, Android rimuove i dati locali.

## Ascoltare il tema

In **Regno** e nel dialogo con Livia ascolti **Il primo lume**, il nuovo tema originale di ARCANUM. Per sentirne l’inizio senza lasciare le impostazioni, usa **Suoni e musica → Ascolta il tema**. **Le ampolle di mezzanotte** accompagna Magia e Profilo. **Il Custode d’ossidiana** inizia in arena quando fai partire lo scontro. La Sospensione Astrale mette in pausa la musica di battaglia.

Nel gioco puoi sentire la Forgia, il consumo di una pozione e i segnali del combattimento. L’avviso visivo continua a indicare l’attacco imminente anche in silenzio. In Oggi, Agenda, Rituali, editor e Oracolo la sola opzione sonora è la pioggia, inizialmente disattivata. Le preferenze audio rimangono sul telefono e sono separate dalle copie cifrate dell’agenda.

## Rendere vincolante un impegno

Crea o modifica un’attività, un rituale o un appuntamento. Imposta data e ora, attiva **Vincolante**, scegli eventuali minuti di grazia e controlla la perdita prevista prima di confermare. Un appuntamento già salvato come facoltativo rimane tale.

| Tipo | Cosa fare entro il termine |
|---|---|
| Attività | Completa la voce. Le spunte della checklist indicano l’avanzamento. |
| Rituale | Registra la quantità prevista per quella data oppure segna l’obiettivo come raggiunto. |
| Appuntamento | Registra la partecipazione. Vale l’ora d’inizio più l’eventuale grazia. La durata indica lo spazio occupato in agenda. |

Per una prova d’orchestra dalle 20.15 alle 21.30 con dieci minuti di grazia, il termine è alle 20.25. L’appuntamento può comportare una penalità, senza premi XP. Riaprire un impegno vincolante quando il termine è trascorso può far scattare la penalità. La [guida ai vincoli](vincoli.md) contiene i valori per grado e le regole per le ripetizioni.

## Pianificare con ChatGPT senza server

In **Oggi** scorri oltre gli impegni fino a **Oracolo → Pianifica con ChatGPT**. La modalità manuale funziona con una conversazione ChatGPT e non richiede una chiave API.

1. Scrivi la richiesta. Per creare nuove voci puoi lasciare vuota la selezione. Per modificare voci esistenti, apri **Impegni da condividere**, cerca il titolo e seleziona solo ciò che serve.
2. Tocca **Prepara richiesta**. Apri **Dati da condividere** per leggere esattamente il testo in uscita. Fino a qui ARCANUM non ha inviato nulla.
3. Tocca **Copia richiesta**, incolla il testo in ChatGPT e invialo. In alternativa usa **Condividi richiesta** se ChatGPT compare fra le destinazioni Android.
4. Copia la risposta JSON completa. Torna nella richiesta aperta e incollala in **Risposta JSON di ChatGPT**, oppure scegli ARCANUM come destinatario della condivisione di testo. Non chiudere la richiesta durante il passaggio da un’app all’altra.
5. Tocca **Verifica proposta**. Confronta date, orari, avvisi, modifiche alle serie e rischi. Se un vincolo è coinvolto serve anche **Accetto i vincoli**. Solo **Applica modifiche** salva le voci nel telefono.
6. Per correggere una proposta usa **Torna alla richiesta** e chiedi a ChatGPT una nuova risposta per la stessa sessione. Se una voce è cambiata nel frattempo, prepara una nuova richiesta.

| Da Oggi | Il controllo prima del salvataggio |
|:---:|:---:|
| ![Accesso all’Oracolo](risonanza/ingresso.webp) | ![Esempio di appuntamento con vincolo](risonanza/oracolo.webp) |

### Esempi di richiesta

> Organizza tre attività di studio per la prossima settimana, lunedì, mercoledì e venerdì alle 18. Lascia libero il martedì. Imposta un avviso dieci minuti prima e rendi vincolante solo la prima.

> Sposta soltanto l’occorrenza di giovedì del rituale settimanale Lettura a venerdì. Mantieni le altre date e l’obiettivo di venti pagine.

> Crea un appuntamento Prova orchestra per martedì prossimo alle 20.15, durata 75 minuti. Rendilo vincolante con dieci minuti di grazia.

## Collegamento diretto facoltativo

L’app contiene il client. Il [servizio privato](../bridge/README.md) richiede un indirizzo HTTPS raggiungibile, due credenziali diverse e la configurazione descritta nella sua guida. Non è stato pubblicato un server con accesso alla tua agenda. Una normale conversazione ChatGPT non può leggere autonomamente l’archivio Android.

- **GPT personale con Actions**. Dopo la preparazione, apri **Collegamento diretto**, inserisci indirizzo e token dispositivo e scegli **Condividi con il mio GPT**. Chiedi al GPT privato configurato di leggere la selezione e proporre un piano. Sul telefono scegli **Recupera proposta**. Dopo il recupero l’app chiede al servizio di revocare la condivisione. Puoi usare **Revoca condivisione** anche prima.
- **Assistente dentro l’app**. Con una chiave API OpenAI configurata esclusivamente sul servizio, scegli **Chiedi all’assistente**. Il servizio invia il testo selezionato a Responses e restituisce il piano. I costi API dipendono dal progetto OpenAI usato dal servizio.
- **MCP**. Il servizio offre strumenti facoltativi per client che supportano il trasporto HTTP e un token Bearer statico. Per il GPT privato si usa lo schema Actions. Il servizio non implementa OAuth.

## Cosa può vedere e modificare l’assistente

Sul telefono i 30 minuti della sessione decorrono da **Prepara richiesta**, anche se condividi il testo più tardi. Ogni voce riceve un riferimento temporaneo come T1. Si condividono la richiesta, data corrente e fuso del profilo e, per le sole voci selezionate, tipo, titolo, calendario, durata, obiettivo, priorità, vincolo, grazia, avvisi e fino a dodici eccezioni recenti per voce. Non sono inclusi identificativi locali, note, checklist, tag, progetto esistente, statistiche o progressi del personaggio. Evita di scrivere dati riservati nei titoli e nella richiesta. I dati copiati negli appunti o inviati ad altre app dipendono anche dalle loro regole.

Puoi selezionare fino a 30 voci e ricevere fino a 20 operazioni. Si possono creare impegni, aggiornare i dati di pianificazione di una voce o di una serie e spostare la data di una singola occorrenza. Ogni voce esistente può comparire una volta. Controlla le sovrapposizioni con gli impegni che non hai condiviso.

L’assistente non può cancellare o completare attività, assegnare XP o accedere al database. Il telefono verifica sessione, selezione, orari e vincoli prima del salvataggio. I cambiamenti vengono registrati insieme in Room. Una proposta non valida non applica nemmeno la parte corretta.

La sessione e il token dispositivo rimangono in memoria. Se Android termina il processo, occorre ripartire da una nuova richiesta. La sessione del servizio scade dopo 30 minuti dalla condivisione. Uscire dall’app non revoca una condivisione già aperta. Revocare il servizio non cancella le copie già inviate a ChatGPT.

## Verifiche e limiti

- **170 test distinti superati**. Le regole di gioco e calendario hanno superato 72 test. Altri 79 test dell’app sono passati sia in debug sia in release. Per il servizio sono passati 19 test Python.
- **Agenda e gioco**. Robolectric ha eseguito il percorso dal prologo all’allenamento e l’importazione di un appuntamento vincolante. Il test di conferma rilegge il database prima e dopo l’applicazione. Le immagini mostrano Android simulato con dati di prova.
- **Collegamento**. In una prova HTTPS locale il client Kotlin ha inviato la richiesta al servizio Python e recuperato un piano di prova. Sono stati verificati consenso, blocco di una seconda applicazione, revoca e rifiuto dell’accesso dopo la revoca. Le due configurazioni Docker sono state controllate con credenziali fittizie. Il ruolo del GPT e le risposte di OpenAI sono stati simulati. Non sono stati pubblicati servizi né usati account personali.
- **APK di prova**. Il pacchetto ottimizzato occupa 9.657.434 byte. Ha la stessa firma interna della 0.1.0 e della 0.2.0. Sono stati controllati firma, allineamento e contenuto dei 13 file audio, delle 10 illustrazioni e dei due font. Il nuovo permesso Internet serve al collegamento diretto. Lint ha rilevato zero errori e sette avvisi su versioni delle dipendenze, preferenze e riferimento al contesto Android. Il gestore audio trattiene il contesto dell’applicazione.
- **Da provare sul telefono**. Restano da verificare installazione su Galaxy A54, resa e latenza dell’audio reale, passaggio fra le due app e collegamento con un GPT privato configurato su un dominio HTTPS.
