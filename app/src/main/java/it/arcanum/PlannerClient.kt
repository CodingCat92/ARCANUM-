package it.arcanum

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.net.SocketTimeoutException
import java.net.URI
import java.net.URL
import javax.net.ssl.HttpsURLConnection

/** One explicit planner action per request. No ambient credentials, retries or local storage. */
internal class PlannerClient(
    baseUrl: String,
    private val token: String,
    private val connect: (URL) -> HttpsURLConnection
) {
    constructor(baseUrl: String, token: String) : this(baseUrl, token, {
        it.openConnection() as HttpsURLConnection
    })

    private val base = parseBase(baseUrl)

    init {
        require(TOKEN.matches(token)) {
            "Inserisci una chiave di accesso valida."
        }
    }

    suspend fun share(session: String, prompt: String) {
        request("POST", "/device/share", session, prompt)
    }

    suspend fun ask(session: String, prompt: String): String =
        request("POST", "/device/ask", session, prompt, readPlan = true)
            ?: throw Failure(INVALID_RESPONSE)

    suspend fun fetch(session: String): String? =
        request("GET", "/device/plan", session, readPlan = true)

    suspend fun revoke(session: String) {
        request("DELETE", "/device/share", session)
    }

    private suspend fun request(
        method: String, path: String, session: String, prompt: String? = null,
        readPlan: Boolean = false
    ): String? = withContext(Dispatchers.IO) {
        require(SESSION.matches(session)) { "La sessione non è valida. Creane una nuova." }
        try {
            val payload = prompt?.let {
                if (it.isBlank()) throw Failure("Inserisci una richiesta per il pianificatore.")
                if (it.length > PROMPT_LIMIT || it.encodeToByteArray(throwOnInvalidSequence = true).size > PROMPT_LIMIT) {
                    throw Failure("La richiesta supera 24.000 byte. Riduci il testo condiviso.")
                }
                val json = buildJsonObject { put("session", session); put("prompt", it) }
                json.toString().encodeToByteArray(throwOnInvalidSequence = true).also { bytes ->
                    if (bytes.size > LIMIT) throw Failure(LARGE_REQUEST)
                }
            }
            ensureActive()
            val suffix = if (payload == null) "?session=$session" else ""
            val connection = connect(URL(base + path + suffix))
            try {
                with(connection) {
                    instanceFollowRedirects = false
                    useCaches = false
                    connectTimeout = 10_000
                    readTimeout = 60_000
                    requestMethod = method
                    setRequestProperty("Accept", "application/json")
                    setRequestProperty("Accept-Encoding", "identity")
                    setRequestProperty("Cache-Control", "no-store")
                    setRequestProperty("Authorization", "Bearer $token")
                    if (payload != null) {
                        doOutput = true
                        setRequestProperty("Content-Type", "application/json; charset=utf-8")
                        setFixedLengthStreamingMode(payload.size)
                        outputStream.use { it.write(payload) }
                    }
                    val status = responseCode
                    if (status !in 200..299) throw Failure(statusMessage(status))
                    if (contentLengthLong > LIMIT) throw Failure(LARGE_RESPONSE)
                    // Also bound chunked responses. Read at most one byte past the limit.
                    val data = ByteArray(LIMIT + 1)
                    val count = inputStream.use { stream ->
                        var size = 0
                        while (size <= LIMIT) {
                            ensureActive()
                            val n = stream.read(data, size, data.size - size)
                            if (n == -1) break
                            if (n == 0) throw Failure(INVALID_RESPONSE)
                            size += n
                        }
                        if (size > LIMIT) throw Failure(LARGE_RESPONSE)
                        size
                    }
                    val body = data.decodeToString(0, count, throwOnInvalidSequence = true)
                    val result = Json.parseToJsonElement(body) as? JsonObject ?: throw Failure(INVALID_RESPONSE)
                    if (readPlan) readPlanText(result)
                    else {
                        if (result["ok"] != JsonPrimitive(true)) throw Failure("Il servizio non ha confermato l’operazione.")
                        null
                    }
                }
            } finally {
                connection.disconnect()
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Failure) {
            throw Failure(failure.message ?: INVALID_RESPONSE)
        } catch (_: SocketTimeoutException) {
            throw Failure("Tempo di attesa esaurito. Riprova tra poco.")
        } catch (_: Exception) {
            // HTTP and JSON exceptions may contain a private URL or a fragment of the response.
            throw Failure("Impossibile leggere la risposta. Controlla la rete e l’indirizzo del servizio.")
        }
    }

    private fun readPlanText(result: JsonObject): String? {
        val field = result["plan"]
        if (field == JsonNull) return null
        if (field !is JsonPrimitive || !field.isString || field.content.isBlank()) {
            throw Failure(INVALID_RESPONSE)
        }
        if (field.content.encodeToByteArray(throwOnInvalidSequence = true).size > PLAN_LIMIT) {
            throw Failure("Il piano supera 16.000 byte. Richiedi una versione più breve.")
        }
        return field.content
    }

    private class Failure(message: String) : IllegalStateException(message)

    private companion object {
        const val LIMIT = 64 * 1024
        const val PROMPT_LIMIT = 24_000
        const val PLAN_LIMIT = 16_000
        val TOKEN = Regex("[A-Za-z0-9._~-]{32,256}")
        const val LARGE_REQUEST = "La richiesta supera 64 KiB. Riduci il testo condiviso."
        const val LARGE_RESPONSE = "La risposta supera 64 KiB. Richiedi un piano più breve."
        const val INVALID_RESPONSE = "Il servizio non ha restituito un piano valido."
        val SESSION = Regex("(?i)[a-f0-9]{8}-[a-f0-9]{4}-4[a-f0-9]{3}-[89ab][a-f0-9]{3}-[a-f0-9]{12}")

        fun parseBase(input: String): String {
            val uri = try {
                URI(input).parseServerAuthority()
            } catch (_: Exception) { null }
            require(uri != null && uri.scheme.equals("https", ignoreCase = true) &&
                !uri.host.isNullOrBlank() && uri.rawUserInfo == null &&
                uri.rawQuery == null && uri.rawFragment == null &&
                (uri.port == -1 || uri.port in 1..65535) && uri.normalize() == uri
            ) { "Inserisci un indirizzo HTTPS valido, senza credenziali, parametri o frammenti." }
            return uri.toASCIIString().trimEnd('/')
        }

        fun statusMessage(status: Int) = when (status) {
            in 300..399 -> "Il servizio richiede un reindirizzamento. Verifica l’indirizzo HTTPS."
            400, 422 -> "Il servizio ha rifiutato la richiesta. Controlla il testo e la sessione."
            401, 403 -> "Accesso negato. Verifica la chiave di accesso."
            404, 410 -> "Sessione o servizio non disponibile. Controlla l’indirizzo e la sessione."
            408, 504 -> "Il servizio non ha risposto in tempo. Riprova tra poco."
            409 -> "La sessione è già in uso. Creane una nuova."
            413 -> LARGE_REQUEST
            429 -> "Troppe richieste. Attendi prima di riprovare."
            else -> "Servizio temporaneamente non disponibile. Riprova tra poco."
        }
    }
}
