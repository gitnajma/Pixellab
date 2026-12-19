package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FontDownload
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.AssetRepository
import com.example.model.FontItem
import com.example.model.GradientSpec
import com.example.model.GradientType
import com.example.model.ShapeKind
import com.example.model.StickerItem
import com.example.model.StudioPalettes
import com.example.model.TextStylePreset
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
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

@Composable
fun StudioDialogShell(
    title: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = StudioSurface,
            shape = RoundedCornerShape(20.dp),
            tonalElevation = 8.dp,
            modifier = modifier
                .fillMaxWidth(0.92f)
                .border(1.dp, StudioBorder, RoundedCornerShape(20.dp))
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(title, style = MaterialTheme.typography.headlineSmall, color = StudioOnSurface)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = StudioOnSurfaceVariant)
                    }
                }
                Spacer(Modifier.height(10.dp))
                content()
            }
        }
    }
}

@Composable
fun TextEditorDialog(
    initialText: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var text by remember(initialText) { mutableStateOf(initialText) }
    StudioDialogShell(title = "Edit Text", onDismiss = onDismiss) {
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            label = { Text("Enter text") },
            minLines = 3,
            maxLines = 6,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("text_editor_input")
        )
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(onClick = { text = text.uppercase() }, modifier = Modifier.weight(1f)) {
                Text("UPPER")
            }
            OutlinedButton(onClick = { text = text.lowercase() }, modifier = Modifier.weight(1f)) {
                Text("lower")
            }
            IconButton(onClick = { text = "" }) {
                Icon(Icons.Default.Delete, contentDescription = "Clear", tint = StudioOnSurfaceVariant)
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = onDismiss) { Text("Cancel") }
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = { onConfirm(text.ifBlank { "New Text" }) },
                colors = ButtonDefaults.buttonColors(containerColor = PixelBlue),
                modifier = Modifier.testTag("text_editor_confirm")
            ) {
                Text("Apply", color = Color.White)
            }
        }
    }
}

