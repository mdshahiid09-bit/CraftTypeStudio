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
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.FlipToBack
import androidx.compose.material.icons.filled.FlipToFront
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.FormatAlignCenter
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.crafttype.studio.model.BrushStyle
import com.crafttype.studio.model.EffectsConfig
import com.crafttype.studio.model.FontStyleOption
import com.crafttype.studio.model.ImageCropShape
import com.crafttype.studio.model.ImageLayer
import com.crafttype.studio.model.PresetTemplate
import com.crafttype.studio.model.QuoteItem
import com.crafttype.studio.model.ShapeKind
import com.crafttype.studio.model.ShapeLayer
import com.crafttype.studio.model.TextAlignOption
import com.crafttype.studio.model.TextLayer

private val ColorPalette = listOf(
    0xFFFFFFFF, 0xFF000000, 0xFF40C4FF, 0xFF3D5AFE,
    0xFFFF3D00, 0xFFFFD54F, 0xFF00E676, 0xFFE040FB,
    0xFFFF1744, 0xFF00F5D4, 0xFFFF9100, 0xFF7C4DFF,
    0xFF1A1F36, 0xFFB71C1C, 0xFF004D40, 0xFFF5F2EB
)

private val GradientPairs = listOf(
    0xFF1A1F36 to 0xFF2E3B6E,
    0xFF0F2027 to 0xFF2C5364,
    0xFFB71C1C to 0xFF6A0D25,
    0xFF4A00E0 to 0xFF8E2DE2,
    0xFFFF512F to 0xFFDD2476,
    0xFF11998E to 0xFF38EF7D,
    0xFF3A0CA3 to 0xFF090014,
    0xFFF7971E to 0xFFFFD200
)

