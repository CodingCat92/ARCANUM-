package it.arcanum

import android.content.Context
import android.media.AudioManager
import android.os.Looper
import java.time.Duration
import org.robolectric.shadows.ShadowMediaPlayer
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AudioEngineTest {
    private val app get() = RuntimeEnvironment.getApplication()
    private val manager get() = checkNotNull(app.getSystemService(AudioManager::class.java))

    @Test fun interruptedFocusCanResumeButLateCallbacksCannotReviveAudio() {
        val audio = AudioEngine.get(app)
        val token = Any()
        val previous = audio.mix
        try {
            // Exercise the real focus listener without depending on decoded sample timing.
            audio.configure(AudioMix(music = 0))
            audio.bind(token, AudioScene.KINGDOM)
            assertEquals(FocusState.HELD, audio.focus)
            val listener = shadowOf(manager).lastAudioFocusRequest.listener
            listener.onAudioFocusChange(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT)
            assertEquals(FocusState.INTERRUPTED, audio.focus)
            listener.onAudioFocusChange(AudioManager.AUDIOFOCUS_GAIN)
            assertEquals(FocusState.HELD, audio.focus)
            listener.onAudioFocusChange(AudioManager.AUDIOFOCUS_LOSS)
            listener.onAudioFocusChange(AudioManager.AUDIOFOCUS_GAIN)
            assertEquals(FocusState.LOST, audio.focus)
            audio.unbind(token)
            listener.onAudioFocusChange(AudioManager.AUDIOFOCUS_GAIN)
            assertEquals(FocusState.FREE, audio.focus)
        } finally {
            audio.unbind(token)
            audio.configure(previous)
        }
    }

    @Test fun departingActivityCannotStopItsReplacementAndAgendaAbandonsFocus() {
        val audio = AudioEngine.get(app)
        val old = Any()
        val current = Any()
        val previous = audio.mix
        try {
            audio.configure(AudioMix(music = 0))
            audio.bind(old, AudioScene.LAB)
            audio.bind(current, AudioScene.LAB)
            audio.unbind(old)
            assertEquals(FocusState.HELD, audio.focus)
            val request = shadowOf(manager).lastAudioFocusRequest.audioFocusRequest
            audio.route(current, AudioScene.AGENDA)
            assertEquals(FocusState.FREE, audio.focus)
            assertSame(request, shadowOf(manager).lastAbandonedAudioFocusRequest)
        } finally {
            audio.unbind(current)
            audio.configure(previous)
        }
    }

    @Test fun localSettingsSurviveReleaseAndSilencePreventsPlayback() {
        val audio = AudioEngine.get(app)
        val token = Any()
        val previous = audio.mix
        try {
            audio.configure(AudioMix(muted = true, music = 15, rain = true, night = true))
            audio.bind(token, AudioScene.SILENT)
            audio.listen()
            audio.unbind(token)
            val store = app.getSharedPreferences("arcanum.sound.v1", Context.MODE_PRIVATE)
            assertEquals(15, store.getInt("music", -1))
            assertTrue(store.getBoolean("rain", false))
            assertTrue(store.getBoolean("night", false))
            assertTrue(store.getBoolean("muted", false))
            assertFalse(audio.preview)
            assertEquals(FocusState.FREE, audio.focus)
        } finally {
            audio.unbind(token)
            audio.configure(previous)
        }
    }

    @Test fun rapidChangesNeverLeaveATailInAgendaOrAfterExitingPreview() {
        val players = mutableListOf<ShadowMediaPlayer>()
        ShadowMediaPlayer.setMediaInfoProvider { ShadowMediaPlayer.MediaInfo(60_000, 30) }
        ShadowMediaPlayer.setCreateListener { _, shadow -> players.add(shadow) }
        val audio = AudioEngine.get(app)
        val token = Any()
        val previous = audio.mix
        val main = shadowOf(Looper.getMainLooper())
        try {
            audio.configure(AudioMix(effects = 0, ui = 0))
            audio.bind(token, AudioScene.SILENT)
            audio.listen()
            main.idleFor(Duration.ofMillis(120))
            assertTrue(players.single().isReallyPlaying)
            audio.stopPreview()
            assertFalse(audio.preview)
            assertEquals(ShadowMediaPlayer.State.END, players.single().state)
            repeat(10) {
                audio.route(token, AudioScene.STORY)
                main.idleFor(Duration.ofMillis(110))
                assertTrue(players.last().isReallyPlaying)
                audio.route(token, AudioScene.LAB)
                main.idleFor(Duration.ofMillis(50))
                assertEquals(2, players.count { it.isReallyPlaying })
                audio.route(token, AudioScene.BATTLE)
                audio.battleRunning(true)
                audio.route(token, AudioScene.AGENDA)
                main.idleFor(Duration.ofMillis(220))
                assertTrue(players.all { it.state == ShadowMediaPlayer.State.END })
                assertEquals(FocusState.FREE, audio.focus)
            }
        } finally {
            audio.unbind(token)
            audio.configure(previous)
            ShadowMediaPlayer.resetStaticState()
        }
    }
}