@Composable
fun FontPickerDialog(
    fonts: List<FontItem>,
    selectedFontId: String,
    assets: AssetRepository,
    onPickFont: (String) -> Unit,
    onImportFont: () -> Unit,
    onDismiss: () -> Unit
) {
    var search by remember { mutableStateOf("") }
    val categories = remember(fonts) { listOf("All") + fonts.map { it.category }.distinct() }
    var activeCat by remember { mutableStateOf("All") }

    val filtered = remember(fonts, search, activeCat) {
        fonts.filter {
            (activeCat == "All" || it.category == activeCat) &&
                (search.isBlank() || it.displayName.contains(search, ignoreCase = true))
        }
    }

    StudioDialogShell(title = "Fonts", onDismiss = onDismiss) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Search fonts…") },
                leadingIcon = { Icon(Icons.Default.Search, null) },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedButton(
                onClick = onImportFont,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = "Import TTF", modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("TTF")
            }
        }
        Spacer(Modifier.height(10.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(categories) { cat ->
                FilterChip(
                    selected = activeCat == cat,
                    onClick = { activeCat = cat },
                    label = { Text(cat) }
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 340.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(filtered, key = { it.id }) { font ->
                val typeface = remember(font.id) { assets.getTypeface(font.id) }
                val isSelected = font.id == selectedFontId
                Surface(
                    color = if (isSelected) PixelBlueContainer else StudioSurfaceElevated,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            1.dp,
                            if (isSelected) PixelAmber else StudioBorder,
                            RoundedCornerShape(12.dp)
                        )
                        .clickable { onPickFont(font.id) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = font.displayName,
                                fontFamily = FontFamily(typeface),
                                fontSize = 20.sp,
                                color = StudioOnSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = font.category,
                                style = MaterialTheme.typography.labelSmall,
                                color = StudioOnSurfaceVariant
                            )
                        }
                        if (isSelected) {
                            Icon(Icons.Default.FontDownload, contentDescription = null, tint = PixelAmber)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ColorPickerDialog(
    title: String = "Color Picker",
    initialColor: Long,
    onApply: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    var red by remember { mutableFloatStateOf(((initialColor shr 16) and 0xFF).toFloat()) }
    var green by remember { mutableFloatStateOf(((initialColor shr 8) and 0xFF).toFloat()) }
    var blue by remember { mutableFloatStateOf((initialColor and 0xFF).toFloat()) }
    var alpha by remember { mutableFloatStateOf(((initialColor shr 24) and 0xFF).toFloat().coerceAtLeast(255f)) }

    val currentColorLong = ((alpha.toLong() and 0xFF) shl 24) or
        ((red.toLong() and 0xFF) shl 16) or
        ((green.toLong() and 0xFF) shl 8) or
        (blue.toLong() and 0xFF)
    val hexText = "#%08X".format(currentColorLong)

    StudioDialogShell(title = title, onDismiss = onDismiss) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(currentColorLong))
                    .border(1.5.dp, StudioBorder, RoundedCornerShape(12.dp))
            )
            Column {
                Text(hexText, style = MaterialTheme.typography.titleMedium, color = StudioOnSurface)
                Text("Tap a swatch or tune RGB below", style = MaterialTheme.typography.bodySmall, color = StudioOnSurfaceVariant)
            }
        }
        Spacer(Modifier.height(12.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(StudioPalettes.swatches.solids) { hex ->
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(hex))
                        .border(1.dp, StudioBorder, CircleShape)
                        .clickable {
                            alpha = ((hex shr 24) and 0xFF).toFloat()
                            red = ((hex shr 16) and 0xFF).toFloat()
                            green = ((hex shr 8) and 0xFF).toFloat()
                            blue = (hex and 0xFF).toFloat()
                        }
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        RgbSlider("Red", red, Color(0xFFEF5350)) { red = it }
        RgbSlider("Green", green, Color(0xFF66BB6A)) { green = it }
        RgbSlider("Blue", blue, Color(0xFF42A5F5)) { blue = it }
        RgbSlider("Alpha", alpha, Color.LightGray) { alpha = it }
        Spacer(Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = onDismiss) { Text("Cancel") }
            Spacer(Modifier.width(8.dp))
            Button(onClick = { onApply(currentColorLong) }, colors = ButtonDefaults.buttonColors(containerColor = PixelBlue)) {
                Text("Apply", color = Color.White)
            }
        }
    }
}

@Composable
private fun RgbSlider(label: String, value: Float, tint: Color, onChange: (Float) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(label.take(1), style = MaterialTheme.typography.labelLarge, color = tint, modifier = Modifier.width(20.dp))
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = 0f..255f,
            colors = SliderDefaults.colors(thumbColor = tint, activeTrackColor = tint, inactiveTrackColor = StudioBorder),
            modifier = Modifier.weight(1f).height(34.dp)
        )
        Text("${value.toInt()}", style = MaterialTheme.typography.labelSmall, color = StudioOnSurface, modifier = Modifier.width(34.dp))
    }
}

