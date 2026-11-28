package com.crafttype.studio.data.repository

import com.crafttype.studio.data.local.ProjectDao
import com.crafttype.studio.data.local.ProjectEntity
import com.crafttype.studio.model.AspectRatioPreset
import com.crafttype.studio.model.BackgroundSpec
import com.crafttype.studio.model.BackgroundType
import com.crafttype.studio.model.CanvasConfig
import com.crafttype.studio.model.EditorDocument
import com.crafttype.studio.model.EffectsConfig
import com.crafttype.studio.model.FontStyleOption
import com.crafttype.studio.model.PresetTemplate
import com.crafttype.studio.model.QuoteItem
import com.crafttype.studio.model.ShapeKind
import com.crafttype.studio.model.ShapeLayer
import com.crafttype.studio.model.StickerLayer
import com.crafttype.studio.model.TextLayer
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProjectRepository @Inject constructor(
    private val projectDao: ProjectDao,
    private val json: Json
) {
    fun observeSavedProjects(): Flow<List<ProjectEntity>> = projectDao.observeAll()

    suspend fun saveProject(document: EditorDocument) {
        val entity = ProjectEntity(
            id = document.id,
            title = document.title.ifBlank { "Untitled Design" },
            documentJson = json.encodeToString(document),
            updatedAtMillis = System.currentTimeMillis()
        )
        projectDao.upsert(entity)
    }

    suspend fun loadProject(id: String): EditorDocument? {
        val entity = projectDao.getById(id) ?: return null
        return runCatching { json.decodeFromString<EditorDocument>(entity.documentJson) }.getOrNull()
    }

    suspend fun deleteProject(id: String) {
        projectDao.deleteById(id)
    }

    fun getAspectRatios(): List<AspectRatioPreset> = listOf(
        AspectRatioPreset("1:1 Square", 1080, 1080),
        AspectRatioPreset("16:9 YouTube", 1280, 720),
        AspectRatioPreset("YT Banner", 2560, 1440),
        AspectRatioPreset("9:16 Story", 1080, 1920),
        AspectRatioPreset("4:5 Portrait", 1080, 1350),
        AspectRatioPreset("3:2 Banner", 1500, 1000),
        AspectRatioPreset("FB Cover", 1640, 924),
        AspectRatioPreset("A4 Poster", 1240, 1754)
    )

    fun getPresets(): List<PresetTemplate> = listOf(
        PresetTemplate(
            id = "default",
            title = "Neon 3D",
            previewPrimary = 0xFF1A1F36,
            previewSecondary = 0xFF2E3B6E
        ) {
            EditorDocument(title = "Neon 3D Studio")
        },
        PresetTemplate(
            id = "yt_thumb",
            title = "YouTube Pro",
            previewPrimary = 0xFF0F2027,
            previewSecondary = 0xFF2C5364
        ) {
            EditorDocument(
                title = "YouTube Thumbnail",
                canvas = CanvasConfig(
                    width = 1280,
                    height = 720,
                    ratioLabel = "16:9 YouTube",
                    background = BackgroundSpec(
                        type = BackgroundType.RADIAL_GRADIENT,
                        primaryColor = 0xFF203A43,
                        secondaryColor = 0xFF0B1319
                    )
                ),
                effects = EffectsConfig(vignette = 0.4f),
                layers = listOf(
                    ShapeLayer(
                        name = "Tag Badge",
                        kind = ShapeKind.ROUNDED_RECT,
                        x = 0.5f,
                        y = 0.27f,
                        fillColor = 0xFFFF3D00,
                        strokeWidth = 0f,
                        baseSizeRatio = 0.22f,
                        aspectStretch = 2.1f,
                        cornerRadius = 18f
                    ),
                    TextLayer(
                        name = "Tag",
                        text = "NEW PRO GUIDE",
                        x = 0.5f,
                        y = 0.27f,
                        fontSizeSp = 24f,
                        fontStyle = FontStyleOption.BLACK,
                        color = 0xFFFFFFFF,
                        shadowRadius = 0f
                    ),
                    TextLayer(
                        name = "Main Title",
                        text = "DESIGN LIKE A PRO",
                        x = 0.5f,
                        y = 0.60f,
                        fontSizeSp = 54f,
                        fontStyle = FontStyleOption.BLACK,
                        color = 0xFFFFD54F,
                        useGradient = true,
                        gradientEndColor = 0xFFFF6D00,
                        strokeWidth = 5f,
                        strokeColor = 0xFF000000,
                        depth3d = 6,
                        depth3dColor = 0xFF1A0000,
                        shadowRadius = 14f
                    )
                )
            )
        },
        PresetTemplate(
            id = "gaming_3d",
            title = "Gaming Logo",
            previewPrimary = 0xFF12002B,
            previewSecondary = 0xFF6A00F4
        ) {
            EditorDocument(
                title = "Gaming Emblem",
                canvas = CanvasConfig(
                    width = 1080,
                    height = 1080,
                    ratioLabel = "1:1 Square",
                    background = BackgroundSpec(
                        type = BackgroundType.RADIAL_GRADIENT,
                        primaryColor = 0xFF3A0CA3,
                        secondaryColor = 0xFF090014
                    )
                ),
                layers = listOf(
                    ShapeLayer(
                        name = "Emblem",
                        kind = ShapeKind.HEXAGON,
                        x = 0.5f,
                        y = 0.46f,
                        fillColor = 0xFF1B003A,
                        useGradient = true,
                        gradientEndColor = 0xFF7209B7,
                        strokeWidth = 8f,
                        strokeColor = 0xFF00F5D4,
                        baseSizeRatio = 0.62f,
                        shadowRadius = 18f,
                        shadowColor = 0xCC00F5D4
                    ),
                    StickerLayer(
                        name = "Crown",
                        emoji = "👑",
                        x = 0.5f,
                        y = 0.27f,
                        sizeSp = 64f
                    ),
                    TextLayer(
                        name = "Clan Name",
                        text = "ALPHA\nSQUAD",
                        x = 0.5f,
                        y = 0.52f,
                        fontSizeSp = 52f,
                        fontStyle = FontStyleOption.BLACK,
                        color = 0xFFFFFFFF,
                        useGradient = true,
                        gradientEndColor = 0xFF00F5D4,
                        strokeWidth = 4f,
                        strokeColor = 0xFF000000,
                        depth3d = 7,
                        depth3dColor = 0xFF0B0020,
                        reflectionEnabled = true
                    )
                )
            )
        },
        PresetTemplate(
            id = "sale_poster",
            title = "Mega Sale",
            previewPrimary = 0xFFFF512F,
            previewSecondary = 0xFFDD2476
        ) {
            EditorDocument(
                title = "Mega Sale Banner",
                canvas = CanvasConfig(
                    width = 1080,
                    height = 1350,
                    ratioLabel = "4:5 Portrait",
                    background = BackgroundSpec(
                        type = BackgroundType.GRADIENT,
                        primaryColor = 0xFFFF512F,
                        secondaryColor = 0xFFDD2476,
                        gradientAngle = 140f
                    )
                ),
                layers = listOf(
                    ShapeLayer(
                        name = "Burst",
                        kind = ShapeKind.BADGE,
                        x = 0.5f,
                        y = 0.44f,
                        fillColor = 0xFFFFD600,
                        strokeWidth = 6f,
                        strokeColor = 0xFFFFFFFF,
                        baseSizeRatio = 0.54f,
                        shadowRadius = 14f
                    ),
                    TextLayer(
                        name = "Curved Top",
                        text = "LIMITED TIME OFFER",
                        x = 0.5f,
                        y = 0.16f,
                        fontSizeSp = 28f,
                        fontStyle = FontStyleOption.BOLD,
                        color = 0xFFFFFFFF,
                        curveDegrees = 55f
                    ),
                    TextLayer(
                        name = "Discount",
                        text = "50% OFF",
                        x = 0.5f,
                        y = 0.44f,
                        fontSizeSp = 52f,
                        fontStyle = FontStyleOption.BLACK,
                        color = 0xFFB71C1C,
                        shadowRadius = 4f
                    ),
                    TextLayer(
                        name = "CTA",
                        text = "SHOP NOW",
                        x = 0.5f,
                        y = 0.82f,
                        fontSizeSp = 30f,
                        fontStyle = FontStyleOption.BOLD,
                        color = 0xFFFFFFFF,
                        backgroundPillColor = 0xFF1A1F36,
                        backgroundCornerRadius = 24f,
                        backgroundPaddingH = 28f,
                        backgroundPaddingV = 10f
                    )
                )
            )
        },
        PresetTemplate(
            id = "keep_calm",
            title = "Keep Calm",
            previewPrimary = 0xFFB71C1C,
            previewSecondary = 0xFF6A0D25
        ) {
            EditorDocument(
                title = "Keep Calm Poster",
                canvas = CanvasConfig(
                    width = 1080,
                    height = 1350,
                    ratioLabel = "4:5 Portrait",
                    background = BackgroundSpec(
                        type = BackgroundType.GRADIENT,
                        primaryColor = 0xFFB71C1C,
                        secondaryColor = 0xFF6A0D25
                    )
                ),
                layers = listOf(
                    StickerLayer(
                        name = "Crown",
                        emoji = "👑",
                        y = 0.20f,
                        sizeSp = 68f
                    ),
                    TextLayer(
                        name = "Line 1",
                        text = "KEEP\nCALM\nAND\nCREATE",
                        y = 0.58f,
                        fontSizeSp = 56f,
                        fontStyle = FontStyleOption.BOLD,
                        letterSpacing = 0.08f
                    )
                )
            )
        },
        PresetTemplate(
            id = "minimal_quote",
            title = "Minimal Quote",
            previewPrimary = 0xFFF5F2EB,
            previewSecondary = 0xFFE2DACB
        ) {
            EditorDocument(
                title = "Minimal Quote",
                canvas = CanvasConfig(
                    background = BackgroundSpec(
                        type = BackgroundType.GRADIENT,
                        primaryColor = 0xFFF5F2EB,
                        secondaryColor = 0xFFE2DACB
                    )
                ),
                layers = listOf(
                    TextLayer(
                        name = "Quote",
                        text = "“Simplicity is the ultimate sophistication.”",
                        y = 0.47f,
                        fontSizeSp = 36f,
                        fontStyle = FontStyleOption.SERIF,
                        color = 0xFF212121,
                        shadowRadius = 0f
                    ),
                    TextLayer(
                        name = "Author",
                        text = "— LEONARDO DA VINCI",
                        y = 0.68f,
                        fontSizeSp = 18f,
                        fontStyle = FontStyleOption.MONO,
                        color = 0xFF616161,
                        shadowRadius = 0f
                    )
                )
            )
        },
        PresetTemplate(
            id = "festival_wish",
            title = "Festive Card",
            previewPrimary = 0xFF2E0249,
            previewSecondary = 0xFFA91079
        ) {
            EditorDocument(
                title = "Festive Greeting",
                canvas = CanvasConfig(
                    width = 1080,
                    height = 1080,
                    ratioLabel = "1:1 Square",
                    background = BackgroundSpec(
                        type = BackgroundType.RADIAL_GRADIENT,
                        primaryColor = 0xFFA91079,
                        secondaryColor = 0xFF2E0249
                    )
                ),
                layers = listOf(
                    StickerLayer(name = "Sparkle", emoji = "✨", x = 0.5f, y = 0.22f, sizeSp = 60f),
                    TextLayer(
                        name = "Heading",
                        text = "Wishing You\nJoy & Light",
                        x = 0.5f,
                        y = 0.50f,
                        fontSizeSp = 50f,
                        fontStyle = FontStyleOption.CURSIVE,
                        color = 0xFFFFE082,
                        useGradient = true,
                        gradientEndColor = 0xFFFFB300,
                        shadowRadius = 12f
                    ),
                    TextLayer(
                        name = "Footer",
                        text = "WARM GREETINGS TO YOU & FAMILY",
                        x = 0.5f,
                        y = 0.78f,
                        fontSizeSp = 17f,
                        fontStyle = FontStyleOption.SANS,
                        letterSpacing = 0.1f,
                        color = 0xFFFCE4EC
                    )
                )
            )
        },
        PresetTemplate(
            id = "transparent_logo",
            title = "PNG Logo",
            previewPrimary = 0xFF2B303C,
            previewSecondary = 0xFF3A4150
        ) {
            EditorDocument(
                title = "Transparent Logo",
                canvas = CanvasConfig(
                    width = 1080,
                    height = 1080,
                    ratioLabel = "1:1 Square",
                    background = BackgroundSpec(type = BackgroundType.TRANSPARENT)
                ),
                layers = listOf(
                    TextLayer(
                        name = "Brand",
                        text = "YOUR BRAND",
                        y = 0.5f,
                        fontSizeSp = 56f,
                        fontStyle = FontStyleOption.BLACK,
                        color = 0xFF00E5FF,
                        useGradient = true,
                        gradientEndColor = 0xFF7C4DFF,
                        strokeWidth = 3f,
                        strokeColor = 0xFFFFFFFF,
                        depth3d = 5,
                        depth3dColor = 0xFF101828
                    )
                )
            )
        }
    )

    fun getQuotes(): List<QuoteItem> = listOf(
        QuoteItem("Motivation", "Dream big. Start small. Act now."),
        QuoteItem("Motivation", "Consistency beats intensity every single time."),
        QuoteItem("Success", "Create things people wish existed."),
        QuoteItem("Success", "Focus on progress, not perfection."),
        QuoteItem("Creativity", "Design is intelligence made visible."),
        QuoteItem("Creativity", "Every pixel tells a story."),
        QuoteItem("Attitude", "Work in silence, let success make the noise."),
        QuoteItem("Hindi", "मेहनत इतनी खामोशी से करो कि सफलता शोर मचा दे।"),
        QuoteItem("Hindi", "सपने वो नहीं जो नींद में आएँ, सपने वो हैं जो नींद न आने दें।"),
        QuoteItem("Happiness", "Enjoy the little things in life.")
    )

    fun getBuiltInStickers(): List<String> = listOf(
        "✨", "🔥", "👑", "🚀", "💡", "⚡", "🎯", "💎",
        "❤️", "⭐", "🎨", "📸", "🎬", "🎵", "🏆", "✅",
        "🎉", "🎊", "💥", "💯", "📌", "🔔", "📢", "🎁",
        "🌟", "🦋", "🌸", "🌙", "☀️", "🌈", "😎", "🤩",
        "👍", "🙌", "💪", "🛡️", "⚔️", "🎮", "📱", "💻"
    )
}
