package it.arcanum

import it.arcanum.domain.*
import org.junit.Assert.*
import org.junit.Test

class AudioPolicyTest {
    private val mix = AudioMix()

    private fun route(scene: AudioScene, levels: AudioMix = mix, foreground: Boolean = true,
        silent: Boolean = false, running: Boolean = true, preview: Boolean = false) =
        audioRoute(scene, levels, foreground, silent, running, preview)

    @Test fun agendaCannotInheritMusicEffectsOrPreview() {
        repeat(10) {
            assertEquals(AudioTrack.THEME, route(AudioScene.STORY).track)
            assertFalse(route(AudioScene.AGENDA, preview = true).needsFocus)
            assertEquals(AudioTrack.BATTLE, route(AudioScene.BATTLE).track)
            val agenda = route(AudioScene.AGENDA, mix.copy(rain = true), preview = true)
            assertEquals(AudioTrack.RAIN, agenda.track)
            assertTrue(agenda.cues.isEmpty())
            assertFalse(agenda.preview)
        }
    }

    @Test fun backgroundRingerAndMasterOverrideEveryRoute() {
        for (scene in AudioScene.entries) {
            val audible = mix.copy(rain = true)
            assertFalse(route(scene, audible, foreground = false, preview = true).needsFocus)
            assertFalse(route(scene, audible, silent = true, preview = true).needsFocus)
            assertFalse(route(scene, audible.copy(muted = true), preview = true).needsFocus)
            assertFalse(route(scene, audible.copy(master = 0), preview = true).needsFocus)
        }
    }

    @Test fun channelRoutingAndPauseUseSeparateBuses() {
        assertEquals(AudioTrack.LIBRARY, route(AudioScene.PROFILE).track)
        assertEquals(AudioTrack.LIBRARY, route(AudioScene.LAB).track)
        assertEquals(AudioTrack.THEME, route(AudioScene.KINGDOM).track)
        assertFalse(route(AudioScene.BATTLE, running = false).needsFocus)
        assertFalse(route(AudioScene.SILENT).needsFocus)
        assertTrue(route(AudioScene.SILENT, preview = true).preview)
        val effectsOnly = route(AudioScene.BATTLE, mix.copy(music = 0, ui = 0))
        assertNull(effectsOnly.track)
        assertTrue(AudioCue.WARNING in effectsOnly.cues)
        assertFalse(AudioCue.READY in effectsOnly.cues)
        val uiOnly = route(AudioScene.LAB, mix.copy(music = 0, effects = 0))
        assertEquals(setOf(AudioCue.CONFIRM), uiOnly.cues)
        assertTrue(route(AudioScene.BATTLE).cues.none { it == AudioCue.CRAFT })
    }

    @Test fun focusGainResumesOnlyAnInterruptedSession() {
        val paused = FocusState.HELD.accept(FocusEvent.PAUSE)
        assertEquals(0f, paused.gain, 0f)
        assertEquals(paused, paused.accept(FocusEvent.DUCK))
        assertEquals(FocusState.HELD, paused.accept(FocusEvent.GAIN))
        assertEquals(.25f, FocusState.HELD.accept(FocusEvent.DUCK).gain, 0f)
        assertEquals(FocusState.LOST, paused.accept(FocusEvent.LOSS).accept(FocusEvent.GAIN))
        assertEquals(FocusState.FREE, FocusState.FREE.accept(FocusEvent.GAIN))
    }

    @Test fun nightReducesEffectsMoreThanMusicWithoutBypassingMute() {
        val night = mix.copy(night = true)
        assertEquals(.315f, mix.gain(AudioBus.MUSIC), .001f)
        assertEquals(.21f, mix.gain(AudioBus.AMBIENCE), .001f)
        assertTrue(night.gain(AudioBus.EFFECTS) / mix.gain(AudioBus.EFFECTS) <
            night.gain(AudioBus.MUSIC) / mix.gain(AudioBus.MUSIC))
        for (bus in AudioBus.entries) assertEquals(0f, night.copy(muted = true).gain(bus), 0f)
    }

    @Test fun warningsAndDefenseFollowTheSimulation() {
        val actor = Battle("sound", remaining = 1)
        val warning = Combat.step(actor)
        assertEquals(AudioCue.WARNING, battleSound(actor, warning))
        assertNull(battleSound(warning, Combat.step(warning)))
        assertNull(orderSound(Order.GUARD))
        val raised = Combat.act(warning.copy(remaining = 1), Order.GUARD)
        assertEquals(AudioCue.GUARD, battleSound(raised, Combat.step(raised)))
        assertNull(battleSound(raised, raised))
        assertNull(battleSound(actor, actor.copy(tick = 1, outcome = Outcome.RETREAT)))
    }

    @Test fun fractureTakesPriorityAndCannotRepeatEachFrame() {
        val danger = Battle("alarm", wave = 2, enemyHp = 360, stage = Stage.WARNING,
            target = Point2(218f, 400f), remaining = 1, guard = 25, integrity = 1)
        val broken = Combat.step(danger.copy(guard = 42))
        assertEquals(AudioCue.FRACTURE, battleSound(danger, broken))
        assertNull(battleSound(broken, Combat.step(broken)))
    }
}
