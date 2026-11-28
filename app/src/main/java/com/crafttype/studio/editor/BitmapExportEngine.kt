package com.crafttype.studio.editor

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BlurMaskFilter
import android.graphics.Camera
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.crafttype.studio.model.BackgroundType
import com.crafttype.studio.model.BrushStyle
import com.crafttype.studio.model.DrawPathLayer
import com.crafttype.studio.model.EditorDocument
import com.crafttype.studio.model.FontStyleOption
import com.crafttype.studio.model.ImageCropShape
import com.crafttype.studio.model.ImageLayer
import com.crafttype.studio.model.ShapeKind
import com.crafttype.studio.model.ShapeLayer
import com.crafttype.studio.model.StickerLayer
import com.crafttype.studio.model.TextAlignOption
import com.crafttype.studio.model.TextLayer
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

enum class ExportFormat(val mimeType: String, val extension: String) {
    PNG("image/png", "png"),
    JPEG("image/jpeg", "jpg"),
    WEBP("image/webp", "webp")
}

@Singleton
class BitmapExportEngine @Inject constructor(
    @ApplicationContext private val context: Context
) {
    suspend fun exportToGallery(
        document: EditorDocument,
        format: ExportFormat,
        quality: Int = 95,
        scaleMultiplier: Float = 1f
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val outW = (document.canvas.width * scaleMultiplier).toInt().coerceIn(256, 4096)
            val outH = (document.canvas.height * scaleMultiplier).toInt().coerceIn(256, 4096)
            val bitmap = renderDocument(document, outW, outH)
            val fileName = "CraftType_${System.currentTimeMillis()}.${format.extension}"
            val compressFormat = resolveCompressFormat(format)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, format.mimeType)
                    put(
                        MediaStore.Images.Media.RELATIVE_PATH,
                        "${Environment.DIRECTORY_PICTURES}/CraftTypeStudio"
                    )
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: error("Could not create MediaStore entry")

                resolver.openOutputStream(uri)?.use { stream ->
                    bitmap.compress(compressFormat, quality.coerceIn(50, 100), stream)
                } ?: error("Could not open output stream")

                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                bitmap.recycle()
                "Pictures/CraftTypeStudio/$fileName"
            } else {
                @Suppress("DEPRECATION")
                val dir = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                    "CraftTypeStudio"
                )
                if (!dir.exists()) dir.mkdirs()
                val file = File(dir, fileName)
                FileOutputStream(file).use { stream ->
                    bitmap.compress(compressFormat, quality.coerceIn(50, 100), stream)
                }
                bitmap.recycle()
                file.absolutePath
            }
        }
    }

    suspend fun exportForShare(
        document: EditorDocument,
        format: ExportFormat,
        quality: Int = 95,
        scaleMultiplier: Float = 1f
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val outW = (document.canvas.width * scaleMultiplier).toInt().coerceIn(256, 4096)
            val outH = (document.canvas.height * scaleMultiplier).toInt().coerceIn(256, 4096)
            val bitmap = renderDocument(document, outW, outH)
            val shareDir = File(context.cacheDir, "shared_exports").apply { mkdirs() }
            val file = File(shareDir, "CraftType_${System.currentTimeMillis()}.${format.extension}")
            FileOutputStream(file).use { stream ->
                bitmap.compress(resolveCompressFormat(format), quality.coerceIn(50, 100), stream)
            }
            bitmap.recycle()
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }
    }

    private fun resolveCompressFormat(format: ExportFormat): Bitmap.CompressFormat = when (format) {
        ExportFormat.PNG -> Bitmap.CompressFormat.PNG
        ExportFormat.JPEG -> Bitmap.CompressFormat.JPEG
        ExportFormat.WEBP -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Bitmap.CompressFormat.WEBP_LOSSY
        } else {
            @Suppress("DEPRECATION")
            Bitmap.CompressFormat.WEBP
        }
    }

    private fun renderDocument(doc: EditorDocument, width: Int, height: Int): Bitmap {
        val rawBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(rawBitmap)

        drawBackground(canvas, doc, width, height)

        for (layer in doc.layers) {
            if (!layer.visible) continue
            canvas.save()
            val cx = layer.x * width
            val cy = layer.y * height
            canvas.translate(cx, cy)
            canvas.rotate(layer.rotation)
            val sx = layer.scale * if (layer.flipH) -1f else 1f
            val sy = layer.scale * if (layer.flipV) -1f else 1f
            canvas.scale(sx, sy)

            if (layer is TextLayer && (layer.rotateX != 0f || layer.rotateY != 0f)) {
                val camera = Camera()
                val matrix = Matrix()
                camera.save()
                camera.rotateX(layer.rotateX)
                camera.rotateY(layer.rotateY)
                camera.getMatrix(matrix)
                camera.restore()
                canvas.concat(matrix)
            }

            when (layer) {
                is TextLayer -> drawTextLayer(canvas, layer, width)
                is ShapeLayer -> drawShapeLayer(canvas, layer, min(width, height))
                is StickerLayer -> drawStickerLayer(canvas, layer, width)
                is ImageLayer -> drawImageLayer(canvas, layer, min(width, height))
                is DrawPathLayer -> drawPathLayer(canvas, layer, width, height)
            }
            canvas.restore()
        }

        drawEffectsOverlay(canvas, doc, width, height)

        val effects = doc.effects
        val hasColorFilter =
            effects.brightness != 0f || effects.contrast != 1f ||
                effects.saturation != 1f || effects.hue != 0f
        if (!hasColorFilter) return rawBitmap

        val filtered = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val filteredCanvas = Canvas(filtered)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val matrix = buildColorMatrix(
            brightness = effects.brightness,
            contrast = effects.contrast,
            saturation = effects.saturation,
            hueDegrees = effects.hue
        )
        paint.colorFilter = ColorMatrixColorFilter(matrix)
        filteredCanvas.drawBitmap(rawBitmap, 0f, 0f, paint)
        rawBitmap.recycle()
        return filtered
    }

    private fun drawBackground(canvas: Canvas, doc: EditorDocument, w: Int, h: Int) {
        val bg = doc.canvas.background
        when (bg.type) {
            BackgroundType.TRANSPARENT -> Unit
            BackgroundType.SOLID -> canvas.drawColor(bg.primaryColor.toInt())
            BackgroundType.GRADIENT -> {
                val rad = Math.toRadians(bg.gradientAngle.toDouble())
                val dx = (cos(rad) * w / 2f).toFloat()
                val dy = (sin(rad) * h / 2f).toFloat()
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        w / 2f - dx, h / 2f - dy,
                        w / 2f + dx, h / 2f + dy,
                        bg.primaryColor.toInt(),
                        bg.secondaryColor.toInt(),
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
            }
            BackgroundType.RADIAL_GRADIENT -> {
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = RadialGradient(
                        w / 2f, h / 2f, max(w, h) * 0.72f,
                        bg.primaryColor.toInt(),
                        bg.secondaryColor.toInt(),
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
            }
            BackgroundType.IMAGE -> {
                val bmp = bg.imageUri?.let { loadBitmap(it) }
                if (bmp != null) {
                    val scale = max(w.toFloat() / bmp.width, h.toFloat() / bmp.height)
                    val dw = bmp.width * scale
                    val dh = bmp.height * scale
                    val dst = RectF((w - dw) / 2f, (h - dh) / 2f, (w + dw) / 2f, (h + dh) / 2f)
                    canvas.drawBitmap(bmp, null, dst, Paint(Paint.FILTER_BITMAP_FLAG))
                    bmp.recycle()
                } else {
                    canvas.drawColor(bg.primaryColor.toInt())
                }
            }
        }
    }

    private fun drawTextLayer(canvas: Canvas, layer: TextLayer, canvasWidth: Int) {
        val scaleRatio = canvasWidth / 400f
        val textSizePx = layer.fontSizeSp * scaleRatio
        val displayText = if (layer.isAllCaps) layer.text.uppercase() else layer.text
        val basePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = textSizePx
            typeface = resolveTypeface(layer.fontStyle)
            textAlign = when (layer.align) {
                TextAlignOption.LEFT -> Paint.Align.LEFT
                TextAlignOption.CENTER -> Paint.Align.CENTER
                TextAlignOption.RIGHT -> Paint.Align.RIGHT
            }
            letterSpacing = layer.letterSpacing
            isUnderlineText = layer.isUnderline
            isStrikeThruText = layer.isStrikethrough
            alpha = (layer.opacity * 255).toInt().coerceIn(0, 255)
        }

        val lines = displayText.split("\n")
        val lineHeight = basePaint.fontSpacing * layer.lineSpacingMultiplier.coerceIn(0.8f, 2.2f)
        val totalHeight = lineHeight * lines.size

        // Curved text path mode
        if (abs(layer.curveDegrees) >= 2f) {
            drawCurvedText(canvas, displayText.replace("\n", " "), layer, basePaint, scaleRatio)
            return
        }

        // Background pill
        layer.backgroundPillColor?.let { pillColor ->
            val maxW = lines.maxOfOrNull { basePaint.measureText(it) } ?: 0f
            val padH = layer.backgroundPaddingH * scaleRatio
            val padV = layer.backgroundPaddingV * scaleRatio
            val corner = layer.backgroundCornerRadius * scaleRatio
            val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = pillColor.toInt()
                alpha = (layer.opacity * 255).toInt().coerceIn(0, 255)
            }
            canvas.drawRoundRect(
                -maxW / 2f - padH,
                -totalHeight / 2f - padV,
                maxW / 2f + padH,
                totalHeight / 2f + padV,
                corner,
                corner,
                pillPaint
            )
        }

        // Helper to draw all lines with given offset & alpha factor
        fun renderLines(offsetX: Float, offsetY: Float, alphaFactor: Float, isReflection: Boolean) {
            var yPos = -totalHeight / 2f - basePaint.ascent() + offsetY
            for (line in lines) {
                val halfW = (basePaint.measureText(line) / 2f).coerceAtLeast(10f)
                val xOrigin = when (layer.align) {
                    TextAlignOption.LEFT -> -halfW + offsetX
                    TextAlignOption.CENTER -> offsetX
                    TextAlignOption.RIGHT -> halfW + offsetX
                }

                // 3D depth extrusion layers
                if (layer.depth3d > 0 && !isReflection) {
                    val depthPaint = Paint(basePaint).apply {
                        shader = null
                        color = layer.depth3dColor.toInt()
                        alpha = (layer.opacity * alphaFactor * 255).toInt().coerceIn(0, 255)
                        clearShadowLayer()
                    }
                    val step = max(1f, scaleRatio * 0.9f)
                    for (d in layer.depth3d downTo 1) {
                        canvas.drawText(line, xOrigin + d * step, yPos + d * step, depthPaint)
                    }
                }

                // Stroke pass
                if (layer.strokeWidth > 0f) {
                    val strokePaint = Paint(basePaint).apply {
                        style = Paint.Style.STROKE
                        strokeWidth = layer.strokeWidth * scaleRatio * 2f
                        color = layer.strokeColor.toInt()
                        alpha = (layer.opacity * alphaFactor * 255).toInt().coerceIn(0, 255)
                        strokeJoin = Paint.Join.ROUND
                        clearShadowLayer()
                    }
                    canvas.drawText(line, xOrigin, yPos, strokePaint)
                }

                // Fill pass
                val fillPaint = Paint(basePaint).apply {
                    alpha = (layer.opacity * alphaFactor * 255).toInt().coerceIn(0, 255)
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
                        shader = LinearGradient(
                            xOrigin - gx, yPos - textSizePx / 2f - gy,
                            xOrigin + gx, yPos - textSizePx / 2f + gy,
                            layer.color.toInt(),
                            layer.gradientEndColor.toInt(),
                            Shader.TileMode.CLAMP
                        )
                    } else {
                        shader = null
                        color = layer.color.toInt()
                    }
                }
                canvas.drawText(line, xOrigin, yPos, fillPaint)
                yPos += lineHeight
            }
        }

        renderLines(0f, 0f, 1f, isReflection = false)

        if (layer.reflectionEnabled) {
            canvas.save()
            val reflectY = totalHeight + layer.reflectionOffset * scaleRatio
            canvas.translate(0f, reflectY)
            canvas.scale(1f, -1f)
            renderLines(0f, 0f, layer.reflectionOpacity.coerceIn(0.05f, 0.8f), isReflection = true)
            canvas.restore()
        }
    }

    private fun drawCurvedText(
        canvas: Canvas,
        text: String,
        layer: TextLayer,
        basePaint: Paint,
        scaleRatio: Float
    ) {
        val textWidth = basePaint.measureText(text).coerceAtLeast(20f)
        val sweepDeg = layer.curveDegrees.coerceIn(-340f, 340f)
        val sweepRad = Math.toRadians(abs(sweepDeg).toDouble()).toFloat().coerceAtLeast(0.05f)
        val radius = (textWidth / sweepRad).coerceIn(textWidth * 0.28f, 4000f * scaleRatio)

        val path = Path()
        val rect: RectF
        val startAngle: Float
        if (sweepDeg > 0f) {
            rect = RectF(-radius, 0f, radius, radius * 2f)
            startAngle = -90f - sweepDeg / 2f
            path.addArc(rect, startAngle, sweepDeg)
        } else {
            rect = RectF(-radius, -radius * 2f, radius, 0f)
            startAngle = 90f - sweepDeg / 2f
            path.addArc(rect, startAngle, sweepDeg)
        }

        val yShift = if (sweepDeg > 0f) -radius * 0.12f else radius * 0.12f
        canvas.save()
        canvas.translate(0f, yShift)

        val centeredPaint = Paint(basePaint).apply { textAlign = Paint.Align.CENTER }

        if (layer.depth3d > 0) {
            val depthPaint = Paint(centeredPaint).apply {
                color = layer.depth3dColor.toInt()
                clearShadowLayer()
            }
            val step = max(1f, scaleRatio * 0.9f)
            for (d in layer.depth3d downTo 1) {
                canvas.save()
                canvas.translate(d * step, d * step)
                canvas.drawTextOnPath(text, path, 0f, 0f, depthPaint)
                canvas.restore()
            }
        }

        if (layer.strokeWidth > 0f) {
            val strokePaint = Paint(centeredPaint).apply {
                style = Paint.Style.STROKE
                strokeWidth = layer.strokeWidth * scaleRatio * 2f
                color = layer.strokeColor.toInt()
                strokeJoin = Paint.Join.ROUND
                clearShadowLayer()
            }
            canvas.drawTextOnPath(text, path, 0f, 0f, strokePaint)
        }

        if (layer.shadowRadius > 0f) {
            centeredPaint.setShadowLayer(
                layer.shadowRadius * scaleRatio,
                layer.shadowOffsetX * scaleRatio,
                layer.shadowOffsetY * scaleRatio,
                layer.shadowColor.toInt()
            )
        }
        if (layer.useGradient) {
            centeredPaint.shader = LinearGradient(
                -textWidth / 2f, 0f, textWidth / 2f, 0f,
                layer.color.toInt(),
                layer.gradientEndColor.toInt(),
                Shader.TileMode.CLAMP
            )
        } else {
            centeredPaint.color = layer.color.toInt()
        }
        canvas.drawTextOnPath(text, path, 0f, 0f, centeredPaint)
        canvas.restore()
    }

    private fun drawShapeLayer(canvas: Canvas, layer: ShapeLayer, minDim: Int) {
        val baseHalf = (layer.baseSizeRatio * minDim) / 2f
        val stretch = layer.aspectStretch.coerceIn(0.35f, 2.5f)
        val halfW = baseHalf * stretch
        val halfH = baseHalf
        val scaleRatio = minDim / 400f

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            alpha = (layer.opacity * 255).toInt().coerceIn(0, 255)
            if (layer.useGradient) {
                shader = LinearGradient(
                    -halfW, -halfH, halfW, halfH,
                    layer.fillColor.toInt(),
                    layer.gradientEndColor.toInt(),
                    Shader.TileMode.CLAMP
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
        val strokePaint = if (layer.strokeWidth > 0f) {
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = layer.strokeWidth * scaleRatio
                color = layer.strokeColor.toInt()
                strokeJoin = Paint.Join.ROUND
                alpha = (layer.opacity * 255).toInt().coerceIn(0, 255)
            }
        } else null

        val path = buildShapePath(layer.kind, halfW, halfH, layer.cornerRadius * scaleRatio)
        canvas.drawPath(path, fillPaint)
        strokePaint?.let { canvas.drawPath(path, it) }
    }

    private fun drawStickerLayer(canvas: Canvas, layer: StickerLayer, canvasWidth: Int) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = (layer.sizeSp / 400f) * canvasWidth
            textAlign = Paint.Align.CENTER
            alpha = (layer.opacity * 255).toInt().coerceIn(0, 255)
        }
        val yOffset = -(paint.ascent() + paint.descent()) / 2f
        canvas.drawText(layer.emoji, 0f, yOffset, paint)
    }

    private fun drawImageLayer(canvas: Canvas, layer: ImageLayer, minDim: Int) {
        val bmp = loadBitmap(layer.uri) ?: return
        val maxSide = layer.baseSizeRatio * minDim
        val aspect = bmp.width.toFloat() / bmp.height.coerceAtLeast(1)
        val (w, h) = if (aspect >= 1f) maxSide to (maxSide / aspect) else (maxSide * aspect) to maxSide
        val halfW = w / 2f
        val halfH = h / 2f
        val scaleRatio = minDim / 400f

        val clipPath = buildImageMaskPath(layer.cropShape, halfW, halfH, layer.cornerRadius * scaleRatio)

        if (layer.shadowRadius > 0f) {
            val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = layer.shadowColor.toInt()
                setShadowLayer(
                    layer.shadowRadius * scaleRatio,
                    0f,
                    layer.shadowRadius * 0.35f * scaleRatio,
                    layer.shadowColor.toInt()
                )
            }
            if (clipPath != null) {
                canvas.drawPath(clipPath, shadowPaint)
            } else {
                canvas.drawRect(-halfW, -halfH, halfW, halfH, shadowPaint)
            }
        }

        canvas.save()
        clipPath?.let { canvas.clipPath(it) }
        val paint = Paint(Paint.FILTER_BITMAP_FLAG).apply {
            alpha = (layer.opacity * 255).toInt().coerceIn(0, 255)
        }
        canvas.drawBitmap(bmp, null, RectF(-halfW, -halfH, halfW, halfH), paint)
        canvas.restore()

        if (layer.borderWidth > 0f) {
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = layer.borderWidth * scaleRatio
                color = layer.borderColor.toInt()
                alpha = (layer.opacity * 255).toInt().coerceIn(0, 255)
            }
            if (clipPath != null) {
                canvas.drawPath(clipPath, borderPaint)
            } else {
                canvas.drawRect(-halfW, -halfH, halfW, halfH, borderPaint)
            }
        }
        bmp.recycle()
    }

    private fun drawPathLayer(canvas: Canvas, layer: DrawPathLayer, w: Int, h: Int) {
        if (layer.points.size < 2) return
        val path = Path()
        layer.points.forEachIndexed { idx, pt ->
            val px = (pt.x - layer.x) * w
            val py = (pt.y - layer.y) * h
            if (idx == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        val strokePx = layer.strokeWidth * (w / 400f)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            color = layer.strokeColor.toInt()
            strokeWidth = strokePx
            alpha = (layer.opacity * if (layer.brushStyle == BrushStyle.HIGHLIGHTER) 115f else 255f)
                .toInt()
                .coerceIn(0, 255)
            when (layer.brushStyle) {
                BrushStyle.SOLID -> Unit
                BrushStyle.NEON -> {
                    maskFilter = BlurMaskFilter(strokePx * 0.9f, BlurMaskFilter.Blur.SOLID)
                }
                BrushStyle.DASHED -> {
                    pathEffect = DashPathEffect(floatArrayOf(strokePx * 2.2f, strokePx * 1.6f), 0f)
                }
                BrushStyle.HIGHLIGHTER -> {
                    strokeCap = Paint.Cap.SQUARE
                    strokeWidth = strokePx * 1.8f
                }
            }
        }
        canvas.drawPath(path, paint)
    }

    private fun drawEffectsOverlay(canvas: Canvas, doc: EditorDocument, w: Int, h: Int) {
        val fx = doc.effects
        if (fx.vignette > 0f) {
            val radius = (min(w, h) * 0.78f).coerceAtLeast(10f)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    w / 2f, h / 2f, radius,
                    intArrayOf(0x00000000, ((fx.vignette * 215).toInt() shl 24)),
                    floatArrayOf(0.45f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
        }
        if (fx.stripes > 0f) {
            val paint = Paint().apply {
                color = ((fx.stripes * 165).toInt() shl 24) or 0xFFFFFF
                strokeWidth = 2f
            }
            var y = 0f
            val step = (h / 45f).coerceAtLeast(6f)
            while (y < h) {
                canvas.drawLine(0f, y, w.toFloat(), y, paint)
                y += step
            }
        }
        if (fx.noise > 0f) {
            val rnd = Random(42)
            val paint = Paint()
            val count = (w * h * 0.004f).toInt().coerceIn(500, 7000)
            val alpha = (fx.noise * 185).toInt().coerceIn(0, 255)
            repeat(count) {
                val x = rnd.nextFloat() * w
                val y = rnd.nextFloat() * h
                paint.color = (alpha shl 24) or if (rnd.nextBoolean()) 0xFFFFFF else 0x000000
                canvas.drawRect(x, y, x + 2f, y + 2f, paint)
            }
        }
    }

    private fun loadBitmap(uriStr: String): Bitmap? = runCatching {
        context.contentResolver.openInputStream(Uri.parse(uriStr))?.use { stream ->
            BitmapFactory.decodeStream(stream)
        }
    }.getOrNull()

    companion object {
        fun resolveTypeface(style: FontStyleOption): Typeface = when (style) {
            FontStyleOption.SANS -> Typeface.SANS_SERIF
            FontStyleOption.BOLD -> Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            FontStyleOption.BLACK -> Typeface.create("sans-serif-black", Typeface.BOLD)
            FontStyleOption.SERIF -> Typeface.SERIF
            FontStyleOption.SERIF_BOLD -> Typeface.create(Typeface.SERIF, Typeface.BOLD)
            FontStyleOption.MONO -> Typeface.MONOSPACE
            FontStyleOption.CONDENSED -> Typeface.create("sans-serif-condensed", Typeface.BOLD)
            FontStyleOption.ITALIC -> Typeface.create(Typeface.SERIF, Typeface.ITALIC)
            FontStyleOption.THIN -> Typeface.create("sans-serif-light", Typeface.NORMAL)
            FontStyleOption.CURSIVE -> Typeface.create("cursive", Typeface.BOLD)
        }

        fun buildColorMatrix(
            brightness: Float,
            contrast: Float,
            saturation: Float,
            hueDegrees: Float
        ): ColorMatrix {
            val matrix = ColorMatrix()
            matrix.setSaturation(saturation)

            if (hueDegrees != 0f) {
                val rad = Math.toRadians(hueDegrees.toDouble())
                val cosVal = cos(rad).toFloat()
                val sinVal = sin(rad).toFloat()
                val lumR = 0.213f
                val lumG = 0.715f
                val lumB = 0.072f
                matrix.postConcat(
                    ColorMatrix(
                        floatArrayOf(
                            lumR + cosVal * (1 - lumR) + sinVal * (-lumR),
                            lumG + cosVal * (-lumG) + sinVal * (-lumG),
                            lumB + cosVal * (-lumB) + sinVal * (1 - lumB),
                            0f, 0f,
                            lumR + cosVal * (-lumR) + sinVal * 0.143f,
                            lumG + cosVal * (1 - lumG) + sinVal * 0.140f,
                            lumB + cosVal * (-lumB) + sinVal * (-0.283f),
                            0f, 0f,
                            lumR + cosVal * (-lumR) + sinVal * (-(1 - lumR)),
                            lumG + cosVal * (-lumG) + sinVal * lumG,
                            lumB + cosVal * (1 - lumB) + sinVal * lumB,
                            0f, 0f,
                            0f, 0f, 0f, 1f, 0f
                        )
                    )
                )
            }

            val c = contrast
            val b = brightness * 255f
            val translate = (-0.5f * c + 0.5f) * 255f + b
            matrix.postConcat(
                ColorMatrix(
                    floatArrayOf(
                        c, 0f, 0f, 0f, translate,
                        0f, c, 0f, 0f, translate,
                        0f, 0f, c, 0f, translate,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
            return matrix
        }

        fun buildShapePath(kind: ShapeKind, halfW: Float, halfH: Float, corner: Float): Path {
            val path = Path()
            val minHalf = min(halfW, halfH)
            when (kind) {
                ShapeKind.RECTANGLE -> path.addRect(-halfW, -halfH, halfW, halfH, Path.Direction.CW)
                ShapeKind.ROUNDED_RECT -> path.addRoundRect(
                    RectF(-halfW, -halfH, halfW, halfH),
                    corner, corner, Path.Direction.CW
                )
                ShapeKind.CIRCLE -> path.addOval(RectF(-halfW, -halfH, halfW, halfH), Path.Direction.CW)
                ShapeKind.TRIANGLE -> {
                    path.moveTo(0f, -halfH)
                    path.lineTo(halfW, halfH)
                    path.lineTo(-halfW, halfH)
                    path.close()
                }
                ShapeKind.STAR -> {
                    val innerW = halfW * 0.44f
                    val innerH = halfH * 0.44f
                    for (i in 0 until 10) {
                        val rx = if (i % 2 == 0) halfW else innerW
                        val ry = if (i % 2 == 0) halfH else innerH
                        val angle = Math.toRadians((i * 36 - 90).toDouble())
                        val px = (cos(angle) * rx).toFloat()
                        val py = (sin(angle) * ry).toFloat()
                        if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                    }
                    path.close()
                }
                ShapeKind.HEART -> {
                    path.moveTo(0f, halfH * 0.85f)
                    path.cubicTo(-halfW * 1.2f, halfH * 0.1f, -halfW * 0.9f, -halfH * 0.85f, 0f, -halfH * 0.3f)
                    path.cubicTo(halfW * 0.9f, -halfH * 0.85f, halfW * 1.2f, halfH * 0.1f, 0f, halfH * 0.85f)
                    path.close()
                }
                ShapeKind.ARROW -> {
                    path.moveTo(-halfW, -halfH * 0.3f)
                    path.lineTo(halfW * 0.25f, -halfH * 0.3f)
                    path.lineTo(halfW * 0.25f, -halfH * 0.75f)
                    path.lineTo(halfW, 0f)
                    path.lineTo(halfW * 0.25f, halfH * 0.75f)
                    path.lineTo(halfW * 0.25f, halfH * 0.3f)
                    path.lineTo(-halfW, halfH * 0.3f)
                    path.close()
                }
                ShapeKind.PENTAGON -> addRegularPolygon(path, 5, halfW, halfH, -90.0)
                ShapeKind.HEXAGON -> addRegularPolygon(path, 6, halfW, halfH, -30.0)
                ShapeKind.DIAMOND -> {
                    path.moveTo(0f, -halfH)
                    path.lineTo(halfW, 0f)
                    path.lineTo(0f, halfH)
                    path.lineTo(-halfW, 0f)
                    path.close()
                }
                ShapeKind.SPEECH_BUBBLE -> {
                    val bodyBottom = halfH * 0.55f
                    val r = minHalf * 0.35f
                    path.addRoundRect(RectF(-halfW, -halfH, halfW, bodyBottom), r, r, Path.Direction.CW)
                    path.moveTo(-halfW * 0.35f, bodyBottom - 2f)
                    path.lineTo(-halfW * 0.58f, halfH)
                    path.lineTo(halfW * 0.02f, bodyBottom - 2f)
                    path.close()
                }
                ShapeKind.BADGE -> {
                    val points = 24
                    for (i in 0 until points) {
                        val factor = if (i % 2 == 0) 1f else 0.84f
                        val angle = Math.toRadians((i * (360.0 / points) - 90.0))
                        val px = (cos(angle) * halfW * factor).toFloat()
                        val py = (sin(angle) * halfH * factor).toFloat()
                        if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                    }
                    path.close()
                }
            }
            return path
        }

        private fun addRegularPolygon(
            path: Path,
            sides: Int,
            halfW: Float,
            halfH: Float,
            startDeg: Double
        ) {
            for (i in 0 until sides) {
                val angle = Math.toRadians(startDeg + i * (360.0 / sides))
                val px = (cos(angle) * halfW).toFloat()
                val py = (sin(angle) * halfH).toFloat()
                if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
            }
            path.close()
        }

        fun buildImageMaskPath(
            cropShape: ImageCropShape,
            halfW: Float,
            halfH: Float,
            corner: Float
        ): Path? = when (cropShape) {
            ImageCropShape.NONE -> null
            ImageCropShape.ROUNDED -> buildShapePath(ShapeKind.ROUNDED_RECT, halfW, halfH, corner)
            ImageCropShape.CIRCLE -> {
                val r = min(halfW, halfH)
                Path().apply { addCircle(0f, 0f, r, Path.Direction.CW) }
            }
            ImageCropShape.STAR -> {
                val r = min(halfW, halfH)
                buildShapePath(ShapeKind.STAR, r, r, 0f)
            }
            ImageCropShape.HEART -> {
                val r = min(halfW, halfH)
                buildShapePath(ShapeKind.HEART, r, r, 0f)
            }
        }
    }
}
