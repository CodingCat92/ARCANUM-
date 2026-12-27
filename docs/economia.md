# ARCANUM · Economia, rischio e riconquista

**Fase 0 · Verifica numerica e proposte per Aetherion**

La progressione può regredire. L’agenda e la memoria dei traguardi restano integre. La domanda che orienta questa verifica è se un apprendista senza oro, mana o equipaggiamento possa riprendere il percorso attraverso impegni reali.

Il dossier consolidato del 27 dicembre 2026 stabilisce la precedenza delle fonti alle pp. 5–8. Il Master 4.0 definisce il gioco, la Game Economy Bible 1.0 (GEB, pp. 53–78) propone i valori, il Combat Design consolidato (CDD, pp. 79–83) adatta l’azione al tempo reale. I numeri restano da approvare. Qui **riferimento** indica una regola del dossier, **verifica** un calcolo riproducibile, **proposta** una scelta da mettere alla prova. I calcoli riguardano il modello matematico.

## 1. Tre decisioni che cambiano l’esperienza

| Evidenza | Rischio | Proposta |
|---|---|---|
| Il profilo Costante raggiunge il livello 10 al giorno 7, Equilibrato al giorno 11. | La sola XP può esaurire Aetherion prima di imparare le difese. | Conservare la curva. Richiedere anche il capitolo, la prova magica e il Custode per avanzare nella storia. Lasciare libera l’agenda. |
| A due sconfitte contro boss a settimana, il massimo giornaliero di Equilibrato in un anno è 1.079 oro. Il primo rituale di resurrezione costa 3.000. | Chi ripete incessantemente i tentativi può restare lontano dal rituale. | Rendere riconoscibile un percorso senza rischio bellico. Mostrare il costo della prossima sconfitta e il tempo di risparmio senza spedizioni. |
| Dopo il 7º giorno in crisi restano 42,7 HP al famiglio. Se nulla cambia, muore al giorno 11. | Un avviso alla sola soglia di 25 HP può arrivare tardi. | Preavviso con danno prossimo, opzioni di sospensione e purificazione. Presentare l’effetto dell’intervento prima di consumare risorse. |

[Scarica la serie giornaliera dei tre profili](verifica-profili.csv) · 1.095 righe di dati · separatore punto e virgola · virgola decimale. Le colonne delle perdite indicano quanto viene effettivamente sottratto, espresso in positivo. Le quattro colonne finali valgono 1 soltanto nel giorno dell’evento.

## 2. Un’azione reale, una sola ricompensa

### Bilancio della prima sessione

Riferimenti alle pp. 19, 21, 54–55, 60–61 e 81–82. Si parte a difficoltà Arcimago con statistiche a 10, bacchetta, tunica, due pozioni curative, rune elementari e un famiglio. «Leggere un capitolo» è una missione ordinaria, priorità bassa, senza serie, con corruzione a zero. La tabella mostra **saldi dopo ciascun passaggio**. La fornitura, il recupero MP, la ricetta e lo scontro a due ondate sono proposte.

| Passaggio | XP | Oro | Essenza | MP | Cosa cambia |
|---|---:|---:|---:|---:|---|
| Ingresso | 0 | 100 | 20 | 100 | Livello 1, Sapienza 10 |
| Lettura completata | 40 | 112 | 24 | 100 | 4 punti crescita su 20 per Sapienza, 8 XP aggiuntive al famiglio. Il mana è già pieno. |
| Creazione di Filo di brace | 40 | 24 | 10 | 100 | 88 oro e 14 essenza. La magia entra nel Grimorio. |
| Preparazione della pozione di mana | 40 | 8 | 10 | 100 | Spesi 16 oro, una goccia di rugiada e un fiore di vetroluna. |
| Lancio contro il Custode | 40 | 8 | 10 | 74 | 26 MP e 40 Risonanza. Il costo di creazione è già saldato. |
| Consumo della pozione | 40 | 8 | 10 | 100 | Recuperati 26 dei 30 MP possibili. |
| Vittoria | 52 | 83 | 25 | 100 | 12 XP disponibili su 100 nominali, 75 oro e 15 essenza. |

Una parata perfetta e tre attacchi a segno generano almeno 42 Risonanza. Il comune introduce le difese prima del boss. L’incontro assegna un solo bottino finale, come descritto nel [disegno dell’incontro](gioco.md). Il progresso di storia si registra una sola volta e qui non aggiunge XP. Alla fine della sessione rimangono una goccia di rugiada e una foglia di salvia stellata. Prima della vittoria gli 8 oro non bastano per preparare entrambe le pozioni. La scelta va mostrata in anticipo.

### Missioni e difficoltà

GEB §§3–6 e 15–16, Master §§19, 31 e 65. K indica punti di corruzione fra 0 e 100. PC indica punti crescita assegnati alla statistica dell’attività. Il bonus della serie e la priorità agiscono solo sull’esperienza.

