package com.crafttype.studio.editor

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.crafttype.studio.data.local.ProjectEntity
import com.crafttype.studio.data.repository.ProjectRepository
import com.crafttype.studio.model.AspectRatioPreset
import com.crafttype.studio.model.BackgroundSpec
import com.crafttype.studio.model.BackgroundType
import com.crafttype.studio.model.BrushStyle
import com.crafttype.studio.model.CanvasLayer
import com.crafttype.studio.model.DrawPathLayer
import com.crafttype.studio.model.DrawPoint
import com.crafttype.studio.model.EditorDocument
import com.crafttype.studio.model.EditorTab
import com.crafttype.studio.model.EffectsConfig
import com.crafttype.studio.model.FontStyleOption
import com.crafttype.studio.model.ImageLayer
import com.crafttype.studio.model.PresetTemplate
import com.crafttype.studio.model.QuoteItem
import com.crafttype.studio.model.ShapeKind
import com.crafttype.studio.model.ShapeLayer
import com.crafttype.studio.model.StickerLayer
import com.crafttype.studio.model.TextAlignOption
import com.crafttype.studio.model.TextLayer
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

data class EditorUiState(
    val document: EditorDocument = EditorDocument(),
    val selectedLayerId: String? = null,
    val activeTab: EditorTab = EditorTab.TEXT,
    val showGrid: Boolean = false,
    val snapEnabled: Boolean = true,
    val canvasZoom: Float = 1f,
    val isDrawingMode: Boolean = false,
    val brushColor: Long = 0xFFFFD54F,
    val brushWidth: Float = 10f,
    val brushStyle: BrushStyle = BrushStyle.SOLID,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val isExporting: Boolean = false
) {
    val selectedLayer: CanvasLayer?
        get() = document.layers.firstOrNull { it.id == selectedLayerId }
}

sealed interface EditorEvent {
    data class ShowMessage(val message: String) : EditorEvent
    data class ShareImage(val uri: Uri, val mimeType: String) : EditorEvent
}

