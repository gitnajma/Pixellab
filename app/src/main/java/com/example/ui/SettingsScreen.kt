package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Grid4x4
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.AspectPresets
import com.example.model.ExportFormat
import com.example.model.ExportQuality
import com.example.model.StudioSettings
import com.example.ui.theme.PixelAmber
import com.example.ui.theme.PixelBlue
import com.example.ui.theme.PixelBlueContainer
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioOnSurface
import com.example.ui.theme.StudioOnSurfaceVariant
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.StudioVoid

@Composable
fun SettingsScreen(
    settings: StudioSettings,
    statusMessage: String? = null,
    onClearStatusMessage: () -> Unit = {},
    onUpdateSettings: ((StudioSettings) -> StudioSettings) -> Unit,
    onResetSettings: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(statusMessage) {
        statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            onClearStatusMessage()
        }
    }

    Scaffold(
        containerColor = StudioVoid,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Surface(
                color = StudioSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(width = 1.dp, color = StudioBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(horizontal = 4.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("settings_back_btn")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to studio",
                            tint = StudioOnSurface
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "Settings",
                        style = MaterialTheme.typography.headlineSmall,
                        color = StudioOnSurface
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .windowInsetsPadding(WindowInsets.navigationBars),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp)
                    .padding(horizontal = 16.dp),
                contentPadding = PaddingValues(vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
            // Section 1: Canvas & Workspace
            item {
                SettingsSectionCard(title = "Canvas & Workspace", icon = Icons.Default.Grid4x4) {
                    SettingsSwitchRow(
                        icon = Icons.Default.Grid4x4,
                        title = "Show Grid on Launch",
                        subtitle = "Display alignment grid lines when opening the studio",
                        checked = settings.showGridByDefault,
                        tag = "setting_default_grid",
                        onCheckedChange = { checked ->
                            onUpdateSettings { it.copy(showGridByDefault = checked) }
                        }
                    )
                    HorizontalDivider(color = StudioBorder)
                    SettingsSwitchRow(
                        icon = Icons.Default.CenterFocusStrong,
                        title = "Snap to Center Guides",
                        subtitle = "Show amber center guides while dragging layers",
                        checked = settings.snapToCenterEnabled,
                        tag = "setting_snap_guides",
                        onCheckedChange = { checked ->
                            onUpdateSettings { it.copy(snapToCenterEnabled = checked) }
                        }
                    )
                    HorizontalDivider(color = StudioBorder)
                    SettingsSwitchRow(
                        icon = Icons.Default.Save,
                        title = "Automatic Backup",
                        subtitle = "Autosave your active canvas after edits",
                        checked = settings.autosaveEnabled,
                        tag = "setting_autosave",
                        onCheckedChange = { checked ->
                            onUpdateSettings { it.copy(autosaveEnabled = checked) }
                        }
                    )
                }
            }

            // Section 2: Default Canvas Size
            item {
                SettingsSectionCard(title = "Default New Canvas", icon = Icons.Default.AspectRatio) {
                    Text(
                        text = "${settings.defaultCanvasWidth} × ${settings.defaultCanvasHeight} px",
                        style = MaterialTheme.typography.labelLarge,
                        color = PixelAmber
                    )
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(AspectPresets.all) { preset ->
                            val selected = settings.defaultCanvasWidth == preset.width &&
                                settings.defaultCanvasHeight == preset.height
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    onUpdateSettings {
                                        it.copy(
                                            defaultCanvasWidth = preset.width,
                                            defaultCanvasHeight = preset.height
                                        )
                                    }
                                },
                                label = { Text("${preset.label} (${preset.ratioLabel})") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = PixelBlueContainer,
                                    selectedLabelColor = PixelAmber
                                )
                            )
                        }
                    }
                }
            }

            // Section 3: Export Preferences
            item {
                SettingsSectionCard(title = "Export & Saving", icon = Icons.Default.Download) {
                    Text(
                        text = "Default Export Format",
                        style = MaterialTheme.typography.titleSmall,
                        color = StudioOnSurface
                    )
                    Spacer(Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(ExportFormat.entries) { format ->
                            FilterChip(
                                selected = settings.defaultExportFormat == format,
                                onClick = { onUpdateSettings { it.copy(defaultExportFormat = format) } },
                                label = { Text(format.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = PixelBlueContainer,
                                    selectedLabelColor = PixelAmber
                                ),
                                modifier = Modifier.testTag("setting_format_${format.extension}")
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.HighQuality,
                            contentDescription = null,
                            tint = PixelBlue,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Default Export Quality",
                            style = MaterialTheme.typography.titleSmall,
                            color = StudioOnSurface
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(ExportQuality.entries) { quality ->
                            FilterChip(
                                selected = settings.defaultExportQuality == quality,
                                onClick = { onUpdateSettings { it.copy(defaultExportQuality = quality) } },
                                label = { Text(quality.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = PixelBlueContainer,
                                    selectedLabelColor = PixelAmber
                                )
                            )
                        }
                    }
                }
            }

            // Section 4: Future Customization Slots (informational placeholder card)
            item {
                SettingsSectionCard(title = "Customization", icon = Icons.Default.Tune) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Palette,
                            contentDescription = null,
                            tint = PixelAmber,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "More Options Ready",
                                style = MaterialTheme.typography.titleSmall,
                                color = StudioOnSurface
                            )
                            Text(
                                text = "This settings page is set up so you can add custom themes, toolbar preferences, shortcuts, and export controls anytime.",
                                style = MaterialTheme.typography.bodySmall,
                                color = StudioOnSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Reset button
            item {
                OutlinedButton(
                    onClick = onResetSettings,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_reset_btn")
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Reset Settings to Defaults")
                }
            }
        }
    }
}
}

@Composable
private fun SettingsSectionCard(
    title: String,
    icon: ImageVector,
    content: @Composable () -> Unit
) {
    Surface(
        color = StudioSurface,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, StudioBorder, RoundedCornerShape(16.dp))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = PixelBlue, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = StudioOnSurface
                )
            }
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    tag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 10.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = StudioOnSurfaceVariant, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = StudioOnSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = StudioOnSurfaceVariant)
        }
        Spacer(Modifier.width(10.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = StudioVoid,
                checkedTrackColor = PixelAmber
            )
        )
    }
}
