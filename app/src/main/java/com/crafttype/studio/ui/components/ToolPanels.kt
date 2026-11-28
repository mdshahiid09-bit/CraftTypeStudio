package com.crafttype.studio.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatAlignLeft
import androidx.compose.material.icons.automirrored.filled.FormatAlignRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FormatAlignCenter
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.crafttype.studio.editor.EditorUiState
import com.crafttype.studio.model.AspectRatioPreset
import com.crafttype.studio.model.BackgroundSpec
import com.crafttype.studio.model.BackgroundType
import com.crafttype.studio.model.EffectsConfig
import com.crafttype.studio.model.FontStyleOption
import com.crafttype.studio.model.PresetTemplate
import com.crafttype.studio.model.QuoteItem
import com.crafttype.studio.model.ShapeKind
import com.crafttype.studio.model.ShapeLayer
import com.crafttype.studio.model.TextAlignOption
import com.crafttype.studio.model.TextLayer

private val ColorPalette = listOf(
    0xFFFFFFFF, 0xFF000000, 0xFF40C4FF, 0xFF3D5AFE,
    0xFFFF3D00, 0xFFFFD54F, 0xFF00E676, 0xFFE040FB,
    0xFF1A1F36, 0xFFB71C1C, 0xFF004D40, 0xFFF5F2EB
)

private val GradientPairs = listOf(
    0xFF1A1F36 to 0xFF2E3B6E,
    0xFF0F2027 to 0xFF2C5364,
    0xFFB71C1C to 0xFF6A0D25,
    0xFF4A00E0 to 0xFF8E2DE2,
    0xFFFF512F to 0xFFDD2476,
    0xFF11998E to 0xFF38EF7D
)

@Composable
fun PresetsAndQuotesPanel(
    presets: List<PresetTemplate>,
    quotes: List<QuoteItem>,
    onApplyPreset: (PresetTemplate) -> Unit,
    onAddQuote: (QuoteItem) -> Unit,
    onOpenProjects: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Templates & Quotes", style = MaterialTheme.typography.titleMedium)
            OutlinedButton(onClick = onOpenProjects, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)) {
                Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("My Projects")
            }
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(presets, key = { it.id }) { preset ->
                Card(
                    modifier = Modifier
                        .width(110.dp)
                        .height(68.dp)
                        .clickable { onApplyPreset(preset) },
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(68.dp)
                            .background(
                                Brush.linearGradient(
                                    listOf(Color(preset.previewPrimary), Color(preset.previewSecondary))
                                )
                            )
                            .padding(8.dp),
                        contentAlignment = Alignment.BottomStart
                    ) {
                        Text(
                            preset.title,
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(quotes) { quote ->
                AssistChip(
                    onClick = { onAddQuote(quote) },
                    label = {
                        Text(
                            "${quote.category}: ${quote.text}",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.width(190.dp)
                        )
                    }
                )
            }
        }
    }
}

