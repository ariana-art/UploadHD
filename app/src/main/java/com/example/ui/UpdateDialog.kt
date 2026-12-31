package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.BuildConfig
import com.example.data.AppUpdateChecker
import com.example.data.UpdateCheckResult
import com.example.ui.theme.CyanContainer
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
import com.example.ui.theme.OnElectricCyan
import com.example.ui.theme.OnlineContainer
import com.example.ui.theme.OnlineEmerald
import kotlinx.coroutines.launch

@Composable
fun AppUpdateDialog(
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        AppUpdateDialogContent(onDismiss = onDismiss)
    }
}

@Composable
fun AppUpdateDialogContent(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var manifestUrl by remember {
        mutableStateOf(AppUpdateChecker.getSavedManifestUrl(context))
    }
    var checkState by remember {
        mutableStateOf<UpdateCheckResult>(UpdateCheckResult.Idle)
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = ObsidianSurface,
        border = BorderStroke(1.dp, ObsidianBorder),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.SystemUpdateAlt,
                    contentDescription = null,
                    tint = ElectricCyan,
                    modifier = Modifier.size(24.dp),
                )
                Text(
                    text = "Pembaruan Aplikasi",
                    style = MaterialTheme.typography.titleLarge,
                    color = InkPrimary,
                )
            }

            // Current Version Card
            Surface(
                color = ObsidianSurfaceElevated,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, ObsidianBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "Versi Terpasang",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkMuted,
                        )
                        Text(
                            text = "HD Ekspor v${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.titleMedium,
                            color = InkPrimary,
                        )
                    }
                    Surface(
                        color = CyanContainer,
                        shape = RoundedCornerShape(999.dp),
                    ) {
                        Text(
                            text = "Build ${BuildConfig.VERSION_CODE}",
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricCyan,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            // HTTPS Manifest URL input
            OutlinedTextField(
                value = manifestUrl,
                onValueChange = {
                    manifestUrl = it
                    if (checkState !is UpdateCheckResult.Idle && checkState !is UpdateCheckResult.Checking) {
                        checkState = UpdateCheckResult.Idle
                    }
                },
                label = { Text("URL Manifest Update (HTTPS)") },
                placeholder = { Text("https://domain.com/update.json") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("update_manifest_url_input"),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ElectricCyan,
                    unfocusedBorderColor = ObsidianBorder,
                    focusedLabelColor = ElectricCyan,
                    unfocusedLabelColor = InkMuted,
                    focusedTextColor = InkPrimary,
                    unfocusedTextColor = InkPrimary,
                    cursorColor = ElectricCyan,
                ),
            )

            // Check Button
            Button(
                onClick = {
                    AppUpdateChecker.saveManifestUrl(context, manifestUrl)
                    checkState = UpdateCheckResult.Checking
                    scope.launch {
                        checkState = AppUpdateChecker.checkForUpdate(manifestUrl)
                    }
                },
                enabled = checkState !is UpdateCheckResult.Checking,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("check_update_button"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ElectricCyan,
                    contentColor = OnElectricCyan,
                ),
            ) {
                if (checkState is UpdateCheckResult.Checking) {
                    CircularProgressIndicator(
                        color = OnElectricCyan,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Memeriksa...")
                } else {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Cek Pembaruan", style = MaterialTheme.typography.labelLarge)
                }
            }

            // Result Status Card
            when (val state = checkState) {
                UpdateCheckResult.Idle, UpdateCheckResult.Checking -> Unit
                UpdateCheckResult.NotConfigured -> {
                    Surface(
                        color = ObsidianSurfaceElevated,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, ObsidianBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "Masukkan URL file update.json HTTPS (misalnya di GitHub Releases/Pages atau server Anda) agar aplikasi bisa mengecek versi terbaru.",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }
                is UpdateCheckResult.UpToDate -> {
                    Surface(
                        color = OnlineContainer,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, OnlineEmerald.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = OnlineEmerald, modifier = Modifier.size(20.dp))
                            Text(
                                text = "Anda sudah memakai versi terbaru (v${state.currentVersion}, Build ${state.currentCode}).",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkPrimary,
                            )
                        }
                    }
                }
                is UpdateCheckResult.UpdateAvailable -> {
                    Surface(
                        color = CyanContainer,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "Versi Baru Tersedia: v${state.manifest.versionName} (Build ${state.manifest.versionCode})",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = ElectricCyan,
                            )
                            Text(
                                text = state.manifest.releaseNotes,
                                style = MaterialTheme.typography.bodySmall,
                                color = InkPrimary,
                            )
                            Button(
                                onClick = {
                                    AppUpdateChecker.openDownloadLink(context, state.manifest.downloadUrl)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("download_update_button"),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = OnlineEmerald,
                                    contentColor = ObsidianBg,
                                ),
                            ) {
                                Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Unduh Pembaruan")
                            }
                        }
                    }
                }
                is UpdateCheckResult.Error -> {
                    Surface(
                        color = DangerContainer,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = DangerRed, modifier = Modifier.size(20.dp))
                            Text(
                                text = state.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = InkPrimary,
                            )
                        }
                    }
                }
            }

            // Sample JSON template copy button
            OutlinedButton(
                onClick = {
                    val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cb.setPrimaryClip(ClipData.newPlainText("update.json", AppUpdateChecker.SAMPLE_MANIFEST_JSON))
                    Toast.makeText(context, "Contoh JSON update.json disalin!", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("copy_sample_manifest_button"),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, ObsidianBorder),
            ) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = InkSecondary, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Salin Contoh update.json", color = InkSecondary, style = MaterialTheme.typography.labelMedium)
            }

            Text(
                text = "Demi keamanan, tautan pembaruan dibuka melalui browser resmi tanpa izin instalasi APK otomatis.",
                style = MaterialTheme.typography.bodySmall,
                color = InkMuted,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text("Tutup", color = ElectricCyan)
                }
            }
        }
    }
}