| Grado | XP base | Oro | Essenza | PC | ΔK completata | Fallimento vincolante in Arcimago · XP / oro / PC / K |
|---|---:|---:|---:|---:|---:|---|
| I · Minore | 10 | 3 | 1 | 1 | −0,5 | −8 / −2 / −1 / +2 |
| II · Semplice | 20 | 6 | 2 | 2 | −1 | −16 / −5 / −2 / +3 |
| III · Ordinaria | 40 | 12 | 4 | 4 | −1,5 | −32 / −10 / −3 / +5 |
| IV · Impegnativa | 75 | 22 | 7 | 7 | −2,5 | −60 / −18 / −5 / +8 |
| V · Epica | 150 | 45 | 15 | 15 | −4 | −120 / −36 / −10 / +12 |

Un impegno facoltativo scaduto, una voce priva di scadenza vincolante e un’occorrenza sospesa non producono malus. Una sospensione non dà premi. Controllare scadenza, proroga, grazia e protezioni prima di applicare la singola perdita. La scelta della difficoltà vale in avanti. L’assistenza ai comandi e il profilo grafico non incidono sull’economia.

| Modalità | Penalità | Danni nemici | Premi bellici |
|---|---:|---:|---:|
| Adepto | ×0,50 | ×0,80 | ×0,85 |
| Magister | ×0,75 | ×0,95 | ×0,95 |
| Arcimago · predefinita | ×1 | ×1 | ×1 |
| Hardcore | ×1,50 | ×1,25 | ×1,15 |

**Proposta.** Congelare la versione delle regole e la difficoltà all’assunzione di un vincolo o alla partenza per la spedizione. Per le penalità discrete da missione arrotondare la perdita positiva all’intero più vicino, a metà verso l’alto, prima di sottrarla. Mantenere K frazionario. Prezzi, arrotondamenti e applicabilità dei moltiplicatori a durabilità, Eclissi e maledizioni richiedono convalida separata. I calcoli seguenti usano Arcimago.

### Formula e soglie

1. Si osservano la serie precedente della stessa abitudine e K prima della purificazione naturale. Priorità bassa, normale, alta e critica usano rispettivamente 1, 1,10, 1,20 e 1,30.
2. Calcolare il moltiplicatore M = P × (1 + 0,01 × min(serie, 20)) × (1 − 0,004K) × fattore maledizioni. Se M è inferiore a 0,40 riportarlo a 0,40. **XP lorda evento** = ⌊base × M⌋. In assenza di maledizioni il relativo fattore è 1.
3. Si applica il rendimento marginale al totale lordo giornaliero X delle attività reali. Su 0–300 si conserva il 100%, sui successivi 300 il 75%, sui successivi 400 il 40%, oltre 1.000 il 15%. Si indica con F(X) la somma di queste quote prima dell’arrotondamento.
4. **Proposta per evitare perdite di frazioni.** Accreditare ⌊F(X + XP lorda evento)⌋ − ⌊F(X)⌋. In questo modo 300 + 4 XP valgono 303 anche se gli ultimi quattro punti provengono da quattro accrediti distinti. Un malus non libera spazio nelle fasce giornaliere.
5. Oro, essenza e PC seguono la tabella. Aggiornare K e la serie soltanto dopo l’accredito. Conservare separatamente il giorno economico, la data locale destinata all’agenda e l’istante dell’evento.

**Controlli.** La scheda di p. 55 dà ⌊40 × 1,10 × 1,07 × 0,94⌋ = 44 XP, 12 oro, 4 essenza e 4 PC. Con K 100, priorità bassa e Chronos III, il prodotto 0,60 × 0,50 scende a 0,30. La soglia riporta la missione ordinaria a 16 XP prima del rendimento giornaliero. I valori interi di F a 300, 600, 1.000 e 1.100 sono 300, 525, 685 e 700. Passare da 290 a 330 accredita 32 XP, conservando la frazione nel totale giornaliero.

**Limite effettivo.** Cento missioni di grado I con P = 1, serie nulla e K = 0 danno ancora 685 XP, 300 oro, 100 essenza e 100 PC. Una sola epica dà 150 XP, 45 oro, 15 essenza e 15 PC. Il rendimento marginale da solo non impedisce la frammentazione. Per la prima prova si propone una sola ricompensa condivisa da progetto e checklist, una per occorrenza di abitudine al raggiungimento dell’obiettivo e nessun secondo premio per il timer associato. Per attività indipendenti auto-dichiarate resta possibile sovrastimare il lavoro. Evitare sorveglianza e limiti alla lista.

## 3. Progressione e statistiche

GEB §§7–10, Master §§17–19 e CDD §3. La soglia per L è T(L) = 10(L − 1)(L + 8). Passare al livello successivo costa T(L+1) − T(L) = 100 + 20(L − 1). Dalle XP cumulative si ricava L = ⌊(√(81 + 0,4 × XP) − 7) / 2⌋, minimo 1. Conservare separatamente il massimo storico. Se viene meno un prerequisito, mettere in pausa la capacità o l’oggetto finché il requisito torna valido.

| Livello | 1 | 5 | 10 | 20 | 25 | 27 | 50 | 100 |
|---|---:|---:|---:|---:|---:|---:|---:|---:|
| XP cumulative | 0 | 520 | 1.620 | 5.320 | 7.920 | 9.100 | 28.420 | 106.920 |