@Composable
fun TextToolPanel(
    selectedText: TextLayer?,
    onAddText: () -> Unit,
    onEditText: (TextLayer) -> Unit,
    onUpdateText: ((TextLayer) -> TextLayer) -> Unit,
    onUpdateTransform: (scale: Float?, rotation: Float?, opacity: Float?) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onAddText, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("New Text")
            }
            if (selectedText != null) {
                OutlinedButton(
                    onClick = { onEditText(selectedText) },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Edit")
                }
                FilterChip(
                    selected = selectedText.align == TextAlignOption.LEFT,
                    onClick = { onUpdateText { it.copy(align = TextAlignOption.LEFT) } },
                    label = { Icon(Icons.AutoMirrored.Filled.FormatAlignLeft, contentDescription = "Left", modifier = Modifier.size(16.dp)) }
                )
                FilterChip(
                    selected = selectedText.align == TextAlignOption.CENTER,
                    onClick = { onUpdateText { it.copy(align = TextAlignOption.CENTER) } },
                    label = { Icon(Icons.Default.FormatAlignCenter, contentDescription = "Center", modifier = Modifier.size(16.dp)) }
                )
                FilterChip(
                    selected = selectedText.align == TextAlignOption.RIGHT,
                    onClick = { onUpdateText { it.copy(align = TextAlignOption.RIGHT) } },
                    label = { Icon(Icons.AutoMirrored.Filled.FormatAlignRight, contentDescription = "Right", modifier = Modifier.size(16.dp)) }
                )
            }
        }

        if (selectedText == null) {
            Text(
                "Tap a text layer on canvas or tap 'New Text' to customize.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            return
        }

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FontStyleOption.entries.forEach { font ->
                FilterChip(
                    selected = selectedText.fontStyle == font,
                    onClick = { onUpdateText { it.copy(fontStyle = font) } },
                    label = { Text(font.label) }
                )
            }
        }

        ColorSwatchRow(
            selectedColor = selectedText.color,
            onSelectColor = { color -> onUpdateText { it.copy(color = color) } }
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Gradient Fill", style = MaterialTheme.typography.labelLarge)
            Switch(
                checked = selectedText.useGradient,
                onCheckedChange = { enabled -> onUpdateText { it.copy(useGradient = enabled) } }
            )
        }

        LabeledSlider("Size", selectedText.fontSizeSp, 14f..110f) { v ->
            onUpdateText { it.copy(fontSizeSp = v) }
        }
        LabeledSlider("Stroke", selectedText.strokeWidth, 0f..12f) { v ->
            onUpdateText { it.copy(strokeWidth = v) }
        }
        LabeledSlider("Shadow", selectedText.shadowRadius, 0f..24f) { v ->
            onUpdateText { it.copy(shadowRadius = v) }
        }
        LabeledSlider("Rotate", selectedText.rotation, -180f..180f) { v ->
            onUpdateTransform(null, v, null)
        }
        LabeledSlider("Opacity", selectedText.opacity, 0.1f..1f) { v ->
            onUpdateTransform(null, null, v)
        }
    }
}

@Composable
fun ElementsToolPanel(
    state: EditorUiState,
    stickers: List<String>,
    onAddShape: (ShapeKind) -> Unit,
    onAddSticker: (String) -> Unit,
    onImportImage: () -> Unit,
    onToggleDrawMode: () -> Unit,
    onSetBrush: (Long, Float) -> Unit,
    onUpdateShape: ((ShapeLayer) -> ShapeLayer) -> Unit,
    onUpdateTransform: (scale: Float?, rotation: Float?, opacity: Float?) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(onClick = onImportImage, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)) {
                Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Import Photo")
            }
            FilterChip(
                selected = state.isDrawingMode,
                onClick = onToggleDrawMode,
                leadingIcon = { Icon(Icons.Default.Brush, contentDescription = null, modifier = Modifier.size(16.dp)) },
                label = { Text(if (state.isDrawingMode) "Drawing ON" else "Draw") }
            )
            ShapeKind.entries.forEach { kind ->
                AssistChip(
                    onClick = { onAddShape(kind) },
                    label = { Text(kind.name.lowercase().replace("_", " ").replaceFirstChar { it.uppercase() }) }
                )
            }
        }

        if (state.isDrawingMode) {
            Text("Brush Color & Size", style = MaterialTheme.typography.labelLarge)
            ColorSwatchRow(
                selectedColor = state.brushColor,
                onSelectColor = { c -> onSetBrush(c, state.brushWidth) }
            )
            LabeledSlider("Brush", state.brushWidth, 2f..32f) { w ->
                onSetBrush(state.brushColor, w)
            }
        } else {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(stickers) { emoji ->
                    Card(
                        modifier = Modifier
                            .size(44.dp)
                            .clickable { onAddSticker(emoji) },
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Box(modifier = Modifier.fillMaxWidth().height(44.dp), contentAlignment = Alignment.Center) {
                            Text(emoji, fontSize = 22.sp)
                        }
                    }
                }
            }
        }

        val selected = state.selectedLayer
        if (selected is ShapeLayer) {
            ColorSwatchRow(
                selectedColor = selected.fillColor,
                onSelectColor = { c -> onUpdateShape { it.copy(fillColor = c) } }
            )
            LabeledSlider("Stroke", selected.strokeWidth, 0f..16f) { v ->
                onUpdateShape { it.copy(strokeWidth = v) }
            }
            if (selected.kind == ShapeKind.ROUNDED_RECT) {
                LabeledSlider("Radius", selected.cornerRadius, 0f..64f) { v ->
                    onUpdateShape { it.copy(cornerRadius = v) }
                }
            }
        }
        if (selected != null && !state.isDrawingMode) {
            LabeledSlider("Scale", selected.scale, 0.3f..2.8f) { v ->
                onUpdateTransform(v, null, null)
            }
            LabeledSlider("Rotate", selected.rotation, -180f..180f) { v ->
                onUpdateTransform(null, v, null)
            }
            LabeledSlider("Opacity", selected.opacity, 0.1f..1f) { v ->
                onUpdateTransform(null, null, v)
            }
        }
    }
}

