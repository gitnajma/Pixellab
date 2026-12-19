package com.example.ui.components

import android.graphics.BitmapFactory
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.AlignHorizontalLeft
import androidx.compose.material.icons.automirrored.filled.AlignHorizontalRight
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.FormatAlignLeft
import androidx.compose.material.icons.automirrored.filled.FormatAlignRight
import androidx.compose.material.icons.automirrored.filled.RotateLeft
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.CropOriginal
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.FilterVintage
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.FlipToBack
import androidx.compose.material.icons.filled.FlipToFront
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.FontDownload
import androidx.compose.material.icons.filled.FormatAlignCenter
import androidx.compose.material.icons.filled.FormatBold
import androidx.compose.material.icons.filled.FormatColorFill
import androidx.compose.material.icons.filled.FormatItalic
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.FormatStrikethrough
import androidx.compose.material.icons.filled.FormatUnderlined
import androidx.compose.material.icons.filled.Gradient
import androidx.compose.material.icons.filled.Grain
import androidx.compose.material.icons.filled.Hexagon
import androidx.compose.material.icons.filled.InvertColors
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LinearScale
import androidx.compose.material.icons.filled.Opacity
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RoundedCorner
import androidx.compose.material.icons.filled.SpaceBar
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Texture
import androidx.compose.material.icons.filled.Rotate90DegreesCcw
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material.icons.filled.ViewStream
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.BackgroundMode
import com.example.model.CanvasBackground
import com.example.model.CanvasLayer
import com.example.model.DrawToolMode
import com.example.model.LayerType
import com.example.model.PresetTemplate
import com.example.model.StudioPalettes
import com.example.model.StudioTab
import com.example.model.TextAlignMode
import com.example.ui.ActiveDialog
import com.example.ui.ColorTarget
import com.example.ui.StudioUiState
import com.example.ui.StudioViewModel
import com.example.ui.theme.PixelAmber
import com.example.ui.theme.PixelBlue
import com.example.ui.theme.PixelBlueContainer
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioOnSurface
import com.example.ui.theme.StudioOnSurfaceVariant
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.StudioSurfaceHighest
import com.example.ui.theme.StudioVoid
import kotlin.math.roundToInt

@Composable
fun StudioBottomDock(
    state: StudioUiState,
    vm: StudioViewModel,
    onPickImageLayer: () -> Unit,
    onPickBgImage: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(StudioSurface)
            .border(width = 1.dp, color = StudioBorder)
    ) {
        // Expandable inline sub-tool inspector
        AnimatedVisibility(
            visible = state.activeSubTool != null,
            enter = expandVertically(),
            exit = shrinkVertically()
        ) {
            SubToolInspector(state = state, vm = vm)
        }

        // Contextual horizontal tool strip for active tab
        when (state.activeTab) {
            StudioTab.PRESETS -> PresetsToolbar(
                presets = state.presets,
                onApplyPreset = vm::applyPreset,
                onOpenProjects = { vm.openDialog(ActiveDialog.ProjectsBrowser) },
                onNewCanvas = vm::newBlankCanvas
            )
            StudioTab.TEXT -> TextToolbar(state = state, vm = vm)
            StudioTab.OBJECTS -> ObjectsToolbar(
                state = state,
                vm = vm,
                onPickImageLayer = onPickImageLayer
            )
            StudioTab.BACKGROUND -> BackgroundToolbar(
                state = state,
                vm = vm,
                onPickBgImage = onPickBgImage
            )
            StudioTab.EFFECTS -> EffectsToolbar(state = state, vm = vm)
        }

        // 5-Tab Studio Navigation Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(StudioVoid)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 4.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            StudioNavTab(
                icon = Icons.Default.Style,
                label = "Presets",
                selected = state.activeTab == StudioTab.PRESETS,
                tag = "tab_presets",
                onClick = { vm.selectTab(StudioTab.PRESETS) }
            )
            StudioNavTab(
                icon = Icons.Default.TextFields,
                label = "Text",
                selected = state.activeTab == StudioTab.TEXT,
                tag = "tab_text",
                onClick = { vm.selectTab(StudioTab.TEXT) }
            )
            StudioNavTab(
                icon = Icons.Default.Hexagon,
                label = "Elements",
                selected = state.activeTab == StudioTab.OBJECTS,
                tag = "tab_objects",
                onClick = { vm.selectTab(StudioTab.OBJECTS) }
            )
            StudioNavTab(
                icon = Icons.Default.Wallpaper,
                label = "Canvas",
                selected = state.activeTab == StudioTab.BACKGROUND,
                tag = "tab_background",
                onClick = { vm.selectTab(StudioTab.BACKGROUND) }
            )
            StudioNavTab(
                icon = Icons.Default.AutoAwesome,
                label = "Effects",
                selected = state.activeTab == StudioTab.EFFECTS,
                tag = "tab_effects",
                onClick = { vm.selectTab(StudioTab.EFFECTS) }
            )
        }
    }
}

@Composable
private fun StudioNavTab(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit
) {
    val bg = if (selected) PixelBlueContainer else Color.Transparent
    val tint = if (selected) PixelAmber else StudioOnSurfaceVariant
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .testTag(tag),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) StudioOnSurface else StudioOnSurfaceVariant,
            maxLines = 1
        )
    }
}