Il livello 50 richiede circa 205 giorni alla media teorica di 180 XP per giorno attivo, sei giorni su sette e perdite del 10%. È un calcolo a ritmo costante, ⌈28.420 / (180 × 0,9 × 6/7)⌉. Una percentuale persa ripetutamente sull’intero patrimonio può produrre tempi molto diversi.

Ogni statistica parte da 10 con minimo 5. Salire da S a S+1 costa 20 + 2(S − 10) = 2S PC. **Proposta reversibile.** Il costo cumulativo relativo alla partenza è S(S − 1) − 90. Con 19 PC si resta a 10, con 20 si sale a 11, con 42 a 12. Il minimo è −70 PC rispetto all’origine. Una perdita di 3 PC su un saldo di 21 lascia 18, quindi si torna a 10 con 18/20. Dichiarare questa possibile regressione prima del vincolo. Una dimensione personale ripartisce lo stesso totale fra le otto statistiche, senza duplicarlo.

| Derivata | Regola candidata | Tutte le statistiche a 10 |
|---|---|---:|
| HP massimi | 50 + 5 × Vitalità | 100 |
| MP massimi | 50 + 3 × Sapienza + 2 × Concentrazione | 100 |
| Potenza magica | ⌊1,5 × Sapienza + 0,5 × Creatività⌋ | 20 |
| Difesa fisica | ⌊1,2 × Disciplina + 0,8 × Vitalità⌋ | 20 |
| Resistenza magica | ⌊1,2 × Equilibrio + 0,3 × Sapienza⌋ | 15 |
| Precisione | 75 + 0,3 × Concentrazione, fino a 98% | 78% |
| Critico | 5 + 0,35 × Coraggio, fino a 40% | 8,5% |
| Protezione famiglio | 0,5 × Empatia, fino a 50% | 5% |
| Resistenza alla corruzione | 0,3 × Disciplina + 0,2 × Equilibrio, fino a 40% | 5% |
| Budget runico | 20 + ⌊0,8 × Creatività⌋ | 28 |
| Reattività | 10 + 0,4 × Coraggio + 0,6 × Concentrazione | 20 |

**Scelte da misurare.** Applicare la precisione alla tolleranza del puntamento prima del tiro. Una collisione valida produce sempre l’esito previsto. Usare la reattività per tempi di lancio e recupero entro limiti leggibili. La GEB non specifica su quali incrementi di K operi la resistenza. La serie di controllo sotto conserva gli incrementi interi di riferimento. Definire le fonti interessate prima di mettere in prova la mitigazione.

## 4. Magia e alchimia

Riferimenti alle pp. 20–23, 60–62 e 81. Q è la somma dei costi della configurazione effettiva. Prima della creazione verificare sblocco, compatibilità, budget, catalizzatore e disponibilità. Un componente con costo ignoto resta fuori dal catalogo di prova. Il totale uguale al budget è valido.

| Combinazione numerica | Q | Oro · 4Q | Essenza · ⌈0,6Q⌉ | MP · ⌈(8 + 0,8Q) × efficienza⌉ | Risonanza · min(100, 12 + ⌈1,25Q⌉) |
|---|---:|---:|---:|---:|---:|
| Fuoco 4 + Dardo 8 + Potenza 10 | 22 | 88 | 14 | 26 | 40 |
| Fuoco 4 + Dardo 8 + Efficienza 6 | 18 | 72 | 11 | 18 | 35 |
| Caso teorico Q = 30, efficienza 1 | 30 | 120 | 18 | 32 | 50 |

Il coefficiente di Efficienza vale 0,8, altrimenti 1. Nella seconda riga il modificatore fa già parte di Q. Il confronto a Q fisso della p. 81 produce 26 MP con Efficienza per Q 30. A Creatività 10 tale combinazione supera il budget di 2 e non va addebitata. A Creatività 20 il budget è 36. La perdita di Creatività può sospendere una magia conservandone la ricetta.

**Proposte per Aetherion.**

- Ogni ricompensa reale valida ripristina fino a 2 MP per PC base, limitati al massimo corrente. Il primo completamento premiato del giorno fornisce due gocce di rugiada, una foglia di salvia stellata e un fiore di vetroluna. Fornitura giornaliera e premio hanno chiavi distinte per evitare duplicazioni. Una prima missione gratificante resta possibile con MP a zero.
- Una goccia più una foglia e 10 oro danno una pozione curativa minore da 25 HP. Una goccia più un fiore e 16 oro danno una pozione da 30 MP. I costi proposti valgono il 40% dei prezzi di riferimento di 25 e 40 oro, con arrotondamento per eccesso. La differenza remunera gli ingredienti. Nessun fallimento casuale per queste due ricette. Mostrare l’eventuale recupero eccedente prima di consumare.
- Verificare insieme gli ingredienti e l’oro, applicare una volta il consumo e la creazione. Saltare l’animazione lascia invariato il saldo. Evitare margini infiniti tra fabbricazione, vendita e smontaggio. Testare i prezzi di riacquisto prima di abilitare la rivendita.

