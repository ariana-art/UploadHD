package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AiChatMessage
import com.example.data.AiProvider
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

private val quickPrompts = listOf(
    "Buat caption TikTok singkat & menarik",
    "Beri 5 hook video Reels 3 detik",
    "Tips kamera HP agar tidak pecah saat upload",
    "Ide hashtag Instagram niche produk lokal",
)

@Composable
fun PlaygroundScreen(
    vm: AiPlaygroundViewModel,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val settings by vm.settings.collectAsStateWithLifecycle()
    val messages by vm.messages.collectAsStateWithLifecycle()
    val isSending by vm.isSending.collectAsStateWithLifecycle()
    val errorMessage by vm.errorMessage.collectAsStateWithLifecycle()
    val testState by vm.testState.collectAsStateWithLifecycle()

    var inputText by rememberSaveable { mutableStateOf("") }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val providerAccent = Color(settings.provider.colorHex)

    LaunchedEffect(messages.size, isSending) {
        val target = messages.size + if (isSending) 1 else 0
        if (target > 0) {
            listState.animateScrollToItem((target - 1).coerceAtLeast(0))
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Active Provider Bar + Settings Button
        Surface(
            color = ObsidianSurface,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(
                1.dp,
                if (settings.isConfigured) providerAccent.copy(alpha = 0.5f) else ObsidianBorder,
            ),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { showSettings = true }
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(providerAccent.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = providerAccent,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (settings.isConfigured) settings.provider.displayName else "AI Belum Diatur",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = InkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = if (settings.isConfigured) {
                                settings.effectiveModel
                            } else {
                                "Ketuk Pengaturan untuk memasukkan API key"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (settings.isConfigured) providerAccent else InkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (messages.isNotEmpty()) {
                        IconButton(
                            onClick = { vm.clearChat() },
                            modifier = Modifier.testTag("ai_clear_chat_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteSweep,
                                contentDescription = "Bersihkan percakapan",
                                tint = InkSecondary,
                            )
                        }
                    }
                    IconButton(
                        onClick = { showSettings = true },
                        modifier = Modifier.testTag("ai_open_settings_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Pengaturan AI",
                            tint = ElectricCyan,
                        )
                    }
                }
            }
        }

        // Error Banner
        errorMessage?.let { err ->
            Surface(
                color = DangerContainer,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = DangerRed, modifier = Modifier.size(18.dp))
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = InkPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        onClick = { vm.dismissError() },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text("Tutup", color = DangerRed)
                    }
                }
            }
        }

        // Chat Body / Empty Onboarding
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            if (messages.isEmpty() && !isSending) {
                PlaygroundEmptyState(
                    isConfigured = settings.isConfigured,
                    provider = settings.provider,
                    onOpenSettings = { showSettings = true },
                    onPickQuickPrompt = { prompt ->
                        if (settings.isConfigured) {
                            vm.sendMessage(prompt)
                        } else {
                            inputText = prompt
                            showSettings = true
                        }
                    },
                )
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(messages, key = { it.id }) { msg ->
                        ChatBubble(
                            message = msg,
                            onCopy = {
                                val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cb.setPrimaryClip(ClipData.newPlainText("Balasan AI", msg.text))
                                Toast.makeText(context, "Balasan disalin!", Toast.LENGTH_SHORT).show()
                            },
                        )
                    }
                    if (isSending) {
                        item(key = "typing_indicator") {
                            Surface(
                                color = ObsidianSurfaceElevated,
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, providerAccent.copy(alpha = 0.4f)),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    CircularProgressIndicator(
                                        color = providerAccent,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = "${settings.provider.shortName} sedang mengetik...",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InkSecondary,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Composer Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                placeholder = {
                    Text(
                        if (settings.isConfigured) {
                            "Tanya ${settings.provider.shortName}..."
                        } else {
                            "Atur API key dulu di Pengaturan..."
                        }
                    )
                },
                maxLines = 4,
                modifier = Modifier
                    .weight(1f)
                    .testTag("ai_prompt_input"),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ElectricCyan,
                    unfocusedBorderColor = ObsidianBorder,
                    focusedTextColor = InkPrimary,
                    unfocusedTextColor = InkPrimary,
                    cursorColor = ElectricCyan,
                    focusedContainerColor = ObsidianSurface,
                    unfocusedContainerColor = ObsidianSurface,
                ),
            )
            Button(
                onClick = {
                    if (!settings.isConfigured) {
                        showSettings = true
                        return@Button
                    }
                    val prompt = inputText
                    inputText = ""
                    vm.sendMessage(prompt)
                },
                enabled = !isSending && (inputText.isNotBlank() || !settings.isConfigured),
                modifier = Modifier
                    .size(54.dp)
                    .testTag("ai_send_button"),
                shape = RoundedCornerShape(16.dp),
                contentPadding = PaddingValues(0.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ElectricCyan,
                    contentColor = OnElectricCyan,
                    disabledContainerColor = ObsidianSurfaceElevated,
                    disabledContentColor = InkMuted,
                ),
            ) {
                Icon(
                    imageVector = if (settings.isConfigured) Icons.AutoMirrored.Rounded.Send else Icons.Rounded.Key,
                    contentDescription = if (settings.isConfigured) "Kirim pesan" else "Atur API key",
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }

    if (showSettings) {
        AiSettingsDialog(
            initialSettings = settings,
            testState = testState,
            onTestConnection = { vm.testConnection(it) },
            onResetTestState = { vm.resetTestState() },
            onSave = { vm.saveSettings(it) },
            onClearKey = { vm.clearApiKey() },
            onDismiss = { showSettings = false },
        )
    }
}

@Composable
private fun PlaygroundEmptyState(
    isConfigured: Boolean,
    provider: AiProvider,
    onOpenSettings: () -> Unit,
    onPickQuickPrompt: (String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(vertical = 12.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(68.dp)
                .clip(CircleShape)
                .background(CyanContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = ElectricCyan,
                modifier = Modifier.size(32.dp),
            )
        }
        Spacer(modifier = Modifier.size(14.dp))
        Text(
            text = if (isConfigured) "Playground ${provider.shortName} Siap" else "AI Playground Pribadi",
            style = MaterialTheme.typography.titleLarge,
            color = InkPrimary,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.size(6.dp))
        Text(
            text = if (isConfigured) {
                "Tanyakan ide konten, caption, hook video, atau pengaturan upload tajam langsung dari sini."
            } else {
                "Masukkan API key pribadi Anda untuk memilih provider Gemini, OpenAI, Groq, OpenRouter, Claude, atau endpoint kustom."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = InkSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 320.dp),
        )

        if (!isConfigured) {
            Spacer(modifier = Modifier.size(16.dp))
            Button(
                onClick = onOpenSettings,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("ai_empty_open_settings"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ElectricCyan,
                    contentColor = OnElectricCyan,
                ),
            ) {
                Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Masukkan API Key & Provider")
            }
            Spacer(modifier = Modifier.size(14.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(AiProvider.entries.filter { it != AiProvider.CUSTOM }) { item ->
                    Surface(
                        color = Color(item.colorHex).copy(alpha = 0.14f),
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, Color(item.colorHex).copy(alpha = 0.4f)),
                    ) {
                        Text(
                            text = item.shortName,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(item.colorHex),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.size(20.dp))
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "Coba Prompt Cepat:",
                style = MaterialTheme.typography.labelMedium,
                color = InkMuted,
            )
            quickPrompts.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    pair.forEach { prompt ->
                        Card(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onPickQuickPrompt(prompt) },
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
                            border = BorderStroke(1.dp, ObsidianBorder),
                        ) {
                            Text(
                                text = prompt,
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary,
                                modifier = Modifier.padding(12.dp),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatBubble(
    message: AiChatMessage,
    onCopy: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.isUser) Arrangement.End else Arrangement.Start,
    ) {
        Surface(
            color = if (message.isUser) CyanContainer else ObsidianSurfaceElevated,
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (message.isUser) 18.dp else 4.dp,
                bottomEnd = if (message.isUser) 4.dp else 18.dp,
            ),
            border = BorderStroke(
                1.dp,
                if (message.isUser) ElectricCyan.copy(alpha = 0.45f) else ObsidianBorder,
            ),
            modifier = Modifier.widthIn(max = 310.dp),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (!message.isUser && message.providerName.isNotEmpty()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "${message.providerName} • ${message.modelName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricCyan,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            onClick = onCopy,
                            modifier = Modifier.testTag("ai_copy_reply_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "Salin balasan",
                                tint = InkSecondary,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkPrimary,
                )
            }
        }
    }
}
