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
    }
}