La tabella di rarità ordinaria somma a 100% per singola estrazione, con 55% comuni, 25% non comuni, 13% rare, 5% epiche, 1,8% leggendarie e 0,2% mitiche. Non dedurre da qui la probabilità di uno specifico ingrediente. Quelli indispensabili richiedono percorsi garantiti.

## 5. Combattimento in tempo reale

Master §§25–29 e CDD §§2–8. Il combattimento usa un tempo simulato a passo fisso. Durante la Sospensione Astrale completa e in sottofondo il tempo di arena si ferma. Se si sperimenta il rallentamento al 5%, movimento, pericolo, consumo del tempo e rigenerazione devono condividere lo stesso orologio. I promemoria e le scadenze dell’agenda seguono il tempo reale.

### Risorse e danno

| Risorsa | Riferimento | Verifica prevista |
|---|---|---|
| Vigore | Massimo 100. Parata 10, schivata 20, scatto 15. Recupero di 12/s dopo una pausa nei consumi. | Cinque schivate consecutive esauriscono il saldo se il recupero è ancora fermo. Nessuna sesta schivata gratuita. |
| Risonanza | Massimo 100. Colpo riuscito +9, parata +8 o perfetta +15, schivata riuscita +5, interruzione +12, rigenerazione attiva 2,5/s. | Quattro colpi e una parata perfetta danno 51 prima della rigenerazione. Rifiutare colpi a vuoto, ripetizioni sullo stesso bersaglio per lo stesso impatto e accumulo fuori pericolo. |
| Integrità | Cala con debolezze, interruzioni e combinazioni. A zero si apre la Frattura. | Una finestra proposta di 4 s corrisponde a 120 passi a 30 Hz o 240 a 60 Hz. Il profilo grafico non cambia la durata. |
| Convergenza e Apoteosi | La prima dipende da affinità, salute e azioni coordinate. La seconda premia anche difese e Fratture. | Verificare che resti possibile vincere con il famiglio indisponibile. Evitare vantaggi sistematici per chi subisce volontariamente danni. |

**Danno di magia.** Un’immunità produce zero. Negli altri casi si limita il prodotto offensivo E × C × F a 3,5. Il danno è la parte intera di (B + 0,6M) × 100/(100 + difesa applicabile) × prodotto offensivo limitato, con minimo 1. Qui B è la base, M la potenza magica, E l’elemento, C il critico e F la Frattura. Usare una sola difesa per colpo. La proposta distingue difesa fisica e resistenza magica, senza moltiplicare due mitigazioni per lo stesso attacco.

- **Riprova del CDD, pp. 80–81.** Con B = 50, M = 40, difesa 40, il valore intermedio è 52,857… Resistenza ×0,50, neutralità, vulnerabilità ×1,50 e critico neutro ×1,75 danno rispettivamente 26, 52, 79 e 92. Con vulnerabilità estrema ×2, critico ×1,75 e Frattura ×1,50, il prodotto 5,25 scende a 3,5 e dà 185. L’immunità prevale anche in Frattura.
- **Proposta per Filo di brace.** Con B = 28, M = 20, resistenza magica 25 e debolezza al fuoco ×1,50, un lancio ordinario infligge 48 danni. In Frattura senza critico ne infligge 72. Con entrambi i bonus e la debolezza, il tetto porta il risultato a 112. Arrotondare soltanto alla fine.
- **Vincoli da collaudare.** Risolvere una sola volta l’impatto di ciascun attacco per bersaglio, consumare una sola volta le risorse e registrare il risultato del critico. Il passaggio di fase del Custode deve essere monotono anche se un colpo supera più soglie. Durante la Frattura impedire una seconda apertura, poi ripristinare l’Integrità e applicare una finestra di immunità temporanea da misurare. Servono ancora prove su durata dei segnali, recupero, invulnerabilità e danno degli attacchi base.

### Vittoria e limite settimanale

| Vittoria a parità di livello in Arcimago | XP nominale | Oro | Essenza |
|---|---:|---:|---:|
| Comune | 10 | 5 | 1 |
| Élite | 25 | 15 | 3 |
| Boss | 100 | 75 | 15 |
| Boss leggendario | 250 | 180 | 35 |

Nella finestra mobile di sette giorni, calcolare R sommando XP effettive delle attività reali, malus da impegni e rettifiche pertinenti con il rispettivo segno. W è la somma di XP ordinarie già assegnate per combattimenti. La disponibilità è il massimo fra zero e ⌊0,30 × max(0, R)⌋ − W. Concedere la minore fra disponibilità e premio scalato. Tenere separati i premi di storia, unici per evento.

**Proposta.** Usare gli istanti dell’intervallo aperto a sinistra e chiuso a destra, dalle 168 ore precedenti fino all’istante corrente. Se R cala o scade dalla finestra, sospendere le nuove concessioni fino al rientro. Nessun recupero retroattivo di un premio legittimo. Con R = 400 e W = 110, il boss riconosce 10 XP. A R ≤ 0 il premio ordinario è zero, la battaglia resta disponibile.