@Composable
fun ToolActionButton(
    icon: ImageVector,
    label: String,
    active: Boolean = false,
    tag: String = "",
    onClick: () -> Unit
) {
    val tint = if (active) PixelAmber else StudioOnSurface
    Column(
        modifier = Modifier
            .width(64.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (active) StudioSurfaceHighest else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp)
            .then(if (tag.isNotEmpty()) Modifier.testTag(tag) else Modifier),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(21.dp))
        Spacer(Modifier.height(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (active) PixelAmber else StudioOnSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PresetsToolbar(
    presets: List<PresetTemplate>,
    onApplyPreset: (PresetTemplate) -> Unit,
    onOpenProjects: () -> Unit,
    onNewCanvas: () -> Unit
) {
    val context = LocalContext.current
    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .background(StudioSurfaceElevated)
            .padding(vertical = 8.dp),
        contentPadding = PaddingValues(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        item {
            Column(
                modifier = Modifier
                    .size(width = 68.dp, height = 64.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(PixelBlueContainer)
                    .border(1.dp, PixelBlue, RoundedCornerShape(10.dp))
                    .clickable(onClick = onOpenProjects)
                    .testTag("btn_my_projects"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Default.FolderOpen, contentDescription = "My Projects", tint = PixelAmber, modifier = Modifier.size(22.dp))
                Spacer(Modifier.height(2.dp))
                Text("Projects", style = MaterialTheme.typography.labelMedium, color = StudioOnSurface)
            }
        }
        item {
            Column(
                modifier = Modifier
                    .size(width = 60.dp, height = 64.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(StudioSurfaceHighest)
                    .clickable(onClick = onNewCanvas)
                    .testTag("btn_new_canvas"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Default.Refresh, contentDescription = "New Canvas", tint = StudioOnSurface, modifier = Modifier.size(20.dp))
                Spacer(Modifier.height(2.dp))
                Text("Blank", style = MaterialTheme.typography.labelMedium, color = StudioOnSurfaceVariant)
            }
        }
        items(presets, key = { it.id }) { preset ->
            val bmp = remember(preset.thumbAssetPath) {
                preset.thumbAssetPath?.let { path ->
                    runCatching {
                        context.assets.open(path).use { BitmapFactory.decodeStream(it) }
                    }.getOrNull()
                }
            }
            Column(
                modifier = Modifier
                    .width(68.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(StudioSurfaceHighest)
                    .border(1.dp, StudioBorder, RoundedCornerShape(10.dp))
                    .clickable { onApplyPreset(preset) }
                    .padding(bottom = 4.dp)
                    .testTag("preset_${preset.id}"),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = preset.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .clip(RoundedCornerShape(topStart = 9.dp, topEnd = 9.dp))
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .background(Color(preset.background.gradient.startColor))
                    )
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = preset.name,
                    style = MaterialTheme.typography.labelMedium,
                    color = StudioOnSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun TextToolbar(state: StudioUiState, vm: StudioViewModel) {
    val selText = state.selectedLayer?.takeIf { it.type == LayerType.TEXT }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(StudioSurfaceElevated)
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        ToolActionButton(Icons.Default.TextFields, "Add Text", tag = "tool_add_text") {
            vm.addTextLayer("New Text", openEditor = true)
        }
        ToolActionButton(Icons.Default.Style, "Styles", tag = "tool_text_styles") {
            vm.openDialog(ActiveDialog.StyleBrowser)
        }
        if (selText != null) {
            ToolActionButton(Icons.Default.Edit, "Edit", tag = "tool_edit_text") {
                vm.openDialog(ActiveDialog.TextEditor(selText.id))
            }
            ToolActionButton(Icons.Default.FormatQuote, "Quotes") {
                vm.openDialog(ActiveDialog.QuotesBrowser)
            }
            ToolActionButton(Icons.Default.ContentCopy, "Copy") {
                vm.duplicateLayer(selText.id)
            }
            ToolActionButton(Icons.Default.Delete, "Delete") {
                vm.deleteLayer(selText.id)
            }
            ToolActionButton(Icons.Default.FlipToFront, "Front") {
                vm.bringLayerToFront(selText.id)
            }
            ToolActionButton(Icons.Default.FlipToBack, "Back") {
                vm.sendLayerToBack(selText.id)
            }
            ToolActionButton(Icons.Default.OpenWith, "Position", active = state.activeSubTool == "position") {
                vm.setActiveSubTool("position")
            }
            ToolActionButton(Icons.Default.CenterFocusStrong, "Rel Pos", active = state.activeSubTool == "rel_pos") {
                vm.setActiveSubTool("rel_pos")
            }
            ToolActionButton(Icons.Default.FormatSize, "Size", active = state.activeSubTool == "size") {
                vm.setActiveSubTool("size")
            }
            ToolActionButton(Icons.Default.Palette, "Color", active = state.activeSubTool == "color") {
                vm.setActiveSubTool("color")
            }
            ToolActionButton(Icons.Default.Gradient, "Gradient") {
                vm.openDialog(ActiveDialog.GradientMaker(ColorTarget.LAYER_FILL))
            }
            ToolActionButton(Icons.Default.Opacity, "Opacity", active = state.activeSubTool == "opacity") {
                vm.setActiveSubTool("opacity")
            }
            ToolActionButton(Icons.AutoMirrored.Filled.RotateRight, "Rotate", active = state.activeSubTool == "rotate") {
                vm.setActiveSubTool("rotate")
            }
            ToolActionButton(Icons.Default.Rotate90DegreesCcw, "3D Rot", active = state.activeSubTool == "rotate3d") {
                vm.setActiveSubTool("rotate3d")
            }
            ToolActionButton(Icons.Default.FontDownload, "Font", tag = "tool_font_picker") {
                vm.openDialog(ActiveDialog.FontPicker)
            }
            ToolActionButton(Icons.Default.FormatBold, "Style", active = state.activeSubTool == "text_style") {
                vm.setActiveSubTool("text_style")
            }
            ToolActionButton(Icons.Default.LinearScale, "Curve", active = state.activeSubTool == "curve") {
                vm.setActiveSubTool("curve")
            }
            ToolActionButton(Icons.Default.FormatColorFill, "Backgrd", active = state.activeSubTool == "text_bg") {
                vm.setActiveSubTool("text_bg")
            }
            ToolActionButton(Icons.Default.FormatAlignCenter, "Align", active = state.activeSubTool == "align") {
                vm.setActiveSubTool("align")
            }
            ToolActionButton(Icons.Default.SpaceBar, "Spacing", active = state.activeSubTool == "spacing") {
                vm.setActiveSubTool("spacing")
            }
            ToolActionButton(Icons.Default.RoundedCorner, "Stroke", active = state.activeSubTool == "stroke") {
                vm.setActiveSubTool("stroke")
            }
            ToolActionButton(Icons.Default.BlurOn, "Shadow", active = state.activeSubTool == "shadow") {
                vm.setActiveSubTool("shadow")
            }
            ToolActionButton(Icons.Default.AutoFixHigh, "Emboss", active = selText.embossEnabled) {
                vm.updateSelectedLayer { it.copy(embossEnabled = !it.embossEnabled) }
            }
            ToolActionButton(Icons.Default.ViewInAr, "3D Text", active = state.activeSubTool == "three_d") {
                vm.setActiveSubTool("three_d")
            }
            ToolActionButton(Icons.Default.Flip, "Reflect", active = selText.reflectionEnabled) {
                vm.updateSelectedLayer { it.copy(reflectionEnabled = !it.reflectionEnabled) }
            }
        }
    }
}

@Composable
private fun ObjectsToolbar(
    state: StudioUiState,
    vm: StudioViewModel,
    onPickImageLayer: () -> Unit
) {
    val sel = state.selectedLayer?.takeIf { it.type != LayerType.TEXT }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(StudioSurfaceElevated)
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        ToolActionButton(Icons.Default.EmojiEmotions, "Stickers", tag = "tool_stickers") {
            vm.openDialog(ActiveDialog.StickerPicker)
        }
        ToolActionButton(Icons.Default.AddPhotoAlternate, "Import", tag = "tool_import_image") {
            onPickImageLayer()
        }
        ToolActionButton(Icons.Default.Brush, "Draw", active = state.isDrawMode, tag = "tool_draw") {
            vm.toggleDrawMode(!state.isDrawMode)
        }
        ToolActionButton(Icons.Default.Category, "Shapes", tag = "tool_shapes") {
            vm.openDialog(ActiveDialog.ShapePicker)
        }
        if (sel != null) {
            ToolActionButton(Icons.Default.ContentCopy, "Copy") { vm.duplicateLayer(sel.id) }
            ToolActionButton(Icons.Default.Delete, "Delete") { vm.deleteLayer(sel.id) }
            ToolActionButton(Icons.Default.FlipToFront, "Front") { vm.bringLayerToFront(sel.id) }
            ToolActionButton(Icons.Default.FlipToBack, "Back") { vm.sendLayerToBack(sel.id) }
            ToolActionButton(Icons.Default.OpenWith, "Position", active = state.activeSubTool == "position") {
                vm.setActiveSubTool("position")
            }
            ToolActionButton(Icons.Default.FormatSize, "Size", active = state.activeSubTool == "size") {
                vm.setActiveSubTool("size")
            }
            if (sel.type == LayerType.SHAPE) {
                ToolActionButton(Icons.Default.Palette, "Color", active = state.activeSubTool == "color") {
                    vm.setActiveSubTool("color")
                }
                ToolActionButton(Icons.Default.Gradient, "Gradient") {
                    vm.openDialog(ActiveDialog.GradientMaker(ColorTarget.LAYER_FILL))
                }
            }
            if (sel.type == LayerType.IMAGE || sel.type == LayerType.STICKER) {
                ToolActionButton(Icons.Default.InvertColors, "Tint", active = sel.tintEnabled) {
                    vm.openDialog(ActiveDialog.ColorPicker(ColorTarget.LAYER_TINT))
                }
                ToolActionButton(Icons.Default.AutoFixHigh, "Erase BG", active = state.activeSubTool == "erase_color") {
                    vm.setActiveSubTool("erase_color")
                }
                ToolActionButton(Icons.Default.Crop, "Circle", active = sel.cropCircle) {
                    vm.updateSelectedLayer { it.copy(cropCircle = !it.cropCircle) }
                }
            }
            ToolActionButton(Icons.Default.Flip, "Flip H", active = sel.flipH) {
                vm.updateSelectedLayer { it.copy(flipH = !it.flipH) }
            }
            ToolActionButton(Icons.Default.Opacity, "Opacity", active = state.activeSubTool == "opacity") {
                vm.setActiveSubTool("opacity")
            }
            ToolActionButton(Icons.AutoMirrored.Filled.RotateRight, "Rotate", active = state.activeSubTool == "rotate") {
                vm.setActiveSubTool("rotate")
            }
            ToolActionButton(Icons.Default.Rotate90DegreesCcw, "3D Rot", active = state.activeSubTool == "rotate3d") {
                vm.setActiveSubTool("rotate3d")
            }
            ToolActionButton(Icons.Default.RoundedCorner, "Stroke", active = state.activeSubTool == "stroke") {
                vm.setActiveSubTool("stroke")
            }
            ToolActionButton(Icons.Default.BlurOn, "Shadow", active = state.activeSubTool == "shadow") {
                vm.setActiveSubTool("shadow")
            }
        }
    }
}

@Composable
private fun BackgroundToolbar(
    state: StudioUiState,
    vm: StudioViewModel,
    onPickBgImage: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(StudioSurfaceElevated)
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        ToolActionButton(Icons.Default.ColorLens, "Color", active = state.activeSubTool == "bg_color") {
            vm.setActiveSubTool("bg_color")
        }
        ToolActionButton(Icons.Default.Gradient, "Gradient") {
            vm.openDialog(ActiveDialog.GradientMaker(ColorTarget.CANVAS_BG))
        }
        ToolActionButton(
            Icons.Default.Grain,
            "Transparent",
            active = state.document.background.mode == BackgroundMode.TRANSPARENT
        ) {
            vm.setBackground(CanvasBackground(mode = BackgroundMode.TRANSPARENT))
        }
        ToolActionButton(Icons.Default.AspectRatio, "Image Size", tag = "tool_image_size") {
            vm.openDialog(ActiveDialog.ImageSize)
        }
        ToolActionButton(Icons.Default.PhotoLibrary, "Gallery") {
            onPickBgImage()
        }
        if (state.bgAssets.isNotEmpty()) {
            ToolActionButton(Icons.Default.CropOriginal, "Textures", active = state.activeSubTool == "bg_assets") {
                vm.setActiveSubTool("bg_assets")
            }
        }
    }
}

@Composable
private fun EffectsToolbar(state: StudioUiState, vm: StudioViewModel) {
    val fx = state.document.effects
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(StudioSurfaceElevated)
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        ToolActionButton(Icons.AutoMirrored.Filled.RotateRight, "Rotate 90°") {
            vm.updateEffects(recordHistory = true) { it.copy(rotation = (it.rotation + 90) % 360) }
        }
        ToolActionButton(Icons.Default.FilterVintage, "Vignette", active = state.activeSubTool == "vignette") {
            vm.setActiveSubTool("vignette")
        }
        ToolActionButton(Icons.Default.Grain, "Noise", active = state.activeSubTool == "noise") {
            vm.setActiveSubTool("noise")
        }
        ToolActionButton(Icons.Default.ViewStream, "Stripes", active = state.activeSubTool == "stripes") {
            vm.setActiveSubTool("stripes")
        }
        ToolActionButton(Icons.Default.Brightness6, "Brightness", active = state.activeSubTool == "brightness") {
            vm.setActiveSubTool("brightness")
        }
        ToolActionButton(Icons.Default.Contrast, "Contrast", active = state.activeSubTool == "contrast") {
            vm.setActiveSubTool("contrast")
        }
        ToolActionButton(Icons.Default.Tune, "Hue", active = state.activeSubTool == "hue") {
            vm.setActiveSubTool("hue")
        }
        ToolActionButton(Icons.Default.Texture, "Saturation", active = state.activeSubTool == "saturation") {
            vm.setActiveSubTool("saturation")
        }
        if (fx.brightness != 0f || fx.contrast != 0f || fx.hue != 0f || fx.saturation != 0f ||
            fx.vignetteEnabled || fx.noiseEnabled || fx.stripesEnabled || fx.rotation != 0
        ) {
            ToolActionButton(Icons.Default.Refresh, "Reset FX") {
                vm.resetActiveEffects()
            }
        }
    }
}

@Composable
private fun SubToolInspector(state: StudioUiState, vm: StudioViewModel) {
    val tool = state.activeSubTool ?: return
    val layer = state.selectedLayer
    Surface(
        color = StudioSurfaceHighest,
        modifier = Modifier
            .fillMaxWidth()
            .border(width = 1.dp, color = StudioBorder)
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = tool.replace('_', ' ').uppercase(),
                    style = MaterialTheme.typography.labelLarge,
                    color = PixelAmber
                )
                IconButton(onClick = {
                    if (tool == "draw") vm.toggleDrawMode(false) else vm.setActiveSubTool(null)
                }) {
                    Icon(Icons.Default.Close, contentDescription = "Close tool", tint = StudioOnSurfaceVariant, modifier = Modifier.size(20.dp))
                }
            }

            when (tool) {
                "draw" -> DrawSubControls(state, vm)
                "position" -> if (layer != null) PositionNudgeControls(vm)
                "rel_pos" -> if (layer != null) RelativePositionControls(vm)
                "size" -> if (layer != null) SizeSubControls(layer, vm)
                "color" -> if (layer != null) ColorSwatchesStrip(
                    selectedColor = layer.color,
                    onPick = { vm.updateSelectedLayer { l -> l.copy(color = it, useGradient = false) } },
                    onMore = { vm.openDialog(ActiveDialog.ColorPicker(ColorTarget.LAYER_FILL)) }
                )
                "bg_color" -> ColorSwatchesStrip(
                    selectedColor = state.document.background.solidColor,
                    onPick = { vm.setBackground(CanvasBackground(BackgroundMode.SOLID, solidColor = it)) },
                    onMore = { vm.openDialog(ActiveDialog.ColorPicker(ColorTarget.CANVAS_BG)) }
                )
                "bg_assets" -> BgAssetsStrip(state, vm)
                "opacity" -> if (layer != null) LabeledSlider("Opacity", layer.opacity * 100f, 5f..100f, "%") { v ->
                    vm.updateSelectedLayer(recordHistory = false) { it.copy(opacity = v / 100f) }
                }
                "rotate" -> if (layer != null) LabeledSlider("Angle", layer.rotation, -180f..180f, "°") { v ->
                    vm.updateSelectedLayer(recordHistory = false) { it.copy(rotation = v) }
                }
                "rotate3d" -> if (layer != null) {
                    LabeledSlider("X-Axis", layer.rotateX, -65f..65f, "°") { v ->
                        vm.updateSelectedLayer(recordHistory = false) { it.copy(rotateX = v) }
                    }
                    LabeledSlider("Y-Axis", layer.rotateY, -65f..65f, "°") { v ->
                        vm.updateSelectedLayer(recordHistory = false) { it.copy(rotateY = v) }
                    }
                }
                "text_style" -> if (layer != null) TextStyleToggleRow(layer, vm)
                "curve" -> if (layer != null) LabeledSlider("Bend", layer.curveDegrees, -180f..180f, "°") { v ->
                    vm.updateSelectedLayer(recordHistory = false) { it.copy(curveDegrees = v) }
                }
                "text_bg" -> if (layer != null) TextBgControls(layer, vm)
                "align" -> if (layer != null) TextAlignRow(layer, vm)
                "spacing" -> if (layer != null) {
                    LabeledSlider("Letter Spacing", layer.letterSpacing * 100f, -5f..45f, "") { v ->
                        vm.updateSelectedLayer(recordHistory = false) { it.copy(letterSpacing = v / 100f) }
                    }
                    LabeledSlider("Line Height", layer.lineSpacing * 100f, 80f..220f, "%") { v ->
                        vm.updateSelectedLayer(recordHistory = false) { it.copy(lineSpacing = v / 100f) }
                    }
                }
                "stroke" -> if (layer != null) StrokeSubControls(layer, vm)
                "shadow" -> if (layer != null) ShadowSubControls(layer, vm)
                "three_d" -> if (layer != null) ThreeDSubControls(layer, vm)
                "erase_color" -> if (layer != null) EraseColorSubControls(layer, vm)
                "vignette" -> EffectToggleSlider(
                    "Enable Vignette",
                    state.document.effects.vignetteEnabled,
                    state.document.effects.vignetteAlpha * 100f,
                    onToggle = { on -> vm.updateEffects(true) { it.copy(vignetteEnabled = on) } },
                    onSlide = { v -> vm.updateEffects(false) { it.copy(vignetteAlpha = v / 100f) } }
                )
                "noise" -> EffectToggleSlider(
                    "Enable Noise Texture",
                    state.document.effects.noiseEnabled,
                    state.document.effects.noiseAlpha * 100f,
                    onToggle = { on -> vm.updateEffects(true) { it.copy(noiseEnabled = on) } },
                    onSlide = { v -> vm.updateEffects(false) { it.copy(noiseAlpha = v / 100f) } }
                )
                "stripes" -> EffectToggleSlider(
                    "Enable Stripes Overlay",
                    state.document.effects.stripesEnabled,
                    state.document.effects.stripesAlpha * 100f,
                    onToggle = { on -> vm.updateEffects(true) { it.copy(stripesEnabled = on) } },
                    onSlide = { v -> vm.updateEffects(false) { it.copy(stripesAlpha = v / 100f) } }
                )
                "brightness" -> LabeledSlider("Brightness", state.document.effects.brightness, -100f..100f, "") { v ->
                    vm.updateEffects(false) { it.copy(brightness = v) }
                }
                "contrast" -> LabeledSlider("Contrast", state.document.effects.contrast, -60f..100f, "") { v ->
                    vm.updateEffects(false) { it.copy(contrast = v) }
                }
                "hue" -> LabeledSlider("Hue Shift", state.document.effects.hue, -180f..180f, "°") { v ->
                    vm.updateEffects(false) { it.copy(hue = v) }
                }
                "saturation" -> LabeledSlider("Saturation", state.document.effects.saturation, -100f..100f, "") { v ->
                    vm.updateEffects(false) { it.copy(saturation = v) }
                }
            }
        }
    }
}

@Composable
private fun LabeledSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    suffix: String,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = StudioOnSurfaceVariant)
            Text("${value.roundToInt()}$suffix", style = MaterialTheme.typography.labelSmall, color = StudioOnSurface)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = PixelAmber,
                activeTrackColor = PixelBlue,
                inactiveTrackColor = StudioBorder
            ),
            modifier = Modifier.height(34.dp)
        )
    }
}