@HiltViewModel
class EditorViewModel @Inject constructor(
    private val repository: ProjectRepository,
    private val exportEngine: BitmapExportEngine
) : ViewModel() {

    private val history = UndoRedoManager(EditorDocument())

    private val _uiState = MutableStateFlow(
        EditorUiState(
            document = history.currentState(),
            selectedLayerId = history.currentState().layers.firstOrNull()?.id
        )
    )
    val uiState: StateFlow<EditorUiState> = _uiState.asStateFlow()

    val savedProjects: StateFlow<List<ProjectEntity>> = repository.observeSavedProjects()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _events = Channel<EditorEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    val presets: List<PresetTemplate> = repository.getPresets()
    val quotes: List<QuoteItem> = repository.getQuotes()
    val aspectRatios: List<AspectRatioPreset> = repository.getAspectRatios()
    val stickers: List<String> = repository.getBuiltInStickers()

    fun selectTab(tab: EditorTab) {
        _uiState.update { it.copy(activeTab = tab, isDrawingMode = false) }
    }

    fun toggleGrid() {
        _uiState.update { it.copy(showGrid = !it.showGrid) }
    }

    fun toggleSnap() {
        _uiState.update { it.copy(snapEnabled = !it.snapEnabled) }
    }

    fun cycleCanvasZoom() {
        _uiState.update { state ->
            val next = when {
                state.canvasZoom < 1.25f -> 1.5f
                state.canvasZoom < 1.8f -> 2f
                else -> 1f
            }
            state.copy(canvasZoom = next)
        }
    }

    fun toggleDrawingMode() {
        _uiState.update { it.copy(isDrawingMode = !it.isDrawingMode) }
    }

    fun setBrushStyle(
        color: Long = _uiState.value.brushColor,
        width: Float = _uiState.value.brushWidth,
        style: BrushStyle = _uiState.value.brushStyle
    ) {
        _uiState.update { it.copy(brushColor = color, brushWidth = width, brushStyle = style) }
    }

    fun selectLayer(id: String?) {
        _uiState.update { state ->
            val layer = state.document.layers.firstOrNull { it.id == id }
            val nextTab = when (layer) {
                is TextLayer -> EditorTab.TEXT
                is ShapeLayer, is StickerLayer, is ImageLayer, is DrawPathLayer -> EditorTab.ELEMENTS
                null -> state.activeTab
            }
            state.copy(selectedLayerId = id, activeTab = nextTab)
        }
    }

    fun undo() {
        val prev = history.undo() ?: return
        syncDocument(prev, recordHistory = false)
    }

    fun redo() {
        val next = history.redo() ?: return
        syncDocument(next, recordHistory = false)
    }

    fun newBlankProject() {
        val fresh = EditorDocument(
            title = "New Design",
            layers = listOf(TextLayer(name = "Text", text = "New Text", y = 0.5f))
        )
        syncDocument(fresh, recordHistory = true, selectedId = fresh.layers.firstOrNull()?.id)
        emitMessage("Started new blank project")
    }

    fun applyPreset(preset: PresetTemplate) {
        val doc = preset.documentBuilder()
        syncDocument(doc, recordHistory = true, selectedId = doc.layers.firstOrNull()?.id)
        emitMessage("Applied ${preset.title}")
    }

    fun addQuote(quote: QuoteItem) {
        val layer = TextLayer(
            name = "Quote",
            text = "“${quote.text}”",
            fontSizeSp = 30f,
            fontStyle = FontStyleOption.SERIF
        )
        addLayer(layer)
        _uiState.update { it.copy(activeTab = EditorTab.TEXT) }
    }

    fun addTextLayer(text: String = "Double tap to edit") {
        addLayer(TextLayer(name = "Text", text = text))
    }

    fun addShapeLayer(kind: ShapeKind) {
        addLayer(
            ShapeLayer(
                name = kind.label,
                kind = kind
            )
        )
    }

    fun addStickerLayer(emoji: String) {
        addLayer(StickerLayer(name = "Sticker $emoji", emoji = emoji))
    }

    fun addImageLayer(uri: String) {
        addLayer(ImageLayer(name = "Photo", uri = uri))
    }

    fun addDrawPath(points: List<DrawPoint>) {
        if (points.size < 2) return
        val state = _uiState.value
        val layer = DrawPathLayer(
            points = points,
            strokeColor = state.brushColor,
            strokeWidth = state.brushWidth,
            brushStyle = state.brushStyle
        )
        addLayer(layer)
    }

    fun undoLastDrawStroke() {
        val doc = _uiState.value.document
        val idx = doc.layers.indexOfLast { it is DrawPathLayer }
        if (idx == -1) return
        val updated = doc.layers.toMutableList().apply { removeAt(idx) }
        syncDocument(doc.copy(layers = updated), recordHistory = true)
    }

    fun clearDrawStrokes() {
        val doc = _uiState.value.document
        val remaining = doc.layers.filterNot { it is DrawPathLayer }
        if (remaining.size == doc.layers.size) return
        syncDocument(doc.copy(layers = remaining), recordHistory = true)
    }

    private fun addLayer(layer: CanvasLayer) {
        val doc = _uiState.value.document
        val updated = doc.copy(layers = doc.layers + layer)
        syncDocument(updated, recordHistory = true, selectedId = layer.id)
    }

    fun updateSelectedText(transform: (TextLayer) -> TextLayer) {
        val id = _uiState.value.selectedLayerId ?: return
        updateLayerById(id) { if (it is TextLayer) transform(it) else it }
    }

    fun updateSelectedShape(transform: (ShapeLayer) -> ShapeLayer) {
        val id = _uiState.value.selectedLayerId ?: return
        updateLayerById(id) { if (it is ShapeLayer) transform(it) else it }
    }

    fun updateSelectedImage(transform: (ImageLayer) -> ImageLayer) {
        val id = _uiState.value.selectedLayerId ?: return
        updateLayerById(id) { if (it is ImageLayer) transform(it) else it }
    }

    fun updateLayerTransform(
        id: String,
        x: Float? = null,
        y: Float? = null,
        scale: Float? = null,
        rotation: Float? = null,
        opacity: Float? = null,
        commitHistory: Boolean = true
    ) {
        val doc = _uiState.value.document
        val updatedLayers = doc.layers.map { layer ->
            if (layer.id == id && !layer.locked) {
                layer.copyTransform(
                    x = (x ?: layer.x).coerceIn(0f, 1f),
                    y = (y ?: layer.y).coerceIn(0f, 1f),
                    scale = (scale ?: layer.scale).coerceIn(0.2f, 4.5f),
                    rotation = rotation ?: layer.rotation,
                    opacity = (opacity ?: layer.opacity).coerceIn(0.05f, 1f)
                )
            } else layer
        }
        syncDocument(doc.copy(layers = updatedLayers), recordHistory = commitHistory)
    }

    fun nudgeSelectedLayer(dx: Float, dy: Float) {
        val layer = _uiState.value.selectedLayer ?: return
        if (layer.locked) return
        updateLayerTransform(
            id = layer.id,
            x = (layer.x + dx).coerceIn(0f, 1f),
            y = (layer.y + dy).coerceIn(0f, 1f),
            commitHistory = true
        )
    }

    fun alignSelectedLayer(x: Float? = null, y: Float? = null) {
        val layer = _uiState.value.selectedLayer ?: return
        if (layer.locked) return
        updateLayerTransform(id = layer.id, x = x, y = y, commitHistory = true)
    }

    fun flipSelectedLayer(horizontal: Boolean = false, vertical: Boolean = false) {
        val id = _uiState.value.selectedLayerId ?: return
        updateLayerById(id) { layer ->
            if (layer.locked) layer else layer.copyTransform(
                flipH = if (horizontal) !layer.flipH else layer.flipH,
                flipV = if (vertical) !layer.flipV else layer.flipV
            )
        }
    }

    fun toggleLayerVisibility(id: String) {
        updateLayerById(id) { it.copyTransform(visible = !it.visible) }
    }

    fun toggleLayerLock(id: String) {
        updateLayerById(id) { it.copyTransform(locked = !it.locked) }
    }

    fun duplicateLayer(id: String) {
        val doc = _uiState.value.document
        val source = doc.layers.firstOrNull { it.id == id } ?: return
        val copy = when (source) {
            is TextLayer -> source.copy(
                id = UUID.randomUUID().toString(),
                name = "${source.name} Copy",
                x = (source.x + 0.04f).coerceAtMost(0.92f),
                y = (source.y + 0.04f).coerceAtMost(0.92f)
            )
            is ShapeLayer -> source.copy(
                id = UUID.randomUUID().toString(),
                name = "${source.name} Copy",
                x = (source.x + 0.04f).coerceAtMost(0.92f),
                y = (source.y + 0.04f).coerceAtMost(0.92f)
            )
            is StickerLayer -> source.copy(
                id = UUID.randomUUID().toString(),
                name = "${source.name} Copy",
                x = (source.x + 0.04f).coerceAtMost(0.92f),
                y = (source.y + 0.04f).coerceAtMost(0.92f)
            )
            is ImageLayer -> source.copy(
                id = UUID.randomUUID().toString(),
                name = "${source.name} Copy",
                x = (source.x + 0.04f).coerceAtMost(0.92f),
                y = (source.y + 0.04f).coerceAtMost(0.92f)
            )
            is DrawPathLayer -> source.copy(
                id = UUID.randomUUID().toString(),
                name = "${source.name} Copy"
            )
        }
        syncDocument(doc.copy(layers = doc.layers + copy), recordHistory = true, selectedId = copy.id)
    }

    fun deleteLayer(id: String) {
        val doc = _uiState.value.document
        val remaining = doc.layers.filterNot { it.id == id }
        val nextSelected = if (_uiState.value.selectedLayerId == id) remaining.lastOrNull()?.id else _uiState.value.selectedLayerId
        syncDocument(doc.copy(layers = remaining), recordHistory = true, selectedId = nextSelected)
    }

    fun moveLayer(id: String, up: Boolean) {
        val list = _uiState.value.document.layers.toMutableList()
        val idx = list.indexOfFirst { it.id == id }
        if (idx == -1) return
        val target = if (up) idx + 1 else idx - 1
        if (target !in list.indices) return
        val item = list.removeAt(idx)
        list.add(target, item)
        syncDocument(_uiState.value.document.copy(layers = list), recordHistory = true)
    }

    fun bringToFront(id: String) {
        val list = _uiState.value.document.layers.toMutableList()
        val idx = list.indexOfFirst { it.id == id }
        if (idx == -1 || idx == list.lastIndex) return
        val item = list.removeAt(idx)
        list.add(item)
        syncDocument(_uiState.value.document.copy(layers = list), recordHistory = true)
    }

    fun sendToBack(id: String) {
        val list = _uiState.value.document.layers.toMutableList()
        val idx = list.indexOfFirst { it.id == id }
        if (idx <= 0) return
        val item = list.removeAt(idx)
        list.add(0, item)
        syncDocument(_uiState.value.document.copy(layers = list), recordHistory = true)
    }

    fun updateBackground(transform: (BackgroundSpec) -> BackgroundSpec) {
        val doc = _uiState.value.document
        val updated = doc.copy(canvas = doc.canvas.copy(background = transform(doc.canvas.background)))
        syncDocument(updated, recordHistory = true)
    }

    fun setAspectRatio(preset: AspectRatioPreset) {
        val doc = _uiState.value.document
        val updated = doc.copy(
            canvas = doc.canvas.copy(
                width = preset.width,
                height = preset.height,
                ratioLabel = preset.label
            )
        )
        syncDocument(updated, recordHistory = true)
    }

    fun setCustomCanvasSize(width: Int, height: Int) {
        val safeW = width.coerceIn(256, 4096)
        val safeH = height.coerceIn(256, 4096)
        val doc = _uiState.value.document
        val updated = doc.copy(
            canvas = doc.canvas.copy(
                width = safeW,
                height = safeH,
                ratioLabel = "${safeW}×${safeH}"
            )
        )
        syncDocument(updated, recordHistory = true)
        emitMessage("Canvas size set to ${safeW}×${safeH}")
    }

    fun updateEffects(transform: (EffectsConfig) -> EffectsConfig) {
        val doc = _uiState.value.document
        syncDocument(doc.copy(effects = transform(doc.effects)), recordHistory = true)
    }

    fun saveCurrentProject(title: String? = null) {
        viewModelScope.launch {
            val doc = if (title != null) {
                _uiState.value.document.copy(title = title)
            } else {
                _uiState.value.document
            }
            syncDocument(doc, recordHistory = false)
            repository.saveProject(doc)
            emitMessage("Project saved: ${doc.title}")
        }
    }

    fun loadProject(id: String) {
        viewModelScope.launch {
            val doc = repository.loadProject(id)
            if (doc != null) {
                history.reset(doc)
                _uiState.update {
                    it.copy(
                        document = doc,
                        selectedLayerId = doc.layers.lastOrNull()?.id,
                        canUndo = false,
                        canRedo = false
                    )
                }
                emitMessage("Loaded ${doc.title}")
            }
        }
    }

    fun deleteSavedProject(id: String) {
        viewModelScope.launch {
            repository.deleteProject(id)
            emitMessage("Project deleted")
        }
    }

    fun exportImage(format: ExportFormat, scaleMultiplier: Float = 1f, quality: Int = 95) {
        viewModelScope.launch {
            _uiState.update { it.copy(isExporting = true) }
            val result = exportEngine.exportToGallery(
                document = _uiState.value.document,
                format = format,
                quality = quality,
                scaleMultiplier = scaleMultiplier
            )
            _uiState.update { it.copy(isExporting = false) }
            result.onSuccess { path ->
                emitMessage("Saved to $path")
            }.onFailure { err ->
                emitMessage("Export failed: ${err.localizedMessage ?: "Unknown error"}")
            }
        }
    }

    fun shareImage(format: ExportFormat, scaleMultiplier: Float = 1f, quality: Int = 95) {
        viewModelScope.launch {
            _uiState.update { it.copy(isExporting = true) }
            val result = exportEngine.exportForShare(
                document = _uiState.value.document,
                format = format,
                quality = quality,
                scaleMultiplier = scaleMultiplier
            )
            _uiState.update { it.copy(isExporting = false) }
            result.onSuccess { uri ->
                _events.send(EditorEvent.ShareImage(uri, format.mimeType))
            }.onFailure { err ->
                emitMessage("Share failed: ${err.localizedMessage ?: "Unknown error"}")
            }
        }
    }

    fun updateTextAlign(align: TextAlignOption) {
        updateSelectedText { it.copy(align = align) }
    }

    fun setTransparentBackground() {
        updateBackground { it.copy(type = BackgroundType.TRANSPARENT) }
    }

    private fun updateLayerById(id: String, transform: (CanvasLayer) -> CanvasLayer) {
        val doc = _uiState.value.document
        val updatedLayers = doc.layers.map { if (it.id == id) transform(it) else it }
        syncDocument(doc.copy(layers = updatedLayers), recordHistory = true)
    }

    private fun syncDocument(
        doc: EditorDocument,
        recordHistory: Boolean,
        selectedId: String? = _uiState.value.selectedLayerId
    ) {
        if (recordHistory) {
            history.commit(doc)
        }
        _uiState.update {
            it.copy(
                document = doc,
                selectedLayerId = selectedId,
                canUndo = history.canUndo,
                canRedo = history.canRedo
            )
        }
    }

    private fun emitMessage(msg: String) {
        viewModelScope.launch { _events.send(EditorEvent.ShowMessage(msg)) }
    }
}
