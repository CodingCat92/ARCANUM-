package it.arcanum

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.URL
import java.security.cert.Certificate
import javax.net.ssl.HttpsURLConnection
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.*
import org.junit.Assert.*
import org.junit.Test

class PlannerClientTest {
    private val base = "https://planner.invalid/prefix"
    private val token = "fake-access-token-" + "0".repeat(32)
    private val session = "cbd07157-d440-45bc-93b1-8c18979c1321"
    private val prompt = "Programma «Lettura»\nPrima di cena."
    private val plan = """{"changes":[]}"""
    private val calls = mutableListOf<Fake>()

    private class Fake(url: URL, val body: String, val status: Int) : HttpsURLConnection(url) {
        val sent = ByteArrayOutputStream()
        var closed = false
        override fun connect() = Unit
        override fun disconnect() { closed = true }
        override fun usingProxy() = false
        override fun getCipherSuite() = "fake"
        override fun getServerCertificates() = emptyArray<Certificate>()
        override fun getLocalCertificates() = null
        override fun getResponseCode() = status
        override fun getOutputStream() = sent
        override fun getInputStream() = body.byteInputStream()
        override fun getContentLengthLong() = -1L
    }

    private fun client(body: String, status: Int = 200) = PlannerClient("$base/", token) { url ->
        Fake(url, body, status).also { calls.add(it) }
    }

    @Test fun shareAskWaitReadAndRevokeUseTheContractWithoutRedirectsOrCaches() = runBlocking {
        val ok = """{"ok":true}"""
        val response = buildJsonObject { put("plan", plan) }.toString()
        client(ok).share(session, prompt)
        assertEquals(plan, client(response).ask(session, prompt))
        assertNull(client("""{"plan":null}""").fetch(session))
        assertEquals(plan, client(response).fetch(session))
        client(ok).revoke(session)

        val expected = listOf(
            "POST /device/share", "POST /device/ask", "GET /device/plan?session=$session",
            "GET /device/plan?session=$session", "DELETE /device/share?session=$session"
        )
        assertEquals(expected, calls.map { it.requestMethod + " " + it.url.toString().removePrefix(base) })
        for (request in calls) {
            assertTrue(request.closed)
            assertFalse(request.useCaches)
            assertFalse(request.instanceFollowRedirects)
            assertTrue(request.getRequestProperty("Authorization") == "Bearer $token")
            assertEquals("no-store", request.getRequestProperty("Cache-Control"))
            val body = request.sent.toString("UTF-8")
            assertFalse(request.url.toString().contains(token))
            assertFalse(body.contains(token))
            if (request.requestMethod == "POST") {
                assertTrue(request.getRequestProperty("Content-Type").startsWith("application/json"))
                val data = Json.parseToJsonElement(body).jsonObject
                assertEquals(setOf("prompt", "session"), data.keys)
                assertEquals(prompt, data.getValue("prompt").jsonPrimitive.content)
                assertEquals(session, data.getValue("session").jsonPrimitive.content)
            } else assertEquals("", body)
        }
    }

    private suspend fun rejected(call: suspend () -> Any?) {
        val error = runCatching { call() }.exceptionOrNull()
        assertTrue(error is IllegalStateException || error is IllegalArgumentException)
        val message = checkNotNull(error).message.orEmpty()
        assertTrue(message.isNotEmpty())
        assertFalse(message.contains(token) || message.contains(session) || message.contains(prompt))
        // Coroutine stack-trace recovery can wrap the original validation exception.
        // Every copy must have the same sanitized type and text, with no transport data.
        for (cause in generateSequence(error) { it.cause }) {
            assertEquals(error.javaClass, cause.javaClass)
            assertTrue(cause.message == message)
            assertTrue(cause.suppressed.isEmpty())
        }
    }

    @Test fun invalidSettingsAndPayloadsAreRejectedBeforeOpeningAnyConnection() = runBlocking {
        for (invalid in listOf("http://planner.invalid", "https://$token@planner.invalid", "$base?key=$token",
            "$base#fragment", "https:/invalid", "https://bad host")) {
            rejected { PlannerClient(invalid, token) }
        }
        rejected { PlannerClient(base, "$token\n") }
        val client = client("{}")
        rejected { client.fetch("not-a-session") }
        rejected { client.fetch(session.replace("-45bc-", "-15bc-")) }
        rejected { client.fetch("$session&extra=true") }
        rejected { client.share(session, " ") }
        rejected { client.share(session, "é".repeat(12_001)) }
        // The raw prompt fits but escaping each control character exceeds the wire limit.
        rejected { client.ask(session, "x" + "\u0001".repeat(11_000)) }
        assertTrue(calls.isEmpty())
    }

    @Test fun redirectsPrivateErrorsAndMalformedResultsNeverLeakDetails() = runBlocking {
        for (status in listOf(301, 307, 308, 401, 403, 404, 429, 502)) {
            rejected { client("$token $session $prompt", status).fetch(session) }
        }
        for (bad in listOf("{}", "{", """{"plan":false}""", """{"plan":[] }""", """{"plan":" "}""")) {
            rejected { client(bad).fetch(session) }
        }
        rejected { client("""{"ok":false}""").revoke(session) }
        rejected { client("""{"plan":null}""").ask(session, prompt) }
        rejected { PlannerClient(base, token) { throw IOException("$token $session $prompt") }.fetch(session) }
        assertTrue(calls.all { it.closed && !it.instanceFollowRedirects })
    }

    @Test fun responseLimitAppliesToChunkedBodiesAndToDecodedPlanText() = runBlocking {
        val empty = """{"plan":null}"""
        assertNull(client(empty.padEnd(65_536)).fetch(session))
        rejected { client(empty.padEnd(65_537)).fetch(session) }
        rejected { client(buildJsonObject { put("plan", "è".repeat(8_001)) }.toString()).fetch(session) }
        assertTrue(calls.all { it.closed })
    }
}