@Composable
private fun ColorSwatchesStrip(
    selectedColor: Long,
    onPick: (Long) -> Unit,
    onMore: () -> Unit
) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        item {
            Surface(
                color = PixelBlueContainer,
                shape = CircleShape,
                modifier = Modifier
                    .size(48.dp)
                    .clickable(onClick = onMore)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Palette, contentDescription = "Custom Color", tint = PixelAmber, modifier = Modifier.size(20.dp))
                }
            }
        }
        items(StudioPalettes.swatches.solids) { hex ->
            val selected = hex == selectedColor
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(Color(hex))
                    .border(
                        width = if (selected) 3.dp else 1.dp,
                        color = if (selected) PixelAmber else StudioBorder,
                        shape = CircleShape
                    )
                    .clickable { onPick(hex) }
            )
        }
    }
}

@Composable
private fun BgAssetsStrip(state: StudioUiState, vm: StudioViewModel) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items(state.bgAssets) { path ->
            val bmp = remember(path) { vm.assetRepository.loadBitmapFromAsset(path, 256) }
            Box(
                modifier = Modifier
                    .size(width = 80.dp, height = 54.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .border(1.dp, StudioBorder, RoundedCornerShape(8.dp))
                    .clickable {
                        vm.setBackground(CanvasBackground(BackgroundMode.IMAGE_ASSET, assetPath = path))
                    }
            ) {
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = path,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxWidth().height(54.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SizeSubControls(layer: CanvasLayer, vm: StudioViewModel) {
    if (layer.type == LayerType.TEXT) {
        LabeledSlider("Font Size", layer.textSize, 20f..220f, "px") { v ->
            vm.updateSelectedLayer(false) { it.copy(textSize = v) }
        }
    } else {
        LabeledSlider("Scale", layer.scale * 100f, 25f..300f, "%") { v ->
            vm.updateSelectedLayer(false) { it.copy(scale = v / 100f) }
        }
    }
}

@Composable
private fun PositionNudgeControls(vm: StudioViewModel) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        IconButton(onClick = { vm.updateSelectedLayer { it.copy(x = (it.x - 0.02f).coerceIn(0f, 1f)) } }) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Move Left", tint = StudioOnSurface)
        }
        IconButton(onClick = { vm.updateSelectedLayer { it.copy(y = (it.y - 0.02f).coerceIn(0f, 1f)) } }) {
            Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Move Up", tint = StudioOnSurface)
        }
        IconButton(onClick = { vm.updateSelectedLayer { it.copy(y = (it.y + 0.02f).coerceIn(0f, 1f)) } }) {
            Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Move Down", tint = StudioOnSurface)
        }
        IconButton(onClick = { vm.updateSelectedLayer { it.copy(x = (it.x + 0.02f).coerceIn(0f, 1f)) } }) {
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Move Right", tint = StudioOnSurface)
        }
    }
}

@Composable
private fun RelativePositionControls(vm: StudioViewModel) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        IconButton(onClick = { vm.alignSelectedLayerRelative(0.18f, null) }) {
            Icon(Icons.AutoMirrored.Filled.AlignHorizontalLeft, contentDescription = "Snap Left", tint = StudioOnSurface)
        }
        IconButton(onClick = { vm.alignSelectedLayerRelative(0.5f, null) }) {
            Icon(Icons.Default.FormatAlignCenter, contentDescription = "Center H", tint = PixelAmber)
        }
        IconButton(onClick = { vm.alignSelectedLayerRelative(0.82f, null) }) {
            Icon(Icons.AutoMirrored.Filled.AlignHorizontalRight, contentDescription = "Snap Right", tint = StudioOnSurface)
        }
        IconButton(onClick = { vm.alignSelectedLayerRelative(null, 0.16f) }) {
            Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Snap Top", tint = StudioOnSurface)
        }
        IconButton(onClick = { vm.alignSelectedLayerRelative(null, 0.5f) }) {
            Icon(Icons.Default.CenterFocusStrong, contentDescription = "Center V", tint = PixelAmber)
        }
        IconButton(onClick = { vm.alignSelectedLayerRelative(null, 0.84f) }) {
            Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Snap Bottom", tint = StudioOnSurface)
        }
    }
}