**Punto aperto.** Il limite riguarda le XP. Cinque vittorie ripetibili contro un boss, anche a quota XP esaurita, potrebbero generare 375 oro e 75 essenze. Il reddito giornaliero netto delle missioni di Equilibrato è 48 oro e 19 essenze. Prima di aprire la ripetizione illimitata, confrontare premio pieno, rendimento ridotto dopo il primo completamento e materiali in luogo delle valute nelle ripetizioni. Prezzi e ricompense scalate per differenza di livello vanno approvati insieme.

### Sconfitta, ritirata e oggetti

GEB §§17 e 21–23, Master §29 e CDD §8. Il protagonista sopravvive. Una ritirata proposta mantiene danni e risorse già consumate, rinuncia al bottino provvisorio e non applica una seconda penale. Mostrare le condizioni prima della conferma. Sospensione dell’app e ripresa non equivalgono a una ritirata.

| Sconfitta in Arcimago | Oro | XP posseduta | ΔK | Δdurabilità | Rischio base di perdita |
|---|---:|---:|---:|---:|---:|
| Comune | −5% | −1% | +3 | −10 | 0% |
| Élite | −10% | −2% | +6 | −20 | 3% |
| Boss | −15% | −3% | +10 | −30 | 8% |
| Dungeon leggendario | −20% | −5% | +15 | −40 | 15% |

Per singola sconfitta in Arcimago si perde al massimo il costo del passaggio dal livello attuale al prossimo. **Attenzione alla dicitura.** Il tetto in XP non garantisce di scendere di un solo livello. A 106.920 XP il livello è 100. Il 3% vale 3.207 XP intere, il limite è 2.080. Restano 104.840 XP, 20 in meno della soglia 99 di 104.860. Il risultato è livello 98. Mantenere il tetto del Master e anticipare il livello risultante. Se si desidera una sola retrocessione, occorre approvare un secondo limite pari alla distanza dalla soglia del livello precedente.

**Oggetti.** Prima della penalità di sconfitta, fotografare durabilità D e, per la proposta, K allo stesso istante. Il rischio condizionato alla sconfitta è il minore fra 60% e la somma in punti percentuali di rischio base + 0,15K + 0,2(100 − D). Applicare poi ×0,3 con protezione. Con i coefficienti attuali il massimo teorico della somma è 50%. Eseguire una sola estrazione su al massimo un oggetto vulnerabile, selezionato con criterio esplicito prima del tiro. Se manca un candidato, nessun oggetto scompare.

Il bastone epico da 1.200 oro, a D 70 e K 35 contro un boss, rischia 19,25% senza protezione o 5,775% con protezione. Il prezzo di riparazione è ⌈valore × 0,4 × (100 − D)/100⌉, quindi 144 oro. Se sopravvive a quella sconfitta, D scende a 40 e la riparazione costa 288 oro. Mostrare anche il nuovo prezzo. Il rischio va dichiarato come probabilità **in caso di sconfitta**. Il tiro e l’eventuale consumo della protezione si salvano insieme all’esito.

A D pari a 81–100, 61–80, 41–60, 21–40, 1–20 e 0 l’efficacia è rispettivamente 100%, 95%, 80%, 60%, 35% e 0%. A zero l’oggetto può essere riparato se la sua identità è ancora presente. Un oggetto definitivamente perduto non torna mediante riparazione.

## 6. Corruzione e mortalità

GEB §§18–27 e Master §§30–39. Usare intervalli chiusi al limite inferiore e aperti al successivo. K 39,5 rimane in Contaminazione. A K 100 l’Eclissi è uno stato persistente con un evento d’ingresso separato.

| K | Stadio | Danno giornaliero base al famiglio |
|---|---|---:|
| 0 ≤ K < 20 | Purezza Arcana | 0 |
| 20 ≤ K < 40 | Contaminazione | 0 |
| 40 ≤ K < 60 | Oscuramento | 2 |
| 60 ≤ K < 80 | Corruzione Profonda | 5 |
| 80 ≤ K < 100 | Decadenza | 10 |
| K = 100 | Eclissi Arcana | 15 |

**Maledizioni.** In Arcimago il massimo proposto è cinque contemporanee, con intensità numeriche ×1, ×1,5 e ×2 per i tre gradi. Un aggravamento modifica il grado della stessa maledizione. Blocchi di scuole e componenti hanno regole proprie. La riduzione di XP di Chronos vale solo per i premi interessati. Per Exsanguis usare il parametro esplicito di p. 28, −20% HP massimi al grado I. Evitare di sottrarre anche Vitalità. A ogni effetto associare origine, prossimo istante, condizione di rimozione e rimedio accessibile senza acquisti.

**Eclissi.** La prima entrata abilitata a K 100 produce −10% oro, −5% XP entro il tetto di riferimento, −2 a due statistiche, −20 durabilità equipaggiata, −15 HP del famiglio, una maledizione maggiore e la Via della Redenzione. Il medesimo episodio non si replica dopo riavvio, backup o ritorno da 99 a 100. Occorre prima scendere **sotto** 60. A 60 il blocco resta, a 59,5 si riabilita. Mostrare separatamente un malus di sconfitta e l’eventuale Eclissi conseguente. La protezione si valuta prima della perdita cui è destinata.

