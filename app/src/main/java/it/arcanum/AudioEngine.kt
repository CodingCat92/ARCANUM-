package it.arcanum

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

@Composable
internal fun rememberAudio(): AudioEngine {
    val context = LocalContext.current.applicationContext
    return remember(context) { AudioEngine.get(context) }
}

/** One foreground owner. A late disposal during rotation cannot mute its successor. */
@Composable
internal fun AudioHost(scene: AudioScene) {
    val audio = rememberAudio()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val token = remember(lifecycle) { Any() }
    val latest by rememberUpdatedState(scene)
    DisposableEffect(lifecycle, audio) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> audio.bind(token, latest)
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_DESTROY -> audio.unbind(token)
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            audio.unbind(token)
        }
    }
    SideEffect { audio.route(token, scene) }
}

internal class AudioEngine private constructor(private val context: Context) {
    companion object {
        private var instance: AudioEngine? = null
        fun get(context: Context): AudioEngine {
            val app = context.applicationContext
            return instance?.takeIf { it.context === app } ?: AudioEngine(app).also { instance = it }
        }
    }

    private val saved = context.getSharedPreferences("arcanum.sound.v1", Context.MODE_PRIVATE)
    private fun level(key: String, default: Int) = saved.getInt(key, default).coerceIn(0, 100)
    var mix by mutableStateOf(AudioMix(
        muted = saved.getBoolean("muted", false),
        rain = saved.getBoolean("rain", false),
        night = saved.getBoolean("night", false),
        master = level("master", 70),
        music = level("music", 45),
        ambience = level("ambience", 30),
        effects = level("effects", 65),
        ui = level("ui", 30)
    ))
        private set
    var preview by mutableStateOf(false)
        private set
    var deviceSilent by mutableStateOf(false)
        private set
    var focus by mutableStateOf(FocusState.FREE)
        private set

    private val manager = context.getSystemService(AudioManager::class.java)
    private val handler = Handler(Looper.getMainLooper())
    private val attributes = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build()
    private val tracks = AudioTracks(context, handler, attributes) { stopPreview() }
    private var pool: AudioEffects? = null
    private var scene = AudioScene.SILENT
    private var active = AudioRoute()
    private var owner: Any? = null
    private var playing = false
    private var focusRequest: AudioFocusRequest? = null
    private var generation = 0L
    private var registered = false
    private var duckUntil = 0L
    private val restoreMusic = Runnable { if (focus.gain > 0) adjustTracks(350) }
    private val dropFocus = Runnable { if (!active.needsFocus) abandonFocus() }
    private val endPreview = Runnable { stopPreview() }

