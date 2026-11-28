package com.crafttype.studio.ui.components

import android.graphics.BlurMaskFilter
import android.graphics.DashPathEffect
import android.graphics.LinearGradient as AndroidLinearGradient
import android.graphics.Paint as AndroidPaint
import android.graphics.Path as AndroidPath
import android.graphics.RectF as AndroidRectF
import android.graphics.Shader as AndroidShader
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.crafttype.studio.editor.BitmapExportEngine
import com.crafttype.studio.model.BackgroundType
import com.crafttype.studio.model.BrushStyle
import com.crafttype.studio.model.CanvasLayer
import com.crafttype.studio.model.DrawPathLayer
import com.crafttype.studio.model.DrawPoint
import com.crafttype.studio.model.EditorDocument
import com.crafttype.studio.model.ImageCropShape
import com.crafttype.studio.model.ImageLayer
import com.crafttype.studio.model.ShapeLayer
import com.crafttype.studio.model.StickerLayer
import com.crafttype.studio.model.TextAlignOption
import com.crafttype.studio.model.TextLayer
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun EditorCanvas(
    document: EditorDocument,
    selectedLayerId: String?,
    showGrid: Boolean,
    snapEnabled: Boolean,
    canvasZoom: Float,
    isDrawingMode: Boolean,
    brushColor: Long,
    brushWidth: Float,
    brushStyle: BrushStyle,
    onSelectLayer: (String?) -> Unit,
    onTransformLayer: (id: String, x: Float?, y: Float?, scale: Float?, rotation: Float?, commit: Boolean) -> Unit,
    onDoubleTapText: (TextLayer) -> Unit,
    onFinishDrawPath: (List<DrawPoint>) -> Unit,
    modifier: Modifier = Modifier
) {
    val ratio = (document.canvas.width.toFloat() / document.canvas.height.coerceAtLeast(1))
        .coerceIn(0.4f, 2.5f)
    val activeStroke = remember { mutableStateListOf<DrawPoint>() }
    var snapXActive by remember { mutableStateOf(false) }
    var snapYActive by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                scaleX = canvasZoom
                scaleY = canvasZoom
            },
        contentAlignment = Alignment.Center
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .padding(12.dp)
                .aspectRatio(ratio)
                .clip(RoundedCornerShape(6.dp))
                .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(6.dp))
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
                    snapEnabled = snapEnabled,
                    onSelect = { onSelectLayer(layer.id) },
                    onSnapChanged = { sx, sy ->
                        snapXActive = sx
                        snapYActive = sy
                    },
                    onTransform = { nx, ny, nScale, nRot, commit ->
                        onTransformLayer(layer.id, nx, ny, nScale, nRot, commit)
                    },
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
                    val alpha = if (brushStyle == BrushStyle.HIGHLIGHTER) 0.45f else 1f
                    drawPath(
                        path = path,
                        color = Color(brushColor).copy(alpha = alpha),
                        style = Stroke(
                            width = brushWidth * (size.width / 400f) * if (brushStyle == BrushStyle.HIGHLIGHTER) 1.8f else 1f,
                            cap = if (brushStyle == BrushStyle.HIGHLIGHTER) StrokeCap.Square else StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }
            }

            EffectsPreviewOverlay(document = document)

            if (showGrid) {
                GridOverlay()
            }

            if (snapXActive || snapYActive) {
                SnapGuidesOverlay(snapX = snapXActive, snapY = snapYActive)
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
            Canvas(modifier = Modifier.fillMaxSize()) {
                val rad = Math.toRadians(bg.gradientAngle.toDouble())
                val dx = (cos(rad) * size.width / 2f).toFloat()
                val dy = (sin(rad) * size.height / 2f).toFloat()
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(Color(bg.primaryColor), Color(bg.secondaryColor)),
                        start = Offset(size.width / 2f - dx, size.height / 2f - dy),
                        end = Offset(size.width / 2f + dx, size.height / 2f + dy)
                    )
                )
            }
        }
        BackgroundType.RADIAL_GRADIENT -> {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(bg.primaryColor), Color(bg.secondaryColor)),
                        center = Offset(size.width / 2f, size.height / 2f),
                        radius = max(size.width, size.height) * 0.72f
                    )
                )
            }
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
    snapEnabled: Boolean,
    onSelect: () -> Unit,
    onSnapChanged: (Boolean, Boolean) -> Unit,
    onTransform: (Float?, Float?, Float?, Float?, Boolean) -> Unit,
    onDoubleTap: () -> Unit
) {
    var dragX by remember(layer.id, layer.x) { mutableFloatStateOf(layer.x) }
    var dragY by remember(layer.id, layer.y) { mutableFloatStateOf(layer.y) }
    var liveScale by remember(layer.id, layer.scale) { mutableFloatStateOf(layer.scale) }
    var liveRot by remember(layer.id, layer.rotation) { mutableFloatStateOf(layer.rotation) }

    val centerX = (dragX * canvasWidthPx).roundToInt()
    val centerY = (dragY * canvasHeightPx).roundToInt()
    val scaleFactor = canvasWidthPx / (400f * density)

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopStart
    ) {
        Box(
            modifier = Modifier
                .offset { IntOffset(centerX, centerY) }
                .graphicsLayer {
                    translationX = -size.width / 2f
                    translationY = -size.height / 2f
                    scaleX = liveScale * if (layer.flipH) -1f else 1f
                    scaleY = liveScale * if (layer.flipV) -1f else 1f
                    rotationZ = liveRot
                    if (layer is TextLayer) {
                        rotationX = layer.rotateX
                        rotationY = layer.rotateY
                        cameraDistance = 14f * density
                    }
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
                .pointerInput(layer.id, layer.locked, isDrawingMode, snapEnabled) {
                    if (!isDrawingMode && !layer.locked) {
                        detectTransformGestures { _, pan, zoom, rotationChange ->
                            onSelect()
                            var nextX = (dragX + pan.x / canvasWidthPx).coerceIn(0f, 1f)
                            var nextY = (dragY + pan.y / canvasHeightPx).coerceIn(0f, 1f)
                            var sx = false
                            var sy = false
                            if (snapEnabled) {
                                if (abs(nextX - 0.5f) < 0.018f) {
                                    nextX = 0.5f
                                    sx = true
                                }
                                if (abs(nextY - 0.5f) < 0.018f) {
                                    nextY = 0.5f
                                    sy = true
                                }
                            }
                            dragX = nextX
                            dragY = nextY
                            liveScale = (liveScale * zoom).coerceIn(0.2f, 4.5f)
                            liveRot = (liveRot + rotationChange) % 360f
                            onSnapChanged(sx, sy)
                            onTransform(dragX, dragY, liveScale, liveRot, true)
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            when (layer) {
                is TextLayer -> TextLayerNativeView(layer, canvasWidthPx, density)
                is ShapeLayer -> ShapeLayerNativeView(layer, min(canvasWidthPx, canvasHeightPx), density)
                is StickerLayer -> Text(
                    text = layer.emoji,
                    fontSize = (layer.sizeSp * scaleFactor).sp
                )
                is ImageLayer -> ImageLayerView(layer, min(canvasWidthPx, canvasHeightPx), density)
                is DrawPathLayer -> DrawPathLayerView(layer, canvasWidthPx, canvasHeightPx, density)
            }
        }
    }
}

@Composable
private fun TextLayerNativeView(layer: TextLayer, canvasWidthPx: Float, density: Float) {
    val scaleRatio = canvasWidthPx / 400f
    val displayText = if (layer.isAllCaps) layer.text.uppercase() else layer.text
    val lines = remember(displayText) { displayText.split("\n") }

    val paintMetrics = remember(layer, scaleRatio) {
        val textSizePx = layer.fontSizeSp * scaleRatio
        val p = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            textSize = textSizePx
            typeface = BitmapExportEngine.resolveTypeface(layer.fontStyle)
            letterSpacing = layer.letterSpacing
        }
        val maxLineW = (lines.maxOfOrNull { p.measureText(it) } ?: 60f).coerceAtLeast(40f)
        val lineH = p.fontSpacing * layer.lineSpacingMultiplier.coerceIn(0.8f, 2.2f)
        val totalH = lineH * lines.size
        val extraPad = (layer.strokeWidth * 2.5f + layer.shadowRadius * 1.5f + layer.depth3d * 1.4f + layer.backgroundPaddingH + 24f) * scaleRatio
        val extraH = if (abs(layer.curveDegrees) >= 2f) {
            max(totalH * 2.4f, maxLineW * 0.75f)
        } else if (layer.reflectionEnabled) {
            totalH * 2.25f + layer.reflectionOffset * scaleRatio
        } else {
            totalH
        }
        Pair(
            ((maxLineW + extraPad * 2f) / density).coerceIn(48f, canvasWidthPx / density * 1.4f),
            ((extraH + extraPad * 2f) / density).coerceIn(36f, canvasWidthPx / density * 1.4f)
        )
    }

    Canvas(modifier = Modifier.size(paintMetrics.first.dp, paintMetrics.second.dp)) {
        drawIntoCanvas { composeCanvas ->
            val native = composeCanvas.nativeCanvas
            native.save()
            native.translate(size.width / 2f, size.height / 2f)

            val textSizePx = layer.fontSizeSp * scaleRatio
            val basePaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                textSize = textSizePx
                typeface = BitmapExportEngine.resolveTypeface(layer.fontStyle)
                textAlign = when (layer.align) {
                    TextAlignOption.LEFT -> AndroidPaint.Align.LEFT
                    TextAlignOption.CENTER -> AndroidPaint.Align.CENTER
                    TextAlignOption.RIGHT -> AndroidPaint.Align.RIGHT
                }
                letterSpacing = layer.letterSpacing
                isUnderlineText = layer.isUnderline
                isStrikeThruText = layer.isStrikethrough
            }

            if (abs(layer.curveDegrees) >= 2f) {
                val single = displayText.replace("\n", " ")
                val textWidth = basePaint.measureText(single).coerceAtLeast(20f)
                val sweepDeg = layer.curveDegrees.coerceIn(-340f, 340f)
                val sweepRad = Math.toRadians(abs(sweepDeg).toDouble()).toFloat().coerceAtLeast(0.05f)
                val radius = (textWidth / sweepRad).coerceIn(textWidth * 0.28f, 4000f * scaleRatio)
                val path = AndroidPath()
                if (sweepDeg > 0f) {
                    path.addArc(AndroidRectF(-radius, 0f, radius, radius * 2f), -90f - sweepDeg / 2f, sweepDeg)
                    native.translate(0f, -radius * 0.12f)
                } else {
                    path.addArc(AndroidRectF(-radius, -radius * 2f, radius, 0f), 90f - sweepDeg / 2f, sweepDeg)
                    native.translate(0f, radius * 0.12f)
                }
                val centered = AndroidPaint(basePaint).apply { textAlign = AndroidPaint.Align.CENTER }
                if (layer.depth3d > 0) {
                    val dp = AndroidPaint(centered).apply { color = layer.depth3dColor.toInt() }
                    val step = max(1f, scaleRatio * 0.9f)
                    for (d in layer.depth3d downTo 1) {
                        native.save()
                        native.translate(d * step, d * step)
                        native.drawTextOnPath(single, path, 0f, 0f, dp)
                        native.restore()
                    }
                }
                if (layer.strokeWidth > 0f) {
                    val sp = AndroidPaint(centered).apply {
                        style = AndroidPaint.Style.STROKE
                        strokeWidth = layer.strokeWidth * scaleRatio * 2f
                        color = layer.strokeColor.toInt()
                        strokeJoin = AndroidPaint.Join.ROUND
                    }
                    native.drawTextOnPath(single, path, 0f, 0f, sp)
                }
                if (layer.shadowRadius > 0f) {
                    centered.setShadowLayer(
                        layer.shadowRadius * scaleRatio,
                        layer.shadowOffsetX * scaleRatio,
                        layer.shadowOffsetY * scaleRatio,
                        layer.shadowColor.toInt()
                    )
                }
                if (layer.useGradient) {
                    centered.shader = AndroidLinearGradient(
                        -textWidth / 2f, 0f, textWidth / 2f, 0f,
                        layer.color.toInt(), layer.gradientEndColor.toInt(),
                        AndroidShader.TileMode.CLAMP
                    )
                } else {
                    centered.color = layer.color.toInt()
                }
                native.drawTextOnPath(single, path, 0f, 0f, centered)
                native.restore()
                return@drawIntoCanvas
            }

            val lineH = basePaint.fontSpacing * layer.lineSpacingMultiplier.coerceIn(0.8f, 2.2f)
            val totalH = lineH * lines.size

            layer.backgroundPillColor?.let { pillColor ->
                val maxW = lines.maxOfOrNull { basePaint.measureText(it) } ?: 0f
                val padH = layer.backgroundPaddingH * scaleRatio
                val padV = layer.backgroundPaddingV * scaleRatio
                val corner = layer.backgroundCornerRadius * scaleRatio
                val pillPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                    color = pillColor.toInt()
                }
                native.drawRoundRect(
                    -maxW / 2f - padH,
                    -totalH / 2f - padV,
                    maxW / 2f + padH,
                    totalH / 2f + padV,
                    corner, corner, pillPaint
                )
            }

            fun drawLines(alphaScale: Float, isReflection: Boolean) {
                var yPos = -totalH / 2f - basePaint.ascent()
                for (line in lines) {
                    val halfW = (basePaint.measureText(line) / 2f).coerceAtLeast(10f)
                    val xOrigin = when (layer.align) {
                        TextAlignOption.LEFT -> -halfW
                        TextAlignOption.CENTER -> 0f
                        TextAlignOption.RIGHT -> halfW
                    }
                    if (layer.depth3d > 0 && !isReflection) {
                        val depthPaint = AndroidPaint(basePaint).apply {
                            color = layer.depth3dColor.toInt()
                            alpha = (255 * alphaScale).toInt().coerceIn(0, 255)
                        }
                        val step = max(1f, scaleRatio * 0.9f)
                        for (d in layer.depth3d downTo 1) {
                            native.drawText(line, xOrigin + d * step, yPos + d * step, depthPaint)
                        }
                    }
                    if (layer.strokeWidth > 0f) {
                        val strokePaint = AndroidPaint(basePaint).apply {
                            style = AndroidPaint.Style.STROKE
                            strokeWidth = layer.strokeWidth * scaleRatio * 2f
                            color = layer.strokeColor.toInt()
                            alpha = (255 * alphaScale).toInt().coerceIn(0, 255)
                            strokeJoin = AndroidPaint.Join.ROUND
                        }
                        native.drawText(line, xOrigin, yPos, strokePaint)
                    }
                    val fillPaint = AndroidPaint(basePaint).apply {
                        alpha = (255 * alphaScale).toInt().coerceIn(0, 255)
                        if (layer.shadowRadius > 0f && !isReflection) {
                            setShadowLayer(
                                layer.shadowRadius * scaleRatio,
                                layer.shadowOffsetX * scaleRatio,
                                layer.shadowOffsetY * scaleRatio,
                                layer.shadowColor.toInt()
                            )
                        }
                        if (layer.useGradient) {
                            val rad = Math.toRadians(layer.gradientAngle.toDouble())
                            val gx = (cos(rad) * halfW).toFloat()
                            val gy = (sin(rad) * textSizePx * 0.6f).toFloat()
                            shader = AndroidLinearGradient(
                                xOrigin - gx, yPos - textSizePx / 2f - gy,
                                xOrigin + gx, yPos - textSizePx / 2f + gy,
                                layer.color.toInt(),
                                layer.gradientEndColor.toInt(),
                                AndroidShader.TileMode.CLAMP
                            )
                        } else {
                            color = layer.color.toInt()
                        }
                    }
                    native.drawText(line, xOrigin, yPos, fillPaint)
                    yPos += lineH
                }
            }

            drawLines(1f, isReflection = false)
            if (layer.reflectionEnabled) {
                native.save()
                native.translate(0f, totalH + layer.reflectionOffset * scaleRatio)
                native.scale(1f, -1f)
                drawLines(layer.reflectionOpacity.coerceIn(0.05f, 0.8f), isReflection = true)
                native.restore()
            }
            native.restore()
        }
    }
}

