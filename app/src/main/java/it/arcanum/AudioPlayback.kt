package it.arcanum

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import android.os.Handler
import android.os.SystemClock
import java.util.ArrayDeque
import kotlin.random.Random

private val AudioTrack.resource: Int get() = when (this) {
    AudioTrack.THEME -> R.raw.tema
    AudioTrack.LIBRARY -> R.raw.laboratorio
    AudioTrack.BATTLE -> R.raw.battaglia
    AudioTrack.RAIN -> R.raw.pioggia
}

private val AudioCue.resource: Int get() = when (this) {
    AudioCue.CRAFT, AudioCue.FRACTURE -> R.raw.suono_forgia
    AudioCue.HEAL -> R.raw.suono_cura
    AudioCue.VICTORY -> R.raw.suono_vittoria
    AudioCue.CONFIRM, AudioCue.READY -> R.raw.suono_carta
    AudioCue.IMPACT -> R.raw.suono_colpo
    AudioCue.MAGIC, AudioCue.PHASE -> R.raw.suono_magia
    AudioCue.GUARD -> R.raw.suono_parata
    AudioCue.WARNING -> R.raw.suono_allerta
    AudioCue.DODGE -> R.raw.suono_schivata
}

/** At most two decoders. Playback is asynchronous and all callbacks run on the main looper. */
internal class AudioTracks(
    private val context: Context,
    private val handler: Handler,
    private val attributes: AudioAttributes,
    private val previewEnded: () -> Unit
) {
    private var current: Layer? = null
    private var outgoing: Layer? = null
    private var gain = 0f

    private inner class Layer(val track: AudioTrack, val preview: Boolean) {
        val player = MediaPlayer()
        var prepared = false
        var released = false
        var volume = 0f
        var fade: Runnable? = null

        fun open() {
            player.setAudioAttributes(attributes)
            checkNotNull(context.resources.openRawResourceFd(track.resource)).use {
                player.setDataSource(it.fileDescriptor, it.startOffset, it.length)
            }
            player.setOnErrorListener { _, _, _ -> failed(); true }
            player.setOnCompletionListener { if (preview && current === this) previewEnded() }
            player.setOnPreparedListener {
                if (current !== this || released) return@setOnPreparedListener
                prepared = true
                runCatching {
                    player.isLooping = !preview
                    player.setVolume(0f, 0f)
                    if (gain > 0) {
                        player.start()
                        ramp(gain, if (preview) 200 else 800)
                    }
                }.onFailure { failed() }
            }
            player.prepareAsync()
        }

        fun failed() {
            val active = current === this
            if (active) current = null
            release()
            if (active && preview) previewEnded()
        }

        fun ramp(target: Float, millis: Int, end: (() -> Unit)? = null) {
            cancelRamp()
            if (!prepared || released) {
                end?.invoke()
                return
            }
            val from = volume
            val start = SystemClock.uptimeMillis()
            val task = object : Runnable {
                override fun run() {
                    if (released || fade !== this) return
                    val progress = ((SystemClock.uptimeMillis() - start) / millis.toFloat()).coerceIn(0f, 1f)
                    volume = from + (target - from) * progress
                    try {
                        player.setVolume(volume, volume)
                    } catch (_: IllegalStateException) {
                        failed()
                        return
                    }
                    if (progress < 1f) handler.postDelayed(this, 20L)
                    else {
                        fade = null
                        end?.invoke()
                    }
                }
            }
            fade = task
            task.run()
        }

        fun cancelRamp() {
            fade?.let(handler::removeCallbacks)
            fade = null
        }

        fun release() {
            if (released) return
            released = true
            cancelRamp()
            runCatching {
                player.setOnPreparedListener(null)
                player.setOnErrorListener(null)
                player.setOnCompletionListener(null)
                player.release()
            }
        }
    }

    private fun discardTail() {
        outgoing?.release()
        outgoing = null
    }

    fun clear() {
        gain = 0f
        discardTail()
        current?.release()
        current = null
    }

    fun interrupt() {
        gain = 0f
        discardTail()
        val layer = current ?: return
        layer.cancelRamp()
        if (layer.prepared) runCatching {
            layer.player.setVolume(0f, 0f)
            layer.volume = 0f
            if (layer.player.isPlaying) layer.player.pause()
        }.onFailure { layer.failed() }
    }

    fun suspendBattle() {
        gain = 0f
        discardTail()
        val layer = current ?: return
        if (!layer.prepared || layer.track != AudioTrack.BATTLE) clear()
        else layer.ramp(0f, 200) { interrupt() }
    }

    fun schedule(track: AudioTrack?, target: Float, preview: Boolean, rampMs: Int) {
        if (track == null) {
            clear()
            return
        }
        val old = current
        gain = target.coerceIn(0f, 1f)
        if (old?.track == track && old.preview == preview) {
            if (old.prepared) runCatching {
                if (!old.player.isPlaying) old.player.start()
                old.ramp(gain, rampMs)
            }.onFailure { old.failed() }
            return
        }
        discardTail()
        if (old != null) {
            outgoing = old
            old.ramp(0f, 800) { if (outgoing === old) discardTail() }
        }
        current = null
        val layer = runCatching { Layer(track, preview) }.getOrNull()
        if (layer == null) {
            if (preview) previewEnded()
            return
        }
        current = layer
        runCatching { layer.open() }.onFailure { layer.failed() }
    }
}

