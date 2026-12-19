package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AssetRepository
import com.example.data.ProjectRepository
import com.example.data.SettingsRepository
import com.example.engine.CanvasRenderer
import com.example.engine.ExportHelper
import com.example.engine.SvgExporter
import com.example.model.BackgroundMode
import com.example.model.CanvasBackground
import com.example.model.CanvasDocument
import com.example.model.CanvasEffects
import com.example.model.CanvasLayer
import com.example.model.DrawPoint
import com.example.model.DrawStroke
import com.example.model.DrawToolMode
import com.example.model.ExportFormat
import com.example.model.ExportQuality
import com.example.model.FontItem
import com.example.model.GradientSpec
import com.example.model.LayerType
import com.example.model.PresetTemplate
import com.example.model.QuoteItem
import com.example.model.SavedProjectMeta
import com.example.model.ShadowSpec
import com.example.model.ShapeKind
import com.example.model.StickerItem
import com.example.model.StrokeSpec
import com.example.model.StudioSettings
import com.example.model.StudioTab
import com.example.model.TextAlignMode
import com.example.model.TextStylePreset
import com.example.model.ThreeDSpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

sealed interface ActiveDialog {
    data object None : ActiveDialog
    data class TextEditor(val layerId: String) : ActiveDialog
    data object FontPicker : ActiveDialog
    data object StyleBrowser : ActiveDialog
    data object StickerPicker : ActiveDialog
    data object ShapePicker : ActiveDialog
    data object ImageSize : ActiveDialog
    data object ExportImage : ActiveDialog
    data object SaveProject : ActiveDialog
    data object ProjectsBrowser : ActiveDialog
    data object QuotesBrowser : ActiveDialog
    data object LayersPanel : ActiveDialog
    data object About : ActiveDialog
    data class ColorPicker(val target: ColorTarget) : ActiveDialog
    data class GradientMaker(val target: ColorTarget) : ActiveDialog
}

enum class ColorTarget {
    LAYER_FILL,
    LAYER_STROKE,
    LAYER_SHADOW,
    LAYER_3D,
    TEXT_BG,
    CANVAS_BG,
    VIGNETTE,
    DRAW_BRUSH,
    LAYER_TINT,
    ERASE_COLOR
}

data class StudioUiState(
    val document: CanvasDocument = CanvasDocument(),
    val selectedLayerId: String? = null,
    val activeTab: StudioTab = StudioTab.PRESETS,
    val activeSubTool: String? = null,
    val showGrid: Boolean = false,
    val isDrawMode: Boolean = false,
    val drawToolMode: DrawToolMode = DrawToolMode.PEN,
    val drawColor: Long = 0xFFFFC107,
    val drawBrushSize: Float = 14f,
    val drawDashed: Boolean = false,
    val drawNeon: Boolean = false,
    val drawFillInside: Boolean = false,
    val undoCount: Int = 0,
    val redoCount: Int = 0,
    val fonts: List<FontItem> = emptyList(),
    val presets: List<PresetTemplate> = emptyList(),
    val stickers: List<StickerItem> = emptyList(),
    val bgAssets: List<String> = emptyList(),
    val quotes: List<QuoteItem> = emptyList(),
    val textStyles: List<TextStylePreset> = emptyList(),
    val savedProjects: List<SavedProjectMeta> = emptyList(),
    val favoriteQuotes: Set<String> = emptySet(),
    val activeDialog: ActiveDialog = ActiveDialog.None,
    val showSettings: Boolean = false,
    val settings: StudioSettings = StudioSettings(),
    val statusMessage: String? = null,
    val isBusy: Boolean = false
) {
    val selectedLayer: CanvasLayer?
        get() = document.layers.firstOrNull { it.id == selectedLayerId }
}

class StudioViewModel(application: Application) : AndroidViewModel(application) {

    val assetRepository = AssetRepository(application)
    private val projectRepository = ProjectRepository(application)
    private val settingsRepository = SettingsRepository(application)
    val renderer = CanvasRenderer(assetRepository)

