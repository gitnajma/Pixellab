package com.example.ui

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.Grid4x4
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.LayerType
import com.example.ui.components.AboutDialog
import com.example.ui.components.ColorPickerDialog
import com.example.ui.components.ExportImageDialog
import com.example.ui.components.FontPickerDialog
import com.example.ui.components.GradientMakerDialog
import com.example.ui.components.ImageSizeDialog
import com.example.ui.components.LayersPanelDialog
import com.example.ui.components.ProjectsBrowserDialog
import com.example.ui.components.QuotesBrowserDialog
import com.example.ui.components.SaveProjectDialog
import com.example.ui.components.ShapePickerDialog
import com.example.ui.components.StickerPickerDialog
import com.example.ui.components.StudioBottomDock
import com.example.ui.components.StudioCanvasView
import com.example.ui.components.StyleBrowserDialog
import com.example.ui.components.TextEditorDialog
import com.example.ui.theme.PixelAmber
import com.example.ui.theme.PixelBlue
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioOnSurface
import com.example.ui.theme.StudioOnSurfaceVariant
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.StudioVoid

@Composable
fun StudioScreen(vm: StudioViewModel) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.statusMessage) {
        state.statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            vm.clearStatusMessage()
        }
    }

    if (state.showSettings) {
        SettingsScreen(
            settings = state.settings,
            statusMessage = state.statusMessage,
            onClearStatusMessage = vm::clearStatusMessage,
            onUpdateSettings = vm::updateSettings,
            onResetSettings = vm::resetSettings,
            onBack = vm::closeSettings
        )
        return
    }

    // Back closes active dialog, draw mode, or sub-tool first
    BackHandler(enabled = state.activeDialog != ActiveDialog.None || state.isDrawMode || state.activeSubTool != null) {
        when {
            state.activeDialog != ActiveDialog.None -> vm.dismissDialog()
            state.isDrawMode -> vm.toggleDrawMode(false)
            state.activeSubTool != null -> vm.setActiveSubTool(null)
        }
    }

    // Zero-permission Photo Picker for importing image layers
    val pickImageLayerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) vm.importImageLayer(uri)
    }

    // Zero-permission Photo Picker for canvas background
    val pickBgImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) vm.setBackgroundFromGallery(uri)
    }

    // Document picker for importing custom .ttf/.otf fonts
    val pickFontLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val name = runCatching {
                context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                    if (c.moveToFirst()) c.getString(0) else null
                }
            }.getOrNull()
            vm.importCustomFont(uri, name)
        }
    }

    Scaffold(
        containerColor = StudioVoid,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { _ ->
        Column(modifier = Modifier.fillMaxSize()) {
            StudioTopBar(
                state = state,
                vm = vm,
                onAddGalleryImage = {
                    pickImageLayerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                }
            )

            if (state.isBusy) {
                LinearProgressIndicator(
                    color = PixelAmber,
                    trackColor = StudioSurfaceElevated,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
                val isWide = maxWidth >= 720.dp
                if (isWide) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        StudioCanvasView(
                            document = state.document,
                            renderer = vm.renderer,
                            selectedLayerId = state.selectedLayerId,
                            showGrid = state.showGrid,
                            snapToCenterEnabled = state.settings.snapToCenterEnabled,
                            isDrawMode = state.isDrawMode,
                            drawToolMode = state.drawToolMode,
                            drawColor = state.drawColor,
                            drawBrushSize = state.drawBrushSize,
                            onSelectLayer = vm::selectLayer,
                            onDoubleTapText = { vm.openDialog(ActiveDialog.TextEditor(it)) },
                            onBeginTransform = vm::pushUndoSnapshot,
                            onTransformLayer = { id, x, y, s, r ->
                                vm.updateLayerTransient(id) { it.copy(x = x, y = y, scale = s, rotation = r) }
                            },
                            onFinishStroke = vm::addDrawStroke,
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        )
                        StudioBottomDock(
                            state = state,
                            vm = vm,
                            onPickImageLayer = {
                                pickImageLayerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onPickBgImage = {
                                pickBgImageLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier.width(360.dp)
                        )
                    }
                } else {
                    Column(modifier = Modifier.fillMaxSize()) {
                        StudioCanvasView(
                            document = state.document,
                            renderer = vm.renderer,
                            selectedLayerId = state.selectedLayerId,
                            showGrid = state.showGrid,
                            snapToCenterEnabled = state.settings.snapToCenterEnabled,
                            isDrawMode = state.isDrawMode,
                            drawToolMode = state.drawToolMode,
                            drawColor = state.drawColor,
                            drawBrushSize = state.drawBrushSize,
                            onSelectLayer = vm::selectLayer,
                            onDoubleTapText = { vm.openDialog(ActiveDialog.TextEditor(it)) },
                            onBeginTransform = vm::pushUndoSnapshot,
                            onTransformLayer = { id, x, y, s, r ->
                                vm.updateLayerTransient(id) { it.copy(x = x, y = y, scale = s, rotation = r) }
                            },
                            onFinishStroke = vm::addDrawStroke,
                            modifier = Modifier.weight(1f)
                        )
                        StudioBottomDock(
                            state = state,
                            vm = vm,
                            onPickImageLayer = {
                                pickImageLayerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onPickBgImage = {
                                pickBgImageLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                        )
                    }
                }
            }
        }
    }

    // Active Modal Dialogs
    when (val dialog = state.activeDialog) {
        ActiveDialog.None -> Unit
        is ActiveDialog.TextEditor -> {
            val layer = state.document.layers.firstOrNull { it.id == dialog.layerId }
            TextEditorDialog(
                initialText = layer?.text ?: "",
                onDismiss = vm::dismissDialog,
                onConfirm = { newText ->
                    vm.updateSelectedLayer { it.copy(text = newText, label = newText.take(20)) }
                    vm.dismissDialog()
                }
            )
        }
        ActiveDialog.FontPicker -> {
            FontPickerDialog(
                fonts = state.fonts,
                selectedFontId = state.selectedLayer?.fontId ?: "system:space_grotesk",
                assets = vm.assetRepository,
                onPickFont = { fontId ->
                    vm.updateSelectedLayer { it.copy(fontId = fontId) }
                    vm.dismissDialog()
                },
                onImportFont = {
                    pickFontLauncher.launch(arrayOf("*/*"))
                },
                onDismiss = vm::dismissDialog
            )
        }
        ActiveDialog.StyleBrowser -> {
            StyleBrowserDialog(
                styles = state.textStyles,
                onPickStyle = vm::applyTextStyle,
                onDismiss = vm::dismissDialog
            )
        }
        ActiveDialog.StickerPicker -> {
            StickerPickerDialog(
                stickers = state.stickers,
                assets = vm.assetRepository,
                onPickSticker = vm::addStickerLayer,
                onDismiss = vm::dismissDialog
            )
        }
        ActiveDialog.ShapePicker -> {
            ShapePickerDialog(
                onPickShape = vm::addShapeLayer,
                onDismiss = vm::dismissDialog
            )
        }
        ActiveDialog.ImageSize -> {
            ImageSizeDialog(
                currentWidth = state.document.width,
                currentHeight = state.document.height,
                onApply = vm::setCanvasSize,
                onDismiss = vm::dismissDialog
            )
        }
        ActiveDialog.ExportImage -> {
            ExportImageDialog(
                docWidth = state.document.width,
                docHeight = state.document.height,
                defaultFormat = state.settings.defaultExportFormat,
                defaultQuality = state.settings.defaultExportQuality,
                isBusy = state.isBusy,
                onSaveGallery = vm::exportToGallery,
                onShare = vm::shareCurrentDesign,
                onDismiss = vm::dismissDialog
            )
        }
        ActiveDialog.SaveProject -> {
            SaveProjectDialog(
                initialName = state.document.name,
                onSave = vm::saveCurrentProject,
                onDismiss = vm::dismissDialog
            )
        }
        ActiveDialog.ProjectsBrowser -> {
            ProjectsBrowserDialog(
                projects = state.savedProjects,
                onOpen = vm::openProject,
                onDelete = vm::deleteProject,
                onRecoverAutosave = vm::recoverAutosave,
                onDismiss = vm::dismissDialog
            )
        }
        ActiveDialog.QuotesBrowser -> {
            QuotesBrowserDialog(
                quotes = state.quotes,
                favorites = state.favoriteQuotes,
                onApplyQuote = vm::applyQuoteToCanvas,
                onToggleFavorite = vm::toggleFavoriteQuote,
                onDismiss = vm::dismissDialog
            )
        }
        ActiveDialog.LayersPanel -> {
            LayersPanelDialog(
                layers = state.document.layers,
                selectedLayerId = state.selectedLayerId,
                onSelect = { id ->
                    vm.selectLayer(id)
                    vm.dismissDialog()
                },
                onToggleHide = vm::toggleLayerVisibility,
                onToggleLock = vm::toggleLayerLock,
                onDuplicate = vm::duplicateLayer,
                onDelete = vm::deleteLayer,
                onMoveOrder = vm::moveLayerOrder,
                onMergeSelected = vm::mergeLayers,
                onDismiss = vm::dismissDialog
            )
        }
        ActiveDialog.About -> AboutDialog(onDismiss = vm::dismissDialog)
        is ActiveDialog.ColorPicker -> {
            val initial = when (dialog.target) {
                ColorTarget.LAYER_FILL -> state.selectedLayer?.color ?: 0xFFFFFFFF
                ColorTarget.LAYER_STROKE -> state.selectedLayer?.stroke?.color ?: 0xFF000000
                ColorTarget.LAYER_SHADOW -> state.selectedLayer?.shadow?.color ?: 0xAA000000
                ColorTarget.LAYER_3D -> state.selectedLayer?.threeD?.color ?: 0xFF0A2444
                ColorTarget.TEXT_BG -> state.selectedLayer?.textBgColor ?: 0xCC007DE3
                ColorTarget.CANVAS_BG -> state.document.background.solidColor
                ColorTarget.VIGNETTE -> state.document.effects.vignetteColor
                ColorTarget.DRAW_BRUSH -> state.drawColor
                ColorTarget.LAYER_TINT -> state.selectedLayer?.tintColor ?: 0xFFFFC107
                ColorTarget.ERASE_COLOR -> state.selectedLayer?.eraseColorTarget ?: 0xFFFFFFFF
            }
            ColorPickerDialog(
                initialColor = initial,
                onApply = { c -> vm.applyPickedColor(dialog.target, c) },
                onDismiss = vm::dismissDialog
            )
        }
        is ActiveDialog.GradientMaker -> {
            val initial = if (dialog.target == ColorTarget.CANVAS_BG) {
                state.document.background.gradient
            } else {
                state.selectedLayer?.gradient ?: state.document.background.gradient
            }
            GradientMakerDialog(
                initialSpec = initial,
                onApply = { g -> vm.applyGradient(dialog.target, g) },
                onDismiss = vm::dismissDialog
            )
        }
    }
}

@Composable
private fun StudioTopBar(
    state: StudioUiState,
    vm: StudioViewModel,
    onAddGalleryImage: () -> Unit
) {
    var addMenuExpanded by remember { mutableStateOf(false) }
    var saveMenuExpanded by remember { mutableStateOf(false) }
    var moreMenuExpanded by remember { mutableStateOf(false) }

    Surface(
        color = StudioSurface,
        modifier = Modifier
            .fillMaxWidth()
            .border(width = 1.dp, color = StudioBorder)
    ) {
        Column(modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // + Add menu
                Box {
                    IconButton(onClick = { addMenuExpanded = true }, modifier = Modifier.testTag("btn_add_menu")) {
                        Icon(Icons.Default.Add, contentDescription = "Add object", tint = PixelAmber)
                    }
                    DropdownMenu(expanded = addMenuExpanded, onDismissRequest = { addMenuExpanded = false }) {
                        DropdownMenuItem(
                            text = { Text("Text") },
                            leadingIcon = { Icon(Icons.Default.TextFields, null) },
                            onClick = { addMenuExpanded = false; vm.addTextLayer("New Text", openEditor = true) }
                        )
                        DropdownMenuItem(
                            text = { Text("Current Date") },
                            leadingIcon = { Icon(Icons.Default.CalendarToday, null) },
                            onClick = { addMenuExpanded = false; vm.addCurrentDateLayer() }
                        )
                        DropdownMenuItem(
                            text = { Text("Sticker / Emoji") },
                            leadingIcon = { Icon(Icons.Default.EmojiEmotions, null) },
                            onClick = { addMenuExpanded = false; vm.openDialog(ActiveDialog.StickerPicker) }
                        )
                        DropdownMenuItem(
                            text = { Text("Shapes") },
                            leadingIcon = { Icon(Icons.Default.Category, null) },
                            onClick = { addMenuExpanded = false; vm.openDialog(ActiveDialog.ShapePicker) }
                        )
                        DropdownMenuItem(
                            text = { Text("From Gallery") },
                            leadingIcon = { Icon(Icons.Default.AddPhotoAlternate, null) },
                            onClick = { addMenuExpanded = false; onAddGalleryImage() }
                        )
                        DropdownMenuItem(
                            text = { Text("Draw") },
                            leadingIcon = { Icon(Icons.Default.Brush, null) },
                            onClick = { addMenuExpanded = false; vm.toggleDrawMode(true) }
                        )
                    }
                }

                // Save menu
                Box {
                    IconButton(onClick = { saveMenuExpanded = true }, modifier = Modifier.testTag("btn_save_menu")) {
                        Icon(Icons.Default.Save, contentDescription = "Save", tint = StudioOnSurface)
                    }
                    DropdownMenu(expanded = saveMenuExpanded, onDismissRequest = { saveMenuExpanded = false }) {
                        DropdownMenuItem(
                            text = { Text("Save as Project") },
                            leadingIcon = { Icon(Icons.Default.FolderOpen, null) },
                            onClick = { saveMenuExpanded = false; vm.openDialog(ActiveDialog.SaveProject) }
                        )
                        DropdownMenuItem(
                            text = { Text("Export (PNG/JPG/SVG/PDF)") },
                            leadingIcon = { Icon(Icons.Default.Download, null) },
                            onClick = { saveMenuExpanded = false; vm.openDialog(ActiveDialog.ExportImage) }
                        )
                    }
                }

                IconButton(onClick = { vm.shareCurrentDesign() }, modifier = Modifier.testTag("btn_share")) {
                    Icon(Icons.Default.Share, contentDescription = "Share", tint = StudioOnSurface)
                }

                IconButton(onClick = { vm.openDialog(ActiveDialog.QuotesBrowser) }, modifier = Modifier.testTag("btn_quotes")) {
                    Icon(Icons.Default.FormatQuote, contentDescription = "Quotes", tint = StudioOnSurface)
                }

                Spacer(Modifier.weight(1f))

                // Undo / Redo / Grid / Layers / More
                IconButton(
                    onClick = vm::undo,
                    enabled = state.undoCount > 0,
                    modifier = Modifier.testTag("btn_undo")
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.Undo,
                        contentDescription = "Undo",
                        tint = if (state.undoCount > 0) StudioOnSurface else StudioOnSurfaceVariant.copy(alpha = 0.35f)
                    )
                }
                IconButton(
                    onClick = vm::redo,
                    enabled = state.redoCount > 0,
                    modifier = Modifier.testTag("btn_redo")
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.Redo,
                        contentDescription = "Redo",
                        tint = if (state.redoCount > 0) StudioOnSurface else StudioOnSurfaceVariant.copy(alpha = 0.35f)
                    )
                }
                IconButton(onClick = vm::toggleGrid, modifier = Modifier.testTag("btn_grid")) {
                    Icon(
                        Icons.Default.Grid4x4,
                        contentDescription = "Toggle grid",
                        tint = if (state.showGrid) PixelAmber else StudioOnSurface
                    )
                }
                IconButton(onClick = { vm.openDialog(ActiveDialog.LayersPanel) }, modifier = Modifier.testTag("btn_layers")) {
                    Icon(Icons.Default.Layers, contentDescription = "Layers", tint = PixelBlue)
                }
                Box {
                    IconButton(onClick = { moreMenuExpanded = true }, modifier = Modifier.testTag("btn_more")) {
                        Icon(Icons.Default.MoreVert, contentDescription = "More", tint = StudioOnSurface)
                    }
                    DropdownMenu(expanded = moreMenuExpanded, onDismissRequest = { moreMenuExpanded = false }) {
                        DropdownMenuItem(
                            text = { Text("Image Size") },
                            leadingIcon = { Icon(Icons.Default.AspectRatio, null) },
                            onClick = { moreMenuExpanded = false; vm.openDialog(ActiveDialog.ImageSize) }
                        )
                        DropdownMenuItem(
                            text = { Text("My Projects") },
                            leadingIcon = { Icon(Icons.Default.FolderOpen, null) },
                            onClick = { moreMenuExpanded = false; vm.openDialog(ActiveDialog.ProjectsBrowser) }
                        )
                        DropdownMenuItem(
                            text = { Text("New Canvas") },
                            leadingIcon = { Icon(Icons.Default.Refresh, null) },
                            onClick = { moreMenuExpanded = false; vm.newBlankCanvas() }
                        )
                        DropdownMenuItem(
                            text = { Text("Settings") },
                            leadingIcon = { Icon(Icons.Default.Settings, null) },
                            onClick = { moreMenuExpanded = false; vm.openSettings() },
                            modifier = Modifier.testTag("menu_settings")
                        )
                        DropdownMenuItem(
                            text = { Text("About PixelLab") },
                            leadingIcon = { Icon(Icons.Default.Info, null) },
                            onClick = { moreMenuExpanded = false; vm.openDialog(ActiveDialog.About) }
                        )
                    }
                }
            }

            // Secondary quick-action strip when a layer is selected (matches classic PixelLab top edit bar)
            val sel = state.selectedLayer
            if (sel != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(StudioVoid.copy(alpha = 0.65f))
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 10.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        color = StudioSurfaceElevated,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = sel.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = PixelAmber,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    if (sel.type == LayerType.TEXT) {
                        IconButton(onClick = { vm.openDialog(ActiveDialog.TextEditor(sel.id)) }) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit text", tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                    }
                    IconButton(onClick = { vm.deleteLayer(sel.id) }) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "Delete selected layer", tint = StudioOnSurfaceVariant, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}
