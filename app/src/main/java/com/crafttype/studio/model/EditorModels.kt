package com.crafttype.studio.model

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
enum class EditorTab {
    PRESETS,
    TEXT,
    ELEMENTS,
    BACKGROUND,
    EFFECTS
}

@Serializable
enum class ShapeKind {
    RECTANGLE,
    ROUNDED_RECT,
    CIRCLE,
    TRIANGLE,
    STAR,
    HEART,
    ARROW
}

@Serializable
enum class FontStyleOption(val label: String) {
    SANS("Sans"),
    BOLD("Bold"),
    SERIF("Serif"),
    MONO("Mono"),
    CONDENSED("Condensed"),
    ITALIC("Italic")
}

@Serializable
enum class TextAlignOption(val label: String) {
    LEFT("Left"),
    CENTER("Center"),
    RIGHT("Right")
}

@Serializable
enum class BackgroundType {
    SOLID,
    GRADIENT,
    TRANSPARENT,
    IMAGE
}

@Serializable
data class BackgroundSpec(
    val type: BackgroundType = BackgroundType.GRADIENT,
    val primaryColor: Long = 0xFF1A1F36,
    val secondaryColor: Long = 0xFF2E3B6E,
    val gradientAngle: Float = 135f,
    val imageUri: String? = null
)

@Serializable
data class CanvasConfig(
    val width: Int = 1080,
    val height: Int = 1080,
    val ratioLabel: String = "1:1 Square",
    val background: BackgroundSpec = BackgroundSpec()
)

@Serializable
data class EffectsConfig(
    val brightness: Float = 0f,     // -1f..1f
    val contrast: Float = 1f,       // 0.5f..1.8f
    val saturation: Float = 1f,     // 0f..2f
    val vignette: Float = 0f,       // 0f..1f
    val noise: Float = 0f,          // 0f..0.4f
    val stripes: Float = 0f         // 0f..0.4f
)

@Serializable
data class DrawPoint(
    val x: Float,
    val y: Float
)

@Serializable
sealed interface CanvasLayer {
    val id: String
    val name: String
    val x: Float // Normalized 0f..1f relative to canvas width
    val y: Float // Normalized 0f..1f relative to canvas height
    val scale: Float
    val rotation: Float
    val opacity: Float
    val visible: Boolean
    val locked: Boolean

    fun copyTransform(
        x: Float = this.x,
        y: Float = this.y,
        scale: Float = this.scale,
        rotation: Float = this.rotation,
        opacity: Float = this.opacity,
        visible: Boolean = this.visible,
        locked: Boolean = this.locked
    ): CanvasLayer
}

@Serializable
data class TextLayer(
    override val id: String = UUID.randomUUID().toString(),
    override val name: String = "Text",
    override val x: Float = 0.5f,
    override val y: Float = 0.5f,
    override val scale: Float = 1f,
    override val rotation: Float = 0f,
    override val opacity: Float = 1f,
    override val visible: Boolean = true,
    override val locked: Boolean = false,
    val text: String = "New Text",
    val fontSizeSp: Float = 44f,
    val color: Long = 0xFFFFFFFF,
    val useGradient: Boolean = false,
    val gradientEndColor: Long = 0xFF00E5FF,
    val fontStyle: FontStyleOption = FontStyleOption.BOLD,
    val align: TextAlignOption = TextAlignOption.CENTER,
    val strokeWidth: Float = 0f,
    val strokeColor: Long = 0xFF000000,
    val shadowRadius: Float = 8f,
    val shadowColor: Long = 0x99000000,
    val letterSpacing: Float = 0f,
    val curveDegrees: Float = 0f,
    val backgroundPillColor: Long? = null
) : CanvasLayer {
    override fun copyTransform(
        x: Float,
        y: Float,
        scale: Float,
        rotation: Float,
        opacity: Float,
        visible: Boolean,
        locked: Boolean
    ): CanvasLayer = copy(
        x = x,
        y = y,
        scale = scale,
        rotation = rotation,
        opacity = opacity,
        visible = visible,
        locked = locked
    )
}