**Famiglio.** A livello 1 possiede 100 HP, 100 energia e affinità 20. Il massimo sale a 100 + 5 × (livello del famiglio − 1). Riceve una quota aggiuntiva del 20% dell’XP reale. Proposta di arrotondamento per differenza su un contatore cumulativo, così cinque premi da 1 XP generano nel complesso 1 XP per il famiglio. La curva di livello del famiglio e la quota bellica sono aperte.

Per ogni intervallo maturato, applicare le cure effettivamente ricevute entro gli HP massimi, poi il danno base × (1 − protezione) e gli eventuali danni separati. La protezione è Empatia × 0,005 con massimo 0,50. A K 75 ed Empatia 20, 5 × 0,9 = 4,5 HP al giorno. Dopo sette giorni da 100 HP restano 68,5. Con Maledictio Bestiae di grado I attiva per gli stessi sette giorni restano 33,5. A Empatia 10 il danno da K sarebbe 4,75, perciò memorizzare le frazioni. Non arrotondare gli HP a ogni apertura. A zero, registrare una sola morte, preservando memoriale e identità. Le cure ordinarie non la revocano.

**Rituale della Seconda Alba.** Livello minimo 20, una Lacrima della Fenice, un Cristallo dell’Anima, tre Fiori dell’Eternità, sette missioni di redenzione e congiunzione astrale offline di 72 ore. Se n è il numero di resurrezioni precedenti dello stesso famiglio, moltiplicare i costi base di 3.000 oro e 400 essenza per 1 + 0,5n. I primi tre costi sono 3.000/400, 4.500/600 e 6.000/800. Ridurre l’XP del 20% e l’affinità del 10%, ricalcolare livello e abilità, poi riportare lo stesso famiglio al 50% degli HP massimi e al 25% di energia, con i soli oggetti sopravvissuti. Garantire percorsi di ottenimento e una successiva congiunzione visibile. La dimostrazione iniziale può fermarsi alla morte persistente e al memoriale, con il rituale completo in una fase successiva.

## 7. Verifiche cronologiche a 7, 30, 90 e 365 giorni

### Come leggere la serie di controllo

La [tabella giornaliera](verifica-profili.csv) riproduce la scheda statica della GEB §30, pp. 71–72, a difficoltà Arcimago. Ogni profilo ripete le stesse attività quotidiane con sconfitte a intervalli prestabiliti. Le tre serie sono deterministiche. Non stimano la frequenza dei comportamenti reali. Lo scopo è rendere confrontabili varianti future a parità di ipotesi.

| Profilo | Grado II al giorno | III | IV | III vincolanti fallite | Boss persi a settimana | Purificazione automatica nella simulazione |
|---|---:|---:|---:|---:|---:|---|
| Costante | 3 | 3 | 1 | 0 | 1 | Sì |
| Equilibrato | 2 | 2 | 1 | 1 | 2 | Sì |
| In crisi | 1 | 1 | 0 | 3 | 4 | No |

Per ripetere il calcolo, si indichino con a, b, c i completamenti di II, III, IV, con f i fallimenti e con w le sconfitte settimanali. Si parte con 0 XP, 100 oro, 20 essenza, K 0, famiglio a 100 HP ed Eclissi attivabile.

1. Calcolare R = (20a + 40b + 75c) × (1 − 0,004K iniziale). Aggiungere ⌊F(R)⌋ XP, 6a + 12b + 22c oro e 2a + 4b + 7c essenza. Sottrarre 32f XP e 10f oro con minimo zero. Aggiornare K di 5f − a − 1,5b − 2,5c entro 0–100.
2. Al giorno d, con d da 1 a 365, applicare ⌊dw/7⌋ − ⌊(d−1)w/7⌋ sconfitte. Ognuna costa il 3% delle XP entro il tetto di livello e il 15% dell’oro, arrotondando entrambe le perdite per difetto. Aggiungere 10 K con massimo 100.
3. All’ingresso abilitato in Eclissi sottrarre il 5% delle XP con tetto ricalcolato, il 10% dell’oro e 15 HP al famiglio ancora in vita. La scheda non simula il resto degli effetti dell’Eclissi.
4. Se l’opzione è attiva, K ≥ 40 e i fondi bastano, acquistare al massimo una purificazione al giorno. Costo 40 oro e 10 essenza, effetto −15 K. A K < 60 riabilitare l’Eclissi. L’automatismo è un parametro dello scenario, non un’autorizzazione a spendere le risorse dell’utente.
5. Sottrarre il danno giornaliero del famiglio ×0,9 calcolato sul K finale. Registrare la prima morte. Il fattore 0,9 corrisponde a Empatia 20 nella scheda, mentre la dotazione iniziale a Empatia 10 darebbe 0,95. La salute massima nella serie resta fissa.

Calcoli con frazioni esatte e arrotondamenti ai soli passaggi indicati. Per ogni riga è verificata la condizione T(L) ≤ XP < T(L+1). La relazione contabile della singola giornata è XP finale = XP precedente + XP accreditata − perdite effettive per missioni, boss ed Eclissi.

