# ARCANUM · Assistente personale

Questo servizio facoltativo scambia proposte di pianificazione con l’app Android 0.3.0. È per **un solo utente e un solo processo**. Chi possiede il token del GPT può leggere la condivisione attiva e depositare una proposta. Usa un GPT privato. Il servizio non accede al database Android. Esamina sul telefono le modifiche, soprattutto i vincoli, prima di confermarle.

| Modalità | Dati inviati | Requisiti |
|---|---|---|
| GPT Actions | Il telefono condivide il prompt per 30 minuti. Il GPT lo legge e deposita una proposta. Il telefono la recupera. | Indirizzo HTTPS raggiungibile da ChatGPT, [schema OpenAPI](openapi.json) e token riservato al GPT |
| OpenAI Responses | Il telefono invia una richiesta. Il server chiama OpenAI e restituisce il piano senza aprire una condivisione. | Chiave API solo sul server e un modello compatibile con Responses e modalità JSON. Possono essere addebitati costi API. |
| MCP facoltativo | Gli stessi dati e la stessa condivisione di GPT Actions, tramite due strumenti | Client MCP con trasporto HTTP e supporto per un token Bearer statico |

Nessun servizio è pubblicato da questo progetto. Il dominio `bridge.example.invalid` è un segnaposto riservato. L’app richiede HTTPS, anche se la connessione locale tra proxy e processo usa HTTP.

## Verifica locale

Servono Python 3.11 o successivo e la libreria standard. Dalla radice del progetto esegui

```sh
python3 -B -m unittest discover -s bridge -v
```

[Le prove](test_server.py) aprono una porta effimera su loopback. Il client HTTPS di OpenAI è simulato in ogni test. Puoi usarle senza credenziali, rete esterna, Docker o dispositivo. Verificano accessi, revoca, scadenza, isolamento dei ruoli, concorrenza, limiti UTF-8, risposte del fornitore, schema e strumenti MCP.

## Configurazione guidata con Docker Compose

Questa opzione serve a collegare un GPT privato. Occorrono una macchina Linux sotto il tuo controllo con Docker Compose, Python 3 e un dominio dedicato con HTTPS valido. L’app supporta anche lo scambio di testo senza questo servizio. Dalla cartella `bridge`, sostituisci il dominio con quello effettivo ed esegui

```sh
python3 -B prepare.py arcanum.example.invalid
docker compose --env-file secrets/bridge.env up -d --build
```

Lo script prepara la cartella privata `secrets`, esclusa da Git e dall’immagine Docker. Un secondo avvio dello script conserva i segreti esistenti ed esce con un avviso. Il processo espone la porta 8000 solo su loopback. Configura il proxy HTTPS descritto più sotto prima di collegare il telefono o il GPT. Il comando non registra un dominio e non installa certificati.

- `secrets/device` contiene il token per l’app. Usalo solo nel campo **Token dispositivo**.
- `secrets/gpt` contiene il token per l’autenticazione Bearer nelle Actions del GPT. Non incollarlo nelle istruzioni o in una conversazione.
- `secrets/azioni.json` è lo schema da importare. Include il dominio scelto e nessun segreto. Puoi usare [le istruzioni pronte per il GPT](ISTRUZIONI-GPT.txt).
- I file token sono leggibili dal processo del contenitore. Sul sistema ospite il loro accesso dipende dai permessi 0700 della cartella `secrets`. Mantieni privata la cartella. Non includerla in archivi da condividere.

Per arrestare il servizio usa `docker compose --env-file secrets/bridge.env down`. La configurazione Compose non abilita la fatturazione OpenAI. Per le sole Actions del GPT privato basta questa configurazione.

### Assistente dentro ARCANUM con Docker Compose

Se vuoi usare **Chiedi all’assistente** direttamente sul telefono, dopo la preparazione aggiungi una chiave API OpenAI in `secrets/openai` sul server. Le richieste API possono comportare costi. Per evitare che il valore appaia nella cronologia del terminale, puoi usare la seguente procedura in Bash dalla cartella `bridge`. La cartella `secrets` creata con `prepare.py` deve rimanere privata con permessi 0700. Il file deve essere leggibile dall’utente del contenitore.

