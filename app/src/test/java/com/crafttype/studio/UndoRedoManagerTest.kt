package com.crafttype.studio

import com.crafttype.studio.editor.UndoRedoManager
import com.crafttype.studio.model.BackgroundSpec
import com.crafttype.studio.model.BackgroundType
import com.crafttype.studio.model.BrushStyle
import com.crafttype.studio.model.CanvasConfig
import com.crafttype.studio.model.DrawPathLayer
import com.crafttype.studio.model.DrawPoint
import com.crafttype.studio.model.EditorDocument
import com.crafttype.studio.model.EffectsConfig
import com.crafttype.studio.model.ImageCropShape
import com.crafttype.studio.model.ImageLayer
import com.crafttype.studio.model.ShapeKind
import com.crafttype.studio.model.ShapeLayer
import com.crafttype.studio.model.TextLayer
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UndoRedoManagerTest {

    @Test
    fun commitUndoRedoMaintainsExpectedHistory() {
        val initial = EditorDocument(title = "Step 0")
        val manager = UndoRedoManager(initialState = initial, maxHistory = 10)

        assertFalse(manager.canUndo)
        assertFalse(manager.canRedo)

        val step1 = initial.copy(title = "Step 1")
        val step2 = initial.copy(title = "Step 2")
        manager.commit(step1)
        manager.commit(step2)

        assertTrue(manager.canUndo)
        assertEquals("Step 1", manager.undo()?.title)
        assertTrue(manager.canRedo)
        assertEquals("Step 0", manager.undo()?.title)
        assertNull(manager.undo())

        assertEquals("Step 1", manager.redo()?.title)
        val branch = step1.copy(title = "Branch")
        manager.commit(branch)
        assertFalse(manager.canRedo)
        assertEquals("Branch", manager.currentState().title)
    }

    @Test
    fun documentSerializationRoundTripPreservesPixelLabFeatures() {
        val json = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
        }
        val doc = EditorDocument(
            title = "Pro Poster",
            canvas = CanvasConfig(
                width = 1280,
                height = 720,
                ratioLabel = "16:9 YouTube",
                background = BackgroundSpec(
                    type = BackgroundType.RADIAL_GRADIENT,
                    primaryColor = 0xFF3A0CA3,
                    secondaryColor = 0xFF090014,
                    gradientAngle = 90f
                )
            ),
            effects = EffectsConfig(hue = 45f, vignette = 0.5f),
            layers = listOf(
                TextLayer(
                    id = "t1",
                    text = "Hello Studio",
                    fontSizeSp = 48f,
                    curveDegrees = 60f,
                    depth3d = 6,
                    reflectionEnabled = true,
                    backgroundPillColor = 0xFF1A1F36,
                    flipH = true
                ),
                ShapeLayer(
                    id = "s1",
                    kind = ShapeKind.HEXAGON,
                    useGradient = true,
                    aspectStretch = 1.4f
                ),
                ImageLayer(
                    id = "i1",
                    uri = "content://media/sample",
                    cropShape = ImageCropShape.CIRCLE,
                    borderWidth = 6f
                ),
                DrawPathLayer(
                    id = "d1",
                    points = listOf(DrawPoint(0.1f, 0.2f), DrawPoint(0.8f, 0.9f)),
                    brushStyle = BrushStyle.NEON
                )
            )
        )

        val encoded = json.encodeToString(doc)
        val decoded = json.decodeFromString<EditorDocument>(encoded)

        assertEquals(doc.title, decoded.title)
        assertEquals(BackgroundType.RADIAL_GRADIENT, decoded.canvas.background.type)
        assertEquals(45f, decoded.effects.hue, 0.001f)
        assertEquals(4, decoded.layers.size)

        val text = decoded.layers[0] as TextLayer
        assertEquals(60f, text.curveDegrees, 0.001f)
        assertEquals(6, text.depth3d)
        assertTrue(text.reflectionEnabled)
        assertTrue(text.flipH)

        val shape = decoded.layers[1] as ShapeLayer
        assertEquals(ShapeKind.HEXAGON, shape.kind)
        assertTrue(shape.useGradient)

        val image = decoded.layers[2] as ImageLayer
        assertEquals(ImageCropShape.CIRCLE, image.cropShape)

        val stroke = decoded.layers[3] as DrawPathLayer
        assertEquals(BrushStyle.NEON, stroke.brushStyle)
    }
}
