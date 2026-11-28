package com.crafttype.studio.editor

import com.crafttype.studio.model.EditorDocument

/**
 * Bounded immutable undo/redo history manager for [EditorDocument] snapshots.
 */
class UndoRedoManager(
    initialState: EditorDocument,
    private val maxHistory: Int = 40
) {
    private val undoStack = ArrayDeque<EditorDocument>()
    private val redoStack = ArrayDeque<EditorDocument>()
    private var current: EditorDocument = initialState

    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()

    fun currentState(): EditorDocument = current

    fun commit(next: EditorDocument) {
        if (next == current) return
        undoStack.addLast(current)
        if (undoStack.size > maxHistory) {
            undoStack.removeFirst()
        }
        redoStack.clear()
        current = next
    }

    fun reset(document: EditorDocument) {
        undoStack.clear()
        redoStack.clear()
        current = document
    }

    fun undo(): EditorDocument? {
        if (undoStack.isEmpty()) return null
        redoStack.addLast(current)
        current = undoStack.removeLast()
        return current
    }

    fun redo(): EditorDocument? {
        if (redoStack.isEmpty()) return null
        undoStack.addLast(current)
        current = redoStack.removeLast()
        return current
    }
}
