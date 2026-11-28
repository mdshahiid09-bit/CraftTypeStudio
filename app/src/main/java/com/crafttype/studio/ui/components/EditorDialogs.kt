package com.crafttype.studio.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Share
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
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
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = value,
                    onValueChange = { value = it },
                    label = { Text("Layer text") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { value = value.uppercase() }) { Text("UPPER") }
                    TextButton(onClick = { value = value.lowercase() }) { Text("lower") }
                    TextButton(onClick = { value = "" }) { Text("Clear") }
                }
            }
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
fun CustomColorPickerDialog(
    initialColor: Long,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit
) {
    val initInt = initialColor.toInt()
    var red by remember { mutableFloatStateOf(((initInt shr 16) and 0xFF).toFloat()) }
    var green by remember { mutableFloatStateOf(((initInt shr 8) and 0xFF).toFloat()) }
    var blue by remember { mutableFloatStateOf((initInt and 0xFF).toFloat()) }
    var hexInput by remember {
        mutableStateOf(String.format("#%06X", initInt and 0xFFFFFF))
    }

    val currentLong: Long =
        0xFF000000L or
            ((red.toInt() and 0xFF).toLong() shl 16) or
            ((green.toInt() and 0xFF).toLong() shl 8) or
            (blue.toInt() and 0xFF).toLong()

    val quickSwatches = listOf(
        0xFFFFFFFF, 0xFF000000, 0xFFFF1744, 0xFFFF9100, 0xFFFFEA00, 0xFF00E676,
        0xFF00E5FF, 0xFF2979FF, 0xFF651FFF, 0xFFD500F9, 0xFFF50057, 0xFF795548
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Custom Color Picker") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(currentLong))
                        .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                )

                OutlinedTextField(
                    value = hexInput,
                    onValueChange = { raw ->
                        hexInput = raw
                        val cleaned = raw.removePrefix("#").trim()
                        if (cleaned.length == 6) {
                            cleaned.toLongOrNull(16)?.let { parsed ->
                                red = ((parsed shr 16) and 0xFF).toFloat()
                                green = ((parsed shr 8) and 0xFF).toFloat()
                                blue = (parsed and 0xFF).toFloat()
                            }
                        }
                    },
                    label = { Text("Hex (#RRGGBB)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("R", modifier = Modifier.width(24.dp), color = Color(0xFFFF5252))
                    Slider(
                        value = red,
                        onValueChange = {
                            red = it
                            hexInput = String.format("#%02X%02X%02X", red.toInt(), green.toInt(), blue.toInt())
                        },
                        valueRange = 0f..255f,
                        modifier = Modifier.weight(1f)
                    )
                    Text("${red.toInt()}", modifier = Modifier.width(34.dp))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("G", modifier = Modifier.width(24.dp), color = Color(0xFF69F0AE))
                    Slider(
                        value = green,
                        onValueChange = {
                            green = it
                            hexInput = String.format("#%02X%02X%02X", red.toInt(), green.toInt(), blue.toInt())
                        },
                        valueRange = 0f..255f,
                        modifier = Modifier.weight(1f)
                    )
                    Text("${green.toInt()}", modifier = Modifier.width(34.dp))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("B", modifier = Modifier.width(24.dp), color = Color(0xFF40C4FF))
                    Slider(
                        value = blue,
                        onValueChange = {
                            blue = it
                            hexInput = String.format("#%02X%02X%02X", red.toInt(), green.toInt(), blue.toInt())
                        },
                        valueRange = 0f..255f,
                        modifier = Modifier.weight(1f)
                    )
                    Text("${blue.toInt()}", modifier = Modifier.width(34.dp))
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(quickSwatches) { sw ->
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color(sw))
                                .border(1.dp, Color.Gray, CircleShape)
                                .clickable {
                                    val c = sw.toInt()
                                    red = ((c shr 16) and 0xFF).toFloat()
                                    green = ((c shr 8) and 0xFF).toFloat()
                                    blue = (c and 0xFF).toFloat()
                                    hexInput = String.format("#%06X", c and 0xFFFFFF)
                                }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(currentLong) }) { Text("Apply") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun CustomCanvasSizeDialog(
    currentWidth: Int,
    currentHeight: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int, Int) -> Unit
) {
    var widthStr by remember { mutableStateOf(currentWidth.toString()) }
    var heightStr by remember { mutableStateOf(currentHeight.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Image Size (Custom)") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = widthStr,
                        onValueChange = { widthStr = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Width") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = heightStr,
                        onValueChange = { heightStr = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Height") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Text("Range: 256 to 4096 px", style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            Button(onClick = {
                val w = widthStr.toIntOrNull() ?: currentWidth
                val h = heightStr.toIntOrNull() ?: currentHeight
                onConfirm(w, h)
            }) { Text("Apply") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun ExportImageDialog(
    canvasWidth: Int,
    canvasHeight: Int,
    onDismiss: () -> Unit,
    onExport: (ExportFormat, Float, Int) -> Unit,
    onShare: (ExportFormat, Float, Int) -> Unit
) {
    var format by remember { mutableStateOf(ExportFormat.PNG) }
    var scale by remember { mutableFloatStateOf(1f) }
    var quality by remember { mutableIntStateOf(95) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Export & Share Image") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val outW = (canvasWidth * scale).toInt().coerceIn(256, 4096)
                val outH = (canvasHeight * scale).toInt().coerceIn(256, 4096)
                Text("Output: $outW × $outH px", style = MaterialTheme.typography.bodyMedium)

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExportFormat.entries.forEach { item ->
                        FilterChip(
                            selected = format == item,
                            onClick = { format = item },
                            label = { Text(item.name) }
                        )
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    val scales = listOf(1f to "1x", 1.5f to "1.5x HD", 2f to "2x Ultra", 3f to "3x Max")
                    items(scales) { (s, label) ->
                        FilterChip(
                            selected = scale == s,
                            onClick = { scale = s },
                            label = { Text(label) }
                        )
                    }
                }
                if (format != ExportFormat.PNG) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Quality $quality%", modifier = Modifier.width(88.dp), style = MaterialTheme.typography.bodySmall)
                        Slider(
                            value = quality.toFloat(),
                            onValueChange = { quality = it.toInt() },
                            valueRange = 60f..100f,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { onShare(format, scale, quality) }) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Share")
                }
                Button(onClick = { onExport(format, scale, quality) }) {
                    Text("Save")
                }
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
            LazyColumn(modifier = Modifier.fillMaxWidth().height(340.dp)) {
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
    onNewProject: () -> Unit,
    onSaveCurrent: (String) -> Unit,
    onLoadProject: (String) -> Unit,
    onDeleteProject: (String) -> Unit
) {
    var titleInput by remember(currentTitle) { mutableStateOf(currentTitle) }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("My Projects", style = MaterialTheme.typography.titleMedium)
                OutlinedButton(onClick = {
                    onNewProject()
                    onDismiss()
                }) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("New Blank")
                }
            }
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