@Composable
fun BackgroundToolPanel(
    background: BackgroundSpec,
    currentRatioLabel: String,
    aspectRatios: List<AspectRatioPreset>,
    onSelectRatio: (AspectRatioPreset) -> Unit,
    onUpdateBackground: ((BackgroundSpec) -> BackgroundSpec) -> Unit,
    onSetTransparent: () -> Unit,
    onPickBackgroundImage: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = background.type == BackgroundType.TRANSPARENT,
                onClick = onSetTransparent,
                label = { Text("Transparent") }
            )
            OutlinedButton(onClick = onPickBackgroundImage, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)) {
                Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("From Gallery")
            }
            aspectRatios.forEach { preset ->
                FilterChip(
                    selected = currentRatioLabel == preset.label,
                    onClick = { onSelectRatio(preset) },
                    label = { Text(preset.label) }
                )
            }
        }

        Text("Solid Colors", style = MaterialTheme.typography.labelLarge)
        ColorSwatchRow(
            selectedColor = background.primaryColor,
            onSelectColor = { c ->
                onUpdateBackground { it.copy(type = BackgroundType.SOLID, primaryColor = c) }
            }
        )

        Text("Gradients", style = MaterialTheme.typography.labelLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(GradientPairs) { (start, end) ->
                Box(
                    modifier = Modifier
                        .size(44.dp, 32.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Brush.linearGradient(listOf(Color(start), Color(end))))
                        .border(
                            width = if (background.type == BackgroundType.GRADIENT && background.primaryColor == start) 2.dp else 1.dp,
                            color = if (background.type == BackgroundType.GRADIENT && background.primaryColor == start) Color(0xFF40C4FF) else Color.White.copy(alpha = 0.25f),
                            shape = RoundedCornerShape(8.dp)
                        )
                        .clickable {
                            onUpdateBackground {
                                it.copy(
                                    type = BackgroundType.GRADIENT,
                                    primaryColor = start,
                                    secondaryColor = end
                                )
                            }
                        }
                )
            }
        }
    }
}

@Composable
fun EffectsToolPanel(
    effects: EffectsConfig,
    onUpdateEffects: ((EffectsConfig) -> EffectsConfig) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Canvas Effects", style = MaterialTheme.typography.titleMedium)
            AssistChip(
                onClick = { onUpdateEffects { EffectsConfig() } },
                leadingIcon = { Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp)) },
                label = { Text("Reset") }
            )
        }
        LabeledSlider("Vignette", effects.vignette, 0f..1f) { v -> onUpdateEffects { it.copy(vignette = v) } }
        LabeledSlider("Noise", effects.noise, 0f..0.4f) { v -> onUpdateEffects { it.copy(noise = v) } }
        LabeledSlider("Stripes", effects.stripes, 0f..0.4f) { v -> onUpdateEffects { it.copy(stripes = v) } }
        LabeledSlider("Bright", effects.brightness, -0.5f..0.5f) { v -> onUpdateEffects { it.copy(brightness = v) } }
        LabeledSlider("Contrast", effects.contrast, 0.5f..1.6f) { v -> onUpdateEffects { it.copy(contrast = v) } }
        LabeledSlider("Saturate", effects.saturation, 0f..2f) { v -> onUpdateEffects { it.copy(saturation = v) } }
    }
}

@Composable
private fun ColorSwatchRow(
    selectedColor: Long,
    onSelectColor: (Long) -> Unit
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(ColorPalette) { colorHex ->
            val selected = colorHex == selectedColor
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(Color(colorHex))
                    .border(
                        width = if (selected) 2.5.dp else 1.dp,
                        color = if (selected) Color(0xFF40C4FF) else Color.Gray.copy(alpha = 0.5f),
                        shape = CircleShape
                    )
                    .clickable { onSelectColor(colorHex) }
            )
        }
    }
}

@Composable
private fun LabeledSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.width(64.dp)
        )
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            modifier = Modifier.weight(1f)
        )
    }
}