    private val undoStack = ArrayDeque<CanvasDocument>()
    private val redoStack = ArrayDeque<CanvasDocument>()
    private val maxHistory = 30

    private val initialDoc = CanvasDocument(
        layers = listOf(
            CanvasLayer(
                type = LayerType.TEXT,
                label = "New Text",
                text = "New Text",
                textSize = 104f,
                color = 0xFFFFFFFF,
                fontId = "system:space_grotesk",
                isBold = true,
                shadow = ShadowSpec(enabled = true, color = 0xBB000000, radius = 18f, offsetX = 0f, offsetY = 10f)
            )
        )
    )

    private val _uiState = MutableStateFlow(
        StudioUiState(
            document = initialDoc,
            selectedLayerId = initialDoc.layers.firstOrNull()?.id
        )
    )
    val uiState: StateFlow<StudioUiState> = _uiState.asStateFlow()

    init {
        val loadedSettings = settingsRepository.load()
        _uiState.update {
            it.copy(
                settings = loadedSettings,
                showGrid = loadedSettings.showGridByDefault,
                document = it.document.copy(
                    width = loadedSettings.defaultCanvasWidth,
                    height = loadedSettings.defaultCanvasHeight
                )
            )
        }
        loadCatalogs()
    }

    fun openSettings() {
        _uiState.update { it.copy(showSettings = true) }
    }

    fun closeSettings() {
        _uiState.update { it.copy(showSettings = false) }
    }

    fun updateSettings(transform: (StudioSettings) -> StudioSettings) {
        val next = transform(_uiState.value.settings)
        settingsRepository.save(next)
        _uiState.update { it.copy(settings = next) }
    }

    fun resetSettings() {
        val defaults = StudioSettings()
        settingsRepository.save(defaults)
        _uiState.update {
            it.copy(
                settings = defaults,
                statusMessage = "Settings reset to defaults"
            )
        }
    }

    private fun loadCatalogs() {
        viewModelScope.launch(Dispatchers.IO) {
            val fonts = assetRepository.loadFonts()
            val presets = assetRepository.loadPresets()
            val stickers = assetRepository.loadStickers()
            val bgAssets = assetRepository.loadBackgroundAssets()
            val quotes = assetRepository.loadQuotes()
            val styles = assetRepository.loadTextStylePresets()
            val projects = projectRepository.listProjects()
            _uiState.update {
                it.copy(
                    fonts = fonts,
                    presets = presets,
                    stickers = stickers,
                    bgAssets = bgAssets,
                    quotes = quotes,
                    textStyles = styles,
                    savedProjects = projects
                )
            }
        }
    }

    fun selectTab(tab: StudioTab) {
        _uiState.update {
            it.copy(
                activeTab = tab,
                activeSubTool = null,
                isDrawMode = if (tab != StudioTab.OBJECTS) false else it.isDrawMode
            )
        }
    }

    fun setActiveSubTool(tool: String?) {
        _uiState.update {
            val next = if (it.activeSubTool == tool) null else tool
            it.copy(activeSubTool = next)
        }
    }

    fun openDialog(dialog: ActiveDialog) {
        _uiState.update { it.copy(activeDialog = dialog) }
    }

