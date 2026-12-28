package it.arcanum

import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontWeight
import it.arcanum.domain.Kind
import it.arcanum.domain.Repeat
import it.arcanum.domain.Stat

internal val LocalEditorSimple = staticCompositionLocalOf { false }

internal val Kind.editorArt: RelicKind get() = when (this) {
    Kind.TASK -> RelicKind.FEATHER
    Kind.HABIT -> RelicKind.HOURGLASS
    Kind.EVENT -> RelicKind.CALENDAR
}

private fun choiceArt(value: Any?): RelicKind? = when (value) {
    is Kind -> value.editorArt
    is Stat -> value.art
    is Repeat -> RelicKind.ORRERY
    else -> null
}

@Composable
internal fun EditorRule() {
    Box(Modifier.fillMaxWidth().height(.7.dp).background(giltLine))
}

@Composable
internal fun EditorHeading(label: String, relic: RelicKind? = null) {
    Row(
        Modifier.fillMaxWidth().semantics(mergeDescendants = true) { heading() },
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        if (relic != null && !LocalEditorSimple.current) Relic(relic, Modifier.size(32.dp))
        Text(
            label, color = Brass, fontFamily = Titles, fontWeight = FontWeight.SemiBold,
            style = MaterialTheme.typography.titleMedium
        )
        Box(Modifier.weight(1f).height(.7.dp).background(giltLine))
    }
}

@Composable
internal fun EditorHint(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun EditorCaption(label: String, detail: String?) {
    Text(label, style = MaterialTheme.typography.bodyLarge, color = Parchment)
    if (!detail.isNullOrBlank()) EditorHint(detail)
}

@Composable
internal fun EditorToggle(
    label: String, checked: Boolean, detail: String? = null,
    relic: RelicKind? = null, onChange: (Boolean) -> Unit
) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 52.dp)
            .toggleable(checked, role = Role.Switch, onValueChange = onChange),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (relic != null && !LocalEditorSimple.current) Relic(relic, Modifier.size(37.dp))
        Column(Modifier.weight(1f)) { EditorCaption(label, detail) }
        Switch(checked, onCheckedChange = null)
    }
}

@Composable
internal fun EditorRow(
    label: String, detail: String? = null, expanded: Boolean? = null,
    relic: RelicKind? = null, onClick: () -> Unit
) {
    val ink = MaterialTheme.colorScheme.primary
    Row(
        Modifier.fillMaxWidth().heightIn(min = 52.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics {
                if (expanded != null) stateDescription = if (expanded) "Aperto" else "Chiuso"
            }
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (relic != null && !LocalEditorSimple.current) Relic(relic, Modifier.size(37.dp))
        Column(Modifier.weight(1f)) { EditorCaption(label, detail) }
        Icon(
            if (expanded == true) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
            contentDescription = null, tint = ink
        )
    }
}

@Composable
internal fun <T> EditorChoice(
    label: String, value: T, options: List<T>, display: (T) -> String, onChange: (T) -> Unit
) {
    var open by remember { mutableStateOf(false) }
    Box {
        EditorRow(label, display(value), open, choiceArt(value)) { open = true }
        DropdownMenu(
            expanded = open, onDismissRequest = { open = false },
            shape = CutCornerShape(8.dp), containerColor = Ink
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (!LocalEditorSimple.current && option !is Repeat) {
                                choiceArt(option)?.let { Relic(it, Modifier.size(34.dp)) }
                            }
                            Text(display(option), color = if (option == value) Brass else Parchment)
                        }
                    },
                    onClick = { open = false; onChange(option) },
                    modifier = Modifier.semantics { selected = option == value }
                )
            }
        }
    }
}


@Composable
internal fun EditorPane(content: @Composable ColumnScope.() -> Unit) {
    Frame(content = content)
}

@Composable
internal fun EditorNumber(
    label: String, value: Int, modifier: Modifier = Modifier,
    onValue: (Int) -> Unit
) {
    OutlinedTextField(
        value = if (value == 0) "" else value.toString(),
        onValueChange = { input ->
            if (input.isEmpty()) onValue(0)
            else if (input.all(Char::isDigit)) input.toIntOrNull()?.let(onValue)
        },
        singleLine = true,
        label = { Text(label) },
        placeholder = { Text("0") },
        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
            keyboardType = androidx.compose.ui.text.input.KeyboardType.Number
        ),
        modifier = modifier.fillMaxWidth()
    )
}

@Composable
internal fun EditorConfirm(
    title: String, message: String, action: String,
    onDismiss: () -> Unit, onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = CutCornerShape(12.dp), containerColor = Ink,
        title = { Text(title, fontFamily = Titles, color = Parchment) },
        text = { Text(message, modifier = Modifier.verticalScroll(rememberScrollState())) },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annulla") } },
        confirmButton = { EnchantedButton(action, onConfirm) }
    )
}