@Composable
private fun TextStyleToggleRow(layer: CanvasLayer, vm: StudioViewModel) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
            selected = layer.isBold,
            onClick = { vm.updateSelectedLayer { it.copy(isBold = !it.isBold) } },
            label = { Text("B") },
            leadingIcon = { Icon(Icons.Default.FormatBold, null, Modifier.size(16.dp)) }
        )
        FilterChip(
            selected = layer.isItalic,
            onClick = { vm.updateSelectedLayer { it.copy(isItalic = !it.isItalic) } },
            label = { Text("I") },
            leadingIcon = { Icon(Icons.Default.FormatItalic, null, Modifier.size(16.dp)) }
        )
        FilterChip(
            selected = layer.isUnderline,
            onClick = { vm.updateSelectedLayer { it.copy(isUnderline = !it.isUnderline) } },
            label = { Text("U") },
            leadingIcon = { Icon(Icons.Default.FormatUnderlined, null, Modifier.size(16.dp)) }
        )
        FilterChip(
            selected = layer.isStrikethrough,
            onClick = { vm.updateSelectedLayer { it.copy(isStrikethrough = !it.isStrikethrough) } },
            label = { Text("S") },
            leadingIcon = { Icon(Icons.Default.FormatStrikethrough, null, Modifier.size(16.dp)) }
        )
    }
}