@Composable
private fun ShapeLayerNativeView(layer: ShapeLayer, minDimPx: Float, density: Float) {
    val scaleRatio = minDimPx / 400f
    val stretch = layer.aspectStretch.coerceIn(0.35f, 2.5f)
    val baseSidePx = layer.baseSizeRatio * minDimPx
    val padPx = (layer.strokeWidth + layer.shadowRadius + 6f) * scaleRatio
    val wDp = ((baseSidePx * stretch + padPx * 2f) / density).dp
    val hDp = ((baseSidePx + padPx * 2f) / density).dp

    Canvas(modifier = Modifier.size(wDp, hDp)) {
        drawIntoCanvas { composeCanvas ->
            val native = composeCanvas.nativeCanvas
            native.save()
            native.translate(size.width / 2f, size.height / 2f)
            val halfW = (baseSidePx * stretch) / 2f
            val halfH = baseSidePx / 2f
            val path = BitmapExportEngine.buildShapePath(
                layer.kind, halfW, halfH, layer.cornerRadius * scaleRatio
            )
            val fillPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                style = AndroidPaint.Style.FILL
                if (layer.useGradient) {
                    shader = AndroidLinearGradient(
                        -halfW, -halfH, halfW, halfH,
                        layer.fillColor.toInt(),
                        layer.gradientEndColor.toInt(),
                        AndroidShader.TileMode.CLAMP
                    )
                } else {
                    color = layer.fillColor.toInt()
                }
                if (layer.shadowRadius > 0f) {
                    setShadowLayer(
                        layer.shadowRadius * scaleRatio,
                        0f,
                        layer.shadowRadius * 0.35f * scaleRatio,
                        layer.shadowColor.toInt()
                    )
                }
            }
            native.drawPath(path, fillPaint)
            if (layer.strokeWidth > 0f) {
                val strokePaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                    style = AndroidPaint.Style.STROKE
                    strokeWidth = layer.strokeWidth * scaleRatio
                    color = layer.strokeColor.toInt()
                    strokeJoin = AndroidPaint.Join.ROUND
                }
                native.drawPath(path, strokePaint)
            }
            native.restore()
        }
    }
}