@Composable
fun GradientMakerDialog(
    initialSpec: GradientSpec,
    onApply: (GradientSpec) -> Unit,
    onDismiss: () -> Unit
) {
    var spec by remember { mutableStateOf(initialSpec) }
    var editingStart by remember { mutableStateOf(true) }

    val previewBrush = remember(spec) {
        val c = listOf(Color(spec.startColor), Color(spec.endColor))
        when (spec.type) {
            GradientType.LINEAR_HORIZONTAL -> Brush.horizontalGradient(c)
            GradientType.LINEAR_VERTICAL -> Brush.verticalGradient(c)
            GradientType.DIAGONAL -> Brush.linearGradient(c)
            GradientType.RADIAL -> Brush.radialGradient(c)
        }
    }

    StudioDialogShell(title = "Gradient Maker", onDismiss = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(84.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(previewBrush)
                .border(1.dp, StudioBorder, RoundedCornerShape(14.dp))
        )
        Spacer(Modifier.height(12.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(GradientType.entries) { gType ->
                FilterChip(
                    selected = spec.type == gType,
                    onClick = { spec = spec.copy(type = gType) },
                    label = {
                        Text(
                            when (gType) {
                                GradientType.LINEAR_HORIZONTAL -> "Horizontal"
                                GradientType.LINEAR_VERTICAL -> "Vertical"
                                GradientType.DIAGONAL -> "Diagonal"
                                GradientType.RADIAL -> "Radial"
                            }
                        )
                    }
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            FilterChip(
                selected = editingStart,
                onClick = { editingStart = true },
                label = { Text("Start Color") },
                leadingIcon = {
                    Box(Modifier.size(16.dp).clip(CircleShape).background(Color(spec.startColor)))
                },
                modifier = Modifier.weight(1f)
            )
            FilterChip(
                selected = !editingStart,
                onClick = { editingStart = false },
                label = { Text("End Color") },
                leadingIcon = {
                    Box(Modifier.size(16.dp).clip(CircleShape).background(Color(spec.endColor)))
                },
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(10.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(StudioPalettes.swatches.solids) { hex ->
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(hex))
                        .border(1.dp, StudioBorder, CircleShape)
                        .clickable {
                            spec = if (editingStart) spec.copy(startColor = hex) else spec.copy(endColor = hex)
                        }
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Text("Quick Presets", style = MaterialTheme.typography.labelMedium, color = StudioOnSurfaceVariant)
        Spacer(Modifier.height(6.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(StudioPalettes.swatches.gradients) { g ->
                Box(
                    modifier = Modifier
                        .size(width = 52.dp, height = 34.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Brush.linearGradient(listOf(Color(g.startColor), Color(g.endColor))))
                        .border(1.dp, StudioBorder, RoundedCornerShape(8.dp))
                        .clickable { spec = g }
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = onDismiss) { Text("Cancel") }
            Spacer(Modifier.width(8.dp))
            Button(onClick = { onApply(spec) }, colors = ButtonDefaults.buttonColors(containerColor = PixelBlue)) {
                Text("Apply", color = Color.White)
            }
        }
    }
}

@Composable
fun StyleBrowserDialog(
    styles: List<TextStylePreset>,
    onPickStyle: (TextStylePreset) -> Unit,
    onDismiss: () -> Unit
) {
    StudioDialogShell(title = "Text Styles", onDismiss = onDismiss) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 360.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(styles, key = { it.id }) { style ->
                Surface(
                    color = StudioSurfaceElevated,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(82.dp)
                        .border(1.dp, StudioBorder, RoundedCornerShape(14.dp))
                        .clickable { onPickStyle(style) }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        val previewBg = if (style.bgEnabled) Color(style.bgColor) else Color.Transparent
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(previewBg)
                                    .padding(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "Sample",
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(style.color)
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(style.name, style = MaterialTheme.typography.labelSmall, color = StudioOnSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ShapePickerDialog(
    onPickShape: (ShapeKind) -> Unit,
    onDismiss: () -> Unit
) {
    StudioDialogShell(title = "Add Shape", onDismiss = onDismiss) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 340.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(ShapeKind.entries) { kind ->
                Surface(
                    color = StudioSurfaceElevated,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .height(84.dp)
                        .border(1.dp, StudioBorder, RoundedCornerShape(12.dp))
                        .clickable { onPickShape(kind) }
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(8.dp)
                    ) {
                        MiniShapePreview(kind, Modifier.size(38.dp))
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = kind.name.lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() },
                            style = MaterialTheme.typography.labelSmall,
                            color = StudioOnSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniShapePreview(kind: ShapeKind, modifier: Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val c = Color.White
        when (kind) {
            ShapeKind.RECTANGLE -> drawRect(c)
            ShapeKind.ROUNDED_RECT -> drawRoundRect(c, cornerRadius = CornerRadius(12f, 12f))
            ShapeKind.CIRCLE -> drawCircle(c, radius = min(w, h) / 2f)
            ShapeKind.OVAL -> drawOval(c, topLeft = Offset(0f, h * 0.18f), size = Size(w, h * 0.64f))
            ShapeKind.TRIANGLE -> {
                val p = Path().apply { moveTo(w / 2f, 0f); lineTo(w, h); lineTo(0f, h); close() }
                drawPath(p, c)
            }
            ShapeKind.DIAMOND -> {
                val p = Path().apply { moveTo(w / 2f, 0f); lineTo(w, h / 2f); lineTo(w / 2f, h); lineTo(0f, h / 2f); close() }
                drawPath(p, c)
            }
            ShapeKind.HEXAGON -> {
                val p = Path().apply {
                    for (i in 0 until 6) {
                        val a = Math.toRadians((60 * i - 30).toDouble())
                        val px = w / 2f + (w * 0.48f * cos(a)).toFloat()
                        val py = h / 2f + (h * 0.48f * sin(a)).toFloat()
                        if (i == 0) moveTo(px, py) else lineTo(px, py)
                    }
                    close()
                }
                drawPath(p, c)
            }
            ShapeKind.STAR -> {
                val p = Path().apply {
                    for (i in 0 until 10) {
                        val r = if (i % 2 == 0) min(w, h) * 0.48f else min(w, h) * 0.22f
                        val a = Math.toRadians((36 * i - 90).toDouble())
                        val px = w / 2f + (r * cos(a)).toFloat()
                        val py = h / 2f + (r * sin(a)).toFloat()
                        if (i == 0) moveTo(px, py) else lineTo(px, py)
                    }
                    close()
                }
                drawPath(p, c)
            }
            ShapeKind.HEART -> {
                val p = Path().apply {
                    moveTo(w / 2f, h * 0.9f)
                    cubicTo(0f, h * 0.55f, w * 0.05f, h * 0.05f, w / 2f, h * 0.32f)
                    cubicTo(w * 0.95f, h * 0.05f, w, h * 0.55f, w / 2f, h * 0.9f)
                    close()
                }
                drawPath(p, c)
            }
            ShapeKind.ARROW -> {
                val p = Path().apply {
                    moveTo(0f, h * 0.3f); lineTo(w * 0.56f, h * 0.3f); lineTo(w * 0.56f, h * 0.06f)
                    lineTo(w, h * 0.5f); lineTo(w * 0.56f, h * 0.94f); lineTo(w * 0.56f, h * 0.7f)
                    lineTo(0f, h * 0.7f); close()
                }
                drawPath(p, c)
            }
            ShapeKind.SPEECH_BUBBLE -> {
                drawRoundRect(c, size = Size(w, h * 0.72f), cornerRadius = CornerRadius(12f, 12f))
                val tail = Path().apply { moveTo(w * 0.25f, h * 0.68f); lineTo(w * 0.16f, h); lineTo(w * 0.52f, h * 0.68f); close() }
                drawPath(tail, c)
            }
        }
    }
}

@Composable
fun StickerPickerDialog(
    stickers: List<StickerItem>,
    assets: AssetRepository,
    onPickSticker: (StickerItem) -> Unit,
    onDismiss: () -> Unit
) {
    val cats = remember(stickers) { listOf("All") + stickers.map { it.category }.distinct() }
    var activeCat by remember { mutableStateOf("All") }
    val filtered = remember(stickers, activeCat) {
        stickers.filter { activeCat == "All" || it.category == activeCat }
    }

    StudioDialogShell(title = "Stickers & Emojis", onDismiss = onDismiss) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(cats) { cat ->
                FilterChip(selected = activeCat == cat, onClick = { activeCat = cat }, label = { Text(cat) })
            }
        }
        Spacer(Modifier.height(10.dp))
        if (filtered.isEmpty()) {
            Text("No stickers available.", style = MaterialTheme.typography.bodyMedium, color = StudioOnSurfaceVariant)
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered, key = { it.id }) { sticker ->
                    val bmp = remember(sticker.assetPath) { assets.loadBitmapFromAsset(sticker.assetPath, 256) }
                    Surface(
                        color = StudioSurfaceElevated,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .height(92.dp)
                            .border(1.dp, StudioBorder, RoundedCornerShape(12.dp))
                            .clickable { onPickSticker(sticker) }
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(8.dp)
                        ) {
                            if (bmp != null) {
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = sticker.name,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.size(56.dp)
                                )
                            } else {
                                Icon(Icons.Default.TextFields, null, tint = StudioOnSurfaceVariant)
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(sticker.category, style = MaterialTheme.typography.labelSmall, color = StudioOnSurfaceVariant, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}
