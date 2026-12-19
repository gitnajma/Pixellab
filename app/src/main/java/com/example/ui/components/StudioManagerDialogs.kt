package com.example.ui.components

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MergeType
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AspectPresets
import com.example.model.CanvasLayer
import com.example.model.ExportFormat
import com.example.model.ExportQuality
import com.example.model.LayerType
import com.example.model.QuoteItem
import com.example.model.SavedProjectMeta
import com.example.ui.theme.PixelAmber
import com.example.ui.theme.PixelBlue
import com.example.ui.theme.PixelBlueContainer
import com.example.ui.theme.PixelRed
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioOnSurface
import com.example.ui.theme.StudioOnSurfaceVariant
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.StudioSurfaceHighest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ImageSizeDialog(
    currentWidth: Int,
    currentHeight: Int,
    onApply: (Int, Int) -> Unit,
    onDismiss: () -> Unit
) {
    var wText by remember { mutableStateOf(currentWidth.toString()) }
    var hText by remember { mutableStateOf(currentHeight.toString()) }

    StudioDialogShell(title = "Image Size", onDismiss = onDismiss) {
        Text("Preset Aspect Ratios", style = MaterialTheme.typography.labelMedium, color = StudioOnSurfaceVariant)
        Spacer(Modifier.height(6.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(AspectPresets.all) { preset ->
                FilterChip(
                    selected = wText == preset.width.toString() && hText == preset.height.toString(),
                    onClick = {
                        wText = preset.width.toString()
                        hText = preset.height.toString()
                    },
                    label = { Text("${preset.label} (${preset.ratioLabel})") }
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = wText,
                onValueChange = { wText = it.filter(Char::isDigit) },
                label = { Text("Width (px)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = hText,
                onValueChange = { hText = it.filter(Char::isDigit) },
                label = { Text("Height (px)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(14.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = onDismiss) { Text("Cancel") }
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = {
                    val w = wText.toIntOrNull()?.coerceIn(200, 4096) ?: currentWidth
                    val h = hText.toIntOrNull()?.coerceIn(200, 4096) ?: currentHeight
                    onApply(w, h)
                },
                colors = ButtonDefaults.buttonColors(containerColor = PixelBlue)
            ) {
                Text("Apply", color = Color.White)
            }
        }
    }
}

@Composable
fun ExportImageDialog(
    docWidth: Int,
    docHeight: Int,
    defaultFormat: ExportFormat = ExportFormat.PNG,
    defaultQuality: ExportQuality = ExportQuality.DEFAULT,
    isBusy: Boolean,
    onSaveGallery: (ExportFormat, ExportQuality, Int, Int) -> Unit,
    onShare: (ExportFormat, ExportQuality) -> Unit,
    onDismiss: () -> Unit
) {
    var format by remember(defaultFormat) { mutableStateOf(defaultFormat) }
    var quality by remember(defaultQuality) { mutableStateOf(defaultQuality) }
    val outW = (docWidth * quality.scaleFactor).toInt()
    val outH = (docHeight * quality.scaleFactor).toInt()

    val formatDescription = when (format) {
        ExportFormat.PNG -> "Lossless image with transparency support · Pictures/PixelLab"
        ExportFormat.JPG -> "Compact photo format (no transparency) · Pictures/PixelLab"
        ExportFormat.SVG -> "Editable vector graphic (.svg) · Downloads/PixelLab"
        ExportFormat.PDF -> "High-resolution document (.pdf) · Downloads/PixelLab"
    }
    val saveLabel = when (format) {
        ExportFormat.PNG, ExportFormat.JPG -> "Save to Gallery"
        ExportFormat.SVG -> "Save SVG"
        ExportFormat.PDF -> "Save PDF"
    }

    StudioDialogShell(title = "Export Design", onDismiss = onDismiss) {
        Text("Format", style = MaterialTheme.typography.labelMedium, color = StudioOnSurfaceVariant)
        Spacer(Modifier.height(6.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(ExportFormat.entries) { f ->
                FilterChip(
                    selected = format == f,
                    onClick = { format = f },
                    label = { Text(f.label) },
                    modifier = Modifier.testTag("export_format_${f.extension}")
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(formatDescription, style = MaterialTheme.typography.labelSmall, color = StudioOnSurfaceVariant)
        Spacer(Modifier.height(12.dp))
        Text("Quality Preset", style = MaterialTheme.typography.labelMedium, color = StudioOnSurfaceVariant)
        Spacer(Modifier.height(6.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(ExportQuality.entries) { q ->
                FilterChip(selected = quality == q, onClick = { quality = q }, label = { Text(q.label) })
            }
        }
        Spacer(Modifier.height(12.dp))
        Surface(color = StudioSurfaceElevated, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Output Size", style = MaterialTheme.typography.bodySmall, color = StudioOnSurfaceVariant)
                Text("${outW} × ${outH} px · ${format.extension.uppercase()}", style = MaterialTheme.typography.labelLarge, color = PixelAmber)
            }
        }
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = { onShare(format, quality) },
                enabled = !isBusy,
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Share")
            }
            Button(
                onClick = { onSaveGallery(format, quality, docWidth, docHeight) },
                enabled = !isBusy,
                colors = ButtonDefaults.buttonColors(containerColor = PixelBlue),
                modifier = Modifier.weight(1.3f).testTag("export_save_gallery_btn")
            ) {
                Icon(Icons.Default.Download, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(saveLabel, color = Color.White)
            }
        }
    }
}

@Composable
fun SaveProjectDialog(
    initialName: String,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    StudioDialogShell(title = "Save as Project", onDismiss = onDismiss) {
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Project name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(14.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = onDismiss) { Text("Cancel") }
            Spacer(Modifier.width(8.dp))
            Button(onClick = { onSave(name) }, colors = ButtonDefaults.buttonColors(containerColor = PixelBlue)) {
                Text("Save", color = Color.White)
            }
        }
    }
}

@Composable
fun ProjectsBrowserDialog(
    projects: List<SavedProjectMeta>,
    onOpen: (SavedProjectMeta) -> Unit,
    onDelete: (String) -> Unit,
    onRecoverAutosave: () -> Unit,
    onDismiss: () -> Unit
) {
    val fmt = remember { SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()) }
    StudioDialogShell(title = "My Projects", onDismiss = onDismiss) {
        OutlinedButton(onClick = { onRecoverAutosave(); onDismiss() }, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Recover Last Autosave")
        }
        Spacer(Modifier.height(10.dp))
        if (projects.isEmpty()) {
            Box(modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp), contentAlignment = Alignment.Center) {
                Text("No saved projects yet. Tap Save to store your work.", style = MaterialTheme.typography.bodyMedium, color = StudioOnSurfaceVariant)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 340.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(projects, key = { it.id }) { proj ->
                    val thumb = remember(proj.thumbnailPath) {
                        proj.thumbnailPath?.let { runCatching { BitmapFactory.decodeFile(it) }.getOrNull() }
                    }
                    Surface(
                        color = StudioSurfaceElevated,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, StudioBorder, RoundedCornerShape(12.dp))
                            .clickable { onOpen(proj) }
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(StudioSurfaceHighest),
                                contentAlignment = Alignment.Center
                            ) {
                                if (thumb != null) {
                                    Image(thumb.asImageBitmap(), proj.name, contentScale = ContentScale.Crop, modifier = Modifier.size(54.dp))
                                } else {
                                    Icon(Icons.Default.Image, null, tint = StudioOnSurfaceVariant)
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(proj.name, style = MaterialTheme.typography.titleSmall, color = StudioOnSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "${proj.width}×${proj.height} · ${fmt.format(Date(proj.updatedAt))}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StudioOnSurfaceVariant
                                )
                            }
                            IconButton(onClick = { onDelete(proj.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete project", tint = PixelRed)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun QuotesBrowserDialog(
    quotes: List<QuoteItem>,
    favorites: Set<String>,
    onApplyQuote: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var search by remember { mutableStateOf("") }
    val langs = remember(quotes) { listOf("All", "Saved") + quotes.map { it.language }.distinct() }
    var activeLang by remember { mutableStateOf("All") }

    val filtered = remember(quotes, search, activeLang, favorites) {
        quotes.filter {
            val langOk = when (activeLang) {
                "All" -> true
                "Saved" -> it.text in favorites
                else -> it.language == activeLang
            }
            val searchOk = search.isBlank() || it.text.contains(search, ignoreCase = true) ||
                it.category.contains(search, ignoreCase = true)
            langOk && searchOk
        }
    }

    StudioDialogShell(title = "Quotes", onDismiss = onDismiss) {
        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            placeholder = { Text("Search quotes…") },
            leadingIcon = { Icon(Icons.Default.Search, null) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(langs) { lang ->
                FilterChip(selected = activeLang == lang, onClick = { activeLang = lang }, label = { Text(lang) })
            }
        }
        Spacer(Modifier.height(8.dp))
        if (filtered.isEmpty()) {
            Box(Modifier.fillMaxWidth().padding(vertical = 28.dp), contentAlignment = Alignment.Center) {
                Text("No matching quotes found.", style = MaterialTheme.typography.bodyMedium, color = StudioOnSurfaceVariant)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filtered) { q ->
                    val isFav = q.text in favorites
                    Surface(
                        color = StudioSurfaceElevated,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, StudioBorder, RoundedCornerShape(12.dp))
                            .clickable { onApplyQuote(q.text) }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(q.text, style = MaterialTheme.typography.bodyMedium, color = StudioOnSurface, maxLines = 4, overflow = TextOverflow.Ellipsis)
                                Spacer(Modifier.height(4.dp))
                                Text("${q.language} · ${q.category}", style = MaterialTheme.typography.labelSmall, color = PixelAmber)
                            }
                            IconButton(onClick = { onToggleFavorite(q.text) }) {
                                Icon(
                                    if (isFav) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                    contentDescription = "Favorite quote",
                                    tint = if (isFav) PixelRed else StudioOnSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LayersPanelDialog(
    layers: List<CanvasLayer>,
    selectedLayerId: String?,
    onSelect: (String) -> Unit,
    onToggleHide: (String) -> Unit,
    onToggleLock: (String) -> Unit,
    onDuplicate: (String) -> Unit,
    onDelete: (String) -> Unit,
    onMoveOrder: (String, Boolean) -> Unit,
    onMergeSelected: (Set<String>) -> Unit,
    onDismiss: () -> Unit
) {
    var mergeMode by remember { mutableStateOf(false) }
    val checkedIds = remember { mutableStateListOf<String>() }

    StudioDialogShell(title = "Layers (${layers.size})", onDismiss = onDismiss) {
        if (layers.size >= 2) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = mergeMode,
                    onClick = {
                        mergeMode = !mergeMode
                        checkedIds.clear()
                    },
                    label = { Text(if (mergeMode) "Select to Merge" else "Merge Mode") },
                    leadingIcon = { Icon(Icons.Default.MergeType, null, Modifier.size(16.dp)) }
                )
                if (mergeMode && checkedIds.size >= 2) {
                    Button(
                        onClick = {
                            onMergeSelected(checkedIds.toSet())
                            checkedIds.clear()
                            mergeMode = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PixelBlue)
                    ) {
                        Text("Merge (${checkedIds.size})", color = Color.White)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }

        if (layers.isEmpty()) {
            Box(Modifier.fillMaxWidth().padding(vertical = 32.dp), contentAlignment = Alignment.Center) {
                Text("Canvas is empty. Add text, shapes, or images.", color = StudioOnSurfaceVariant)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Show top-most layer first
                items(layers.asReversed(), key = { it.id }) { layer ->
                    val selected = layer.id == selectedLayerId
                    val icon = when (layer.type) {
                        LayerType.TEXT -> Icons.Default.TextFields
                        LayerType.SHAPE -> Icons.Default.Category
                        LayerType.IMAGE, LayerType.STICKER -> Icons.Default.Image
                        LayerType.DRAW -> Icons.Default.Brush
                    }
                    Surface(
                        color = if (selected) PixelBlueContainer else StudioSurfaceElevated,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, if (selected) PixelAmber else StudioBorder, RoundedCornerShape(12.dp))
                            .clickable {
                                if (mergeMode) {
                                    if (layer.id in checkedIds) checkedIds.remove(layer.id) else checkedIds.add(layer.id)
                                } else {
                                    onSelect(layer.id)
                                }
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (mergeMode) {
                                Checkbox(
                                    checked = layer.id in checkedIds,
                                    onCheckedChange = { ck ->
                                        if (ck) checkedIds.add(layer.id) else checkedIds.remove(layer.id)
                                    }
                                )
                            } else {
                                Icon(icon, null, tint = if (selected) PixelAmber else StudioOnSurfaceVariant, modifier = Modifier.padding(start = 6.dp).size(20.dp))
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = layer.label,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (layer.hidden) StudioOnSurfaceVariant else StudioOnSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { onMoveOrder(layer.id, true) }) {
                                Icon(Icons.Default.ArrowUpward, contentDescription = "Move Up", tint = StudioOnSurfaceVariant, modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { onMoveOrder(layer.id, false) }) {
                                Icon(Icons.Default.ArrowDownward, contentDescription = "Move Down", tint = StudioOnSurfaceVariant, modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { onToggleHide(layer.id) }) {
                                Icon(
                                    if (layer.hidden) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = "Toggle Visibility",
                                    tint = if (layer.hidden) PixelAmber else StudioOnSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(onClick = { onToggleLock(layer.id) }) {
                                Icon(
                                    if (layer.locked) Icons.Default.Lock else Icons.Default.LockOpen,
                                    contentDescription = "Toggle Lock",
                                    tint = if (layer.locked) PixelRed else StudioOnSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(onClick = { onDelete(layer.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete Layer", tint = PixelRed, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AboutDialog(onDismiss: () -> Unit) {
    StudioDialogShell(title = "About PixelLab", onDismiss = onDismiss) {
        Text(
            text = "PixelLab is a layered graphic design and typography studio featuring 3D text extrusion, curved text paths, custom font imports, multi-language quotes, stickers, shapes, freehand drawing, chroma-key background removal, image effects, and high-resolution PNG/JPG export.",
            style = MaterialTheme.typography.bodyMedium,
            color = StudioOnSurfaceVariant
        )
        Spacer(Modifier.height(12.dp))
        Text("All designs and projects are stored privately on your device.", style = MaterialTheme.typography.bodySmall, color = PixelAmber)
        Spacer(Modifier.height(14.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Button(onClick = onDismiss, colors = ButtonDefaults.buttonColors(containerColor = PixelBlue)) {
                Text("Close", color = Color.White)
            }
        }
    }
}