private enum class TextSubTool(val label: String) {
    BASIC("Basic"),
    COLOR("Color"),
    FONT("Font & Style"),
    STROKE("Stroke"),
    SHADOW("Shadow"),
    CURVE_3D("3D & Curve"),
    BACKGROUND("Bg Pill"),
    POSITION("Position")
}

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
            OutlinedButton(
                onClick = onOpenProjects,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("My Projects")
            }
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(presets, key = { it.id }) { preset ->
                Card(
                    modifier = Modifier
                        .width(108.dp)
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
                            modifier = Modifier.width(200.dp)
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
    onUpdateTransform: (scale: Float?, rotation: Float?, opacity: Float?) -> Unit,
    onNudge: (Float, Float) -> Unit,
    onAlign: (Float?, Float?) -> Unit,
    onFlip: (Boolean, Boolean) -> Unit,
    onBringToFront: () -> Unit,
    onSendToBack: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    onOpenColorPicker: (Long, (Long) -> Unit) -> Unit
) {
    var subTool by remember { mutableStateOf(TextSubTool.BASIC) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = onAddText,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Text")
            }
            if (selectedText != null) {
                OutlinedButton(
                    onClick = { onEditText(selectedText) },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Edit")
                }
                TextSubTool.entries.forEach { tool ->
                    FilterChip(
                        selected = subTool == tool,
                        onClick = { subTool = tool },
                        label = { Text(tool.label) }
                    )
                }
            }
        }

        if (selectedText == null) {
            Text(
                "Tap any text layer on canvas or tap '+ Text' to customize.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            return
        }

        when (subTool) {
            TextSubTool.BASIC -> {
                QuickLayerActionsRow(
                    onFlipH = { onFlip(true, false) },
                    onFlipV = { onFlip(false, true) },
                    onFront = onBringToFront,
                    onBack = onSendToBack,
                    onDuplicate = onDuplicate,
                    onDelete = onDelete
                )
                LabeledSlider("Size", selectedText.fontSizeSp, 12f..120f) { v ->
                    onUpdateText { it.copy(fontSizeSp = v) }
                }
                LabeledSlider("Scale", selectedText.scale, 0.3f..3f) { v ->
                    onUpdateTransform(v, null, null)
                }
                LabeledSlider("Rotate", selectedText.rotation, -180f..180f) { v ->
                    onUpdateTransform(null, v, null)
                }
                LabeledSlider("Opacity", selectedText.opacity, 0.1f..1f) { v ->
                    onUpdateTransform(null, null, v)
                }
            }

            TextSubTool.COLOR -> {
                Text("Text Color", style = MaterialTheme.typography.labelLarge)
                ColorSwatchRow(
                    selectedColor = selectedText.color,
                    onSelectColor = { c -> onUpdateText { it.copy(color = c) } },
                    onPickCustom = {
                        onOpenColorPicker(selectedText.color) { c -> onUpdateText { it.copy(color = c) } }
                    }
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
                if (selectedText.useGradient) {
                    Text("Gradient End Color", style = MaterialTheme.typography.labelLarge)
                    ColorSwatchRow(
                        selectedColor = selectedText.gradientEndColor,
                        onSelectColor = { c -> onUpdateText { it.copy(gradientEndColor = c) } },
                        onPickCustom = {
                            onOpenColorPicker(selectedText.gradientEndColor) { c ->
                                onUpdateText { it.copy(gradientEndColor = c) }
                            }
                        }
                    )
                    LabeledSlider("Angle", selectedText.gradientAngle, 0f..360f) { v ->
                        onUpdateText { it.copy(gradientAngle = v) }
                    }
                }
            }

            TextSubTool.FONT -> {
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
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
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
                    FilterChip(
                        selected = selectedText.isUnderline,
                        onClick = { onUpdateText { it.copy(isUnderline = !it.isUnderline) } },
                        label = { Text("U") }
                    )
                    FilterChip(
                        selected = selectedText.isStrikethrough,
                        onClick = { onUpdateText { it.copy(isStrikethrough = !it.isStrikethrough) } },
                        label = { Text("S") }
                    )
                    FilterChip(
                        selected = selectedText.isAllCaps,
                        onClick = { onUpdateText { it.copy(isAllCaps = !it.isAllCaps) } },
                        label = { Text("AA") }
                    )
                }
                LabeledSlider("Spacing", selectedText.letterSpacing, -0.05f..0.4f) { v ->
                    onUpdateText { it.copy(letterSpacing = v) }
                }
                LabeledSlider("Line H", selectedText.lineSpacingMultiplier, 0.85f..2.0f) { v ->
                    onUpdateText { it.copy(lineSpacingMultiplier = v) }
                }
            }

            TextSubTool.STROKE -> {
                LabeledSlider("Width", selectedText.strokeWidth, 0f..14f) { v ->
                    onUpdateText { it.copy(strokeWidth = v) }
                }
                Text("Stroke Color", style = MaterialTheme.typography.labelLarge)
                ColorSwatchRow(
                    selectedColor = selectedText.strokeColor,
                    onSelectColor = { c -> onUpdateText { it.copy(strokeColor = c) } },
                    onPickCustom = {
                        onOpenColorPicker(selectedText.strokeColor) { c ->
                            onUpdateText { it.copy(strokeColor = c) }
                        }
                    }
                )
            }

            TextSubTool.SHADOW -> {
                LabeledSlider("Blur", selectedText.shadowRadius, 0f..28f) { v ->
                    onUpdateText { it.copy(shadowRadius = v) }
                }
                LabeledSlider("Offset X", selectedText.shadowOffsetX, -20f..20f) { v ->
                    onUpdateText { it.copy(shadowOffsetX = v) }
                }
                LabeledSlider("Offset Y", selectedText.shadowOffsetY, -20f..20f) { v ->
                    onUpdateText { it.copy(shadowOffsetY = v) }
                }
                Text("Shadow Color", style = MaterialTheme.typography.labelLarge)
                ColorSwatchRow(
                    selectedColor = selectedText.shadowColor,
                    onSelectColor = { c -> onUpdateText { it.copy(shadowColor = c) } },
                    onPickCustom = {
                        onOpenColorPicker(selectedText.shadowColor) { c ->
                            onUpdateText { it.copy(shadowColor = c) }
                        }
                    }
                )
            }

            TextSubTool.CURVE_3D -> {
                LabeledSlider("Curve", selectedText.curveDegrees, -180f..180f) { v ->
                    onUpdateText { it.copy(curveDegrees = v) }
                }
                LabeledSlider("3D Depth", selectedText.depth3d.toFloat(), 0f..18f) { v ->
                    onUpdateText { it.copy(depth3d = v.toInt()) }
                }
                if (selectedText.depth3d > 0) {
                    Text("3D Extrusion Color", style = MaterialTheme.typography.labelLarge)
                    ColorSwatchRow(
                        selectedColor = selectedText.depth3dColor,
                        onSelectColor = { c -> onUpdateText { it.copy(depth3dColor = c) } },
                        onPickCustom = {
                            onOpenColorPicker(selectedText.depth3dColor) { c ->
                                onUpdateText { it.copy(depth3dColor = c) }
                            }
                        }
                    )
                }
                LabeledSlider("3D Tilt X", selectedText.rotateX, -45f..45f) { v ->
                    onUpdateText { it.copy(rotateX = v) }
                }
                LabeledSlider("3D Tilt Y", selectedText.rotateY, -45f..45f) { v ->
                    onUpdateText { it.copy(rotateY = v) }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Reflection", style = MaterialTheme.typography.labelLarge)
                    Switch(
                        checked = selectedText.reflectionEnabled,
                        onCheckedChange = { on -> onUpdateText { it.copy(reflectionEnabled = on) } }
                    )
                }
                if (selectedText.reflectionEnabled) {
                    LabeledSlider("Refl Gap", selectedText.reflectionOffset, 0f..36f) { v ->
                        onUpdateText { it.copy(reflectionOffset = v) }
                    }
                    LabeledSlider("Refl Alpha", selectedText.reflectionOpacity, 0.1f..0.75f) { v ->
                        onUpdateText { it.copy(reflectionOpacity = v) }
                    }
                }
            }

            TextSubTool.BACKGROUND -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Text Background", style = MaterialTheme.typography.labelLarge)
                    Switch(
                        checked = selectedText.backgroundPillColor != null,
                        onCheckedChange = { enabled ->
                            onUpdateText {
                                it.copy(backgroundPillColor = if (enabled) 0xCC1A1F36 else null)
                            }
                        }
                    )
                }
                selectedText.backgroundPillColor?.let { pillColor ->
                    ColorSwatchRow(
                        selectedColor = pillColor,
                        onSelectColor = { c -> onUpdateText { it.copy(backgroundPillColor = c) } },
                        onPickCustom = {
                            onOpenColorPicker(pillColor) { c ->
                                onUpdateText { it.copy(backgroundPillColor = c) }
                            }
                        }
                    )
                    LabeledSlider("Radius", selectedText.backgroundCornerRadius, 0f..48f) { v ->
                        onUpdateText { it.copy(backgroundCornerRadius = v) }
                    }
                    LabeledSlider("Pad H", selectedText.backgroundPaddingH, 4f..48f) { v ->
                        onUpdateText { it.copy(backgroundPaddingH = v) }
                    }
                    LabeledSlider("Pad V", selectedText.backgroundPaddingV, 2f..32f) { v ->
                        onUpdateText { it.copy(backgroundPaddingV = v) }
                    }
                }
            }

            TextSubTool.POSITION -> {
                PositionAndNudgeControls(onAlign = onAlign, onNudge = onNudge)
            }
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
    onSetBrush: (Long, Float, BrushStyle) -> Unit,
    onUndoStroke: () -> Unit,
    onClearStrokes: () -> Unit,
    onUpdateShape: ((ShapeLayer) -> ShapeLayer) -> Unit,
    onUpdateImage: ((ImageLayer) -> ImageLayer) -> Unit,
    onUpdateTransform: (scale: Float?, rotation: Float?, opacity: Float?) -> Unit,
    onNudge: (Float, Float) -> Unit,
    onAlign: (Float?, Float?) -> Unit,
    onFlip: (Boolean, Boolean) -> Unit,
    onBringToFront: () -> Unit,
    onSendToBack: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    onOpenColorPicker: (Long, (Long) -> Unit) -> Unit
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
            Button(
                onClick = onImportImage,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Import")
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
                    label = { Text(kind.label) }
                )
            }
        }

        if (state.isDrawingMode) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                BrushStyle.entries.forEach { style ->
                    FilterChip(
                        selected = state.brushStyle == style,
                        onClick = { onSetBrush(state.brushColor, state.brushWidth, style) },
                        label = { Text(style.label) }
                    )
                }
                AssistChip(
                    onClick = onUndoStroke,
                    leadingIcon = { Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Undo") }
                )
                AssistChip(
                    onClick = onClearStrokes,
                    label = { Text("Clear") }
                )
            }
            ColorSwatchRow(
                selectedColor = state.brushColor,
                onSelectColor = { c -> onSetBrush(c, state.brushWidth, state.brushStyle) },
                onPickCustom = {
                    onOpenColorPicker(state.brushColor) { c ->
                        onSetBrush(c, state.brushWidth, state.brushStyle)
                    }
                }
            )
            LabeledSlider("Brush", state.brushWidth, 2f..36f) { w ->
                onSetBrush(state.brushColor, w, state.brushStyle)
            }
            return
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(stickers) { emoji ->
                Card(
                    modifier = Modifier
                        .size(42.dp)
                        .clickable { onAddSticker(emoji) },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Box(modifier = Modifier.fillMaxWidth().height(42.dp), contentAlignment = Alignment.Center) {
                        Text(emoji, fontSize = 20.sp)
                    }
                }
            }
        }

        val selected = state.selectedLayer
        if (selected != null) {
            QuickLayerActionsRow(
                onFlipH = { onFlip(true, false) },
                onFlipV = { onFlip(false, true) },
                onFront = onBringToFront,
                onBack = onSendToBack,
                onDuplicate = onDuplicate,
                onDelete = onDelete
            )
        }

        when (selected) {
            is ShapeLayer -> {
                Text("Shape Fill", style = MaterialTheme.typography.labelLarge)
                ColorSwatchRow(
                    selectedColor = selected.fillColor,
                    onSelectColor = { c -> onUpdateShape { it.copy(fillColor = c) } },
                    onPickCustom = {
                        onOpenColorPicker(selected.fillColor) { c -> onUpdateShape { it.copy(fillColor = c) } }
                    }
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Shape Gradient", style = MaterialTheme.typography.labelLarge)
                    Switch(
                        checked = selected.useGradient,
                        onCheckedChange = { on -> onUpdateShape { it.copy(useGradient = on) } }
                    )
                }
                if (selected.useGradient) {
                    ColorSwatchRow(
                        selectedColor = selected.gradientEndColor,
                        onSelectColor = { c -> onUpdateShape { it.copy(gradientEndColor = c) } },
                        onPickCustom = {
                            onOpenColorPicker(selected.gradientEndColor) { c ->
                                onUpdateShape { it.copy(gradientEndColor = c) }
                            }
                        }
                    )
                }
                LabeledSlider("Stretch", selected.aspectStretch, 0.35f..2.4f) { v ->
                    onUpdateShape { it.copy(aspectStretch = v) }
                }
                LabeledSlider("Stroke", selected.strokeWidth, 0f..18f) { v ->
                    onUpdateShape { it.copy(strokeWidth = v) }
                }
                if (selected.strokeWidth > 0f) {
                    ColorSwatchRow(
                        selectedColor = selected.strokeColor,
                        onSelectColor = { c -> onUpdateShape { it.copy(strokeColor = c) } },
                        onPickCustom = {
                            onOpenColorPicker(selected.strokeColor) { c ->
                                onUpdateShape { it.copy(strokeColor = c) }
                            }
                        }
                    )
                }
                if (selected.kind == ShapeKind.ROUNDED_RECT) {
                    LabeledSlider("Radius", selected.cornerRadius, 0f..64f) { v ->
                        onUpdateShape { it.copy(cornerRadius = v) }
                    }
                }
                LabeledSlider("Shadow", selected.shadowRadius, 0f..24f) { v ->
                    onUpdateShape { it.copy(shadowRadius = v) }
                }
            }

            is ImageLayer -> {
                Text("Crop Mask", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ImageCropShape.entries.forEach { shape ->
                        FilterChip(
                            selected = selected.cropShape == shape,
                            onClick = { onUpdateImage { it.copy(cropShape = shape) } },
                            label = { Text(shape.label) }
                        )
                    }
                }
                if (selected.cropShape == ImageCropShape.ROUNDED) {
                    LabeledSlider("Radius", selected.cornerRadius, 0f..80f) { v ->
                        onUpdateImage { it.copy(cornerRadius = v) }
                    }
                }
                LabeledSlider("Border", selected.borderWidth, 0f..18f) { v ->
                    onUpdateImage { it.copy(borderWidth = v) }
                }
                if (selected.borderWidth > 0f) {
                    ColorSwatchRow(
                        selectedColor = selected.borderColor,
                        onSelectColor = { c -> onUpdateImage { it.copy(borderColor = c) } },
                        onPickCustom = {
                            onOpenColorPicker(selected.borderColor) { c ->
                                onUpdateImage { it.copy(borderColor = c) }
                            }
                        }
                    )
                }
                LabeledSlider("Shadow", selected.shadowRadius, 0f..24f) { v ->
                    onUpdateImage { it.copy(shadowRadius = v) }
                }
            }

            else -> Unit
        }

        if (selected != null) {
            LabeledSlider("Scale", selected.scale, 0.25f..3f) { v -> onUpdateTransform(v, null, null) }
            LabeledSlider("Rotate", selected.rotation, -180f..180f) { v -> onUpdateTransform(null, v, null) }
            LabeledSlider("Opacity", selected.opacity, 0.1f..1f) { v -> onUpdateTransform(null, null, v) }
            PositionAndNudgeControls(onAlign = onAlign, onNudge = onNudge)
        }
    }
}