@Composable
private fun TextAlignRow(layer: CanvasLayer, vm: StudioViewModel) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        FilterChip(
            selected = layer.textAlign == TextAlignMode.LEFT,
            onClick = { vm.updateTextAlign(TextAlignMode.LEFT) },
            label = { Text("Left") },
            leadingIcon = { Icon(Icons.AutoMirrored.Filled.FormatAlignLeft, null, Modifier.size(18.dp)) }
        )
        FilterChip(
            selected = layer.textAlign == TextAlignMode.CENTER,
            onClick = { vm.updateTextAlign(TextAlignMode.CENTER) },
            label = { Text("Center") },
            leadingIcon = { Icon(Icons.Default.FormatAlignCenter, null, Modifier.size(18.dp)) }
        )
        FilterChip(
            selected = layer.textAlign == TextAlignMode.RIGHT,
            onClick = { vm.updateTextAlign(TextAlignMode.RIGHT) },
            label = { Text("Right") },
            leadingIcon = { Icon(Icons.AutoMirrored.Filled.FormatAlignRight, null, Modifier.size(18.dp)) }
        )
    }
}

@Composable
private fun TextBgControls(layer: CanvasLayer, vm: StudioViewModel) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
        Text("Enable Background Pill", style = MaterialTheme.typography.bodySmall, color = StudioOnSurface)
        Switch(
            checked = layer.textBgEnabled,
            onCheckedChange = { on -> vm.updateSelectedLayer { it.copy(textBgEnabled = on) } },
            colors = SwitchDefaults.colors(checkedThumbColor = StudioVoid, checkedTrackColor = PixelAmber)
        )
    }
    if (layer.textBgEnabled) {
        ColorSwatchesStrip(
            selectedColor = layer.textBgColor,
            onPick = { vm.updateSelectedLayer { l -> l.copy(textBgColor = it) } },
            onMore = { vm.openDialog(ActiveDialog.ColorPicker(ColorTarget.TEXT_BG)) }
        )
        LabeledSlider("Radius", layer.textBgRadius, 0f..64f, "px") { v ->
            vm.updateSelectedLayer(false) { it.copy(textBgRadius = v) }
        }
        LabeledSlider("Padding", layer.textBgPadding, 4f..56f, "px") { v ->
            vm.updateSelectedLayer(false) { it.copy(textBgPadding = v) }
        }
    }
}