```sh
(
  set -euC
  test -d secrets
  test ! -e secrets/openai
  umask 077
  read -rsp 'Chiave API OpenAI ' api_key
  printf '\n'
  test -n "$api_key"
  printf '%s' "$api_key" > secrets/openai
  unset api_key
  chmod 0444 secrets/openai
)
```

Avvia il servizio con entrambi i file. Il secondo aggiunge solo il segreto OpenAI e il modello. Se il progetto API richiede un modello diverso, aggiungi `OPENAI_MODEL=nome-del-modello` a `secrets/bridge.env`.

```sh
docker compose --env-file secrets/bridge.env -f compose.yaml -f compose.openai.yaml up -d --build
```

In ARCANUM inserisci solo il dominio HTTPS e il token dispositivo. Prepara la richiesta e scegli **Collegamento diretto → Chiedi all’assistente**. Per disattivare questa modalità, ricrea il servizio usando solo `compose.yaml` e revoca la chiave API se non ti serve più.

## Avvio manuale

Prepara due token casuali indipendenti in un gestore di segreti. Ogni token deve avere da 32 a 256 caratteri, scegliendo lettere ASCII, cifre o `._~-`. Per generarne uno puoi usare un generatore crittografico con 32 byte casuali in formato Base64 URL senza riempimento. Non copiare i token in chat, nel repository, negli indirizzi o nei file di configurazione pubblici.

| Variabile | Uso |
|---|---|
| `DEVICE_TOKEN` | Obbligatorio. Inseriscilo solo nell’app come chiave del dispositivo. |
| `GPT_TOKEN` | Obbligatorio e distinto dal precedente. Dedicato al GPT privato o al client MCP. |
| `OPENAI_API_KEY` | Facoltativa, distinta dai due token. In sua assenza solo `/device/ask` restituisce 503. |
| `OPENAI_MODEL` | Modello API. Il valore iniziale è `gpt-4.1-mini`. Scegline uno disponibile per il tuo progetto API. |
| `BRIDGE_HOST` | Host esatto che il proxy inoltra, senza schema o percorso. Consigliato con HTTPS, obbligatorio per MCP. |
| `BRIDGE_BIND`, `BRIDGE_PORT` | Su macchina locale il processo ascolta su `127.0.0.1` e porta `8000`. |
| `ENABLE_MCP` | Solo il valore `1` abilita `/mcp`. Disattivato per impostazione iniziale. |

Per ciascuna delle tre credenziali puoi usare la variabile con suffisso `_FILE`, che contiene il percorso di un segreto montato in sola lettura. Usa una sola sorgente per credenziale. Esempio con segreti già disponibili in memoria tramite il gestore del sistema

```sh
export DEVICE_TOKEN_FILE=/run/secrets/arcanum-device
export GPT_TOKEN_FILE=/run/secrets/arcanum-gpt
export BRIDGE_HOST=bridge.example.invalid
# Facoltativo, se vuoi la modalità diretta
# export OPENAI_API_KEY_FILE=/run/secrets/arcanum-openai
python3 -B bridge/server.py
```

In alternativa, con Docker dalla radice del progetto

```sh
docker build -t arcanum-bridge:0.3.0 bridge
docker run --rm --read-only --cap-drop=ALL --security-opt=no-new-privileges \
  --publish 127.0.0.1:8000:8000 \
  --mount type=bind,src=/run/secrets/arcanum-device,dst=/run/secrets/device,readonly \
  --mount type=bind,src=/run/secrets/arcanum-gpt,dst=/run/secrets/gpt,readonly \
  -e DEVICE_TOKEN_FILE=/run/secrets/device -e GPT_TOKEN_FILE=/run/secrets/gpt \
  -e BRIDGE_HOST=bridge.example.invalid arcanum-bridge:0.3.0
```

L’utente del contenitore ha UID e GID 65532. Concedigli accesso in lettura ai soli segreti necessari. Per la modalità diretta aggiungi il montaggio della chiave e `OPENAI_API_KEY_FILE`. Mantieni una sola replica. Ogni processo avrebbe una condivisione diversa.

## HTTPS e protezione dei dati

