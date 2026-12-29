# ARCANUM · Vincoli in agenda

**Versione 0.3.0 per Android.** In questa versione anche un appuntamento può essere vincolante. Gli appuntamenti salvati prima dell’aggiornamento restano facoltativi. Le indicazioni seguenti aggiornano la [guida della prima fase](uso-fase-1.md).

## Scegliere il vincolo

1. Crea o modifica un’attività, un rituale o un appuntamento. Imposta data, ora e fuso. Una voce con solo la data resta facoltativa.
2. Attiva **Vincolante** se vuoi assumere l’impegno. Se ti serve un margine, imposta la grazia in minuti. Il valore zero fa coincidere il limite con l’orario indicato.
3. Controlla il grado, la statistica coinvolta e le perdite previste. Per una serie verifica anche ripetizioni e data finale. Conferma la scelta.

| Voce | Orario di riferimento | Quando è rispettata | Premio per il completamento |
|---|---|---|---|
| Attività | Scadenza | Quando completi l’attività. Le sole spunte nella checklist segnano l’avanzamento. | Una volta per occorrenza |
| Rituale o abitudine | Scadenza della singola occorrenza | Quando le quantità registrate raggiungono l’obiettivo o lo dichiari raggiunto | Una volta, anche superando l’obiettivo |
| Appuntamento | Inizio dell’appuntamento | Quando lo segni come completato | Nessuno, anche se vincolante |

Il vincolo aggiunge la possibilità di una penalità. I premi ordinari delle attività e delle abitudini restano disponibili anche scegliendo **facoltativo**. Un appuntamento rispettato non aumenta XP, oro, essenza o statistiche e non sblocca il Cortile.

## Tre esempi

**Lezione dalle 18 alle 19 e 30.** Con dieci minuti di grazia hai tempo fino alle 18 e 10 esatte. Dal millisecondo successivo scatta l’insuccesso. La durata di 90 minuti descrive l’occupazione in agenda. Per misurare la fine della lezione puoi invece impostare un’attività con quella scadenza. Evita di accettare due vincoli per lo stesso risultato.

**Leggere venti pagine.** Registra otto pagine e poi dodici. Se raggiungi venti entro il termine ottieni un premio. Un’altra pagina porta il totale a ventuno. Se invece il termine passa dopo le prime otto, quelle otto rimangono nel conteggio. Le dodici successive completano l’occorrenza in ritardo, senza nuovo premio o recupero della serie consecutiva.

**Impegno alle 23 e 55.** Con dieci minuti di grazia il limite cade alle 00 e 05 del giorno dopo. Per una sospensione conta la data dell’impegno, anche se la grazia attraversa la mezzanotte. Se hai riprogrammato la voce conta la nuova data. La ripetizione segue l’ora locale nel fuso scelto, compresi i cambi d’ora. Un orario inesistente avanza della durata del salto e per un orario ripetuto vale la prima occorrenza.

## Cosa perdi

Queste sono le perdite teoriche in **Arcimago**. PC indica i punti crescita della statistica selezionata.

| Grado | XP | Oro | PC | Corruzione |
|---|---:|---:|---:|---:|
| I | −8 | −2 | −1 | +2 |
| II | −16 | −5 | −2 | +3 |
| III | −32 | −10 | −3 | +5 |
| IV | −60 | −18 | −5 | +8 |
| V | −120 | −36 | −10 | +12 |

In Adepto le perdite valgono il 50%, in Magister il 75% e in Hardcore il 150%. Le quantità intere sono arrotondate all’intero più vicino, a metà verso l’alto. La corruzione conserva le frazioni. Al grado III in Magister, per esempio, la perdita è di 24 XP, 8 oro e 2 PC, con 3,75 punti di corruzione in più. La difficoltà viene fissata quando accetti il vincolo.

Il registro mostra la variazione effettiva. Se hai solo 4 oro, una penalità teorica di 10 ti lascia a zero e non crea un debito di 6. La corruzione può attivare [Chronos o l’Eclissi](avventura.md#corruzione-e-salute-di-nox).

## Riprogrammare, sospendere e correggere

- **Posticipare un avviso** sposta solo il promemoria. Disattivare le notifiche o chiudere l’app lascia il vincolo in vigore. L’app controlla le scadenze anche alla riapertura.
- **Riprogrammare** sposta un’occorrenza ancora aperta e conserva checklist e quantità. La nuova scadenza deve essere ancora disponibile. Se due date di una stessa serie finiscono nello stesso giorno, rimangono due impegni distinti.
- **Serie vincolanti**. Puoi registrare il completamento a partire dalla più tarda fra data originale e data riprogrammata. Non puoi anticipare la scadenza prima dell’inizio del periodo. Una voce singola si può completare anche in anticipo.
- **Modificare una serie** cambia la pianificazione comune. Se cambi l’orario dalle 18 alle 8 alle 11 del mattino, l’app non ti addebita la scadenza delle 8 già trascorsa. Anche l’attivazione del vincolo su una serie esistente esclude i termini già passati. Per una singola voce aperta scegli un termine ancora valido.
- **Sospendere** protegge le date coperte, estremi inclusi, sulla singola voce o sull’intera agenda. Un periodo sospeso è neutro per la serie. Riprendendo prima del previsto, le occorrenze già registrate come sospese rimangono protette.
- **Registrare in ritardo** annota il completamento e conserva la penalità. Neppure una modifica successiva di grado, data o vincolo elimina un addebito già maturato.
- **Annullare il completamento** riapre la voce e storna un eventuale premio. Se il termine è passato, scatta la penalità anche per un appuntamento completato in tempo e poi riaperto. Se annulli una registrazione tardiva, ritorni allo stato di scadenza mancata senza pagare una seconda volta. Il conteggio di un rituale annullato torna a zero.

## Persistenza e verifiche

La chiave dell’occorrenza contiene l’identificativo della voce e la data originaria. Una riprogrammazione singola conserva la chiave e registra la data effettiva in `movedTo`. Il motore calcola l’orario base con `Engine.due` e l’ultimo istante vincolante con `Engine.cutoff`, passando in entrambi i casi la data effettiva. Un termine precedente all’attivazione non è esigibile.

Lo stato è aperto, completato, scaduto o sospeso. Un completamento tardivo è completato con `late = true`. Nelle vecchie copie il motore ricava questa informazione dalla ricevuta della penalità alla riconciliazione. Le copie della sola agenda mantengono le registrazioni senza ripagare la cronologia.

I test [BindingTest](../domain/src/test/kotlin/it/arcanum/domain/BindingTest.kt) verificano i tre tipi di voce, i limiti temporali, gli appuntamenti senza ricevuta di premio, gli spostamenti, le registrazioni tardive e i dati precedenti all’aggiornamento. [ScheduleTest](../domain/src/test/kotlin/it/arcanum/domain/ScheduleTest.kt) copre anche calendari, fusi, sospensioni e ripresa dopo un’assenza.