    fun dismissDialog() {
        _uiState.update { it.copy(activeDialog = ActiveDialog.None) }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    fun toggleGrid() {
        _uiState.update { it.copy(showGrid = !it.showGrid) }
    }

    fun toggleDrawMode(enabled: Boolean) {
        _uiState.update {
            it.copy(
                isDrawMode = enabled,
                activeTab = if (enabled) StudioTab.OBJECTS else it.activeTab,
                activeSubTool = if (enabled) "draw" else null
            )
        }
    }

    fun updateDrawBrush(
        color: Long? = null,
        size: Float? = null,
        dashed: Boolean? = null,
        neon: Boolean? = null,
        fillInside: Boolean? = null,
        toolMode: DrawToolMode? = null
    ) {
        _uiState.update {
            it.copy(
                drawColor = color ?: it.drawColor,
                drawBrushSize = size ?: it.drawBrushSize,
                drawDashed = dashed ?: it.drawDashed,
                drawNeon = neon ?: it.drawNeon,
                drawFillInside = fillInside ?: it.drawFillInside,
                drawToolMode = toolMode ?: it.drawToolMode
            )
        }
    }

    fun addDrawStroke(points: List<DrawPoint>) {
        if (points.size < 2) return
        val state = _uiState.value
        val stroke = DrawStroke(
            points = points,
            color = state.drawColor,
            strokeWidth = state.drawBrushSize,
            dashed = state.drawDashed,
            neon = state.drawNeon,
            fillInside = state.drawFillInside,
            isEraser = state.drawToolMode == DrawToolMode.ERASER
        )
        commitMutation { doc ->
            val selectedDraw = doc.layers.firstOrNull { it.id == state.selectedLayerId && it.type == LayerType.DRAW }
                ?: doc.layers.lastOrNull { it.type == LayerType.DRAW }
            if (selectedDraw != null) {
                doc.copy(
                    layers = doc.layers.map {
                        if (it.id == selectedDraw.id) it.copy(strokes = it.strokes + stroke) else it
                    }
                )
            } else {
                val newLayer = CanvasLayer(
                    type = LayerType.DRAW,
                    label = "Drawing",
                    strokes = listOf(stroke)
                )
                doc.copy(layers = doc.layers + newLayer)
            }
        }
        val drawId = _uiState.value.document.layers.lastOrNull { it.type == LayerType.DRAW }?.id
        if (drawId != null) {
            _uiState.update { it.copy(selectedLayerId = drawId) }
        }
    }

    fun pushUndoSnapshot() {
        val current = _uiState.value.document
        if (undoStack.size >= maxHistory) undoStack.removeFirst()
        undoStack.addLast(current)
        redoStack.clear()
        _uiState.update { it.copy(undoCount = undoStack.size, redoCount = redoStack.size) }
    }

    private fun commitMutation(recordHistory: Boolean = true, transform: (CanvasDocument) -> CanvasDocument) {
        val current = _uiState.value.document
        if (recordHistory) {
            if (undoStack.size >= maxHistory) undoStack.removeFirst()
            undoStack.addLast(current)
            redoStack.clear()
        }
        val next = transform(current).copy(updatedAt = System.currentTimeMillis())
        _uiState.update {
            it.copy(
                document = next,
                undoCount = undoStack.size,
                redoCount = redoStack.size
            )
        }
        if (_uiState.value.settings.autosaveEnabled) {
            viewModelScope.launch(Dispatchers.IO) {
                projectRepository.saveAutosave(next)
            }
        }
    }

    fun undo() {
        val prev = undoStack.removeLastOrNull() ?: return
        redoStack.addLast(_uiState.value.document)
        _uiState.update { state ->
            val keepSel = prev.layers.any { it.id == state.selectedLayerId }
            state.copy(
                document = prev,
                selectedLayerId = if (keepSel) state.selectedLayerId else prev.layers.lastOrNull()?.id,
                undoCount = undoStack.size,
                redoCount = redoStack.size
            )
        }
    }

    fun redo() {
        val next = redoStack.removeLastOrNull() ?: return
        undoStack.addLast(_uiState.value.document)
        _uiState.update { state ->
            val keepSel = next.layers.any { it.id == state.selectedLayerId }
            state.copy(
                document = next,
                selectedLayerId = if (keepSel) state.selectedLayerId else next.layers.lastOrNull()?.id,
                undoCount = undoStack.size,
                redoCount = redoStack.size
            )
        }
    }

    fun selectLayer(layerId: String?) {
        _uiState.update { state ->
            val layer = state.document.layers.firstOrNull { it.id == layerId }
            val suggestedTab = when (layer?.type) {
                LayerType.TEXT -> StudioTab.TEXT
                LayerType.SHAPE, LayerType.IMAGE, LayerType.STICKER, LayerType.DRAW -> StudioTab.OBJECTS
                null -> state.activeTab
            }
            state.copy(selectedLayerId = layerId, activeTab = suggestedTab)
        }
    }

    fun updateLayerTransient(layerId: String, transform: (CanvasLayer) -> CanvasLayer) {
        _uiState.update { state ->
            state.copy(
                document = state.document.copy(
                    layers = state.document.layers.map { if (it.id == layerId) transform(it) else it }
                )
            )
        }
    }

    fun updateSelectedLayer(recordHistory: Boolean = true, transform: (CanvasLayer) -> CanvasLayer) {
        val id = _uiState.value.selectedLayerId ?: return
        commitMutation(recordHistory) { doc ->
            doc.copy(layers = doc.layers.map { if (it.id == id) transform(it) else it })
        }
    }

    fun addTextLayer(text: String = "New Text", openEditor: Boolean = false) {
        val newLayer = CanvasLayer(
            type = LayerType.TEXT,
            label = text.take(20).ifBlank { "Text" },
            text = text,
            textSize = 90f,
            color = 0xFFFFFFFF,
            fontId = "system:space_grotesk",
            isBold = true,
            x = 0.5f,
            y = 0.5f,
            shadow = ShadowSpec(enabled = true, color = 0xAA000000, radius = 14f, offsetX = 0f, offsetY = 6f)
        )
        commitMutation { doc -> doc.copy(layers = doc.layers + newLayer) }
        _uiState.update {
            it.copy(
                selectedLayerId = newLayer.id,
                activeTab = StudioTab.TEXT,
                isDrawMode = false,
                activeDialog = if (openEditor) ActiveDialog.TextEditor(newLayer.id) else ActiveDialog.None
            )
        }
    }

    fun addCurrentDateLayer() {
        val dateStr = SimpleDateFormat("EEEE, MMMM d, yyyy", Locale.getDefault()).format(Date())
        addTextLayer(dateStr, openEditor = false)
    }

    fun addShapeLayer(kind: ShapeKind) {
        val newLayer = CanvasLayer(
            type = LayerType.SHAPE,
            label = kind.name.lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() },
            shapeKind = kind,
            color = 0xFFFFFFFF,
            shapeWidth = if (kind == ShapeKind.ARROW) 360f else 260f,
            shapeHeight = if (kind == ShapeKind.ARROW) 180f else 260f,
            x = 0.5f,
            y = 0.5f
        )
        commitMutation { doc -> doc.copy(layers = doc.layers + newLayer) }
        _uiState.update {
            it.copy(
                selectedLayerId = newLayer.id,
                activeTab = StudioTab.OBJECTS,
                isDrawMode = false,
                activeDialog = ActiveDialog.None
            )
        }
    }