| Profilo | Giorno | XP | Livello | Oro | Essenza | K | HP famiglio |
|---|---:|---:|---:|---:|---:|---:|---:|
| Costante | 7 | 1.732 | 10 | 538 | 195 | 10 | 100 |
| Costante | 30 | 7.090 | 23 | 1.647 | 770 | 0 | 100 |
| Costante | 90 | 19.092 | 40 | 3.058 | 2.270 | 0 | 100 |
| Costante | 365 | 45.975 | 64 | 3.091 | 9.145 | 0 | 100 |
| Equilibrato | 7 | 1.071 | 7 | 335 | 153 | 12,5 | 100 |
| Equilibrato | 30 | 4.086 | 17 | 810 | 590 | 15 | 100 |
| Equilibrato | 90 | 9.116 | 27 | 1.014 | 1.720 | 20 | 100 |
| Equilibrato | 365 | 15.398 | 35 | 979 | 6.885 | 32,5 | 100 |
| In crisi | 7 | 0 | 1 | 0 | 62 | 100 | 42,7 |
| In crisi | 30 | 0 | 1 | 0 | 200 | 100 | 0 |
| In crisi | 90 | 0 | 1 | 0 | 560 | 100 | 0 |
| In crisi | 365 | 0 | 1 | 0 | 2.210 | 100 | 0 |

**Riscontro sul documento.** I nove valori di p. 72 coincidono per Equilibrato a 90 giorni. I sei saldi indicati nella tabella si accompagnano a una purificazione al giorno 84, 25 sconfitte e nessuna Eclissi. Nel profilo In crisi l’Eclissi si attiva al giorno 6 e la morte si registra al giorno 11. Le 365 giornate non modellano acquisti ordinari, vittorie, bottino, equipaggiamento, statistiche in evoluzione, resurrezione o catene di maledizioni.

### Perché il calcolo per evento dà risultati diversi

A p. 73 il confronto semplificato di 30 giorni esclude i combattimenti e la corruzione. Costante ottiene 255 × 30 = 7.650 XP, livello 24. Equilibrato ottiene (195 − 32) × 30 = 4.890 XP, livello 19. In crisi perde più di quanto guadagna e resta al livello 1. Il confronto cronologico qui sopra include anche i boss e K.

Una seconda differenza compare fra le formule di missione alle pp. 19 e 55 e la somma giornaliera della p. 71. La tabella seguente varia un’ipotesi alla volta nel profilo Equilibrato a 90 giorni. Serie assente, nessuna maledizione, stesso calendario dei boss, purificazioni e danno al famiglio a fine giornata.

| Trattamento dei completamenti | XP | Livello | Oro | K |
|---|---:|---:|---:|---:|
| Totale giornaliero della scheda, priorità implicita ×1 | 9.116 | 27 | 1.014 | 20 |
| Arrotondamento per singola missione, K iniziale costante nel giorno, ×1 | 9.029 | 26 | 1.014 | 20 |
| K aggiornato dopo ogni completamento II, II, III, III, IV, poi il fallimento III, ×1 | 9.057 | 26 | 1.031 | 25 |
| Stesso ordine, con priorità normale ×1,10 | 10.166 | 28 | 1.031 | 25 |

Il [confronto completo fra le regole](confronto-regole.csv) contiene 365 giorni per ciascuna delle quattro righe, nello stesso ordine della tabella. La variante cronologica a priorità bassa aggiorna K dopo ogni singolo esito. La variante normale usa anche il coefficiente 1,10. Nella colonna corruzione si legge il valore a fine giornata.

La soglia del livello 27 è 9.100 XP. Anche 87 XP di differenza contano. Quando il K iniziale è basso, applicare prima la purificazione e troncare a zero può inoltre anticipare un acquisto successivo. **Raccomandazione.** Conservare la serie storica per il confronto e usare nell’app il completamento cronologico per singola occorrenza. Concordare esplicitamente la priorità predefinita. Il caso guida «Leggere un capitolo» seleziona quella bassa.

### Prezzi e possibilità concreta di recupero

La GEB §§13 e 32 considera il risparmio da zero. Con cinque completamenti e un fallimento giornalieri Equilibrato guadagna 48 oro e 19 essenza prima di altre spese. Per un acquisto che richiede G oro ed E essenza occorrono almeno il maggiore tra ⌈G/48⌉ e ⌈E/19⌉ giorni.

| Acquisto | Oro | Essenza | Giorni minimi |
|---|---:|---:|---:|
| Purificazione minore | 40 | 10 | 1 |
| Bacchetta comune | 120 | 0 | 3 |
| Bastone raro | 450 | 40 | 10 |
| Equipaggiamento epico | 1.200 | 120 | 25 |
| Equipaggiamento leggendario | 3.500 | 350 | 73 |
| Prima Seconda Alba, sole valute | 3.000 | 400 | 63 |