@Composable
private fun ImageLayerView(layer: ImageLayer, minDimPx: Float, density: Float) {
    val sidePx = layer.baseSizeRatio * minDimPx
    val sideDp = (sidePx / density).dp
    val scaleRatio = minDimPx / 400f
    val maskShape = remember(layer.cropShape, layer.cornerRadius, scaleRatio) {
        if (layer.cropShape == ImageCropShape.NONE) {
            RoundedCornerShape(0.dp)
        } else {
            GenericShape { sz, _ ->
                val p = BitmapExportEngine.buildImageMaskPath(
                    layer.cropShape, sz.width / 2f, sz.height / 2f, layer.cornerRadius * scaleRatio
                )
                if (p != null) {
                    val shifted = AndroidPath()
                    p.offset(sz.width / 2f, sz.height / 2f, shifted)
                    addPath(shifted.asComposePath())
                }
            }
        }
    }

    val borderMod = if (layer.borderWidth > 0f) {
        Modifier.border(
            width = (layer.borderWidth * scaleRatio / density).dp,
            color = Color(layer.borderColor),
            shape = maskShape
        )
    } else Modifier

    AsyncImage(
        model = layer.uri,
        contentDescription = layer.name,
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .size(sideDp)
            .clip(maskShape)
            .then(borderMod)
    )
}