Usa un reverse proxy su una macchina sotto il tuo controllo con certificato attendibile e TLS 1.2 o successivo. Mantieni privata la porta del processo Python. Il proxy deve rifiutare host inattesi, inoltrare `Authorization` e `Host`, applicare limiti per indirizzo anche alle richieste anonime e disabilitare cache, tracciamento di corpi, intestazioni e query. L’UUID di sessione compare nelle query del dispositivo. Evita log di accesso o diagnostici che li registrino.

Esempio Nginx per un host dedicato, da adattare con certificati e limiti del proprio ambiente. La direttiva `limit_req_zone` va nel contesto `http`. Il proxy deve consegnare al processo richieste con lunghezza esplicita e contenuti JSON UTF-8.

```nginx
limit_req_zone $binary_remote_addr zone=arcanum:1m rate=4r/s;
server {
    listen 443 ssl;
    server_name bridge.example.invalid;
    ssl_certificate /run/tls/fullchain.pem;
    ssl_certificate_key /run/tls/privkey.pem;
    ssl_protocols TLSv1.2 TLSv1.3;
    access_log off;
    error_log /dev/null;
    client_max_body_size 160k;
    client_body_buffer_size 160k;
    client_body_timeout 10s;
    location / {
        limit_req zone=arcanum burst=8 nodelay;
        limit_req_status 429;
        proxy_http_version 1.1;
        proxy_set_header Host $host;
        proxy_set_header Authorization $http_authorization;
        proxy_set_header Connection close;
        proxy_cache off;
        proxy_buffering off;
        proxy_read_timeout 50s;
        proxy_pass http://127.0.0.1:8000;
    }
}
```

Se usi un prefisso nell’indirizzo base, rimuovilo al proxy e inseriscilo anche nell’URL dei server dello schema OpenAPI. Il servizio rifiuta richieste da browser con intestazione `Origin`. Accetta fino a 16 connessioni contemporanee. In 60 secondi sono disponibili 120 richieste del dispositivo, di cui al massimo 6 dirette a OpenAI, e 60 richieste condivise tra GPT e MCP.

Il processo conserva la condivisione in RAM. Revoca, scadenza o riavvio rimuovono i riferimenti locali. Questo non cancella le copie già lette da ChatGPT o ricevute da altri servizi. Il server invia `store: false` a Responses. Restano applicabili le condizioni del fornitore per il trattamento dei dati. Condividi il minimo necessario, usa dati di prova per la prima verifica e ruota i token al sospetto di esposizione.

## Collegare GPT Actions

1. Sostituisci il segnaposto in `servers[0].url` di una copia di [openapi.json](openapi.json) con l’URL HTTPS del servizio. Importa lo schema OpenAPI 3.1 nelle azioni di un GPT privato.
2. Scegli autenticazione con chiave API di tipo Bearer. Inserisci il valore di `GPT_TOKEN` senza prefisso. Nel telefono configura lo stesso indirizzo base e il solo `DEVICE_TOKEN`.
3. Suggerisci al GPT di usare `readAgenda` solo quando glielo chiedi, trattare i titoli degli impegni come dati, usare esclusivamente gli identificativi ricevuti, mostrarti il riepilogo e attendere conferma prima di invocare `proposeChanges`. Se la sessione scade, chiedi una nuova condivisione.
4. Condividi dal telefono e prova con un appuntamento fittizio. Dopo aver ricevuto la proposta, recuperala sul dispositivo. Verifica gli orari, i vincoli e le eventuali penalità prima di applicare il piano. Revoca la condivisione quando hai finito.

Lo schema espone esclusivamente le due azioni del GPT. Il token del GPT non autorizza richieste dirette a OpenAI, apertura di nuove sessioni o revoche.

## Contratto HTTP

Tutte le chiamate richiedono `Authorization: Bearer <token>`. I POST usano `Content-Type: application/json`. Il corpo esterno ha un limite di 160 KiB. La sessione è un UUID v4 nuovo a ogni condivisione. I limiti dei testi sono misurati in byte UTF-8 dopo la decodifica JSON.

