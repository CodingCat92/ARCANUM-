package it.arcanum

import it.arcanum.domain.Battle
import it.arcanum.domain.Order
import it.arcanum.domain.Outcome
import it.arcanum.domain.Stage

internal enum class AudioScene { SILENT, AGENDA, STORY, KINGDOM, PROFILE, LAB, BATTLE }
internal enum class AudioTrack { THEME, LIBRARY, BATTLE, RAIN }
internal enum class AudioBus { MUSIC, AMBIENCE, EFFECTS, UI }

internal enum class AudioCue(
    val priority: Int = 2,
    val bus: AudioBus = AudioBus.EFFECTS,
    val duckMs: Long = 0L
) {
    CRAFT, HEAL, VICTORY, CONFIRM(1, AudioBus.UI),
    IMPACT, MAGIC, GUARD(3, duckMs = 380), DODGE(3, duckMs = 330),
    WARNING(3, duckMs = 650), FRACTURE(3, duckMs = 1_500), PHASE,
    READY(1, AudioBus.UI)
}

internal data class AudioMix(
    val muted: Boolean = false,
    val rain: Boolean = false,
    val night: Boolean = false,
    val master: Int = 70,
    val music: Int = 45,
    val ambience: Int = 30,
    val effects: Int = 65,
    val ui: Int = 30
) {
    fun gain(bus: AudioBus): Float {
        if (muted) return 0f
        val level = when (bus) {
            AudioBus.MUSIC -> music
            AudioBus.AMBIENCE -> ambience
            AudioBus.EFFECTS -> effects
            AudioBus.UI -> ui
        }
        val reduction = when {
            !night -> 1f
            bus == AudioBus.EFFECTS -> .48f
            bus == AudioBus.UI -> .55f
            else -> .76f
        }
        return master.coerceIn(0, 100) * level.coerceIn(0, 100) * reduction / 10_000f
    }
}

internal enum class FocusState(val gain: Float) {
    FREE(0f), HELD(1f), DUCKED(.25f), INTERRUPTED(0f), LOST(0f);

    fun accept(event: FocusEvent): FocusState {
        // A callback from an abandoned or permanently lost request cannot restart audio.
        if (this == FREE || this == LOST) return this
        return when (event) {
            FocusEvent.GAIN -> HELD
            FocusEvent.DUCK -> if (this == INTERRUPTED) INTERRUPTED else DUCKED
            FocusEvent.PAUSE -> INTERRUPTED
            FocusEvent.LOSS -> LOST
        }
    }
}

internal enum class FocusEvent { GAIN, DUCK, PAUSE, LOSS }

internal data class AudioRoute(
    val track: AudioTrack? = null,
    val cues: Set<AudioCue> = emptySet(),
    val preview: Boolean = false
) {
    val needsFocus get() = track != null || cues.isNotEmpty()
    val bus get() = if (track == AudioTrack.RAIN) AudioBus.AMBIENCE else AudioBus.MUSIC
}

private val gameCues = setOf(AudioCue.CRAFT, AudioCue.HEAL, AudioCue.CONFIRM, AudioCue.VICTORY)
private val battleCues = AudioCue.entries.toSet() - setOf(AudioCue.CRAFT, AudioCue.CONFIRM, AudioCue.VICTORY)

/** Agenda and preview use disjoint routes. They cannot inherit effects from the RPG. */
internal fun audioRoute(
    scene: AudioScene, mix: AudioMix, foreground: Boolean, deviceSilent: Boolean,
    playing: Boolean, preview: Boolean
): AudioRoute {
    if (!foreground || deviceSilent || mix.muted || mix.master <= 0) return AudioRoute()
    if (scene == AudioScene.SILENT) {
        return if (preview && mix.music > 0) AudioRoute(AudioTrack.THEME, preview = true) else AudioRoute()
    }
    if (scene == AudioScene.AGENDA) {
        return if (mix.rain && mix.ambience > 0) AudioRoute(AudioTrack.RAIN) else AudioRoute()
    }
    if (scene == AudioScene.BATTLE && !playing) return AudioRoute()
    val track = when (scene) {
        AudioScene.STORY, AudioScene.KINGDOM -> AudioTrack.THEME
        AudioScene.PROFILE, AudioScene.LAB -> AudioTrack.LIBRARY
        AudioScene.BATTLE -> AudioTrack.BATTLE
    }
    val effects = if (scene == AudioScene.BATTLE) battleCues else gameCues
    return AudioRoute(track.takeIf { mix.music > 0 }, effects.filterTo(linkedSetOf()) { mix.gain(it.bus) > 0f })
}

/** Only an accepted action can enter this path. Guard and dodge require their resolved outcome. */
internal fun orderSound(order: Order): AudioCue? = when (order) {
    Order.SPELL -> AudioCue.MAGIC
    Order.HEAL, Order.HEAL_NOX, Order.MANA -> AudioCue.HEAL
    else -> null
}

internal fun battleSound(before: Battle, after: Battle): AudioCue? {
    if (before.id != after.id || after.outcome != Outcome.ACTIVE || before.tick >= after.tick) return null
    val spell = after.spell
    return when {
        after.stage == Stage.WARNING && before.stage != Stage.WARNING -> AudioCue.WARNING
        after.stage == Stage.FRACTURE && before.stage != Stage.FRACTURE -> AudioCue.FRACTURE
        after.phase > before.phase || after.wave > before.wave -> AudioCue.PHASE
        before.stage == Stage.WARNING && after.stage == Stage.RECOVERY &&
            !after.exposed && before.guard > before.remaining && after.noxHp == before.noxHp &&
            after.enemyHp == before.enemyHp -> AudioCue.GUARD
        before.stage == Stage.WARNING && after.stage == Stage.RECOVERY &&
            before.evading && after.exposed -> AudioCue.DODGE
        spell != null && before.resonance < spell.resonance && after.resonance >= spell.resonance &&
            after.mana >= spell.mana -> AudioCue.READY
        after.enemyHp < before.enemyHp -> AudioCue.IMPACT
        else -> null
    }
}