@Composable
fun BackgroundToolPanel(
    background: BackgroundSpec,
    currentRatioLabel: String,
    aspectRatios: List<AspectRatioPreset>,
    onSelectRatio: (AspectRatioPreset) -> Unit,
    onOpenCustomSize: () -> Unit,
    onUpdateBackground: ((BackgroundSpec) -> BackgroundSpec) -> Unit,
    onSetTransparent: () -> Unit,
    onPickBackgroundImage: () -> Unit,
    onOpenColorPicker: (Long, (Long) -> Unit) -> Unit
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
            OutlinedButton(
                onClick = onPickBackgroundImage,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Gallery")
            }
            OutlinedButton(
                onClick = onOpenCustomSize,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Icon(Icons.Default.AspectRatio, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Custom Size")
            }
            aspectRatios.forEach { preset ->
                FilterChip(
                    selected = currentRatioLabel == preset.label,
                    onClick = { onSelectRatio(preset) },
                    label = { Text(preset.label) }
                )
            }
        }

        Text("Solid Color", style = MaterialTheme.typography.labelLarge)
        ColorSwatchRow(
            selectedColor = background.primaryColor,
            onSelectColor = { c ->
                onUpdateBackground { it.copy(type = BackgroundType.SOLID, primaryColor = c) }
            },
            onPickCustom = {
                onOpenColorPicker(background.primaryColor) { c ->
                    onUpdateBackground { it.copy(type = BackgroundType.SOLID, primaryColor = c) }
                }
            }
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Gradients", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(
                    selected = background.type == BackgroundType.GRADIENT,
                    onClick = { onUpdateBackground { it.copy(type = BackgroundType.GRADIENT) } },
                    label = { Text("Linear") }
                )
                FilterChip(
                    selected = background.type == BackgroundType.RADIAL_GRADIENT,
                    onClick = { onUpdateBackground { it.copy(type = BackgroundType.RADIAL_GRADIENT) } },
                    label = { Text("Radial") }
                )
            }
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(GradientPairs) { (start, end) ->
                val isSelected =
                    (background.type == BackgroundType.GRADIENT || background.type == BackgroundType.RADIAL_GRADIENT) &&
                        background.primaryColor == start && background.secondaryColor == end
                Box(
                    modifier = Modifier
                        .size(44.dp, 32.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Brush.linearGradient(listOf(Color(start), Color(end))))
                        .border(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) Color(0xFF40C4FF) else Color.White.copy(alpha = 0.25f),
                            shape = RoundedCornerShape(8.dp)
                        )
                        .clickable {
                            onUpdateBackground {
                                val nextType = if (it.type == BackgroundType.RADIAL_GRADIENT) {
                                    BackgroundType.RADIAL_GRADIENT
                                } else BackgroundType.GRADIENT
                                it.copy(type = nextType, primaryColor = start, secondaryColor = end)
                            }
                        }
                )
            }
        }

        if (background.type == BackgroundType.GRADIENT) {
            LabeledSlider("Angle", background.gradientAngle, 0f..360f) { v ->
                onUpdateBackground { it.copy(gradientAngle = v) }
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
            Text("Canvas Effects & Color", style = MaterialTheme.typography.titleMedium)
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
        LabeledSlider("Contrast", effects.contrast, 0.5f..1.8f) { v -> onUpdateEffects { it.copy(contrast = v) } }
        LabeledSlider("Saturate", effects.saturation, 0f..2f) { v -> onUpdateEffects { it.copy(saturation = v) } }
        LabeledSlider("Hue", effects.hue, -180f..180f) { v -> onUpdateEffects { it.copy(hue = v) } }
    }
}

