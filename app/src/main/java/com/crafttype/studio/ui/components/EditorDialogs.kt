package com.crafttype.studio.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.crafttype.studio.data.local.ProjectEntity
import com.crafttype.studio.editor.ExportFormat
import com.crafttype.studio.model.CanvasLayer
import com.crafttype.studio.model.TextLayer

@Composable
fun TextEditorDialog(
    initialText: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var value by remember(initialText) { mutableStateOf(initialText) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Text") },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = { value = it },
                label = { Text("Layer text") },
                minLines = 3,
                maxLines = 6,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(onClick = { onConfirm(value) }) {
                Text("Apply")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun ExportImageDialog(
    canvasWidth: Int,
    canvasHeight: Int,
    onDismiss: () -> Unit,
    onExport: (ExportFormat, Float) -> Unit
) {
    var format by remember { mutableStateOf(ExportFormat.PNG) }
    var scale by remember { mutableFloatStateOf(1f) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Export Image") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Output: ${(canvasWidth * scale).toInt()} × ${(canvasHeight * scale).toInt()} px",
                    style = MaterialTheme.typography.bodyMedium
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExportFormat.entries.forEach { item ->
                        FilterChip(
                            selected = format == item,
                            onClick = { format = item },
                            label = { Text(item.name) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(1f to "1x Standard", 1.5f to "1.5x High", 2f to "2x Ultra").forEach { (s, label) ->
                        FilterChip(
                            selected = scale == s,
                            onClick = { scale = s },
                            label = { Text(label) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onExport(format, scale) }) {
                Text("Save to Gallery")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LayersBottomSheet(
    layers: List<CanvasLayer>,
    selectedLayerId: String?,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit,
    onToggleVisible: (String) -> Unit,
    onToggleLock: (String) -> Unit,
    onMove: (String, Boolean) -> Unit,
    onDuplicate: (String) -> Unit,
    onDelete: (String) -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            Text("Layers (${layers.size})", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            LazyColumn(modifier = Modifier.fillMaxWidth().height(320.dp)) {
                items(layers.reversed(), key = { it.id }) { layer ->
                    val label = if (layer is TextLayer) layer.text.replace("\n", " ") else layer.name
                    ListItem(
                        headlineContent = { Text(label, maxLines = 1) },
                        supportingContent = {
                            Text(if (layer.id == selectedLayerId) "Selected" else layer::class.simpleName.orEmpty())
                        },
                        modifier = Modifier.clickable {
                            onSelect(layer.id)
                            onDismiss()
                        },
                        trailingContent = {
                            Row {
                                IconButton(onClick = { onMove(layer.id, true) }) {
                                    Icon(Icons.Default.ArrowUpward, contentDescription = "Bring forward")
                                }
                                IconButton(onClick = { onMove(layer.id, false) }) {
                                    Icon(Icons.Default.ArrowDownward, contentDescription = "Send backward")
                                }
                                IconButton(onClick = { onToggleVisible(layer.id) }) {
                                    Icon(
                                        if (layer.visible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                        contentDescription = "Visibility"
                                    )
                                }
                                IconButton(onClick = { onToggleLock(layer.id) }) {
                                    Icon(
                                        if (layer.locked) Icons.Default.Lock else Icons.Default.LockOpen,
                                        contentDescription = "Lock"
                                    )
                                }
                                IconButton(onClick = { onDuplicate(layer.id) }) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = "Duplicate")
                                }
                                IconButton(onClick = { onDelete(layer.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete")
                                }
                            }
                        }
                    )
                    HorizontalDivider()
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectsBottomSheet(
    currentTitle: String,
    projects: List<ProjectEntity>,
    onDismiss: () -> Unit,
    onSaveCurrent: (String) -> Unit,
    onLoadProject: (String) -> Unit,
    onDeleteProject: (String) -> Unit
) {
    var titleInput by remember(currentTitle) { mutableStateOf(currentTitle) }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Save & Open Projects", style = MaterialTheme.typography.titleMedium)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = titleInput,
                    onValueChange = { titleInput = it },
                    label = { Text("Project name") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        onSaveCurrent(titleInput.ifBlank { "Untitled Design" })
                        onDismiss()
                    },
                    modifier = Modifier.padding(top = 6.dp)
                ) {
                    Text("Save")
                }
            }
            HorizontalDivider()
            if (projects.isEmpty()) {
                Text("No saved projects yet.", style = MaterialTheme.typography.bodySmall)
            } else {
                LazyColumn(modifier = Modifier.height(240.dp)) {
                    items(projects, key = { it.id }) { project ->
                        ListItem(
                            headlineContent = { Text(project.title) },
                            modifier = Modifier.clickable {
                                onLoadProject(project.id)
                                onDismiss()
                            },
                            trailingContent = {
                                IconButton(onClick = { onDeleteProject(project.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete project")
                                }
                            }
                        )
                        HorizontalDivider()
                    }
                }
            }
        }
    }
}
