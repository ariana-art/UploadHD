package com.example.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.TipsAndUpdates
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.ExportPresets
import com.example.data.FitMode
import com.example.data.ImageOutputFormat
import com.example.data.MediaKind
import com.example.data.MediaShareHelpers
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.OnElectricCyan

@Composable
fun StudioScreen(
    vm: ExportViewModel,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val selectedPlatform by vm.selectedPlatform.collectAsStateWithLifecycle()
    val selectedPreset by vm.selectedPreset.collectAsStateWithLifecycle()
    val sourceMedia by vm.sourceMedia.collectAsStateWithLifecycle()
    val isInspecting by vm.isInspecting.collectAsStateWithLifecycle()
    val fitMode by vm.fitMode.collectAsStateWithLifecycle()
    val imageFormat by vm.imageFormat.collectAsStateWithLifecycle()
    val jpegQuality by vm.jpegQuality.collectAsStateWithLifecycle()
    val subtleSharpen by vm.subtleSharpen.collectAsStateWithLifecycle()
    val exportState by vm.exportState.collectAsStateWithLifecycle()

    val activeKind = sourceMedia?.kind ?: selectedPreset.mediaKind
    val availablePresets = ExportPresets.forPlatformAndKind(selectedPlatform, activeKind)
    val platformAccent = Color(selectedPlatform.colorHex)

    // Zero-permission Android Photo Picker launchers
    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) vm.onMediaPicked(uri, MediaKind.IMAGE)
    }
    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) vm.onMediaPicked(uri, MediaKind.VIDEO)
    }

    val openImagePicker = {
        imagePickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }
    val openVideoPicker = {
        videoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // 1. Hero Picker or Live Preview
        item(key = "hero_or_preview") {
            val currentSource = sourceMedia
            when {
                isInspecting -> {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
                        border = BorderStroke(1.dp, ObsidianBorder),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            CircularProgressIndicator(
                                color = ElectricCyan,
                                strokeWidth = 3.dp,
                                modifier = Modifier.size(28.dp),
                            )
                            Text(
                                text = "Membaca resolusi dan metadata media...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = InkSecondary,
                            )
                        }
                    }
                }
                currentSource != null -> {
                    SelectedMediaPreviewCard(
                        source = currentSource,
                        preset = selectedPreset,
                        fitMode = fitMode,
                        onPickImage = openImagePicker,
                        onPickVideo = openVideoPicker,
                        onClear = { vm.clearSourceMedia() },
                    )
                }
                else -> {
                    StudioHeroPickerCard(
                        onPickImage = openImagePicker,
                        onPickVideo = openVideoPicker,
                    )
                }
            }
        }

        // 2. Platform Selector
        item(key = "platform_selector") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Pilih Platform Tujuan",
                    style = MaterialTheme.typography.titleMedium,
                    color = InkPrimary,
                )
                PlatformPillRow(
                    selectedPlatform = selectedPlatform,
                    onSelect = { vm.selectPlatform(it) },
                )
            }
        }

        // 3. Preset Horizontal Carousel
        item(key = "preset_carousel") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Preset ${activeKind.label} ${selectedPlatform.displayName}",
                        style = MaterialTheme.typography.titleMedium,
                        color = InkPrimary,
                    )
                    Surface(
                        color = platformAccent.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(999.dp),
                    ) {
                        Text(
                            text = "${availablePresets.size} Preset",
                            style = MaterialTheme.typography.labelSmall,
                            color = platformAccent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(availablePresets, key = { it.id }) { preset ->
                        PresetCardItem(
                            preset = preset,
                            selected = preset.id == selectedPreset.id,
                            onClick = { vm.selectPreset(preset) },
                        )
                    }
                }
            }
        }

        // 4. Export Quality & Framing Options
        item(key = "export_options") {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
                border = BorderStroke(1.dp, ObsidianBorder),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = null,
                            tint = platformAccent,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "Pengaturan Kualitas",
                            style = MaterialTheme.typography.titleMedium,
                            color = InkPrimary,
                        )
                    }

                    // FitMode selector (hidden when preset keeps original aspect ratio)
                    if (!selectedPreset.keepAspectWithinMax) {
                        val allowedModes = if (activeKind == MediaKind.VIDEO) {
                            listOf(FitMode.CROP, FitMode.BLACK)
                        } else {
                            FitMode.entries
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Penyesuaian Bingkai (${selectedPreset.ratioLabel})",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                allowedModes.forEach { mode ->
                                    val selected = fitMode == mode
                                    Surface(
                                        color = if (selected) platformAccent.copy(alpha = 0.16f) else ObsidianSurfaceElevated,
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(
                                            width = if (selected) 1.4.dp else 1.dp,
                                            color = if (selected) platformAccent else ObsidianBorder,
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { vm.setFitMode(mode) }
                                            .testTag("fit_mode_${mode.name.lowercase()}"),
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                        ) {
                                            Text(
                                                text = mode.label,
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                ),
                                                color = if (selected) InkPrimary else InkSecondary,
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                }
                            }
                            Text(
                                text = fitMode.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = InkMuted,
                            )
                        }
                    }

                    if (activeKind == MediaKind.IMAGE) {
                        // Image Format Chips
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Format Keluaran",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                ImageOutputFormat.entries.forEach { format ->
                                    val selected = imageFormat == format
                                    Surface(
                                        color = if (selected) ElectricCyan.copy(alpha = 0.15f) else ObsidianSurfaceElevated,
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(
                                            width = if (selected) 1.4.dp else 1.dp,
                                            color = if (selected) ElectricCyan else ObsidianBorder,
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { vm.setImageFormat(format) }
                                            .testTag("format_${format.name.lowercase()}"),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = format.label,
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                ),
                                                color = if (selected) InkPrimary else InkSecondary,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // JPEG Quality Slider
                        if (imageFormat == ImageOutputFormat.JPEG) {
                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = "Kualitas JPEG",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InkSecondary,
                                    )
                                    Text(
                                        text = "$jpegQuality%",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = ElectricCyan,
                                    )
                                }
                                Slider(
                                    value = jpegQuality.toFloat(),
                                    onValueChange = { vm.setJpegQuality(it.toInt()) },
                                    valueRange = 75f..100f,
                                    modifier = Modifier.testTag("jpeg_quality_slider"),
                                    colors = SliderDefaults.colors(
                                        thumbColor = ElectricCyan,
                                        activeTrackColor = ElectricCyan,
                                        inactiveTrackColor = ObsidianBg,
                                    ),
                                )
                            }
                        } else {
                            Surface(
                                color = ObsidianSurfaceElevated,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = "PNG Lossless menyimpan gambar tanpa kompresi detail — ukuran file lebih besar namun paling tajam.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkSecondary,
                                    modifier = Modifier.padding(10.dp),
                                )
                            }
                        }

                        // Subtle Sharpen Toggle
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { vm.setSubtleSharpen(!subtleSharpen) }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoFixHigh,
                                    contentDescription = null,
                                    tint = ElectricCyan,
                                    modifier = Modifier.size(20.dp),
                                )
                                Column {
                                    Text(
                                        text = "Pertajam Halus (Anti-Buram)",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = InkPrimary,
                                    )
                                    Text(
                                        text = "Menjaga ketajaman tepi setelah dikompres aplikasi.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InkMuted,
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Switch(
                                checked = subtleSharpen,
                                onCheckedChange = { vm.setSubtleSharpen(it) },
                                modifier = Modifier.testTag("sharpen_switch"),
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = ObsidianBg,
                                    checkedTrackColor = ElectricCyan,
                                ),
                            )
                        }
                    } else {
                        // Video Spec Strip
                        Surface(
                            color = ObsidianSurfaceElevated,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.HighQuality,
                                    contentDescription = null,
                                    tint = platformAccent,
                                    modifier = Modifier.size(22.dp),
                                )
                                Column {
                                    Text(
                                        text = "Codec MP4 • H.264 + AAC Audio",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = InkPrimary,
                                    )
                                    Text(
                                        text = "Target ${selectedPreset.resolutionLabel} • ${selectedPreset.bitrateLabel} • ${selectedPreset.fps} fps",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = platformAccent,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 5. Action Button / Live Progress / Result
        item(key = "export_action") {
            when (val state = exportState) {
                is ExportState.Exporting -> {
                    ExportProgressCard(
                        progress = state.progress,
                        label = state.label,
                        onCancel = { vm.cancelExport() },
                    )
                }
                is ExportState.Completed -> {
                    ExportCompletedCard(
                        state = state,
                        onUploadDirect = {
                            MediaShareHelpers.uploadToPlatform(
                                context = context,
                                uri = state.result.outputUri,
                                kind = state.result.mediaKind,
                                platform = state.preset.platform,
                                presetId = state.preset.id,
                            )
                        },
                        onShare = {
                            MediaShareHelpers.shareMedia(
                                context = context,
                                uri = state.result.outputUri,
                                kind = state.result.mediaKind,
                            )
                        },
                        onOpenGallery = {
                            MediaShareHelpers.openInGallery(
                                context = context,
                                uri = state.result.outputUri,
                                kind = state.result.mediaKind,
                            )
                        },
                        onDismiss = { vm.dismissExportResult() },
                    )
                }
                is ExportState.Error -> {
                    ExportErrorCard(
                        message = state.message,
                        onDismiss = { vm.dismissExportResult() },
                    )
                }
                ExportState.Idle -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { vm.startExport() },
                            enabled = sourceMedia != null && !isInspecting,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 54.dp)
                                .testTag("export_now_button"),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ElectricCyan,
                                contentColor = OnElectricCyan,
                                disabledContainerColor = ObsidianSurfaceElevated,
                                disabledContentColor = InkMuted,
                            ),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.HighQuality,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Ekspor HD & Siap Upload ${selectedPlatform.shortName}",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            )
                        }
                        Text(
                            text = if (sourceMedia == null) {
                                "Pilih foto atau video di atas untuk memulai ekspor anti-pecah."
                            } else {
                                "Setelah ekspor selesai, tombol Upload langsung ke ${selectedPlatform.displayName} akan langsung muncul."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = InkMuted,
                            modifier = Modifier.padding(horizontal = 4.dp),
                        )
                    }
                }
            }
        }

        // 6. Quick Anti-Pecah Tip for active platform
        item(key = "quick_tip") {
            val tip = selectedPlatform.uploadTips.firstOrNull() ?: return@item
            Surface(
                color = ObsidianSurface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, ObsidianBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.TipsAndUpdates,
                        contentDescription = null,
                        tint = platformAccent,
                        modifier = Modifier.size(20.dp),
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Tips Unggah ${selectedPlatform.displayName}",
                            style = MaterialTheme.typography.labelLarge,
                            color = InkPrimary,
                        )
                        Text(
                            text = tip,
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary,
                        )
                    }
                }
            }
        }
    }
}