/** Separate pools reserve two voices for tactical cues even under repeated UI input. */
internal class AudioEffects(
    private val context: Context,
    private val cues: Set<AudioCue>,
    private val gain: (AudioBus) -> Float
) {
    private val attributes = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
    private val recent = mutableMapOf<AudioCue, Long>()

    private inner class Bank(val limit: Int, allowed: List<AudioCue>) {
        val pool = SoundPool.Builder().setAudioAttributes(attributes).setMaxStreams(limit).build()
        val voices = ArrayDeque<Pair<Int, AudioBus>>()
        val ready = mutableSetOf<Int>()
        val pending = mutableMapOf<Int, Pair<AudioCue, Long>>()
        val samples = mutableMapOf<Int, Int>()
        var released = false

        init {
            pool.setOnLoadCompleteListener { _, id, status ->
                if (!released && status == 0) {
                    ready.add(id)
                    val wait = pending.remove(id)
                    if (wait != null && SystemClock.uptimeMillis() - wait.second < 180) {
                        play(wait.first)
                    }
                }
            }
            for (resource in allowed.map { it.resource }.distinct()) {
                runCatching { pool.load(context, resource, 1) }.getOrNull()?.takeIf { it > 0 }
                    ?.let { samples[resource] = it }
            }
        }

        fun play(cue: AudioCue) {
            if (released) return
            val id = samples[cue.resource] ?: return
            val volume = gain(cue.bus)
            if (volume <= 0f) return
            if (id !in ready) {
                pending[id] = cue to SystemClock.uptimeMillis()
                return
            }
            val speed = if (cue == AudioCue.IMPACT) .98f + Random.nextFloat() * .04f else 1f
            val voice = pool.play(id, volume, volume, cue.priority, 0, speed)
            if (voice != 0) {
                if (voices.size >= limit) pool.stop(voices.removeFirst().first)
                voices.addLast(voice to cue.bus)
            }
        }

        fun volume() {
            for ((voice, bus) in voices) {
                val value = gain(bus)
                pool.setVolume(voice, value, value)
            }
        }

        fun stop() {
            pending.clear()
            for ((voice, _) in voices) pool.stop(voice)
            voices.clear()
        }

        fun release() {
            released = true
            pool.setOnLoadCompleteListener(null)
            pool.release()
        }
    }

    private fun bank(voices: Int, tactical: Boolean): Bank? {
        val subset = cues.filter { (it.priority == 3) == tactical }
        if (subset.isEmpty()) return null
        return runCatching { Bank(voices, subset) }.getOrNull()
    }

    private val important = bank(2, true)
    private val normal = bank(4, false)

    fun play(cue: AudioCue): Boolean {
        if (cue !in cues || gain(cue.bus) <= 0) return false
        val now = SystemClock.uptimeMillis()
        val previous = recent[cue]
        val gap = if (cue == AudioCue.READY) 2_500L else 110L
        if (previous != null && now - previous < gap) return false
        recent[cue] = now
        val bank = (if (cue.priority == 3) important else normal) ?: return false
        bank.play(cue)
        return true
    }

    fun volume() { important?.volume(); normal?.volume() }
    fun stop() { important?.stop(); normal?.stop() }
    fun release() { important?.release(); normal?.release() }
}