@Composable
private fun StrokeSubControls(layer: CanvasLayer, vm: StudioViewModel) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
        Text("Enable Stroke Outline", style = MaterialTheme.typography.bodySmall, color = StudioOnSurface)
        Switch(
            checked = layer.stroke.enabled,
            onCheckedChange = { on -> vm.updateSelectedLayer { it.copy(stroke = it.stroke.copy(enabled = on)) } },
            colors = SwitchDefaults.colors(checkedThumbColor = StudioVoid, checkedTrackColor = PixelAmber)
        )
    }
    if (layer.stroke.enabled) {
        ColorSwatchesStrip(
            selectedColor = layer.stroke.color,
            onPick = { vm.updateSelectedLayer { l -> l.copy(stroke = l.stroke.copy(color = it)) } },
            onMore = { vm.openDialog(ActiveDialog.ColorPicker(ColorTarget.LAYER_STROKE)) }
        )
        LabeledSlider("Width", layer.stroke.width, 1f..28f, "px") { v ->
            vm.updateSelectedLayer(false) { it.copy(stroke = it.stroke.copy(width = v)) }
        }
    }
}

@Composable
private fun ShadowSubControls(layer: CanvasLayer, vm: StudioViewModel) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
        Text("Enable Shadow", style = MaterialTheme.typography.bodySmall, color = StudioOnSurface)
        Row(verticalAlignment = Alignment.CenterVertically) {
            FilterChip(
                selected = layer.shadow.outerGlow,
                onClick = { vm.updateSelectedLayer { it.copy(shadow = it.shadow.copy(outerGlow = !it.shadow.outerGlow)) } },
                label = { Text("Glow") },
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = PixelBlueContainer)
            )
            Spacer(Modifier.width(8.dp))
            Switch(
                checked = layer.shadow.enabled,
                onCheckedChange = { on -> vm.updateSelectedLayer { it.copy(shadow = it.shadow.copy(enabled = on)) } },
                colors = SwitchDefaults.colors(checkedThumbColor = StudioVoid, checkedTrackColor = PixelAmber)
            )
        }
    }
    if (layer.shadow.enabled) {
        ColorSwatchesStrip(
            selectedColor = layer.shadow.color,
            onPick = { vm.updateSelectedLayer { l -> l.copy(shadow = l.shadow.copy(color = it)) } },
            onMore = { vm.openDialog(ActiveDialog.ColorPicker(ColorTarget.LAYER_SHADOW)) }
        )
        LabeledSlider("Blur Radius", layer.shadow.radius, 1f..48f, "px") { v ->
            vm.updateSelectedLayer(false) { it.copy(shadow = it.shadow.copy(radius = v)) }
        }
    }
}

