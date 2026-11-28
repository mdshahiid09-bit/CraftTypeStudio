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
        AspectRatioPreset("9:16 Story", 1080, 1920),
        AspectRatioPreset("4:5 Portrait", 1080, 1350),
        AspectRatioPreset("3:2 Banner", 1500, 1000)
    )

    fun getPresets(): List<PresetTemplate> = listOf(
        PresetTemplate(
            id = "default",
            title = "Neon Studio",
            previewPrimary = 0xFF1A1F36,
            previewSecondary = 0xFF2E3B6E
        ) {
            EditorDocument(title = "Neon Studio")
        },
        PresetTemplate(
            id = "keep_calm",
            title = "Keep Calm",
            previewPrimary = 0xFFB71C1C,
            previewSecondary = 0xFF880E4F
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
                    TextLayer(
                        name = "Crown",
                        text = "👑",
                        y = 0.22f,
                        fontSizeSp = 64f
                    ),
                    TextLayer(
                        name = "Line 1",
                        text = "KEEP\nCALM\nAND\nCREATE",
                        y = 0.56f,
                        fontSizeSp = 58f,
                        fontStyle = FontStyleOption.BOLD,
                        letterSpacing = 0.08f
                    )
                )
            )
        },
        PresetTemplate(
            id = "yt_thumb",
            title = "YouTube Pro",
            previewPrimary = 0xFF0F2027,
            previewSecondary = 0xFF203A43
        ) {
            EditorDocument(
                title = "YouTube Thumbnail",
                canvas = CanvasConfig(
                    width = 1280,
                    height = 720,
                    ratioLabel = "16:9 YouTube",
                    background = BackgroundSpec(
                        type = BackgroundType.GRADIENT,
                        primaryColor = 0xFF0F2027,
                        secondaryColor = 0xFF2C5364
                    )
                ),
                effects = EffectsConfig(vignette = 0.35f),
                layers = listOf(
                    ShapeLayer(
                        name = "Badge",
                        kind = ShapeKind.ROUNDED_RECT,
                        x = 0.5f,
                        y = 0.35f,
                        fillColor = 0xFFFF3D00,
                        strokeWidth = 0f,
                        baseSizeRatio = 0.32f
                    ),
                    TextLayer(
                        name = "Tag",
                        text = "NEW TUTORIAL",
                        x = 0.5f,
                        y = 0.35f,
                        fontSizeSp = 30f,
                        fontStyle = FontStyleOption.BOLD,
                        color = 0xFFFFFFFF
                    ),
                    TextLayer(
                        name = "Main Title",
                        text = "DESIGN IN MINUTES",
                        x = 0.5f,
                        y = 0.66f,
                        fontSizeSp = 54f,
                        fontStyle = FontStyleOption.BOLD,
                        strokeWidth = 4f,
                        strokeColor = 0xFF000000
                    )
                )
            )
        },
        PresetTemplate(
            id = "minimal_quote",
            title = "Minimal Quote",
            previewPrimary = 0xFFF5F2EB,
            previewSecondary = 0xFFE6DFD3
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
                        y = 0.48f,
                        fontSizeSp = 38f,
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
        }
    )

    fun getQuotes(): List<QuoteItem> = listOf(
        QuoteItem("Motivation", "Dream big. Start small. Act now."),
        QuoteItem("Motivation", "Consistency beats intensity every single time."),
        QuoteItem("Success", "Create things people wish existed."),
        QuoteItem("Success", "Focus on progress, not perfection."),
        QuoteItem("Creativity", "Design is intelligence made visible."),
        QuoteItem("Creativity", "Every pixel tells a story."),
        QuoteItem("Happiness", "Enjoy the little things in life.")
    )

    fun getBuiltInStickers(): List<String> = listOf(
        "✨", "🔥", "👑", "🚀", "💡", "⚡", "🎯", "💎",
        "❤️", "⭐", "🎨", "📸", "🎬", "🎵", "🏆", "✅"
    )
}