    private val outputChanges = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (owner == null) return
            when (intent.action) {
                AudioManager.RINGER_MODE_CHANGED_ACTION -> {
                    val silent = isSilent()
                    if (silent != deviceSilent) {
                        deviceSilent = silent
                        if (silent) preview = false
                        update()
                    }
                }
                AudioManager.ACTION_AUDIO_BECOMING_NOISY -> silence(lost = true)
            }
        }
    }

    private fun isSilent(): Boolean = runCatching {
        manager?.ringerMode != AudioManager.RINGER_MODE_NORMAL
    }.getOrDefault(true)

    fun bind(token: Any, requested: AudioScene) {
        if (owner !== token) {
            owner?.let(::unbind)
            owner = token
            deviceSilent = isSilent()
            val filter = IntentFilter(AudioManager.RINGER_MODE_CHANGED_ACTION).apply {
                addAction(AudioManager.ACTION_AUDIO_BECOMING_NOISY)
            }
            registered = runCatching {
                ContextCompat.registerReceiver(context, outputChanges, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
            }.isSuccess
        }
        scene = requested
        update()
    }

    fun unbind(token: Any) {
        if (owner !== token) return
        owner = null
        if (registered) runCatching { context.unregisterReceiver(outputChanges) }
        registered = false
        scene = AudioScene.SILENT
        playing = false
        silence()
    }

    fun route(token: Any, next: AudioScene) {
        if (owner !== token || scene == next) return
        val before = scene
        scene = next
        // Neither the agenda nor a user-initiated preview inherits another scene's tail.
        if (before == AudioScene.AGENDA || next == AudioScene.AGENDA ||
            before == AudioScene.SILENT || next == AudioScene.SILENT) {
            silence(lost = focus == FocusState.LOST)
        }
        if (next != AudioScene.BATTLE) playing = false
        update()
    }

    fun battleRunning(value: Boolean) {
        if (value == playing) return
        playing = value
        if (scene == AudioScene.BATTLE) update()
    }

    fun configure(next: AudioMix) {
        if (mix == next) return
        mix = next
        saved.edit().putBoolean("muted", next.muted).putBoolean("rain", next.rain)
            .putBoolean("night", next.night).putInt("master", next.master)
            .putInt("music", next.music).putInt("ambience", next.ambience)
            .putInt("effects", next.effects).putInt("ui", next.ui).apply()
        if (mix.gain(AudioBus.MUSIC) == 0f) preview = false
        update()
    }

    fun listen() {
        if (scene != AudioScene.SILENT || owner == null || deviceSilent || mix.gain(AudioBus.MUSIC) <= 0f) return
        if (focus == FocusState.LOST) focus = FocusState.FREE
        preview = true
        handler.removeCallbacks(endPreview)
        handler.postDelayed(endPreview, 30_000L)
        update()
    }

    fun stopPreview() {
        handler.removeCallbacks(endPreview)
        if (!preview) return
        preview = false
        update()
    }

    private fun gain(bus: AudioBus) = mix.gain(bus) * focus.gain

    fun play(cue: AudioCue) {
        if (owner == null || deviceSilent || focus.gain == 0f || cue !in active.cues) return
        if (pool?.play(cue) != true || cue.duckMs == 0L || active.track == null) return
        duckUntil = maxOf(duckUntil, SystemClock.uptimeMillis() + cue.duckMs)
        handler.removeCallbacks(restoreMusic)
        adjustTracks(50)
        handler.postAtTime(restoreMusic, duckUntil)
    }

    private fun adjustTracks(rampMs: Int) {
        val attenuation = if (active.bus == AudioBus.MUSIC && SystemClock.uptimeMillis() < duckUntil) .55f else 1f
        tracks.schedule(active.track, gain(active.bus) * attenuation, active.preview, rampMs)
    }

    private fun update() {
        val next = audioRoute(scene, mix, owner != null, deviceSilent, playing, preview)
        handler.removeCallbacks(dropFocus)
        if (next.cues != active.cues) {
            pool?.release()
            pool = null
            handler.removeCallbacks(restoreMusic)
            duckUntil = 0
        }
        val paused = scene == AudioScene.BATTLE && !playing && owner != null && !deviceSilent &&
            !mix.muted && mix.master > 0 && focus.gain > 0
        active = next
        if (!next.needsFocus) {
            if (paused) {
                tracks.suspendBattle()
                handler.postDelayed(dropFocus, 220)
            } else silence(lost = focus == FocusState.LOST)
            return
        }
        if (focus == FocusState.FREE) requestFocus()
        if (focus.gain == 0f) return
        if (pool == null && next.cues.isNotEmpty()) pool = AudioEffects(context, next.cues, ::gain)
        pool?.volume()
        adjustTracks(100)
    }

    private fun requestFocus() {
        val version = ++generation
        val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(attributes)
            .setWillPauseWhenDucked(true)
            .setOnAudioFocusChangeListener({ change ->
                if (version == generation && owner != null) onFocus(change)
            }, handler).build()
        focusRequest = request
        val answer = runCatching { manager?.requestAudioFocus(request) }.getOrNull()
        if (answer == AudioManager.AUDIOFOCUS_REQUEST_GRANTED) focus = FocusState.HELD
        else silence(lost = true)
    }

    private fun onFocus(change: Int) {
        val event = when (change) {
            AudioManager.AUDIOFOCUS_GAIN -> FocusEvent.GAIN
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> FocusEvent.DUCK
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> FocusEvent.PAUSE
            AudioManager.AUDIOFOCUS_LOSS -> FocusEvent.LOSS
            else -> return
        }
        focus = focus.accept(event)
        when (focus) {
            FocusState.LOST -> silence(lost = true)
            FocusState.INTERRUPTED -> {
                tracks.interrupt()
                pool?.stop()
            }
            FocusState.HELD, FocusState.DUCKED -> update()
            FocusState.FREE -> Unit
        }
    }

    private fun abandonFocus(lost: Boolean = false) {
        generation++
        val request = focusRequest
        focusRequest = null
        focus = if (lost) FocusState.LOST else FocusState.FREE
        if (request != null) runCatching { manager?.abandonAudioFocusRequest(request) }
    }

    private fun silence(lost: Boolean = false) {
        preview = false
        active = AudioRoute()
        duckUntil = 0
        handler.removeCallbacks(endPreview)
        handler.removeCallbacks(restoreMusic)
        handler.removeCallbacks(dropFocus)
        pool?.release()
        pool = null
        tracks.clear()
        abandonFocus(lost)
    }
}