@Composable
private fun DrawPathLayerView(
    layer: DrawPathLayer,
    canvasWidthPx: Float,
    canvasHeightPx: Float,
    density: Float
) {
    Canvas(modifier = Modifier.size((canvasWidthPx / density).dp, (canvasHeightPx / density).dp)) {
        if (layer.points.size < 2) return@Canvas
        drawIntoCanvas { composeCanvas ->
            val native = composeCanvas.nativeCanvas
            val path = AndroidPath()
            layer.points.forEachIndexed { idx, pt ->
                val px = (pt.x - layer.x + 0.5f) * size.width
                val py = (pt.y - layer.y + 0.5f) * size.height
                if (idx == 0) path.moveTo(px, py) else path.lineTo(px, py)
            }
            val strokePx = layer.strokeWidth * (size.width / 400f)
            val paint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                style = AndroidPaint.Style.STROKE
                strokeCap = AndroidPaint.Cap.ROUND
                strokeJoin = AndroidPaint.Join.ROUND
                color = layer.strokeColor.toInt()
                strokeWidth = strokePx
                alpha = if (layer.brushStyle == BrushStyle.HIGHLIGHTER) 115 else 255
                when (layer.brushStyle) {
                    BrushStyle.SOLID -> Unit
                    BrushStyle.NEON -> maskFilter = BlurMaskFilter(strokePx * 0.9f, BlurMaskFilter.Blur.SOLID)
                    BrushStyle.DASHED -> pathEffect = DashPathEffect(floatArrayOf(strokePx * 2.2f, strokePx * 1.6f), 0f)
                    BrushStyle.HIGHLIGHTER -> {
                        strokeCap = AndroidPaint.Cap.SQUARE
                        strokeWidth = strokePx * 1.8f
                    }
                }
            }
            native.drawPath(path, paint)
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
                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = fx.vignette * 0.84f)),
                    radius = size.minDimension * 0.78f
                )
            )
        }
    }
    if (fx.stripes > 0f) {
        Canvas(modifier = Modifier.fillMaxSize().alpha(fx.stripes)) {
            val step = (size.height / 45f).coerceAtLeast(6f)
            var y = 0f
            while (y < size.height) {
                drawLine(Color.White, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.5f)
                y += step
            }
        }
    }
    if (fx.noise > 0f) {
        Canvas(modifier = Modifier.fillMaxSize().alpha(fx.noise * 0.85f)) {
            val rnd = Random(42)
            repeat(600) {
                val x = rnd.nextFloat() * size.width
                val y = rnd.nextFloat() * size.height
                drawRect(
                    color = if (rnd.nextBoolean()) Color.White else Color.Black,
                    topLeft = Offset(x, y),
                    size = Size(2.5f, 2.5f)
                )
            }
        }
    }
    if (fx.brightness != 0f) {
        val overlayColor = if (fx.brightness > 0f) Color.White else Color.Black
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(overlayColor.copy(alpha = abs(fx.brightness) * 0.45f))
        )
    }
    if (fx.hue != 0f) {
        val tintColor = Color.hsv(((fx.hue % 360f) + 360f) % 360f, 0.7f, 0.9f)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(tintColor.copy(alpha = 0.14f))
        )
    }
}

@Composable
private fun GridOverlay() {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val lineColor = Color.White.copy(alpha = 0.35f)
        val centerColor = Color(0xFF40C4FF).copy(alpha = 0.6f)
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

@Composable
private fun SnapGuidesOverlay(snapX: Boolean, snapY: Boolean) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val guideColor = Color(0xFF00E5FF)
        if (snapX) {
            drawLine(guideColor, Offset(size.width / 2f, 0f), Offset(size.width / 2f, size.height), strokeWidth = 2.2f)
        }
        if (snapY) {
            drawLine(guideColor, Offset(0f, size.height / 2f), Offset(size.width, size.height / 2f), strokeWidth = 2.2f)
        }
    }
}
