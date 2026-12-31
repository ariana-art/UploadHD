package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.ExportDatabase
import com.example.data.ExportPresets
import com.example.data.ExportRecordEntity
import com.example.data.MediaKind
import com.example.data.SocialPlatform
import com.example.data.formatFileSize
import com.example.data.formatVideoDuration
import com.example.ui.HdEksporApp
import com.example.ui.theme.HdEksporTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class HdEksporRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun appName_matchesHdEkspor() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("HD Ekspor", context.getString(R.string.app_name))
    }

    @Test
    fun exportPresets_coverAllPlatformsAndMediaKindsWithValidSpecs() {
        val ids = ExportPresets.all.map { it.id }
        assertEquals("Preset IDs must be unique", ids.size, ids.toSet().size)

        SocialPlatform.entries.forEach { platform ->
            assertTrue("${platform.name} must have upload tips", platform.uploadTips.isNotEmpty())
            val images = ExportPresets.forPlatformAndKind(platform, MediaKind.IMAGE)
            val videos = ExportPresets.forPlatformAndKind(platform, MediaKind.VIDEO)
            assertTrue("${platform.name} must have image presets", images.isNotEmpty())
            assertTrue("${platform.name} must have video presets", videos.isNotEmpty())

            images.forEach { preset ->
                assertTrue(preset.width > 0 && preset.height > 0)
                assertTrue(preset.defaultQuality in 75..100)
            }
            videos.forEach { preset ->
                assertTrue(preset.width > 0 && preset.height > 0)
                assertTrue("Video bitrate must be positive for ${preset.id}", preset.bitrateBps > 0)
                assertTrue(preset.fps > 0)
            }
        }
    }

    @Test
    fun formatHelpers_returnExpectedStrings() {
        assertEquals("0 KB", formatFileSize(0L))
        assertEquals("512 KB", formatFileSize(512L * 1024L))
        assertEquals("2.50 MB", formatFileSize((2.5 * 1024.0 * 1024.0).toLong()))
        assertEquals("0:45", formatVideoDuration(45_000L))
        assertEquals("2:05", formatVideoDuration(125_000L))
    }

    @Test
    fun exportDatabase_insertObserveDeleteClear_works() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, ExportDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val dao = db.exportDao()
            val sample = ExportRecordEntity(
                id = "rec-1",
                platformName = SocialPlatform.TIKTOK.name,
                presetId = "tt_vid_fyp",
                presetLabel = "FYP Full HD",
                mediaKind = MediaKind.VIDEO.name,
                sourceResolution = "720×1280",
                targetResolution = "1080×1920",
                originalSizeBytes = 1_500_000L,
                exportedSizeBytes = 4_200_000L,
                outputUri = "content://media/external/video/media/1",
                fileName = "HD_TikTok_tt_vid_fyp.mp4",
                createdAtMillis = 1_700_000_000_000L,
            )
            dao.insert(sample)
            val afterInsert = dao.observeAll().first()
            assertEquals(1, afterInsert.size)
            assertEquals(SocialPlatform.TIKTOK, afterInsert.first().platform)
            assertEquals(MediaKind.VIDEO, afterInsert.first().kind)

            dao.deleteById("rec-1")
            assertTrue(dao.observeAll().first().isEmpty())

            dao.insert(sample.copy(id = "rec-2"))
            dao.insert(sample.copy(id = "rec-3"))
            dao.clearAll()
            assertTrue(dao.observeAll().first().isEmpty())
        } finally {
            db.close()
        }
    }

    @Test
    fun hdEksporApp_navigationAndPresetSelectionFlow_works() {
        composeTestRule.setContent {
            HdEksporTheme {
                HdEksporApp()
            }
        }
        composeTestRule.waitForIdle()

        // Studio initial state renders picker & export button
        composeTestRule.onNodeWithText("HD Ekspor").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pick_photo_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pick_video_button").assertIsDisplayed()

        // Switch to TikTok platform
        composeTestRule.onNodeWithTag("platform_pill_tiktok").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Preset Foto TikTok").assertIsDisplayed()

        // Navigate to Guide tab and apply an Instagram preset
        composeTestRule.onNodeWithTag("nav_tab_guide").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("guide_filter_instagram").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("guide_use_ig_img_portrait").performClick()
        composeTestRule.waitForIdle()

        // Returned to Studio with Instagram selected
        composeTestRule.onNodeWithText("Preset Foto Instagram").assertIsDisplayed()

        // Navigate to History tab and verify empty state
        composeTestRule.onNodeWithTag("nav_tab_history").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Belum Ada Riwayat Ekspor").assertIsDisplayed()
        composeTestRule.onNodeWithTag("open_update_dialog_button").assertIsDisplayed()
    }

    @Test
    fun appUpdateDialog_rendersVersionAndControls() {
        composeTestRule.setContent {
            HdEksporTheme {
                com.example.ui.AppUpdateDialogContent(onDismiss = {})
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Pembaruan Aplikasi").assertIsDisplayed()
        composeTestRule.onNodeWithTag("update_manifest_url_input").assertIsDisplayed()
        composeTestRule.onNodeWithTag("check_update_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("copy_sample_manifest_button").assertIsDisplayed()
    }

    @Test
    fun appUpdateChecker_validatesHttpsAndParsesManifests() {
        assertTrue(com.example.data.AppUpdateChecker.isValidHttpsUrl("https://example.com/update.json"))
        assertTrue(!com.example.data.AppUpdateChecker.isValidHttpsUrl("http://example.com/update.json"))
        assertTrue(!com.example.data.AppUpdateChecker.isValidHttpsUrl(""))

        val newerJson = """
            {"versionCode": 5, "versionName": "2.0", "releaseNotes": "Fitur baru", "downloadUrl": "https://example.com/app"}
        """.trimIndent()
        val newerResult = com.example.data.AppUpdateChecker.parseManifestJson(newerJson, currentCode = 1, currentVersion = "1.0")
        assertTrue(newerResult is com.example.data.UpdateCheckResult.UpdateAvailable)
        val avail = newerResult as com.example.data.UpdateCheckResult.UpdateAvailable
        assertEquals(5, avail.manifest.versionCode)
        assertEquals("2.0", avail.manifest.versionName)

        val sameJson = """
            {"versionCode": 1, "versionName": "1.0", "releaseNotes": "Sama", "downloadUrl": "https://example.com/app"}
        """.trimIndent()
        val sameResult = com.example.data.AppUpdateChecker.parseManifestJson(sameJson, currentCode = 1, currentVersion = "1.0")
        assertTrue(sameResult is com.example.data.UpdateCheckResult.UpToDate)

        val insecureDownload = """
            {"versionCode": 2, "versionName": "1.1", "releaseNotes": "HTTP", "downloadUrl": "http://example.com/app.apk"}
        """.trimIndent()
        val insecureResult = com.example.data.AppUpdateChecker.parseManifestJson(insecureDownload, currentCode = 1, currentVersion = "1.0")
        assertTrue(insecureResult is com.example.data.UpdateCheckResult.Error)

        val badJson = "{broken"
        assertTrue(com.example.data.AppUpdateChecker.parseManifestJson(badJson) is com.example.data.UpdateCheckResult.Error)
    }

    @Test
    fun videoAndImageHelpers_enforceEvenH264DimensionsAndNoUpscale() {
        assertEquals(1080, com.example.data.VideoExportEngine.evenDimension(1080))
        assertEquals(566, com.example.data.VideoExportEngine.evenDimension(567))
        assertEquals(2, com.example.data.VideoExportEngine.evenDimension(1))

        val waChat = ExportPresets.byId("wa_img_chat")!!
        // Small photo must not be softly upscaled beyond its native dimensions
        assertEquals(1000 to 750, com.example.data.ImageExportEngine.computeTargetDimensions(1000, 750, waChat))
        // Large photo shrinks cleanly keeping exact aspect ratio within 1600px
        assertEquals(1600 to 1200, com.example.data.ImageExportEngine.computeTargetDimensions(4000, 3000, waChat))
    }

    @Test
    fun exportCompletedCard_showsDirectUploadAndVerifiedSpecs() {
        val preset = ExportPresets.byId("tt_vid_fyp")!!
        val source = com.example.data.SourceMediaInfo(
            uri = android.net.Uri.parse("content://media/external/video/media/10"),
            kind = MediaKind.VIDEO,
            displayName = "sample.mp4",
            width = 720,
            height = 1280,
            sizeBytes = 2_000_000L,
            durationMs = 12_000L,
        )
        val result = com.example.data.ExportOutputResult(
            outputUri = android.net.Uri.parse("content://media/external/video/media/11"),
            fileName = "HD_TikTok_tt_vid_fyp.mp4",
            width = 1080,
            height = 1920,
            exportedSizeBytes = 5_500_000L,
            mediaKind = MediaKind.VIDEO,
            actualBitrateBps = 11_800_000L,
            formatLabel = "MP4 H.264 + AAC • 30 fps",
        )
        composeTestRule.setContent {
            HdEksporTheme {
                com.example.ui.ExportCompletedCard(
                    state = com.example.ui.ExportState.Completed(result, source, preset),
                    onUploadDirect = {},
                    onShare = {},
                    onOpenGallery = {},
                    onDismiss = {},
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("direct_upload_button").assertIsDisplayed()
        composeTestRule.onNodeWithText("Upload ke TikTok").assertIsDisplayed()
        composeTestRule.onNodeWithText("MP4 H.264 + AAC • 30 fps • Bitrate aktual 11.8 Mbps").assertIsDisplayed()
    }

    @Test
    fun aiProviderDetectionAndParsers_workCorrectly() {
        assertEquals(com.example.data.AiProvider.GEMINI, com.example.data.AiProvider.detectFromKey("AIzaSyFakeKey123"))
        assertEquals(com.example.data.AiProvider.OPENROUTER, com.example.data.AiProvider.detectFromKey("sk-or-v1-abc"))
        assertEquals(com.example.data.AiProvider.ANTHROPIC, com.example.data.AiProvider.detectFromKey("sk-ant-api03-xyz"))
        assertEquals(com.example.data.AiProvider.GROQ, com.example.data.AiProvider.detectFromKey("gsk_test123"))
        assertEquals(com.example.data.AiProvider.OPENAI, com.example.data.AiProvider.detectFromKey("sk-proj-test"))
        assertEquals(null, com.example.data.AiProvider.detectFromKey("unknown-key"))

        val geminiBody = """{"candidates":[{"content":{"parts":[{"text":"Halo dari Gemini!"}]}}]}"""
        assertEquals("Halo dari Gemini!", com.example.data.AiPlaygroundClient.parseGeminiResponse(geminiBody))

        val openAiBody = """{"choices":[{"message":{"content":"Halo dari OpenAI!"}}]}"""
        assertEquals("Halo dari OpenAI!", com.example.data.AiPlaygroundClient.parseOpenAiResponse(openAiBody))

        val anthropicBody = """{"content":[{"type":"text","text":"Halo dari Claude!"}]}"""
        assertEquals("Halo dari Claude!", com.example.data.AiPlaygroundClient.parseAnthropicResponse(anthropicBody))
    }

    @Test
    fun aiSettingsDialogContent_rendersAllProvidersAndControls() {
        composeTestRule.setContent {
            HdEksporTheme {
                com.example.ui.AiSettingsDialogContent(
                    initialSettings = com.example.data.AiSettings(),
                    testState = com.example.ui.ConnectionTestState.Idle,
                    onTestConnection = {},
                    onResetTestState = {},
                    onSave = {},
                    onClearKey = {},
                    onDismiss = {},
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Pengaturan AI Playground").assertIsDisplayed()
        composeTestRule.onNodeWithTag("ai_api_key_input").assertIsDisplayed()
        composeTestRule.onNodeWithTag("ai_provider_gemini").assertIsDisplayed()
        composeTestRule.onNodeWithTag("ai_provider_openai").assertIsDisplayed()
        composeTestRule.onNodeWithTag("ai_provider_groq").assertIsDisplayed()
        composeTestRule.onNodeWithTag("ai_provider_openrouter").assertIsDisplayed()
        composeTestRule.onNodeWithTag("ai_provider_anthropic").assertIsDisplayed()
        composeTestRule.onNodeWithTag("ai_provider_custom").assertIsDisplayed()
        composeTestRule.onNodeWithTag("ai_save_settings_button").assertIsDisplayed()
    }
}
