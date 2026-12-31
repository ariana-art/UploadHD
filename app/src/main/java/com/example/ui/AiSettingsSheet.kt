package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.AiProvider
import com.example.data.AiSettings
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
import java.util.Locale

@Composable
fun AiSettingsDialog(
    initialSettings: AiSettings,
    testState: ConnectionTestState,
    onTestConnection: (AiSettings) -> Unit,
    onResetTestState: () -> Unit,
    onSave: (AiSettings) -> Unit,
    onClearKey: () -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        AiSettingsDialogContent(
            initialSettings = initialSettings,
            testState = testState,
            onTestConnection = onTestConnection,
            onResetTestState = onResetTestState,
            onSave = onSave,
            onClearKey = onClearKey,
            onDismiss = onDismiss,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 24.dp),
        )
    }
}

@Composable
fun AiSettingsDialogContent(
    initialSettings: AiSettings,
    testState: ConnectionTestState,
    onTestConnection: (AiSettings) -> Unit,
    onResetTestState: () -> Unit,
    onSave: (AiSettings) -> Unit,
    onClearKey: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var apiKey by remember(initialSettings) { mutableStateOf(initialSettings.apiKey) }
    var selectedProvider by remember(initialSettings) { mutableStateOf(initialSettings.provider) }
    var model by remember(initialSettings) { mutableStateOf(initialSettings.model.ifBlank { initialSettings.provider.defaultModel }) }
    var customBaseUrl by remember(initialSettings) { mutableStateOf(initialSettings.customBaseUrl) }
    var systemPrompt by remember(initialSettings) { mutableStateOf(initialSettings.systemPrompt) }
    var temperature by remember(initialSettings) { mutableFloatStateOf(initialSettings.temperature) }
    var showKey by remember { mutableStateOf(false) }

    val detectedProvider = remember(apiKey) { AiProvider.detectFromKey(apiKey) }
    val providerAccent = Color(selectedProvider.colorHex)

    fun buildCandidate(): AiSettings = AiSettings(
        provider = selectedProvider,
        apiKey = apiKey.trim(),
        model = model.trim().ifBlank { selectedProvider.defaultModel },
        customBaseUrl = customBaseUrl.trim(),
        systemPrompt = systemPrompt.trim().ifBlank { AiSettings.DEFAULT_SYSTEM_PROMPT },
        temperature = temperature,
    )

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = ElectricCyan,
        unfocusedBorderColor = ObsidianBorder,
        focusedLabelColor = ElectricCyan,
        unfocusedLabelColor = InkMuted,
        focusedTextColor = InkPrimary,
        unfocusedTextColor = InkPrimary,
        cursorColor = ElectricCyan,
    )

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
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Key,
                    contentDescription = null,
                    tint = ElectricCyan,
                    modifier = Modifier.size(24.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Pengaturan AI Playground",
                        style = MaterialTheme.typography.titleLarge,
                        color = InkPrimary,
                    )
                    Text(
                        text = "Masukkan API key pribadi untuk memilih provider",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted,
                    )
                }
            }

            // API Key Input
            OutlinedTextField(
                value = apiKey,
                onValueChange = { next ->
                    apiKey = next
                    onResetTestState()
                    val detected = AiProvider.detectFromKey(next)
                    if (detected != null && detected != selectedProvider && selectedProvider != AiProvider.CUSTOM) {
                        selectedProvider = detected
                        model = detected.defaultModel
                    }
                },
                label = { Text("API Key Anda") },
                placeholder = { Text(selectedProvider.keyHint) },
                singleLine = true,
                visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { showKey = !showKey },
                            modifier = Modifier.testTag("ai_toggle_key_visibility"),
                        ) {
                            Icon(
                                imageVector = if (showKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (showKey) "Sembunyikan key" else "Tampilkan key",
                                tint = InkSecondary,
                            )
                        }
                        if (apiKey.isNotEmpty()) {
                            IconButton(
                                onClick = {
                                    apiKey = ""
                                    onClearKey()
                                    onResetTestState()
                                },
                                modifier = Modifier.testTag("ai_clear_key_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Hapus API key",
                                    tint = DangerRed,
                                )
                            }
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ai_api_key_input"),
                shape = RoundedCornerShape(12.dp),
                colors = fieldColors,
            )

            // Auto-detected provider callout
            if (detectedProvider != null) {
                Surface(
                    color = Color(detectedProvider.colorHex).copy(alpha = 0.14f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, Color(detectedProvider.colorHex).copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = Color(detectedProvider.colorHex),
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "Format key terdeteksi: ${detectedProvider.displayName}",
                            style = MaterialTheme.typography.labelMedium,
                            color = InkPrimary,
                        )
                    }
                }
            }

            // Provider Selector (shows all available providers clearly)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Pilih Provider AI",
                    style = MaterialTheme.typography.labelLarge,
                    color = InkPrimary,
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    AiProvider.entries.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            pair.forEach { provider ->
                                val selected = provider == selectedProvider
                                val accent = Color(provider.colorHex)
                                Surface(
                                    color = if (selected) accent.copy(alpha = 0.16f) else ObsidianSurfaceElevated,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) accent else ObsidianBorder,
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            selectedProvider = provider
                                            if (provider != AiProvider.CUSTOM) {
                                                model = provider.defaultModel
                                            }
                                            onResetTestState()
                                        }
                                        .testTag("ai_provider_${provider.name.lowercase()}"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(if (selected) accent else InkMuted.copy(alpha = 0.5f))
                                        )
                                        Text(
                                            text = provider.shortName,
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
                }
                Text(
                    text = selectedProvider.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted,
                )
            }

            // Custom Base URL (only for CUSTOM provider)
            if (selectedProvider == AiProvider.CUSTOM) {
                OutlinedTextField(
                    value = customBaseUrl,
                    onValueChange = {
                        customBaseUrl = it
                        onResetTestState()
                    },
                    label = { Text("Base URL (HTTPS OpenAI-Compatible)") },
                    placeholder = { Text("https://api.contoh.com/v1") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ai_custom_url_input"),
                    shape = RoundedCornerShape(12.dp),
                    colors = fieldColors,
                )
            }

            // Model ID + Quick-pick chips
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(
                    value = model,
                    onValueChange = {
                        model = it
                        onResetTestState()
                    },
                    label = { Text("Model AI") },
                    placeholder = { Text(selectedProvider.defaultModel.ifEmpty { "contoh: gpt-4o-mini" }) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ai_model_input"),
                    shape = RoundedCornerShape(12.dp),
                    colors = fieldColors,
                )

                if (selectedProvider.suggestedModels.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(selectedProvider.suggestedModels) { suggestion ->
                            val isChosen = model.trim() == suggestion
                            Surface(
                                color = if (isChosen) providerAccent.copy(alpha = 0.16f) else ObsidianSurfaceElevated,
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(1.dp, if (isChosen) providerAccent else ObsidianBorder),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable {
                                        model = suggestion
                                        onResetTestState()
                                    },
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                ) {
                                    Text(
                                        text = suggestion,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isChosen) providerAccent else InkSecondary,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Temperature Slider
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Kreativitas (Temperature)",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary,
                    )
                    Text(
                        text = String.format(Locale.US, "%.1f", temperature),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = ElectricCyan,
                    )
                }
                Slider(
                    value = temperature,
                    onValueChange = { temperature = it },
                    valueRange = 0f..1.2f,
                    colors = SliderDefaults.colors(
                        thumbColor = ElectricCyan,
                        activeTrackColor = ElectricCyan,
                        inactiveTrackColor = ObsidianBg,
                    ),
                )
            }

            // System Prompt
            OutlinedTextField(
                value = systemPrompt,
                onValueChange = { systemPrompt = it },
                label = { Text("Instruksi Sistem (System Prompt)") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ai_system_prompt_input"),
                shape = RoundedCornerShape(12.dp),
                colors = fieldColors,
            )
            TextButton(
                onClick = { systemPrompt = AiSettings.DEFAULT_SYSTEM_PROMPT },
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Reset Prompt Default", style = MaterialTheme.typography.labelSmall)
            }

            // Test Connection Status
            when (testState) {
                ConnectionTestState.Idle -> Unit
                ConnectionTestState.Testing -> {
                    Surface(
                        color = CyanContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            CircularProgressIndicator(
                                color = ElectricCyan,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp),
                            )
                            Text("Menguji koneksi ke ${selectedProvider.displayName}...", style = MaterialTheme.typography.bodySmall, color = InkPrimary)
                        }
                    }
                }
                is ConnectionTestState.Success -> {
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
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = OnlineEmerald, modifier = Modifier.size(18.dp))
                            Text(
                                text = "Terhubung! Balasan: ${testState.reply}",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                is ConnectionTestState.Failure -> {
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
                            Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = DangerRed, modifier = Modifier.size(18.dp))
                            Text(
                                text = testState.error,
                                style = MaterialTheme.typography.bodySmall,
                                color = InkPrimary,
                            )
                        }
                    }
                }
            }

            // Security note
            Surface(
                color = ObsidianSurfaceElevated,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = OnlineEmerald, modifier = Modifier.size(16.dp))
                    Text(
                        text = "API key disimpan terenkripsi di perangkat ini dan hanya dikirim ke URL provider HTTPS pilihan Anda.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary,
                    )
                }
            }

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = { onTestConnection(buildCandidate()) },
                    enabled = testState !is ConnectionTestState.Testing && apiKey.isNotBlank(),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("ai_test_connection_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.55f)),
                ) {
                    Icon(Icons.Rounded.NetworkCheck, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Tes", style = MaterialTheme.typography.labelLarge)
                }
                Button(
                    onClick = {
                        onSave(buildCandidate())
                        onDismiss()
                    },
                    modifier = Modifier
                        .weight(1.4f)
                        .heightIn(min = 48.dp)
                        .testTag("ai_save_settings_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ElectricCyan,
                        contentColor = OnElectricCyan,
                    ),
                ) {
                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Simpan", style = MaterialTheme.typography.labelLarge)
                }
            }

            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .heightIn(min = 48.dp),
            ) {
                Text("Tutup", color = InkSecondary)
            }
        }
    }
}
