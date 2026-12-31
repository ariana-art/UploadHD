package com.example.ui

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.ExportPreset
import com.example.data.FitMode
import com.example.data.MediaKind
import com.example.data.SocialPlatform
import com.example.data.SourceMediaInfo
import com.example.data.formatFileSize
import com.example.data.formatVideoDuration
import com.example.ui.theme.DangerContainer
import com.example.ui.theme.DangerRed
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.OnElectricCyan
import com.example.ui.theme.OnlineContainer
import com.example.ui.theme.OnlineEmerald

@Composable
fun StudioHeroPickerCard(
    onPickImage: () -> Unit,
    onPickVideo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isPreview = LocalInspectionMode.current
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
        border = BorderStroke(1.dp, ObsidianBorder),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 230.dp)
        ) {
            if (!isPreview) {
                AsyncImage(
                    model = R.drawable.img_hd_studio_hero_1798690626963,
                    contentDescription = stringResource(R.string.cd_studio_hero),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize(),
                )
            }
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                ObsidianBg.copy(alpha = 0.25f),
                                ObsidianBg.copy(alpha = 0.78f),
                                ObsidianBg.copy(alpha = 0.96f),
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    color = ObsidianSurfaceElevated.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.4f)),
                ) {
                    Text(
                        text = "WhatsApp • TikTok • Instagram",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricCyan,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Ekspor Foto & Video Tetap Tajam",
                    style = MaterialTheme.typography.headlineLarge,
                    color = InkPrimary,
                )
                Text(
                    text = "Sesuaikan resolusi, rasio, dan bitrate H.264 langsung di perangkat agar hasil unggahan tidak pecah atau terpotong.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkSecondary,
                )

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = onPickImage,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 50.dp)
                            .testTag("pick_photo_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricCyan,
                            contentColor = OnElectricCyan,
                        ),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Image,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.pick_photo),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }

                    OutlinedButton(
                        onClick = onPickVideo,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 50.dp)
                            .testTag("pick_video_button"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.2.dp, ElectricCyan.copy(alpha = 0.65f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = ObsidianBg.copy(alpha = 0.6f),
                            contentColor = InkPrimary,
                        ),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Videocam,
                            contentDescription = null,
                            tint = ElectricCyan,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.pick_video),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SelectedMediaPreviewCard(
    source: SourceMediaInfo,
    preset: ExportPreset,
    fitMode: FitMode,
    onPickImage: () -> Unit,
    onPickVideo: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isPreview = LocalInspectionMode.current
    val targetRatio = if (preset.keepAspectWithinMax && source.width > 0 && source.height > 0) {
        (source.width.toFloat() / source.height.toFloat()).coerceIn(0.5f, 2.2f)
    } else {
        (preset.width.toFloat() / preset.height.toFloat()).coerceIn(0.5f, 2.2f)
    }
    val accent = Color(preset.platform.colorHex)

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
        border = BorderStroke(1.dp, ObsidianBorder),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Surface(
                        color = accent.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Icon(
                            imageVector = if (source.kind == MediaKind.VIDEO) Icons.Rounded.Movie else Icons.Rounded.Image,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier
                                .padding(6.dp)
                                .size(18.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = source.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            color = InkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val meta = buildString {
                            append(formatFileSize(source.sizeBytes))
                            if (source.kind == MediaKind.VIDEO && source.durationMs > 0) {
                                append(" • ")
                                append(formatVideoDuration(source.durationMs))
                            }
                        }
                        Text(
                            text = meta,
                            style = MaterialTheme.typography.labelSmall,
                            color = InkMuted,
                        )
                    }
                }
                IconButton(
                    onClick = onClear,
                    modifier = Modifier.testTag("clear_media_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Hapus pilihan media",
                        tint = InkSecondary,
                    )
                }
            }

            // Live Aspect Ratio Preview Stage
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(250.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(ObsidianBg)
                    .padding(12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .aspectRatio(targetRatio, matchHeightConstraintsFirst = targetRatio < 1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(ObsidianBg)
                        .border(1.5.dp, accent.copy(alpha = 0.7f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    if (source.kind == MediaKind.IMAGE && !isPreview) {
                        when (fitMode) {
                            FitMode.CROP -> {
                                AsyncImage(
                                    model = source.uri,
                                    contentDescription = stringResource(R.string.cd_media_preview),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                            FitMode.BLUR -> {
                                val bgModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                    Modifier
                                        .fillMaxSize()
                                        .blur(18.dp)
                                } else {
                                    Modifier.fillMaxSize()
                                }
                                AsyncImage(
                                    model = source.uri,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = bgModifier,
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(ObsidianBg.copy(alpha = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) 0.35f else 0.65f))
                                )
                                AsyncImage(
                                    model = source.uri,
                                    contentDescription = stringResource(R.string.cd_media_preview),
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                            FitMode.BLACK -> {
                                AsyncImage(
                                    model = source.uri,
                                    contentDescription = stringResource(R.string.cd_media_preview),
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }
                    } else {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(CircleShape)
                                    .background(accent.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = if (source.kind == MediaKind.VIDEO) Icons.Rounded.Videocam else Icons.Rounded.Image,
                                    contentDescription = stringResource(R.string.cd_media_preview),
                                    tint = accent,
                                    modifier = Modifier.size(28.dp),
                                )
                            }
                            Text(
                                text = "Rasio ${preset.ratioLabel}",
                                style = MaterialTheme.typography.titleSmall,
                                color = InkPrimary,
                            )
                            Text(
                                text = preset.resolutionLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = accent,
                            )
                            if (source.kind == MediaKind.VIDEO && source.durationMs > 0) {
                                Text(
                                    text = formatVideoDuration(source.durationMs),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InkSecondary,
                                )
                            }
                        }
                    }

                    // Ratio corner badge
                    Surface(
                        color = ObsidianBg.copy(alpha = 0.78f),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(6.dp),
                    ) {
                        Text(
                            text = preset.ratioLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
            }

            // Before -> After Resolution Bar
            Surface(
                color = ObsidianSurfaceElevated,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Text(
                            text = "Asli",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkMuted,
                        )
                        Text(
                            text = source.resolutionLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = InkSecondary,
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(18.dp),
                    )
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "Target ${preset.platform.shortName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkMuted,
                        )
                        Text(
                            text = preset.resolutionLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = accent,
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onPickImage,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("replace_photo_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, ObsidianBorder),
                ) {
                    Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Ganti Foto", style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(
                    onClick = onPickVideo,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("replace_video_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, ObsidianBorder),
                ) {
                    Icon(Icons.Rounded.Videocam, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Ganti Video", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
fun PlatformPillRow(
    selectedPlatform: SocialPlatform,
    onSelect: (SocialPlatform) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SocialPlatform.entries.forEach { platform ->
            val selected = platform == selectedPlatform
            val accent = Color(platform.colorHex)
            Surface(
                color = if (selected) accent.copy(alpha = 0.16f) else ObsidianSurface,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(
                    width = if (selected) 1.5.dp else 1.dp,
                    color = if (selected) accent else ObsidianBorder,
                ),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onSelect(platform) }
                    .testTag("platform_pill_${platform.name.lowercase()}"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (selected) accent else InkMuted.copy(alpha = 0.5f))
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = platform.displayName,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        ),
                        color = if (selected) InkPrimary else InkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
fun PresetCardItem(
    preset: ExportPreset,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = Color(preset.platform.colorHex)
    Card(
        modifier = modifier
            .width(190.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable { onClick() }
            .testTag("preset_card_${preset.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) ObsidianSurfaceHigh else ObsidianSurface,
        ),
        border = BorderStroke(
            width = if (selected) 1.6.dp else 1.dp,
            color = if (selected) accent else ObsidianBorder,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    color = accent.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(6.dp),
                ) {
                    Text(
                        text = preset.badge,
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
                Text(
                    text = preset.ratioLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = InkSecondary,
                )
            }

            Text(
                text = preset.name,
                style = MaterialTheme.typography.titleMedium,
                color = InkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Text(
                text = buildString {
                    append(preset.resolutionLabel)
                    if (preset.bitrateLabel.isNotEmpty()) {
                        append(" • ")
                        append(preset.bitrateLabel)
                    }
                },
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = accent,
            )

            Text(
                text = preset.note,
                style = MaterialTheme.typography.bodySmall,
                color = InkMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun ExportProgressCard(
    progress: Int,
    label: String,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = ObsidianSurfaceElevated),
        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.5f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmall,
                    color = InkPrimary,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "$progress%",
                    style = MaterialTheme.typography.titleMedium,
                    color = ElectricCyan,
                )
            }
            LinearProgressIndicator(
                progress = { (progress / 100f).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = ElectricCyan,
                trackColor = ObsidianBg,
            )
            OutlinedButton(
                onClick = onCancel,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("cancel_export_button"),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.6f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = DangerRed),
            ) {
                Text(stringResource(R.string.cancel_export))
            }
        }
    }
}

@Composable
fun ExportCompletedCard(
    state: ExportState.Completed,
    onUploadDirect: () -> Unit,
    onShare: () -> Unit,
    onOpenGallery: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val folderHint = if (state.result.mediaKind == MediaKind.VIDEO) "Movies/HD Ekspor" else "Pictures/HD Ekspor"
    val platformAccent = Color(state.preset.platform.colorHex)
    val bitrateText = if (state.result.actualBitrateBps > 0L) {
        String.format(java.util.Locale.US, "%.1f Mbps", state.result.actualBitrateBps / 1_000_000.0)
    } else ""

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = OnlineContainer),
        border = BorderStroke(1.dp, OnlineEmerald.copy(alpha = 0.55f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "Ekspor berhasil",
                    tint = OnlineEmerald,
                    modifier = Modifier.size(28.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Berhasil Diekspor & Terverifikasi!",
                        style = MaterialTheme.typography.titleMedium,
                        color = InkPrimary,
                    )
                    Text(
                        text = "Tersimpan di $folderHint",
                        style = MaterialTheme.typography.bodySmall,
                        color = OnlineEmerald,
                    )
                }
            }

            Surface(
                color = ObsidianBg.copy(alpha = 0.6f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "${state.preset.platform.displayName} • ${state.preset.name}",
                        style = MaterialTheme.typography.labelLarge,
                        color = InkPrimary,
                    )
                    Text(
                        text = "Resolusi: ${state.source.resolutionLabel} → ${state.result.width}×${state.result.height}",
                        style = MaterialTheme.typography.labelSmall,
                        color = InkSecondary,
                    )
                    Text(
                        text = "Ukuran: ${formatFileSize(state.source.sizeBytes)} → ${formatFileSize(state.result.exportedSizeBytes)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = InkSecondary,
                    )
                    if (state.result.formatLabel.isNotEmpty() || bitrateText.isNotEmpty()) {
                        val extraSpec = buildString {
                            if (state.result.formatLabel.isNotEmpty()) append(state.result.formatLabel)
                            if (bitrateText.isNotEmpty()) {
                                if (isNotEmpty()) append(" • ")
                                append("Bitrate aktual $bitrateText")
                            }
                            if (state.result.isSharpened) {
                                if (isNotEmpty()) append(" • ")
                                append("Anti-Buram Aktif")
                            }
                        }
                        Text(
                            text = extraSpec,
                            style = MaterialTheme.typography.labelSmall,
                            color = OnlineEmerald,
                        )
                    }
                }
            }

            // Primary Direct Upload Button
            Button(
                onClick = onUploadDirect,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("direct_upload_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = platformAccent,
                    contentColor = ObsidianBg,
                ),
            ) {
                Icon(
                    imageVector = Icons.Rounded.CloudUpload,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Upload ke ${state.preset.platform.displayName}",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onShare,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("share_result_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, OnlineEmerald.copy(alpha = 0.55f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = InkPrimary),
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Aplikasi Lain", style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(
                    onClick = onOpenGallery,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("open_gallery_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, OnlineEmerald.copy(alpha = 0.55f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = InkPrimary),
                ) {
                    Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Lihat Galeri", style = MaterialTheme.typography.labelMedium)
                }
            }

            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .heightIn(min = 48.dp)
                    .testTag("dismiss_result_button"),
            ) {
                Text("Tutup & Ekspor Ulang", color = InkSecondary)
            }
        }
    }
}

@Composable
fun ExportErrorCard(
    message: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = DangerContainer),
        border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.6f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.ErrorOutline,
                contentDescription = "Gagal ekspor",
                tint = DangerRed,
                modifier = Modifier.size(24.dp),
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = InkPrimary,
                modifier = Modifier.weight(1f),
            )
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text("Tutup", color = DangerRed)
            }
        }
    }
}
