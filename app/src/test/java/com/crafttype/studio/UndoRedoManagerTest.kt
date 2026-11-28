package com.crafttype.studio

import com.crafttype.studio.editor.UndoRedoManager
import com.crafttype.studio.model.EditorDocument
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
    fun documentSerializationRoundTripPreservesLayers() {
        val json = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
        }
        val doc = EditorDocument(
            title = "Poster",
            layers = listOf(TextLayer(id = "t1", text = "Hello Studio", fontSizeSp = 48f))
        )

        val encoded = json.encodeToString(doc)
        val decoded = json.decodeFromString<EditorDocument>(encoded)

        assertEquals(doc.title, decoded.title)
        assertEquals(1, decoded.layers.size)
        val layer = decoded.layers.first() as TextLayer
        assertEquals("Hello Studio", layer.text)
        assertEquals(48f, layer.fontSizeSp, 0.001f)
    }
}