    fun addStickerLayer(sticker: StickerItem) {
        val newLayer = CanvasLayer(
            type = LayerType.STICKER,
            label = sticker.name.take(18),
            assetPath = sticker.assetPath,
            imageWidth = 320f,
            imageHeight = 320f,
            x = 0.5f,
            y = 0.5f
        )
        commitMutation { doc -> doc.copy(layers = doc.layers + newLayer) }
        _uiState.update {
            it.copy(
                selectedLayerId = newLayer.id,
                activeTab = StudioTab.OBJECTS,
                isDrawMode = false,
                activeDialog = ActiveDialog.None
            )
        }
    }

    fun importImageLayer(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val path = assetRepository.copyUriToInternalStorage(uri, "layer") ?: return@launch
            val bmp = assetRepository.loadBitmapFromFile(path, 1024)
            val ratio = if (bmp != null && bmp.height > 0) bmp.width.toFloat() / bmp.height else 1f
            val baseW = 460f
            val baseH = (baseW / ratio).coerceIn(140f, 800f)
            val newLayer = CanvasLayer(
                type = LayerType.IMAGE,
                label = "Photo",
                filePath = path,
                imageWidth = baseW,
                imageHeight = baseH,
                x = 0.5f,
                y = 0.5f
            )
            withContext(Dispatchers.Main) {
                commitMutation { doc -> doc.copy(layers = doc.layers + newLayer) }
                _uiState.update {
                    it.copy(
                        selectedLayerId = newLayer.id,
                        activeTab = StudioTab.OBJECTS,
                        isDrawMode = false,
                        statusMessage = "Image added"
                    )
                }
            }
        }
    }

    fun setBackgroundFromGallery(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val path = assetRepository.copyUriToInternalStorage(uri, "bg") ?: return@launch
            withContext(Dispatchers.Main) {
                commitMutation { doc ->
                    doc.copy(background = CanvasBackground(mode = BackgroundMode.IMAGE_FILE, filePath = path))
                }
                _uiState.update { it.copy(statusMessage = "Background updated") }
            }
        }
    }

    fun setBackground(bg: CanvasBackground) {
        commitMutation { doc -> doc.copy(background = bg) }
    }

    fun updateEffects(recordHistory: Boolean = false, transform: (CanvasEffects) -> CanvasEffects) {
        commitMutation(recordHistory) { doc -> doc.copy(effects = transform(doc.effects)) }
    }

    fun setCanvasSize(width: Int, height: Int) {
        val w = width.coerceIn(200, 4096)
        val h = height.coerceIn(200, 4096)
        commitMutation { doc -> doc.copy(width = w, height = h) }
        dismissDialog()
    }

    fun applyPreset(preset: PresetTemplate) {
        commitMutation { doc ->
            val layers = if (doc.layers.isEmpty()) {
                listOf(
                    CanvasLayer(
                        type = LayerType.TEXT,
                        label = preset.sampleText,
                        text = preset.sampleText,
                        textSize = 104f,
                        color = preset.textColor,
                        threeD = ThreeDSpec(enabled = preset.is3D, depth = 12, color = 0xFF0A2444)
                    )
                )
            } else doc.layers
            doc.copy(
                width = preset.width,
                height = preset.height,
                background = preset.background,
                layers = layers
            )
        }
        _uiState.update { it.copy(statusMessage = "Applied ${preset.name}") }
    }

    fun applyTextStyle(style: TextStylePreset) {
        val sel = _uiState.value.selectedLayer
        if (sel == null || sel.type != LayerType.TEXT) {
            addTextLayer("Styled Text")
        }
        updateSelectedLayer { layer ->
            layer.copy(
                color = style.color,
                useGradient = style.useGradient,
                gradient = style.gradient,
                stroke = style.stroke,
                shadow = style.shadow,
                threeD = style.threeD,
                embossEnabled = style.emboss,
                textBgEnabled = style.bgEnabled,
                textBgColor = style.bgColor,
                reflectionEnabled = style.reflection,
                fontId = style.fontId
            )
        }
        dismissDialog()
    }

    fun applyQuoteToCanvas(quote: String) {
        val sel = _uiState.value.selectedLayer
        if (sel != null && sel.type == LayerType.TEXT) {
            updateSelectedLayer {
                it.copy(
                    text = quote,
                    label = quote.take(20),
                    textSize = if (quote.length > 60) 48f else if (quote.length > 30) 64f else 84f
                )
            }
        } else {
            addTextLayer(quote)
        }
        dismissDialog()
    }

    fun toggleFavoriteQuote(quoteText: String) {
        _uiState.update { state ->
            val set = state.favoriteQuotes.toMutableSet()
            if (!set.add(quoteText)) set.remove(quoteText)
            state.copy(favoriteQuotes = set)
        }
    }

    fun duplicateLayer(layerId: String) {
        val orig = _uiState.value.document.layers.firstOrNull { it.id == layerId } ?: return
        val copy = orig.copy(
            id = UUID.randomUUID().toString(),
            label = "${orig.label} Copy",
            x = (orig.x + 0.05f).coerceAtMost(0.92f),
            y = (orig.y + 0.05f).coerceAtMost(0.92f),
            locked = false
        )
        commitMutation { doc -> doc.copy(layers = doc.layers + copy) }
        _uiState.update { it.copy(selectedLayerId = copy.id) }
    }

    fun deleteLayer(layerId: String) {
        commitMutation { doc ->
            doc.copy(layers = doc.layers.filterNot { it.id == layerId })
        }
        _uiState.update { state ->
            state.copy(
                selectedLayerId = if (state.selectedLayerId == layerId) {
                    state.document.layers.lastOrNull()?.id
                } else state.selectedLayerId
            )
        }
    }

    fun toggleLayerVisibility(layerId: String) {
        commitMutation { doc ->
            doc.copy(layers = doc.layers.map { if (it.id == layerId) it.copy(hidden = !it.hidden) else it })
        }
    }

    fun toggleLayerLock(layerId: String) {
        commitMutation { doc ->
            doc.copy(layers = doc.layers.map { if (it.id == layerId) it.copy(locked = !it.locked) else it })
        }
    }

    fun moveLayerOrder(layerId: String, moveUp: Boolean) {
        commitMutation { doc ->
            val list = doc.layers.toMutableList()
            val idx = list.indexOfFirst { it.id == layerId }
            if (idx == -1) return@commitMutation doc
            val targetIdx = if (moveUp) idx + 1 else idx - 1
            if (targetIdx !in list.indices) return@commitMutation doc
            val item = list.removeAt(idx)
            list.add(targetIdx, item)
            doc.copy(layers = list)
        }
    }

    fun bringLayerToFront(layerId: String) {
        commitMutation { doc ->
            val target = doc.layers.firstOrNull { it.id == layerId } ?: return@commitMutation doc
            doc.copy(layers = doc.layers.filterNot { it.id == layerId } + target)
        }
    }

    fun sendLayerToBack(layerId: String) {
        commitMutation { doc ->
            val target = doc.layers.firstOrNull { it.id == layerId } ?: return@commitMutation doc
            doc.copy(layers = listOf(target) + doc.layers.filterNot { it.id == layerId })
        }
    }

    fun mergeLayers(layerIds: Set<String>) {
        if (layerIds.size < 2) return
        viewModelScope.launch(Dispatchers.IO) {
            val doc = _uiState.value.document
            val rendered = renderer.renderSelectedLayersToBitmap(doc, layerIds) ?: return@launch
            val (bmp, _) = rendered
            val dir = File(getApplication<Application>().filesDir, "imports").apply { mkdirs() }
            val outFile = File(dir, "merged_${System.currentTimeMillis()}.png")
            FileOutputStream(outFile).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }

            val mergedLayer = CanvasLayer(
                type = LayerType.IMAGE,
                label = "Merged Layer",
                filePath = outFile.absolutePath,
                imageWidth = 1080f,
                imageHeight = 1080f * (doc.height.toFloat() / doc.width.toFloat()),
                x = 0.5f,
                y = 0.5f
            )
            withContext(Dispatchers.Main) {
                commitMutation { cur ->
                    val remaining = cur.layers.filterNot { it.id in layerIds }
                    cur.copy(layers = remaining + mergedLayer)
                }
                _uiState.update {
                    it.copy(selectedLayerId = mergedLayer.id, statusMessage = "Layers merged")
                }
            }
        }
    }

    fun alignSelectedLayerRelative(horizontal: Float?, vertical: Float?) {
        updateSelectedLayer { layer ->
            layer.copy(
                x = horizontal ?: layer.x,
                y = vertical ?: layer.y
            )
        }
    }

    fun applyPickedColor(target: ColorTarget, color: Long) {
        when (target) {
            ColorTarget.LAYER_FILL -> updateSelectedLayer { it.copy(color = color, useGradient = false) }
            ColorTarget.LAYER_STROKE -> updateSelectedLayer { it.copy(stroke = it.stroke.copy(enabled = true, color = color)) }
            ColorTarget.LAYER_SHADOW -> updateSelectedLayer { it.copy(shadow = it.shadow.copy(enabled = true, color = color)) }
            ColorTarget.LAYER_3D -> updateSelectedLayer { it.copy(threeD = it.threeD.copy(enabled = true, color = color)) }
            ColorTarget.TEXT_BG -> updateSelectedLayer { it.copy(textBgEnabled = true, textBgColor = color) }
            ColorTarget.CANVAS_BG -> setBackground(CanvasBackground(BackgroundMode.SOLID, solidColor = color))
            ColorTarget.VIGNETTE -> updateEffects(recordHistory = true) { it.copy(vignetteEnabled = true, vignetteColor = color) }
            ColorTarget.DRAW_BRUSH -> updateDrawBrush(color = color)
            ColorTarget.LAYER_TINT -> updateSelectedLayer { it.copy(tintEnabled = true, tintColor = color) }
            ColorTarget.ERASE_COLOR -> updateSelectedLayer { it.copy(eraseColorEnabled = true, eraseColorTarget = color) }
        }
        dismissDialog()
    }

    fun applyGradient(target: ColorTarget, spec: GradientSpec) {
        when (target) {
            ColorTarget.CANVAS_BG -> setBackground(CanvasBackground(BackgroundMode.GRADIENT, gradient = spec))
            else -> updateSelectedLayer { it.copy(useGradient = true, gradient = spec) }
        }
        dismissDialog()
    }

    fun importCustomFont(uri: Uri, name: String?) {
        viewModelScope.launch(Dispatchers.IO) {
            val item = assetRepository.importFont(uri, name)
            val fonts = assetRepository.loadFonts()
            withContext(Dispatchers.Main) {
                _uiState.update {
                    it.copy(
                        fonts = fonts,
                        statusMessage = if (item != null) "Imported font: ${item.displayName}" else "Could not load font"
                    )
                }
                if (item != null) {
                    updateSelectedLayer { it.copy(fontId = item.id) }
                }
            }
        }
    }

    fun saveCurrentProject(projectName: String) {
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isBusy = true) }
            val currentDoc = _uiState.value.document.copy(name = projectName.ifBlank { "Untitled Design" })
            val thumb = renderer.renderDocument(currentDoc, 320, (320f * currentDoc.height / currentDoc.width).toInt().coerceIn(160, 480), forExport = true)
            projectRepository.saveProject(currentDoc, thumb)
            val projects = projectRepository.listProjects()
            withContext(Dispatchers.Main) {
                _uiState.update {
                    it.copy(
                        document = currentDoc,
                        savedProjects = projects,
                        activeDialog = ActiveDialog.None,
                        isBusy = false,
                        statusMessage = "Project saved"
                    )
                }
            }
        }
    }

    fun openProject(meta: SavedProjectMeta) {
        viewModelScope.launch(Dispatchers.IO) {
            val doc = projectRepository.loadProject(meta.id) ?: return@launch
            withContext(Dispatchers.Main) {
                undoStack.clear()
                redoStack.clear()
                _uiState.update {
                    it.copy(
                        document = doc,
                        selectedLayerId = doc.layers.lastOrNull()?.id,
                        undoCount = 0,
                        redoCount = 0,
                        activeDialog = ActiveDialog.None,
                        statusMessage = "Opened ${doc.name}"
                    )
                }
            }
        }
    }

    fun recoverAutosave() {
        viewModelScope.launch(Dispatchers.IO) {
            val doc = projectRepository.loadAutosave() ?: run {
                withContext(Dispatchers.Main) {
                    _uiState.update { it.copy(statusMessage = "No autosave found") }
                }
                return@launch
            }
            withContext(Dispatchers.Main) {
                commitMutation { doc }
                _uiState.update {
                    it.copy(selectedLayerId = doc.layers.lastOrNull()?.id, statusMessage = "Autosave recovered")
                }
            }
        }
    }

    fun deleteProject(id: String) {
        viewModelScope.launch(Dispatchers.IO) {
            projectRepository.deleteProject(id)
            val projects = projectRepository.listProjects()
            withContext(Dispatchers.Main) {
                _uiState.update { it.copy(savedProjects = projects, statusMessage = "Project deleted") }
            }
        }
    }

    fun newBlankCanvas() {
        val s = _uiState.value.settings
        val doc = CanvasDocument(
            id = UUID.randomUUID().toString(),
            width = s.defaultCanvasWidth,
            height = s.defaultCanvasHeight
        )
        commitMutation { doc }
        _uiState.update {
            it.copy(selectedLayerId = doc.layers.firstOrNull()?.id, statusMessage = "New canvas created")
        }
    }

    fun exportToGallery(format: ExportFormat, quality: ExportQuality, width: Int, height: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isBusy = true) }
            val doc = _uiState.value.document
            val outW = (width * quality.scaleFactor).toInt().coerceIn(200, 4096)
            val outH = (height * quality.scaleFactor).toInt().coerceIn(200, 4096)
            val uri = when (format) {
                ExportFormat.PNG, ExportFormat.JPG -> {
                    val bmp = renderer.renderDocument(doc, outW, outH, forExport = true)
                    ExportHelper.saveToGallery(getApplication(), bmp, doc.name, format, quality.jpgQuality)
                }
                ExportFormat.SVG -> {
                    ExportHelper.saveSvg(getApplication(), doc, assetRepository, outW, outH)
                }
                ExportFormat.PDF -> {
                    ExportHelper.savePdf(getApplication(), doc, renderer, outW, outH)
                }
            }
            val location = when (format) {
                ExportFormat.PNG, ExportFormat.JPG -> "Gallery"
                ExportFormat.SVG, ExportFormat.PDF -> "Downloads/PixelLab"
            }
            withContext(Dispatchers.Main) {
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        activeDialog = ActiveDialog.None,
                        statusMessage = if (uri != null) {
                            "Saved ${outW}×${outH} ${format.extension.uppercase()} to $location"
                        } else {
                            "Could not save ${format.extension.uppercase()} file"
                        }
                    )
                }
            }
        }
    }

    fun shareCurrentDesign(
        format: ExportFormat = _uiState.value.settings.defaultExportFormat,
        quality: ExportQuality = _uiState.value.settings.defaultExportQuality
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isBusy = true) }
            val doc = _uiState.value.document
            val outW = (doc.width * quality.scaleFactor).toInt().coerceIn(320, 2048)
            val outH = (doc.height * quality.scaleFactor).toInt().coerceIn(320, 2048)
            withContext(Dispatchers.Main) {
                when (format) {
                    ExportFormat.PNG, ExportFormat.JPG -> {
                        val bmp = withContext(Dispatchers.IO) {
                            renderer.renderDocument(doc, outW, outH, forExport = true)
                        }
                        ExportHelper.shareBitmap(getApplication(), bmp, format, quality.jpgQuality)
                    }
                    ExportFormat.SVG -> {
                        val bytes = withContext(Dispatchers.IO) {
                            SvgExporter.generateSvg(doc, assetRepository, outW, outH).toByteArray(Charsets.UTF_8)
                        }
                        ExportHelper.shareBytes(getApplication(), bytes, doc.name, ExportFormat.SVG)
                    }
                    ExportFormat.PDF -> {
                        val bytes = withContext(Dispatchers.IO) {
                            ExportHelper.renderPdfBytes(doc, renderer, outW, outH)
                        }
                        ExportHelper.shareBytes(getApplication(), bytes, doc.name, ExportFormat.PDF)
                    }
                }
                _uiState.update { it.copy(isBusy = false) }
            }
        }
    }

    fun updateTextAlign(align: TextAlignMode) {
        updateSelectedLayer { it.copy(textAlign = align) }
    }

    fun resetActiveEffects() {
        commitMutation { it.copy(effects = CanvasEffects()) }
    }
}