@Composable
private fun ThreeDSubControls(layer: CanvasLayer, vm: StudioViewModel) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
        Text("Enable 3D Extrusion", style = MaterialTheme.typography.bodySmall, color = StudioOnSurface)
        Switch(
            checked = layer.threeD.enabled,
            onCheckedChange = { on -> vm.updateSelectedLayer { it.copy(threeD = it.threeD.copy(enabled = on)) } },
            colors = SwitchDefaults.colors(checkedThumbColor = StudioVoid, checkedTrackColor = PixelAmber)
        )
    }
    if (layer.threeD.enabled) {
        ColorSwatchesStrip(
            selectedColor = layer.threeD.color,
            onPick = { vm.updateSelectedLayer { l -> l.copy(threeD = l.threeD.copy(color = it)) } },
            onMore = { vm.openDialog(ActiveDialog.ColorPicker(ColorTarget.LAYER_3D)) }
        )
        LabeledSlider("Depth", layer.threeD.depth.toFloat(), 2f..36f, "") { v ->
            vm.updateSelectedLayer(false) { it.copy(threeD = it.threeD.copy(depth = v.roundToInt())) }
        }
    }
}

@Composable
private fun EraseColorSubControls(layer: CanvasLayer, vm: StudioViewModel) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
        Text("Erase Background Color", style = MaterialTheme.typography.bodySmall, color = StudioOnSurface)
        Switch(
            checked = layer.eraseColorEnabled,
            onCheckedChange = { on -> vm.updateSelectedLayer { it.copy(eraseColorEnabled = on) } },
            colors = SwitchDefaults.colors(checkedThumbColor = StudioVoid, checkedTrackColor = PixelAmber)
        )
    }
    if (layer.eraseColorEnabled) {
        ColorSwatchesStrip(
            selectedColor = layer.eraseColorTarget,
            onPick = { vm.updateSelectedLayer { l -> l.copy(eraseColorTarget = it) } },
            onMore = { vm.openDialog(ActiveDialog.ColorPicker(ColorTarget.ERASE_COLOR)) }
        )
        LabeledSlider("Tolerance", layer.eraseColorTolerance * 100f, 5f..70f, "%") { v ->
            vm.updateSelectedLayer(false) { it.copy(eraseColorTolerance = v / 100f) }
        }
    }
}