**Cosa cambia con le sconfitte.** A parità di attività e algoritmo, al giorno 365 Equilibrato presenta 17.620 oro senza sconfitte, 1.952 con una a settimana, 979 con due, 417 con quattro. A due sconfitte il massimo di fine giornata è 1.079 al giorno 206. Una sconfitta sottrae una percentuale del patrimonio, perciò l’accumulo rallenta. I 63 giorni sono un minimo in assenza di spese. Dal giorno 90 con 1.014 oro, evitando i boss per 42 giorni e mantenendo lo stesso ritmo di attività, si arriva a 3.030 oro. A K 20 in diminuzione non servono altre purificazioni nello scenario. I requisiti narrativi, materiali e astronomici restano autonomi.

**Salvare il famiglio prima della morte.** Ripartire dalla fine del giorno 7 di In crisi. Dal giorno 8, conservare soltanto una semplice e una ordinaria completate, nessun altro fallimento o scontro, e acquistare una purificazione appena possibile. Il modello aggregato produce i saldi seguenti. Queste sette giornate rappresentano una variante separata rispetto al CSV.

| Giorno | XP | Oro | Essenza | K | HP | Intervento |
|---|---:|---:|---:|---:|---:|---|
| 8 | 36 | 18 | 68 | 97,5 | 33,7 | Solo attività |
| 9 | 72 | 36 | 74 | 95 | 24,7 | Stato critico |
| 10 | 109 | 14 | 70 | 77,5 | 20,2 | Prima purificazione |
| 11 | 150 | 32 | 76 | 75 | 15,7 | Solo attività |
| 12 | 192 | 10 | 72 | 57,5 | 13,9 | Seconda purificazione |
| 13 | 238 | 28 | 78 | 55 | 12,1 | Solo attività |
| 14 | 284 | 6 | 74 | 37,5 | 12,1 | Terza purificazione |

Il danno giornaliero da K si arresta al giorno 14. Restano necessari cura e monitoraggio. Con Maledictio Bestiae attiva o Empatia ridotta la sopravvivenza va ricalcolata. La proiezione presume che gli impegni successivi possano davvero essere rimodulati. Nessun recupero richiede di marcare come svolto un impegno ignorato.

## 8. Condizioni di accettazione per lo sviluppo futuro

Il [registro delle operazioni](tecnica.md) previsto alle pp. 43–44 e 75–76 deve poter spiegare ogni saldo con identificatore, data, causa, versione, stato precedente, movimenti, protezioni, stato risultante ed effetti secondari. Il primo criterio è poter prevedere la conseguenza di una scelta e ritrovarla identica dopo un’interruzione.

| Prova proposta | Esito da osservare |
|---|---|
| Completamento da notifica e da Oggi sullo stesso identificatore | Un solo accredito. Per «Leggere un capitolo» restano 40 XP, un solo avanzamento della serie e una sola fornitura. |
| Completamento all’ultimo istante della grazia | A parità di istante prevale il completamento valido. Un avviso consegnato tardi non determina la perdita. |
| Sospensione personale e Sospensione Astrale | La prima agisce sui vincoli scelti. La sospensione globale delle penalità temporali proposta interrompe anche il danno temporale al famiglio, senza arretrati. La seconda riguarda soltanto l’arena. Restano gli esiti bellici già maturati. |
| Annullamento dopo spese, poi nuovo completamento | Storno collegato alla ricevuta. Registrare per la sola quota già spesa una rettifica sui premi futuri della medesima risorsa. Saldi disponibili mai negativi. Preservare i materiali indispensabili al recupero. Nessun doppio guadagno netto. |
| Cambio di fuso o ora legale | Il giorno economico segue il fuso del profilo fissato a inizio giornata. Un cambio ha effetto dalla giornata successiva. Le 168 ore della finestra bellica restano assolute. Nessun secondo accredito della stessa occorrenza. |
| Chiusura in fase di creazione, tiro di perdita o vittoria | Operazione interamente presente o assente. Ripresa dallo stato confermato, senza ripetere consumo, tiro o premio. |
| Riapertura dopo 30 giorni | Stesso risultato del calcolo cronologico con pari eventi e sospensioni. Una sola morte e una sola Eclissi per episodio. Protezioni consumate prima della perdita coperta. |
| Stessi ingressi di arena a diversi profili grafici | Identico esito di impatti, risorse, fasi, ritirata ed eventuale perdita. Nessun avanzamento tattico in sottofondo. |
| XP, oro e MP a zero, equipaggiamento e famiglio assenti | Resta disponibile una missione reale di base senza costo. Nessun capitolo obbliga a una resurrezione per poter proseguire. |

**Prima di estendere il catalogo.** Validare con prove distinte le regole di arrotondamento, il tempo necessario al primo lancio, il reddito delle ripetizioni, la frequenza delle purificazioni, le probabilità di perdita per diverse durabilità, il motivo di ogni morte del famiglio e il tempo di ripresa dopo una crisi. Il dossier non fissa una percentuale ottimale di vittorie. Determinarla dopo osservazioni sul primo incontro, separando difficoltà economica e accessibilità.

Restano fuori dai conteggi Banca Arcana, Patti, Assicurazione artefatti come modulo aggiuntivo, Trasmutazione equivalente, Sacrificio arcano e Contratti di spedizione. Le protezioni già previste dal Master rimangono nel modello. Qualunque variante richiede un confronto con la stessa serie di controllo e una decisione tracciata sui coefficienti.
