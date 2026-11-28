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
enum class ShapeKind(val label: String) {
    RECTANGLE("Rect"),
    ROUNDED_RECT("Rounded"),
    CIRCLE("Circle"),
    TRIANGLE("Triangle"),
    STAR("Star"),
    HEART("Heart"),
    ARROW("Arrow"),
    PENTAGON("Pentagon"),
    HEXAGON("Hexagon"),
    DIAMOND("Diamond"),
    SPEECH_BUBBLE("Bubble"),
    BADGE("Badge")
}

@Serializable
enum class ImageCropShape(val label: String) {
    NONE("Original"),
    ROUNDED("Rounded"),
    CIRCLE("Circle"),
    STAR("Star"),
    HEART("Heart")
}

@Serializable
enum class BrushStyle(val label: String) {
    SOLID("Pen"),
    NEON("Neon"),
    DASHED("Dashed"),
    HIGHLIGHTER("Marker")
}

@Serializable
enum class FontStyleOption(val label: String) {
    SANS("Sans"),
    BOLD("Bold"),
    BLACK("Heavy"),
    SERIF("Serif"),
    SERIF_BOLD("Serif Bold"),
    MONO("Mono"),
    CONDENSED("Condensed"),
    ITALIC("Italic"),
    THIN("Thin"),
    CURSIVE("Script")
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
    RADIAL_GRADIENT,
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
    val brightness: Float = 0f,     // -0.5f..0.5f
    val contrast: Float = 1f,       // 0.5f..1.8f
    val saturation: Float = 1f,     // 0f..2f
    val hue: Float = 0f,            // -180f..180f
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
    val flipH: Boolean
    val flipV: Boolean