@Composable
private fun DrawSubControls(state: StudioUiState, vm: StudioViewModel) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        FilterChip(
            selected = state.drawToolMode == DrawToolMode.PEN,
            onClick = { vm.updateDrawBrush(toolMode = DrawToolMode.PEN) },
            label = { Text("Pen") }
        )
        FilterChip(
            selected = state.drawToolMode == DrawToolMode.ERASER,
            onClick = { vm.updateDrawBrush(toolMode = DrawToolMode.ERASER) },
            label = { Text("Eraser") }
        )
        FilterChip(
            selected = state.drawDashed,
            onClick = { vm.updateDrawBrush(dashed = !state.drawDashed) },
            label = { Text("Dashed") }
        )
        FilterChip(
            selected = state.drawNeon,
            onClick = { vm.updateDrawBrush(neon = !state.drawNeon) },
            label = { Text("Neon") }
        )
    }
    Spacer(Modifier.height(6.dp))
    ColorSwatchesStrip(
        selectedColor = state.drawColor,
        onPick = { vm.updateDrawBrush(color = it) },
        onMore = { vm.openDialog(ActiveDialog.ColorPicker(ColorTarget.DRAW_BRUSH)) }
    )
    LabeledSlider("Brush Size", state.drawBrushSize, 4f..60f, "px") { v ->
        vm.updateDrawBrush(size = v)
    }
}

@Composable
private fun EffectToggleSlider(
    title: String,
    enabled: Boolean,
    valuePercent: Float,
    onToggle: (Boolean) -> Unit,
    onSlide: (Float) -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
        Text(title, style = MaterialTheme.typography.bodySmall, color = StudioOnSurface)
        Switch(
            checked = enabled,
            onCheckedChange = onToggle,
            colors = SwitchDefaults.colors(checkedThumbColor = StudioVoid, checkedTrackColor = PixelAmber)
        )
    }
    if (enabled) {
        LabeledSlider("Intensity", valuePercent, 5f..100f, "%", onSlide)
    }
}
