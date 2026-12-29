package it.arcanum

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

@Composable
internal fun AudioPanel() {
    val audio = rememberAudio()
    val mix = audio.mix
    var expanded by rememberSaveable { mutableStateOf(false) }
    DisposableEffect(audio) { onDispose { audio.stopPreview() } }
    EditorHeading("Suoni e musica")
    EditorPane {
        EditorToggle("Silenzio completo", mix.muted, "I promemoria seguono le impostazioni di Android.") {
            audio.configure(mix.copy(muted = it))
        }
        EditorToggle("Pioggia in agenda", mix.rain, "In Oggi, Agenda e Rituali puoi ascoltare solo la pioggia.") {
            audio.configure(mix.copy(rain = it))
        }
        EditorToggle("Modalità notte", mix.night, "Attenua la musica e riduce soprattutto gli effetti più intensi.") {
            audio.configure(mix.copy(night = it))
        }
        HorizontalDivider()
        EditorRow("Volumi", if (expanded) "Nascondi i cursori" else "Generale · ${mix.master}%", expanded) {
            expanded = !expanded
        }
        if (expanded) {
            Volume("Generale", mix.master) { audio.configure(audio.mix.copy(master = it)) }
            Volume("Musica", mix.music) { audio.configure(audio.mix.copy(music = it)) }
            Volume("Ambiente", mix.ambience) { audio.configure(audio.mix.copy(ambience = it)) }
            Volume("Effetti", mix.effects) { audio.configure(audio.mix.copy(effects = it)) }
            Volume("Interfaccia", mix.ui) { audio.configure(audio.mix.copy(ui = it)) }
        }
        val muted = mix.gain(AudioBus.MUSIC) == 0f
        OutlinedButton(
            enabled = audio.preview || (!muted && !audio.deviceSilent),
            onClick = { if (audio.preview) audio.stopPreview() else audio.listen() },
            modifier = Modifier.fillMaxWidth()
        ) { Text(if (audio.preview) "Ferma l’anteprima" else "Ascolta il tema") }
        EditorHint(when {
            audio.deviceSilent -> "Il dispositivo è in modalità silenziosa o vibrazione."
            muted -> "L’anteprima richiede musica e volume generale attivi."
            audio.focus == FocusState.LOST -> "Audio interrotto. Tocca «Ascolta il tema» per riprovare."
            else -> "L’anteprima dura fino a 30 secondi e si ferma uscendo dalle impostazioni."
        })
    }
}

@Composable
private fun Volume(label: String, level: Int, onLevel: (Int) -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, Modifier.weight(1f))
            Text("$level%", color = MaterialTheme.colorScheme.primary)
        }
        Slider(
            value = level.toFloat(),
            valueRange = 0f..100f,
            steps = 19,
            onValueChange = { onLevel(it.roundToInt()) },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp).semantics {
                contentDescription = label
                stateDescription = "$level%"
            }
        )
    }
}