    fun copyTransform(
        x: Float = this.x,
        y: Float = this.y,
        scale: Float = this.scale,
        rotation: Float = this.rotation,
        opacity: Float = this.opacity,
        visible: Boolean = this.visible,
        locked: Boolean = this.locked,
        flipH: Boolean = this.flipH,
        flipV: Boolean = this.flipV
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
    override val flipH: Boolean = false,
    override val flipV: Boolean = false,
    val text: String = "New Text",
    val fontSizeSp: Float = 44f,
    val color: Long = 0xFFFFFFFF,
    val useGradient: Boolean = false,
    val gradientEndColor: Long = 0xFF00E5FF,
    val gradientAngle: Float = 0f,
    val fontStyle: FontStyleOption = FontStyleOption.BOLD,
    val align: TextAlignOption = TextAlignOption.CENTER,
    val isUnderline: Boolean = false,
    val isStrikethrough: Boolean = false,
    val isAllCaps: Boolean = false,
    val strokeWidth: Float = 0f,
    val strokeColor: Long = 0xFF000000,
    val shadowRadius: Float = 8f,
    val shadowColor: Long = 0x99000000,
    val shadowOffsetX: Float = 0f,
    val shadowOffsetY: Float = 4f,
    val letterSpacing: Float = 0f,
    val lineSpacingMultiplier: Float = 1.15f,
    val curveDegrees: Float = 0f,
    val depth3d: Int = 0,
    val depth3dColor: Long = 0xFF0D1B2A,
    val rotateX: Float = 0f,
    val rotateY: Float = 0f,
    val reflectionEnabled: Boolean = false,
    val reflectionOffset: Float = 6f,
    val reflectionOpacity: Float = 0.35f,
    val backgroundPillColor: Long? = null,
    val backgroundCornerRadius: Float = 14f,
    val backgroundPaddingH: Float = 14f,
    val backgroundPaddingV: Float = 6f
) : CanvasLayer {
    override fun copyTransform(
        x: Float,
        y: Float,
        scale: Float,
        rotation: Float,
        opacity: Float,
        visible: Boolean,
        locked: Boolean,
        flipH: Boolean,
        flipV: Boolean
    ): CanvasLayer = copy(
        x = x,
        y = y,
        scale = scale,
        rotation = rotation,
        opacity = opacity,
        visible = visible,
        locked = locked,
        flipH = flipH,
        flipV = flipV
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
    override val flipH: Boolean = false,
    override val flipV: Boolean = false,
    val kind: ShapeKind = ShapeKind.ROUNDED_RECT,
    val fillColor: Long = 0xFF3D5AFE,
    val useGradient: Boolean = false,
    val gradientEndColor: Long = 0xFF00E5FF,
    val strokeWidth: Float = 4f,
    val strokeColor: Long = 0xFFFFFFFF,
    val cornerRadius: Float = 24f,
    val baseSizeRatio: Float = 0.28f,
    val aspectStretch: Float = 1f, // 0.35f..2.5f (width / height)
    val shadowRadius: Float = 0f,
    val shadowColor: Long = 0x99000000
) : CanvasLayer {
    override fun copyTransform(
        x: Float,
        y: Float,
        scale: Float,
        rotation: Float,
        opacity: Float,
        visible: Boolean,
        locked: Boolean,
        flipH: Boolean,
        flipV: Boolean
    ): CanvasLayer = copy(
        x = x,
        y = y,
        scale = scale,
        rotation = rotation,
        opacity = opacity,
        visible = visible,
        locked = locked,
        flipH = flipH,
        flipV = flipV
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
    override val flipH: Boolean = false,
    override val flipV: Boolean = false,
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
        locked: Boolean,
        flipH: Boolean,
        flipV: Boolean
    ): CanvasLayer = copy(
        x = x,
        y = y,
        scale = scale,
        rotation = rotation,
        opacity = opacity,
        visible = visible,
        locked = locked,
        flipH = flipH,
        flipV = flipV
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
    override val flipH: Boolean = false,
    override val flipV: Boolean = false,
    val uri: String,
    val baseSizeRatio: Float = 0.45f,
    val cropShape: ImageCropShape = ImageCropShape.NONE,
    val cornerRadius: Float = 24f,
    val borderWidth: Float = 0f,
    val borderColor: Long = 0xFFFFFFFF,
    val shadowRadius: Float = 0f,
    val shadowColor: Long = 0x99000000
) : CanvasLayer {
    override fun copyTransform(
        x: Float,
        y: Float,
        scale: Float,
        rotation: Float,
        opacity: Float,
        visible: Boolean,
        locked: Boolean,
        flipH: Boolean,
        flipV: Boolean
    ): CanvasLayer = copy(
        x = x,
        y = y,
        scale = scale,
        rotation = rotation,
        opacity = opacity,
        visible = visible,
        locked = locked,
        flipH = flipH,
        flipV = flipV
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
    override val flipH: Boolean = false,
    override val flipV: Boolean = false,
    val points: List<DrawPoint>,
    val strokeColor: Long = 0xFFFFD54F,
    val strokeWidth: Float = 10f,
    val brushStyle: BrushStyle = BrushStyle.SOLID
) : CanvasLayer {
    override fun copyTransform(
        x: Float,
        y: Float,
        scale: Float,
        rotation: Float,
        opacity: Float,
        visible: Boolean,
        locked: Boolean,
        flipH: Boolean,
        flipV: Boolean
    ): CanvasLayer = copy(
        x = x,
        y = y,
        scale = scale,
        rotation = rotation,
        opacity = opacity,
        visible = visible,
        locked = locked,
        flipH = flipH,
        flipV = flipV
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
            y = 0.45f,
            fontSizeSp = 52f,
            fontStyle = FontStyleOption.BLACK,
            color = 0xFFFFFFFF,
            useGradient = true,
            gradientEndColor = 0xFF40C4FF,
            depth3d = 4,
            depth3dColor = 0xFF0A1628,
            shadowRadius = 12f
        ),
        TextLayer(
            name = "Subtitle",
            text = "Tap to edit • Pinch to zoom & rotate",
            y = 0.59f,
            fontSizeSp = 20f,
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
