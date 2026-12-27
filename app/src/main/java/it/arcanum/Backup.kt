package it.arcanum

import it.arcanum.domain.Engine
import it.arcanum.domain.Pause
import it.arcanum.domain.Status
import it.arcanum.domain.World
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.security.GeneralSecurityException
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Portable v1 format: magic, version, 16-byte salt, 12-byte nonce, AES-GCM ciphertext
 * and 16-byte tag. All header bytes are authenticated. Parameters are fixed by version,
 * so an untrusted file cannot control the KDF workload or the size of the allocations.
 * Run on a worker thread. The caller owns the SAF streams.
 */
object Backup {
    private const val VERSION = 1
    private const val LIMIT = 16 * 1024 * 1024
    private const val TAG = 16
    private val magic = "ARCANUM".encodeToByteArray()
    private val json = Json { encodeDefaults = true }
    private val random = SecureRandom()
    private const val TOO_LARGE = "La copia supera il limite di 16 MiB."
    private const val INVALID = "Il file non è una copia ARCANUM valida."

    private fun cipher(mode: Int, password: String, header: ByteArray): Cipher {
        val spec = PBEKeySpec(password.toCharArray(), header.copyOfRange(8, 24), 600_000, 256)
        val secret = try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
        try {
            return Cipher.getInstance("AES/GCM/NoPadding").apply {
                init(mode, SecretKeySpec(secret, "AES"), GCMParameterSpec(8 * TAG, header, 24, 12))
                updateAAD(header)
            }
        } finally {
            secret.fill(0)
        }
    }

    fun encode(world: World, password: String): ByteArray {
        require(password.length >= 8 && password.isNotBlank()) { "Usa almeno 8 caratteri per la password." }
        Engine.validate(world)
        val header = ByteArray(36).also { random.nextBytes(it) }
        magic.copyInto(header)
        header[magic.size] = VERSION.toByte()
        val content = json.encodeToString(world).encodeToByteArray()
        try {
            require(content.size <= LIMIT - header.size - TAG) { TOO_LARGE }
            return header + cipher(Cipher.ENCRYPT_MODE, password, header).doFinal(content)
        } finally {
            content.fill(0)
        }
    }

    fun read(stream: InputStream, password: String): World {
        val bytes = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        while (true) {
            val size = stream.read(buffer)
            if (size == -1) break
            require(size > 0) { INVALID }
            require(bytes.size() + size <= LIMIT) { TOO_LARGE }
            bytes.write(buffer, 0, size)
        }
        return decode(bytes.toByteArray(), password)
    }

    fun decode(bytes: ByteArray, password: String): World {
        require(bytes.size <= LIMIT) { TOO_LARGE }
        require(bytes.size > 36 + TAG && bytes.copyOfRange(0, magic.size).contentEquals(magic)) { INVALID }
        require(bytes[magic.size].toInt() == VERSION) { "Versione della copia non supportata." }
        val header = bytes.copyOfRange(0, 36)
        val content = try {
            cipher(Cipher.DECRYPT_MODE, password, header)
                .doFinal(bytes, header.size, bytes.size - header.size)
        } catch (_: GeneralSecurityException) {
            throw IllegalArgumentException("Password errata o copia danneggiata.")
        }
        // Never expose the plaintext or the parser's excerpt in an error message.
        return try {
            val world = json.decodeFromString<World>(content.decodeToString(throwOnInvalidSequence = true))
            Engine.validate(world)
            world
        } catch (_: Exception) {
            throw IllegalArgumentException("I dati della copia non sono coerenti.")
        } finally {
            content.fill(0)
        }
    }

    /** Keep local conflicts and all local economic facts. Tombstones in the ledger
     * also prevent a deleted task reappearing with a second entitlement. */
    fun personal(imported: World, current: World): World {
        Engine.validate(imported)
        val known = current.tasks.mapTo(hashSetOf()) { it.id }
        current.entries.mapTo(known) { it.key.taskId }
        val now = System.currentTimeMillis()
        val additions = imported.tasks.filter { it.id !in known }.map {
            if (it.binding) it.copy(bindingSince = now) else it
        }
        if (additions.isEmpty()) return current
        val ids = additions.mapTo(hashSetOf()) { it.id }
        val progress = imported.progress.filter { it.key.taskId in ids }.map {
            it.copy(
                imported = it.imported || it.status != Status.OPEN || it.receiptId != null,
                receiptId = null, snoozedUntil = null
            )
        }
        // A global pause in the other archive must not suspend unrelated local tasks.
        val globalCount = imported.pauses.count { it.taskId == null }
        require(globalCount.toLong() * ids.size <= 100_000L) {
            "Troppe sospensioni globali per l’importazione parziale. Prova il ripristino completo."
        }
        val pauses = imported.pauses.flatMap { pause ->
            when (pause.taskId) {
                null -> ids.map { id -> Pause(pause.start, pause.end, id) }
                in ids -> listOf(pause)
                else -> emptyList()
            }
        }
        return current.copy(
            tasks = current.tasks + additions,
            progress = current.progress + progress,
            pauses = (current.pauses + pauses).distinct()
        ).also { Engine.validate(it) }
    }
}
