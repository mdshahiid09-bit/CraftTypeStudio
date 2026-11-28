package com.crafttype.studio.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.crafttype.studio.model.BackgroundType
import com.crafttype.studio.model.CanvasLayer
import com.crafttype.studio.model.DrawPathLayer
import com.crafttype.studio.model.DrawPoint
import com.crafttype.studio.model.EditorDocument
import com.crafttype.studio.model.FontStyleOption
import com.crafttype.studio.model.ImageLayer
import com.crafttype.studio.model.ShapeKind
import com.crafttype.studio.model.ShapeLayer
import com.crafttype.studio.model.StickerLayer
import com.crafttype.studio.model.TextAlignOption
import com.crafttype.studio.model.TextLayer
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun EditorCanvas(
    document: EditorDocument,
    selectedLayerId: String?,
    showGrid: Boolean,
    isDrawingMode: Boolean,
    brushColor: Long,
    brushWidth: Float,
    onSelectLayer: (String?) -> Unit,
    onDragLayer: (id: String, x: Float, y: Float, commit: Boolean) -> Unit,
    onDoubleTapText: (TextLayer) -> Unit,
    onFinishDrawPath: (List<DrawPoint>) -> Unit,
    modifier: Modifier = Modifier
) {
    val ratio = (document.canvas.width.toFloat() / document.canvas.height.coerceAtLeast(1))
        .coerceIn(0.4f, 2.5f)
    val activeStroke = remember { mutableStateListOf<DrawPoint>() }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .padding(12.dp)
                .aspectRatio(ratio)
                .clip(RoundedCornerShape(6.dp))
                .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(6.dp))
                .pointerInput(isDrawingMode) {
                    if (isDrawingMode) {
                        detectDragGestures(
                            onDragStart = { offset ->
                                activeStroke.clear()
                                activeStroke.add(
                                    DrawPoint(
                                        (offset.x / size.width).coerceIn(0f, 1f),
                                        (offset.y / size.height).coerceIn(0f, 1f)
                                    )
                                )
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                activeStroke.add(
                                    DrawPoint(
                                        (change.position.x / size.width).coerceIn(0f, 1f),
                                        (change.position.y / size.height).coerceIn(0f, 1f)
                                    )
                                )
                            },
                            onDragEnd = {
                                if (activeStroke.size >= 2) {
                                    onFinishDrawPath(activeStroke.toList())
                                }
                                activeStroke.clear()
                            },
                            onDragCancel = { activeStroke.clear() }
                        )
                    } else {
                        detectTapGestures { onSelectLayer(null) }
                    }
                }
        ) {
            val canvasWidthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
            val canvasHeightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)
            val density = LocalDensity.current

            CanvasBackgroundView(document)

            document.layers.filter { it.visible }.forEach { layer ->
                LayerItemView(
                    layer = layer,
                    isSelected = layer.id == selectedLayerId && !isDrawingMode,
                    canvasWidthPx = canvasWidthPx,
                    canvasHeightPx = canvasHeightPx,
                    density = density.density,
                    isDrawingMode = isDrawingMode,
                    onSelect = { onSelectLayer(layer.id) },
                    onDrag = { nx, ny, commit -> onDragLayer(layer.id, nx, ny, commit) },
                    onDoubleTap = {
                        if (layer is TextLayer) onDoubleTapText(layer)
                    }
                )
            }

            if (activeStroke.size >= 2) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val path = Path()
                    activeStroke.forEachIndexed { index, pt ->
                        val px = pt.x * size.width
                        val py = pt.y * size.height
                        if (index == 0) path.moveTo(px, py) else path.lineTo(px, py)
                    }
                    drawPath(
                        path = path,
                        color = Color(brushColor),
                        style = Stroke(
                            width = brushWidth * (size.width / 400f),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }
            }

            EffectsPreviewOverlay(document = document)

            if (showGrid) {
                GridOverlay()
            }
        }
    }
}