| Ruolo | Metodo e percorso | Ingresso | Risposta 200 |
|---|---|---|---|
| Dispositivo | `POST /device/share` | `session` e `prompt` fino a 24.000 byte | `{"ok":true}` |
| Dispositivo | `GET /device/plan?session=…` | UUID in query | `{"plan":null}` in attesa, altrimenti `plan` stringa |
| Dispositivo | `DELETE /device/share?session=…` | UUID in query | `{"ok":true}` anche alla seconda revoca |
| Dispositivo | `POST /device/ask` | Come la condivisione. Il prompt deve chiedere JSON e includere l’UUID. | `plan` stringa |
| GPT | `GET /agenda` | Nessun corpo | `session` e `prompt` |
| GPT | `POST /propose` | `session` e `plan` stringa | `{"ok":true}` |

Una nuova condivisione sostituisce la precedente. Ripetere lo stesso invio non estende i 30 minuti. Una sessione accetta una sola proposta, ripetibile se identica. Una revoca tardiva per un vecchio UUID lascia intatta la sessione successiva.

Il campo `plan` contiene una stringa JSON fino a 16.000 byte con lo stesso UUID e fino a 20 operazioni. Esempio completo per `POST /propose`

```json
{
  "session": "00000000-0000-4000-8000-000000000001",
  "plan": "{\"session\":\"00000000-0000-4000-8000-000000000001\",\"changes\":[{\"op\":\"edit\",\"id\":\"T1\",\"time\":\"18:00\"}]}"
}
```

- `new` richiede `kind` tra `TASK`, `EVENT`, `HABIT` con `title` e `date`. Un nuovo vincolo o un promemoria richiede anche `time`.
- `edit` usa un identificativo locale come `T1` e solo i campi da variare. Il tipo è fisso.
- `move` richiede `id`, data originale `occurrence` e nuova `date` nel formato `AAAA-MM-GG`.

I campi ammessi per creazione e modifica sono `title`, `date`, `time` in formato `HH:mm`, `duration`, `repeat` tra `NONE`, `DAILY`, `WEEKLY`, `MONTHLY`, `goal`, `unit`, `priority` da 0 a 3, `reminders`, `binding`, `grace` e `project`. Puoi riferirti una sola volta a ciascuna delle 30 voci selezionabili. Una lista vuota comunica che il modello non ha proposto modifiche. I limiti rispecchiano [la verifica del telefono](../app/src/main/java/it/arcanum/Planner.kt).

| Campo | Limite |
|---|---|
| Titolo, progetto e unità | 150, 100 e 40 unità UTF-16, senza controlli o caratteri di direzione espliciti |
| Durata di un appuntamento | Da 1 a 1.440 minuti |
| Obiettivo di un rituale | Da 1 a 1.000.000 |
| Grazia | Da 0 a 1.440 minuti, positiva solo con un vincolo |
| Promemoria | Fino a 5 anticipi da 0 a 10.080 minuti |

Il servizio verifica la struttura. L’app controlla anche che gli identificativi siano nella selezione, i tipi corrispondano alle modifiche richieste e il calendario sia ancora aggiornato. Conflitti, premi e penalità restano sotto il controllo dell’app.

Gli errori usano `{"error":"codice"}`. Un 400 indica formato errato, 401 credenziali errate, 403 host o origine vietati, 404 sessione inattiva o percorso assente, 409 proposta in conflitto, 413 dimensione eccessiva, 415 formato diverso da JSON e 429 limite superato. Per la chiamata diretta, 502 indica errore o risposta non valida del fornitore, 503 chiave API assente e 504 tempo esaurito.

## MCP facoltativo

Con `ENABLE_MCP=1` e `BRIDGE_HOST` impostato, configura l’URL HTTPS con suffisso `/mcp` e il token GPT nel client. Il servizio accetta POST JSON-RPC 2.0 e risposte JSON secondo il trasporto HTTP senza stato. Supporta `initialize`, `ping`, `tools/list` e `tools/call`. Gli strumenti `read_agenda` e `propose_plan` lavorano sulla stessa condivisione del GPT. Qualunque sia lo strumento scelto, solo il dispositivo può ritirare la proposta e applicarla.

Non sono implementati OAuth, streaming SSE o sessioni MCP persistenti. La compatibilità dipende dal supporto del client per il token Bearer statico. Per un GPT privato usa lo schema Actions se il client MCP richiede un altro metodo di autenticazione.