@Composable
private fun QuickLayerActionsRow(
    onFlipH: () -> Unit,
    onFlipV: () -> Unit,
    onFront: () -> Unit,
    onBack: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        AssistChip(
            onClick = onFront,
            leadingIcon = { Icon(Icons.Default.FlipToFront, contentDescription = null, modifier = Modifier.size(15.dp)) },
            label = { Text("To Front") }
        )
        AssistChip(
            onClick = onBack,
            leadingIcon = { Icon(Icons.Default.FlipToBack, contentDescription = null, modifier = Modifier.size(15.dp)) },
            label = { Text("To Back") }
        )
        AssistChip(
            onClick = onFlipH,
            leadingIcon = { Icon(Icons.Default.Flip, contentDescription = null, modifier = Modifier.size(15.dp)) },
            label = { Text("Flip H") }
        )
        AssistChip(
            onClick = onFlipV,
            label = { Text("Flip V") }
        )
        AssistChip(
            onClick = onDuplicate,
            leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp)) },
            label = { Text("Copy") }
        )
        AssistChip(
            onClick = onDelete,
            leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(15.dp)) },
            label = { Text("Delete") }
        )
    }
}

@Composable
private fun PositionAndNudgeControls(
    onAlign: (Float?, Float?) -> Unit,
    onNudge: (Float, Float) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Relative Position", style = MaterialTheme.typography.labelLarge)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            AssistChip(onClick = { onAlign(0.5f, 0.5f) }, label = { Text("Center") })
            AssistChip(onClick = { onAlign(0.5f, null) }, label = { Text("Center H") })
            AssistChip(onClick = { onAlign(null, 0.5f) }, label = { Text("Center V") })
            AssistChip(onClick = { onAlign(0.15f, null) }, label = { Text("Left") })
            AssistChip(onClick = { onAlign(0.85f, null) }, label = { Text("Right") })
            AssistChip(onClick = { onAlign(null, 0.15f) }, label = { Text("Top") })
            AssistChip(onClick = { onAlign(null, 0.85f) }, label = { Text("Bottom") })
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text("Nudge:", style = MaterialTheme.typography.bodySmall)
            IconButton(onClick = { onNudge(-0.01f, 0f) }) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Move Left")
            }
            IconButton(onClick = { onNudge(0.01f, 0f) }) {
                Icon(Icons.Default.ArrowForward, contentDescription = "Move Right")
            }
            IconButton(onClick = { onNudge(0f, -0.01f) }) {
                Icon(Icons.Default.ArrowUpward, contentDescription = "Move Up")
            }
            IconButton(onClick = { onNudge(0f, 0.01f) }) {
                Icon(Icons.Default.ArrowDownward, contentDescription = "Move Down")
            }
        }
    }
}

@Composable
private fun ColorSwatchRow(
    selectedColor: Long,
    onSelectColor: (Long) -> Unit,
    onPickCustom: () -> Unit
) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        item {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .border(1.dp, Color(0xFF40C4FF), CircleShape)
                    .clickable { onPickCustom() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.Palette,
                    contentDescription = "Custom Color",
                    modifier = Modifier.size(16.dp),
                    tint = Color(0xFF40C4FF)
                )
            }
        }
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
            modifier = Modifier.width(66.dp)
        )
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            modifier = Modifier.weight(1f)
        )
    }
}
