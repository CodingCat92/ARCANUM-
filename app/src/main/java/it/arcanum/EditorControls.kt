package it.arcanum

import androidx.compose.foundation.rememberScrollState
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

@Composable
internal fun EditorHeading(label: String) {
    Text(
        label, color = MaterialTheme.colorScheme.primary,
        style = MaterialTheme.typography.titleSmall,
        modifier = Modifier.padding(top = 8.dp).semantics { heading() }
    )
}

@Composable
internal fun EditorHint(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun EditorCaption(label: String, detail: String?) {
    Text(label, style = MaterialTheme.typography.bodyLarge)
    if (!detail.isNullOrBlank()) EditorHint(detail)
}

@Composable
internal fun EditorToggle(
    label: String, checked: Boolean, detail: String? = null,
    onChange: (Boolean) -> Unit
) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 52.dp)
            .toggleable(checked, role = Role.Switch, onValueChange = onChange),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(Modifier.weight(1f)) { EditorCaption(label, detail) }
        Switch(checked, onCheckedChange = null)
    }
}

@Composable
internal fun EditorRow(
    label: String, detail: String? = null, expanded: Boolean? = null,
    onClick: () -> Unit
) {
    val ink = MaterialTheme.colorScheme.primary
    Row(
        Modifier.fillMaxWidth().heightIn(min = 52.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics {
                if (expanded != null) stateDescription = if (expanded) "Aperto" else "Chiuso"
            }
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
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
        EditorRow(label, display(value), open) { open = true }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = {
                        Text(
                            display(option),
                            color = if (option == value) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurface
                        )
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
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(
            Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            content = content
        )
    }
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
        title = { Text(title) },
        text = { Text(message, modifier = Modifier.verticalScroll(rememberScrollState())) },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annulla") } },
        confirmButton = { Button(onClick = onConfirm) { Text(action) } }
    )
}