@Serializable
data class ShapeLayer(
    override val id: String = UUID.randomUUID().toString(),
    override val name: String = "Shape",
    override val x: Float = 0.5f,
    override val y: Float = 0.5f,
    override val scale: Float = 1f,
    override val rotation: Float = 0f,
    override val opacity: Float = 1f,
    override val visible: Boolean = true,
    override val locked: Boolean = false,
    val kind: ShapeKind = ShapeKind.ROUNDED_RECT,
    val fillColor: Long = 0xFF3D5AFE,
    val strokeWidth: Float = 4f,
    val strokeColor: Long = 0xFFFFFFFF,
    val cornerRadius: Float = 24f,
    val baseSizeRatio: Float = 0.28f
) : CanvasLayer {
    override fun copyTransform(
        x: Float,
        y: Float,
        scale: Float,
        rotation: Float,
        opacity: Float,
        visible: Boolean,
        locked: Boolean
    ): CanvasLayer = copy(
        x = x,
        y = y,
        scale = scale,
        rotation = rotation,
        opacity = opacity,
        visible = visible,
        locked = locked
    )
}

@Serializable
data class StickerLayer(
    override val id: String = UUID.randomUUID().toString(),
    override val name: String = "Sticker",
    override val x: Float = 0.5f,
    override val y: Float = 0.5f,
    override val scale: Float = 1f,
    override val rotation: Float = 0f,
    override val opacity: Float = 1f,
    override val visible: Boolean = true,
    override val locked: Boolean = false,
    val emoji: String = "✨",
    val sizeSp: Float = 72f
) : CanvasLayer {
    override fun copyTransform(
        x: Float,
        y: Float,
        scale: Float,
        rotation: Float,
        opacity: Float,
        visible: Boolean,
        locked: Boolean
    ): CanvasLayer = copy(
        x = x,
        y = y,
        scale = scale,
        rotation = rotation,
        opacity = opacity,
        visible = visible,
        locked = locked
    )
}

@Serializable
data class ImageLayer(
    override val id: String = UUID.randomUUID().toString(),
    override val name: String = "Image",
    override val x: Float = 0.5f,
    override val y: Float = 0.5f,
    override val scale: Float = 1f,
    override val rotation: Float = 0f,
    override val opacity: Float = 1f,
    override val visible: Boolean = true,
    override val locked: Boolean = false,
    val uri: String,
    val baseSizeRatio: Float = 0.45f
) : CanvasLayer {
    override fun copyTransform(
        x: Float,
        y: Float,
        scale: Float,
        rotation: Float,
        opacity: Float,
        visible: Boolean,
        locked: Boolean
    ): CanvasLayer = copy(
        x = x,
        y = y,
        scale = scale,
        rotation = rotation,
        opacity = opacity,
        visible = visible,
        locked = locked
    )
}

@Serializable
data class DrawPathLayer(
    override val id: String = UUID.randomUUID().toString(),
    override val name: String = "Brush Stroke",
    override val x: Float = 0.5f,
    override val y: Float = 0.5f,
    override val scale: Float = 1f,
    override val rotation: Float = 0f,
    override val opacity: Float = 1f,
    override val visible: Boolean = true,
    override val locked: Boolean = false,
    val points: List<DrawPoint>,
    val strokeColor: Long = 0xFFFFD54F,
    val strokeWidth: Float = 10f
) : CanvasLayer {
    override fun copyTransform(
        x: Float,
        y: Float,
        scale: Float,
        rotation: Float,
        opacity: Float,
        visible: Boolean,
        locked: Boolean
    ): CanvasLayer = copy(
        x = x,
        y = y,
        scale = scale,
        rotation = rotation,
        opacity = opacity,
        visible = visible,
        locked = locked
    )
}

@Serializable
data class EditorDocument(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "Untitled Design",
    val canvas: CanvasConfig = CanvasConfig(),
    val effects: EffectsConfig = EffectsConfig(),
    val layers: List<CanvasLayer> = listOf(
        TextLayer(
            name = "Headline",
            text = "CRAFTTYPE STUDIO",
            y = 0.46f,
            fontSizeSp = 54f,
            color = 0xFFFFFFFF,
            useGradient = true,
            gradientEndColor = 0xFF40C4FF,
            shadowRadius = 12f
        ),
        TextLayer(
            name = "Subtitle",
            text = "Tap to edit text & styles",
            y = 0.58f,
            fontSizeSp = 22f,
            fontStyle = FontStyleOption.SANS,
            color = 0xFFCFD8DC,
            shadowRadius = 4f
        )
    )
)

data class PresetTemplate(
    val id: String,
    val title: String,
    val previewPrimary: Long,
    val previewSecondary: Long,
    val documentBuilder: () -> EditorDocument
)

data class QuoteItem(
    val category: String,
    val text: String
)

data class AspectRatioPreset(
    val label: String,
    val width: Int,
    val height: Int
)
