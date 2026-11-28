package com.crafttype.studio.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.crafttype.studio.editor.EditorEvent
import com.crafttype.studio.editor.EditorViewModel
import com.crafttype.studio.model.BackgroundType
import com.crafttype.studio.model.EditorTab
import com.crafttype.studio.model.TextLayer
import com.crafttype.studio.ui.components.BackgroundToolPanel
import com.crafttype.studio.ui.components.EditorCanvas
import com.crafttype.studio.ui.components.EffectsToolPanel
import com.crafttype.studio.ui.components.ElementsToolPanel
import com.crafttype.studio.ui.components.ExportImageDialog
import com.crafttype.studio.ui.components.LayersBottomSheet
import com.crafttype.studio.ui.components.PresetsAndQuotesPanel
import com.crafttype.studio.ui.components.ProjectsBottomSheet
import com.crafttype.studio.ui.components.TextEditorDialog
import com.crafttype.studio.ui.components.TextToolPanel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(
    viewModel: EditorViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val savedProjects by viewModel.savedProjects.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var editingTextLayer by remember { mutableStateOf<TextLayer?>(null) }
    var showLayersSheet by remember { mutableStateOf(false) }
    var showProjectsSheet by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }

    val importImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let { viewModel.addImageLayer(it.toString()) }
    }

    val bgImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let { picked ->
            viewModel.updateBackground {
                it.copy(type = BackgroundType.IMAGE, imageUri = picked.toString())
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is EditorEvent.ShowMessage -> snackbarHostState.showSnackbar(event.message)
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(state.document.title, maxLines = 1) },
                actions = {
                    IconButton(onClick = viewModel::undo, enabled = state.canUndo) {
                        Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Undo")
                    }
                    IconButton(onClick = viewModel::redo, enabled = state.canRedo) {
                        Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = "Redo")
                    }
                    IconButton(onClick = viewModel::toggleGrid) {
                        Icon(
                            Icons.Default.GridOn,
                            contentDescription = "Grid",
                            tint = if (state.showGrid) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(onClick = { showLayersSheet = true }) {
                        Icon(Icons.Default.Layers, contentDescription = "Layers")
                    }
                    IconButton(onClick = { showProjectsSheet = true }) {
                        Icon(Icons.Default.Save, contentDescription = "Projects")
                    }
                    IconButton(onClick = { showExportDialog = true }) {
                        Icon(Icons.Default.Download, contentDescription = "Export")
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar {
                val tabs = listOf(
                    Triple(EditorTab.PRESETS, "Presets", Icons.Default.Style),
                    Triple(EditorTab.TEXT, "Text", Icons.Default.TextFields),
                    Triple(EditorTab.ELEMENTS, "Elements", Icons.Default.Category),
                    Triple(EditorTab.BACKGROUND, "Bg", Icons.Default.Palette),
                    Triple(EditorTab.EFFECTS, "Effects", Icons.Default.AutoAwesome)
                )
                tabs.forEach { (tab, label, icon) ->
                    NavigationBarItem(
                        selected = state.activeTab == tab,
                        onClick = { viewModel.selectTab(tab) },
                        icon = { Icon(icon, contentDescription = label) },
                        label = { Text(label) }
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            if (state.isExporting) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                EditorCanvas(
                    document = state.document,
                    selectedLayerId = state.selectedLayerId,
                    showGrid = state.showGrid,
                    isDrawingMode = state.isDrawingMode,
                    brushColor = state.brushColor,
                    brushWidth = state.brushWidth,
                    onSelectLayer = viewModel::selectLayer,
                    onDragLayer = { id, x, y, commit ->
                        viewModel.updateLayerTransform(id, x = x, y = y, commitHistory = commit)
                    },
                    onDoubleTapText = { editingTextLayer = it },
                    onFinishDrawPath = viewModel::addDrawPath
                )
            }

            Surface(
                tonalElevation = 4.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 140.dp, max = 250.dp)
            ) {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    when (state.activeTab) {
                        EditorTab.PRESETS -> PresetsAndQuotesPanel(
                            presets = viewModel.presets,
                            quotes = viewModel.quotes,
                            onApplyPreset = viewModel::applyPreset,
                            onAddQuote = viewModel::addQuote,
                            onOpenProjects = { showProjectsSheet = true }
                        )
                        EditorTab.TEXT -> TextToolPanel(
                            selectedText = state.selectedLayer as? TextLayer,
                            onAddText = { viewModel.addTextLayer() },
                            onEditText = { editingTextLayer = it },
                            onUpdateText = viewModel::updateSelectedText,
                            onUpdateTransform = { scale, rotation, opacity ->
                                state.selectedLayerId?.let { id ->
                                    viewModel.updateLayerTransform(
                                        id = id,
                                        scale = scale,
                                        rotation = rotation,
                                        opacity = opacity
                                    )
                                }
                            }
                        )
                        EditorTab.ELEMENTS -> ElementsToolPanel(
                            state = state,
                            stickers = viewModel.stickers,
                            onAddShape = viewModel::addShapeLayer,
                            onAddSticker = viewModel::addStickerLayer,
                            onImportImage = {
                                importImageLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onToggleDrawMode = viewModel::toggleDrawingMode,
                            onSetBrush = viewModel::setBrushStyle,
                            onUpdateShape = viewModel::updateSelectedShape,
                            onUpdateTransform = { scale, rotation, opacity ->
                                state.selectedLayerId?.let { id ->
                                    viewModel.updateLayerTransform(
                                        id = id,
                                        scale = scale,
                                        rotation = rotation,
                                        opacity = opacity
                                    )
                                }
                            }
                        )
                        EditorTab.BACKGROUND -> BackgroundToolPanel(
                            background = state.document.canvas.background,
                            currentRatioLabel = state.document.canvas.ratioLabel,
                            aspectRatios = viewModel.aspectRatios,
                            onSelectRatio = viewModel::setAspectRatio,
                            onUpdateBackground = viewModel::updateBackground,
                            onSetTransparent = viewModel::setTransparentBackground,
                            onPickBackgroundImage = {
                                bgImageLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                        )
                        EditorTab.EFFECTS -> EffectsToolPanel(
                            effects = state.document.effects,
                            onUpdateEffects = viewModel::updateEffects
                        )
                    }
                }
            }
        }
    }

    editingTextLayer?.let { target ->
        TextEditorDialog(
            initialText = target.text,
            onDismiss = { editingTextLayer = null },
            onConfirm = { newText ->
                viewModel.selectLayer(target.id)
                viewModel.updateSelectedText { it.copy(text = newText) }
                editingTextLayer = null
            }
        )
    }

    if (showLayersSheet) {
        LayersBottomSheet(
            layers = state.document.layers,
            selectedLayerId = state.selectedLayerId,
            onDismiss = { showLayersSheet = false },
            onSelect = viewModel::selectLayer,
            onToggleVisible = viewModel::toggleLayerVisibility,
            onToggleLock = viewModel::toggleLayerLock,
            onMove = viewModel::moveLayer,
            onDuplicate = viewModel::duplicateLayer,
            onDelete = viewModel::deleteLayer
        )
    }

    if (showProjectsSheet) {
        ProjectsBottomSheet(
            currentTitle = state.document.title,
            projects = savedProjects,
            onDismiss = { showProjectsSheet = false },
            onSaveCurrent = { title -> viewModel.saveCurrentProject(title) },
            onLoadProject = viewModel::loadProject,
            onDeleteProject = viewModel::deleteSavedProject
        )
    }

    if (showExportDialog) {
        ExportImageDialog(
            canvasWidth = state.document.canvas.width,
            canvasHeight = state.document.canvas.height,
            onDismiss = { showExportDialog = false },
            onExport = { format, scale ->
                showExportDialog = false
                viewModel.exportImage(format, scale)
            }
        )
    }
}