@Composable
private fun CanvasBackgroundView(document: EditorDocument) {
    val bg = document.canvas.background
    when (bg.type) {
        BackgroundType.TRANSPARENT -> {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cell = 14.dp.toPx()
                val cols = (size.width / cell).toInt() + 1
                val rows = (size.height / cell).toInt() + 1
                for (r in 0..rows) {
                    for (c in 0..cols) {
                        val dark = (r + c) % 2 == 0
                        drawRect(
                            color = if (dark) Color(0xFF2B303C) else Color(0xFF3A4150),
                            topLeft = Offset(c * cell, r * cell),
                            size = Size(cell, cell)
                        )
                    }
                }
            }
        }
        BackgroundType.SOLID -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(bg.primaryColor))
            )
        }
        BackgroundType.GRADIENT -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color(bg.primaryColor), Color(bg.secondaryColor))
                        )
                    )
            )
        }
        BackgroundType.IMAGE -> {
            if (bg.imageUri != null) {
                AsyncImage(
                    model = bg.imageUri,
                    contentDescription = "Canvas background",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(bg.primaryColor))
                )
            }
        }
    }
}

@Composable
private fun LayerItemView(
    layer: CanvasLayer,
    isSelected: Boolean,
    canvasWidthPx: Float,
    canvasHeightPx: Float,
    density: Float,
    isDrawingMode: Boolean,
    onSelect: () -> Unit,
    onDrag: (Float, Float, Boolean) -> Unit,
    onDoubleTap: () -> Unit
) {
    var dragX by remember(layer.id, layer.x) { mutableStateOf(layer.x) }
    var dragY by remember(layer.id, layer.y) { mutableStateOf(layer.y) }

    val centerX = (dragX * canvasWidthPx).roundToInt()
    val centerY = (dragY * canvasHeightPx).roundToInt()
    val scaleFactor = canvasWidthPx / (400f * density)

    Box(
        modifier = Modifier
            .fillMaxSize(),
        contentAlignment = Alignment.TopStart
    ) {
        Box(
            modifier = Modifier
                .offset { IntOffset(centerX, centerY) }
                .graphicsLayer {
                    translationX = -size.width / 2f
                    translationY = -size.height / 2f
                    scaleX = layer.scale
                    scaleY = layer.scale
                    rotationZ = layer.rotation
                    alpha = layer.opacity
                }
                .then(
                    if (isSelected) {
                        Modifier
                            .border(1.5.dp, Color(0xFF40C4FF), RoundedCornerShape(4.dp))
                            .padding(4.dp)
                    } else Modifier
                )
                .pointerInput(layer.id, layer.locked, isDrawingMode) {
                    if (!isDrawingMode) {
                        detectTapGestures(
                            onTap = { onSelect() },
                            onDoubleTap = { onDoubleTap() }
                        )
                    }
                }
                .pointerInput(layer.id, layer.locked, isDrawingMode) {
                    if (!isDrawingMode && !layer.locked) {
                        detectDragGestures(
                            onDragStart = { onSelect() },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                dragX = (dragX + dragAmount.x / canvasWidthPx).coerceIn(0f, 1f)
                                dragY = (dragY + dragAmount.y / canvasHeightPx).coerceIn(0f, 1f)
                                onDrag(dragX, dragY, false)
                            },
                            onDragEnd = { onDrag(dragX, dragY, true) }
                        )
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            when (layer) {
                is TextLayer -> TextLayerContent(layer, scaleFactor)
                is ShapeLayer -> ShapeLayerContent(layer, min(canvasWidthPx, canvasHeightPx), density)
                is StickerLayer -> Text(
                    text = layer.emoji,
                    fontSize = (layer.sizeSp * scaleFactor).sp
                )
                is ImageLayer -> {
                    val sideDp = ((layer.baseSizeRatio * min(canvasWidthPx, canvasHeightPx)) / density).dp
                    AsyncImage(
                        model = layer.uri,
                        contentDescription = layer.name,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(sideDp)
                    )
                }
                is DrawPathLayer -> {
                    Canvas(
                        modifier = Modifier.size(
                            (canvasWidthPx / density).dp,
                            (canvasHeightPx / density).dp
                        )
                    ) {
                        if (layer.points.size >= 2) {
                            val path = Path()
                            layer.points.forEachIndexed { idx, pt ->
                                val px = (pt.x - layer.x + 0.5f) * size.width
                                val py = (pt.y - layer.y + 0.5f) * size.height
                                if (idx == 0) path.moveTo(px, py) else path.lineTo(px, py)
                            }
                            drawPath(
                                path = path,
                                color = Color(layer.strokeColor),
                                style = Stroke(
                                    width = layer.strokeWidth * (size.width / 400f),
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TextLayerContent(layer: TextLayer, scaleFactor: Float) {
    val fontFamily = when (layer.fontStyle) {
        FontStyleOption.SANS, FontStyleOption.BOLD, FontStyleOption.CONDENSED -> FontFamily.SansSerif
        FontStyleOption.SERIF, FontStyleOption.ITALIC -> FontFamily.Serif
        FontStyleOption.MONO -> FontFamily.Monospace
    }
    val fontWeight = when (layer.fontStyle) {
        FontStyleOption.BOLD, FontStyleOption.CONDENSED -> FontWeight.Bold
        else -> FontWeight.Normal
    }
    val fontStyle = if (layer.fontStyle == FontStyleOption.ITALIC) FontStyle.Italic else FontStyle.Normal
    val textAlign = when (layer.align) {
        TextAlignOption.LEFT -> TextAlign.Left
        TextAlignOption.CENTER -> TextAlign.Center
        TextAlignOption.RIGHT -> TextAlign.Right
    }
    val brush = if (layer.useGradient) {
        Brush.linearGradient(listOf(Color(layer.color), Color(layer.gradientEndColor)))
    } else null

    val pillModifier = layer.backgroundPillColor?.let { pill ->
        Modifier
            .background(Color(pill), RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    } ?: Modifier

    Box(modifier = pillModifier) {
        if (layer.strokeWidth > 0f) {
            Text(
                text = layer.text,
                fontSize = (layer.fontSizeSp * scaleFactor).sp,
                fontFamily = fontFamily,
                fontWeight = fontWeight,
                fontStyle = fontStyle,
                letterSpacing = layer.letterSpacing.sp,
                textAlign = textAlign,
                color = Color(layer.strokeColor),
                style = TextStyle(
                    drawStyle = Stroke(width = layer.strokeWidth * scaleFactor * 2f, join = StrokeJoin.Round)
                )
            )
        }
        Text(
            text = layer.text,
            fontSize = (layer.fontSizeSp * scaleFactor).sp,
            fontFamily = fontFamily,
            fontWeight = fontWeight,
            fontStyle = fontStyle,
            letterSpacing = layer.letterSpacing.sp,
            textAlign = textAlign,
            style = if (brush != null) {
                TextStyle(
                    brush = brush,
                    shadow = if (layer.shadowRadius > 0f) {
                        Shadow(
                            color = Color(layer.shadowColor),
                            offset = Offset(0f, layer.shadowRadius * 0.4f),
                            blurRadius = layer.shadowRadius
                        )
                    } else null
                )
            } else {
                TextStyle(
                    color = Color(layer.color),
                    shadow = if (layer.shadowRadius > 0f) {
                        Shadow(
                            color = Color(layer.shadowColor),
                            offset = Offset(0f, layer.shadowRadius * 0.4f),
                            blurRadius = layer.shadowRadius
                        )
                    } else null
                )
            }
        )
    }
}

@Composable
private fun ShapeLayerContent(layer: ShapeLayer, minDimPx: Float, density: Float) {
    val sizeDp = ((layer.baseSizeRatio * minDimPx) / density).dp
    Canvas(modifier = Modifier.size(sizeDp)) {
        val w = size.width
        val h = size.height
        val half = min(w, h) / 2f
        val fillColor = Color(layer.fillColor)
        val stroke = if (layer.strokeWidth > 0f) {
            Stroke(width = layer.strokeWidth * (minDimPx / 400f), join = StrokeJoin.Round)
        } else null

        when (layer.kind) {
            ShapeKind.RECTANGLE -> {
                drawRect(fillColor)
                stroke?.let { drawRect(Color(layer.strokeColor), style = it) }
            }
            ShapeKind.ROUNDED_RECT -> {
                val r = layer.cornerRadius * (minDimPx / 400f)
                drawRoundRect(fillColor, cornerRadius = CornerRadius(r, r))
                stroke?.let { drawRoundRect(Color(layer.strokeColor), cornerRadius = CornerRadius(r, r), style = it) }
            }
            ShapeKind.CIRCLE -> {
                drawCircle(fillColor, radius = half)
                stroke?.let { drawCircle(Color(layer.strokeColor), radius = half, style = it) }
            }
            ShapeKind.TRIANGLE -> {
                val p = Path().apply {
                    moveTo(w / 2f, 0f)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(p, fillColor)
                stroke?.let { drawPath(p, Color(layer.strokeColor), style = it) }
            }
            ShapeKind.STAR -> {
                val p = Path()
                val inner = half * 0.44f
                for (i in 0 until 10) {
                    val r = if (i % 2 == 0) half else inner
                    val a = Math.toRadians((i * 36 - 90).toDouble())
                    val px = w / 2f + (cos(a) * r).toFloat()
                    val py = h / 2f + (sin(a) * r).toFloat()
                    if (i == 0) p.moveTo(px, py) else p.lineTo(px, py)
                }
                p.close()
                drawPath(p, fillColor)
                stroke?.let { drawPath(p, Color(layer.strokeColor), style = it) }
            }
            ShapeKind.HEART -> {
                val p = Path().apply {
                    moveTo(w / 2f, h * 0.88f)
                    cubicTo(-w * 0.1f, h * 0.55f, w * 0.05f, h * 0.05f, w / 2f, h * 0.34f)
                    cubicTo(w * 0.95f, h * 0.05f, w * 1.1f, h * 0.55f, w / 2f, h * 0.88f)
                    close()
                }
                drawPath(p, fillColor)
                stroke?.let { drawPath(p, Color(layer.strokeColor), style = it) }
            }
            ShapeKind.ARROW -> {
                val p = Path().apply {
                    moveTo(0f, h * 0.35f)
                    lineTo(w * 0.6f, h * 0.35f)
                    lineTo(w * 0.6f, h * 0.12f)
                    lineTo(w, h * 0.5f)
                    lineTo(w * 0.6f, h * 0.88f)
                    lineTo(w * 0.6f, h * 0.65f)
                    lineTo(0f, h * 0.65f)
                    close()
                }
                drawPath(p, fillColor)
                stroke?.let { drawPath(p, Color(layer.strokeColor), style = it) }
            }
        }
    }
}

@Composable
private fun EffectsPreviewOverlay(document: EditorDocument) {
    val fx = document.effects
    if (fx.vignette > 0f) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = fx.vignette * 0.82f)),
                    radius = size.minDimension * 0.78f
                )
            )
        }
    }
    if (fx.stripes > 0f) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .alpha(fx.stripes)
        ) {
            val step = (size.height / 45f).coerceAtLeast(6f)
            var y = 0f
            while (y < size.height) {
                drawLine(Color.White, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.5f)
                y += step
            }
        }
    }
    if (fx.brightness != 0f) {
        val overlayColor = if (fx.brightness > 0f) Color.White else Color.Black
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(overlayColor.copy(alpha = kotlin.math.abs(fx.brightness) * 0.45f))
        )
    }
}

@Composable
private fun GridOverlay() {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val lineColor = Color.White.copy(alpha = 0.35f)
        val centerColor = Color(0xFF40C4FF).copy(alpha = 0.55f)
        for (i in 1..2) {
            val x = size.width * (i / 3f)
            val y = size.height * (i / 3f)
            drawLine(lineColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
            drawLine(lineColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
        }
        drawLine(centerColor, Offset(size.width / 2f, 0f), Offset(size.width / 2f, size.height), strokeWidth = 1.2f)
        drawLine(centerColor, Offset(0f, size.height / 2f), Offset(size.width, size.height / 2f), strokeWidth = 1.2f)
    }
}
