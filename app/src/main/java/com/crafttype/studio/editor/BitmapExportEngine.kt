package com.crafttype.studio.editor

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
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
import com.crafttype.studio.model.BackgroundType
import com.crafttype.studio.model.DrawPathLayer
import com.crafttype.studio.model.EditorDocument
import com.crafttype.studio.model.FontStyleOption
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
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

enum class ExportFormat(val mimeType: String, val extension: String) {
    PNG("image/png", "png"),
    JPEG("image/jpeg", "jpg")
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

            val compressFormat = if (format == ExportFormat.PNG) {
                Bitmap.CompressFormat.PNG
            } else {
                Bitmap.CompressFormat.JPEG
            }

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
                    bitmap.compress(compressFormat, quality, stream)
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
                    bitmap.compress(compressFormat, quality, stream)
                }
                bitmap.recycle()
                file.absolutePath
            }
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
            canvas.scale(layer.scale, layer.scale)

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
            effects.brightness != 0f || effects.contrast != 1f || effects.saturation != 1f
        if (!hasColorFilter) return rawBitmap

        val filtered = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val filteredCanvas = Canvas(filtered)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val matrix = ColorMatrix().apply {
            setSaturation(effects.saturation)
            val c = effects.contrast
            val b = effects.brightness * 255f
            val translate = (-0.5f * c + 0.5f) * 255f + b
            postConcat(
                ColorMatrix(
                    floatArrayOf(
                        c, 0f, 0f, 0f, translate,
                        0f, c, 0f, 0f, translate,
                        0f, 0f, c, 0f, translate,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
        }
        paint.colorFilter = ColorMatrixColorFilter(matrix)
        filteredCanvas.drawBitmap(rawBitmap, 0f, 0f, paint)
        rawBitmap.recycle()
        return filtered
    }

    private fun drawBackground(canvas: Canvas, doc: EditorDocument, w: Int, h: Int) {
        val bg = doc.canvas.background
        when (bg.type) {
            BackgroundType.TRANSPARENT -> Unit
            BackgroundType.SOLID -> {
                canvas.drawColor(bg.primaryColor.toInt())
            }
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
            BackgroundType.IMAGE -> {
                val bmp = bg.imageUri?.let { loadBitmap(it) }
                if (bmp != null) {
                    val dst = RectF(0f, 0f, w.toFloat(), h.toFloat())
                    canvas.drawBitmap(bmp, null, dst, Paint(Paint.FILTER_BITMAP_FLAG))
                    bmp.recycle()
                } else {
                    canvas.drawColor(bg.primaryColor.toInt())
                }
            }
        }
    }

    private fun drawTextLayer(canvas: Canvas, layer: TextLayer, canvasWidth: Int) {
        val textSizePx = (layer.fontSizeSp / 400f) * canvasWidth
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = textSizePx
            typeface = when (layer.fontStyle) {
                FontStyleOption.SANS -> Typeface.SANS_SERIF
                FontStyleOption.BOLD -> Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                FontStyleOption.SERIF -> Typeface.SERIF
                FontStyleOption.MONO -> Typeface.MONOSPACE
                FontStyleOption.CONDENSED -> Typeface.create("sans-serif-condensed", Typeface.BOLD)
                FontStyleOption.ITALIC -> Typeface.create(Typeface.SERIF, Typeface.ITALIC)
            }
            textAlign = when (layer.align) {
                TextAlignOption.LEFT -> Paint.Align.LEFT
                TextAlignOption.CENTER -> Paint.Align.CENTER
                TextAlignOption.RIGHT -> Paint.Align.RIGHT
            }
            letterSpacing = layer.letterSpacing
            alpha = (layer.opacity * 255).toInt().coerceIn(0, 255)
        }

        val lines = layer.text.split("\n")
        val lineHeight = paint.fontSpacing
        val totalHeight = lineHeight * lines.size
        var startY = -totalHeight / 2f - paint.ascent()

        layer.backgroundPillColor?.let { pillColor ->
            val maxW = lines.maxOfOrNull { paint.measureText(it) } ?: 0f
            val padH = textSizePx * 0.45f
            val padV = textSizePx * 0.28f
            val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = pillColor.toInt()
                alpha = (layer.opacity * 255).toInt().coerceIn(0, 255)
            }
            canvas.drawRoundRect(
                -maxW / 2f - padH,
                -totalHeight / 2f - padV,
                maxW / 2f + padH,
                totalHeight / 2f + padV,
                padV,
                padV,
                pillPaint
            )
        }

        if (layer.shadowRadius > 0f) {
            paint.setShadowLayer(
                layer.shadowRadius * (canvasWidth / 400f),
                0f,
                layer.shadowRadius * 0.35f,
                layer.shadowColor.toInt()
            )
        }

        for (line in lines) {
            if (layer.strokeWidth > 0f) {
                val strokePaint = Paint(paint).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = layer.strokeWidth * (canvasWidth / 400f)
                    color = layer.strokeColor.toInt()
                    strokeJoin = Paint.Join.ROUND
                    clearShadowLayer()
                }
                canvas.drawText(line, 0f, startY, strokePaint)
            }

            if (layer.useGradient) {
                val halfW = (paint.measureText(line) / 2f).coerceAtLeast(10f)
                paint.shader = LinearGradient(
                    -halfW, startY - textSizePx,
                    halfW, startY,
                    layer.color.toInt(),
                    layer.gradientEndColor.toInt(),
                    Shader.TileMode.CLAMP
                )
            } else {
                paint.shader = null
                paint.color = layer.color.toInt()
            }
            canvas.drawText(line, 0f, startY, paint)
            startY += lineHeight
        }
    }

    private fun drawShapeLayer(canvas: Canvas, layer: ShapeLayer, minDim: Int) {
        val half = (layer.baseSizeRatio * minDim) / 2f
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = layer.fillColor.toInt()
            alpha = (layer.opacity * 255).toInt().coerceIn(0, 255)
        }
        val strokePaint = if (layer.strokeWidth > 0f) {
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = layer.strokeWidth * (minDim / 400f)
                color = layer.strokeColor.toInt()
                alpha = (layer.opacity * 255).toInt().coerceIn(0, 255)
            }
        } else null

        val path = buildShapePath(layer.kind, half, layer.cornerRadius * (minDim / 400f))
        canvas.drawPath(path, fillPaint)
        strokePaint?.let { canvas.drawPath(path, it) }
    }

    private fun buildShapePath(kind: ShapeKind, half: Float, corner: Float): Path {
        val path = Path()
        when (kind) {
            ShapeKind.RECTANGLE -> path.addRect(-half, -half, half, half, Path.Direction.CW)
            ShapeKind.ROUNDED_RECT -> path.addRoundRect(
                RectF(-half, -half, half, half),
                corner,
                corner,
                Path.Direction.CW
            )
            ShapeKind.CIRCLE -> path.addCircle(0f, 0f, half, Path.Direction.CW)
            ShapeKind.TRIANGLE -> {
                path.moveTo(0f, -half)
                path.lineTo(half, half)
                path.lineTo(-half, half)
                path.close()
            }
            ShapeKind.STAR -> {
                val inner = half * 0.44f
                for (i in 0 until 10) {
                    val r = if (i % 2 == 0) half else inner
                    val angle = Math.toRadians((i * 36 - 90).toDouble())
                    val px = (cos(angle) * r).toFloat()
                    val py = (sin(angle) * r).toFloat()
                    if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                }
                path.close()
            }
            ShapeKind.HEART -> {
                path.moveTo(0f, half * 0.85f)
                path.cubicTo(-half * 1.2f, half * 0.1f, -half * 0.9f, -half * 0.85f, 0f, -half * 0.3f)
                path.cubicTo(half * 0.9f, -half * 0.85f, half * 1.2f, half * 0.1f, 0f, half * 0.85f)
                path.close()
            }
            ShapeKind.ARROW -> {
                path.moveTo(-half, -half * 0.3f)
                path.lineTo(half * 0.25f, -half * 0.3f)
                path.lineTo(half * 0.25f, -half * 0.75f)
                path.lineTo(half, 0f)
                path.lineTo(half * 0.25f, half * 0.75f)
                path.lineTo(half * 0.25f, half * 0.3f)
                path.lineTo(-half, half * 0.3f)
                path.close()
            }
        }
        return path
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
        val paint = Paint(Paint.FILTER_BITMAP_FLAG).apply {
            alpha = (layer.opacity * 255).toInt().coerceIn(0, 255)
        }
        canvas.drawBitmap(bmp, null, RectF(-w / 2f, -h / 2f, w / 2f, h / 2f), paint)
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
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            color = layer.strokeColor.toInt()
            strokeWidth = layer.strokeWidth * (w / 400f)
            alpha = (layer.opacity * 255).toInt().coerceIn(0, 255)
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
                    intArrayOf(0x00000000, ((fx.vignette * 210).toInt() shl 24)),
                    floatArrayOf(0.45f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
        }
        if (fx.stripes > 0f) {
            val paint = Paint().apply {
                color = ((fx.stripes * 160).toInt() shl 24) or 0xFFFFFF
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
            val count = (w * h * 0.004f).toInt().coerceIn(400, 6000)
            val alpha = (fx.noise * 180).toInt().coerceIn(0, 255)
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
}
