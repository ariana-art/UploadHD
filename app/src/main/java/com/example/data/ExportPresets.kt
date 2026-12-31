package com.example.data

import java.util.Locale

enum class SocialPlatform(
    val displayName: String,
    val shortName: String,
    val colorHex: Long,
    val uploadTips: List<String>,
) {
    WHATSAPP(
        displayName = "WhatsApp",
        shortName = "WA",
        colorHex = 0xFF25D366,
        uploadTips = listOf(
            "Saat mengirim foto/video di chat, ketuk ikon HD di bagian atas layar sebelum tekan Kirim.",
            "Untuk Status WA, gunakan video 720×1280 (≤ 4 Mbps) agar tidak dikompres paksa hingga buram.",
            "Hindari meneruskan (forward) ulang media dari chat lain karena kualitas akan turun setiap kali diteruskan.",
        ),
    ),
    TIKTOK(
        displayName = "TikTok",
        shortName = "TikTok",
        colorHex = 0xFF2EE5E0,
        uploadTips = listOf(
            "Saat halaman posting TikTok, buka Opsi Lainnya lalu aktifkan 'Izinkan unggahan berkualitas tinggi'.",
            "Gunakan resolusi tepat 1080×1920 (9:16) dengan codec H.264 dan bitrate 8–12 Mbps.",
            "Pastikan koneksi Wi-Fi atau 4G/5G stabil saat mengunggah agar TikTok tidak menurunkan bitrate.",
        ),
    ),
    INSTAGRAM(
        displayName = "Instagram",
        shortName = "IG",
        colorHex = 0xFFE1306C,
        uploadTips = listOf(
            "Masuk ke Pengaturan IG → Penggunaan data & kualitas media → aktifkan 'Unggah dengan kualitas tertinggi'.",
            "Untuk Feed, gunakan rasio 4:5 (1080×1350) agar foto lebih besar dan tajam tanpa dipotong IG.",
            "Gunakan lebar tepat 1080px — gambar yang terlalu lebar (>1080px) justru akan diperkecil kasar oleh server IG.",
        ),
    ),
}

enum class MediaKind(val label: String) {
    IMAGE("Foto"),
    VIDEO("Video"),
}

enum class FitMode(val label: String, val description: String) {
    CROP("Isi Penuh", "Potong rapi memenuhi bingkai"),
    BLUR("Blur Estetik", "Utuh dengan latar blur"),
    BLACK("Latar Gelap", "Utuh dengan bingkai hitam"),
}

enum class ImageOutputFormat(val label: String, val mimeType: String, val extension: String) {
    JPEG("JPEG", "image/jpeg", "jpg"),
    PNG("PNG Lossless", "image/png", "png"),
}

data class ExportPreset(
    val id: String,
    val platform: SocialPlatform,
    val mediaKind: MediaKind,
    val name: String,
    val ratioLabel: String,
    val width: Int,
    val height: Int,
    val keepAspectWithinMax: Boolean = false,
    val defaultQuality: Int = 95,
    val bitrateBps: Int = 0,
    val fps: Int = 30,
    val badge: String = "HD",
    val note: String = "",
) {
    val resolutionLabel: String
        get() = if (keepAspectWithinMax) "Maks ${width}p" else "${width}×${height}"

    val bitrateLabel: String
        get() = if (bitrateBps > 0) "${bitrateBps / 1_000_000} Mbps" else ""
}

object ExportPresets {

    val all: List<ExportPreset> = listOf(
        // === WHATSAPP FOTO ===
        ExportPreset(
            id = "wa_img_status",
            platform = SocialPlatform.WHATSAPP,
            mediaKind = MediaKind.IMAGE,
            name = "Status WA HD",
            ratioLabel = "9:16",
            width = 1080,
            height = 1920,
            defaultQuality = 95,
            badge = "Terbaik",
            note = "Pas di layar penuh Status WA tanpa dipotong.",
        ),
        ExportPreset(
            id = "wa_img_chat",
            platform = SocialPlatform.WHATSAPP,
            mediaKind = MediaKind.IMAGE,
            name = "Chat Kirim HD",
            ratioLabel = "Asli",
            width = 1600,
            height = 1600,
            keepAspectWithinMax = true,
            defaultQuality = 92,
            badge = "Anti-Pecah",
            note = "Menjaga rasio asli pada batas tajam standar WA HD.",
        ),
        ExportPreset(
            id = "wa_img_profile",
            platform = SocialPlatform.WHATSAPP,
            mediaKind = MediaKind.IMAGE,
            name = "Foto Profil WA",
            ratioLabel = "1:1",
            width = 640,
            height = 640,
            defaultQuality = 95,
            badge = "Avatar",
            note = "Resolusi persegi tepat untuk lingkaran profil WA.",
        ),

        // === WHATSAPP VIDEO ===
        ExportPreset(
            id = "wa_vid_status",
            platform = SocialPlatform.WHATSAPP,
            mediaKind = MediaKind.VIDEO,
            name = "Status WA HD",
            ratioLabel = "9:16",
            width = 720,
            height = 1280,
            bitrateBps = 3_500_000,
            fps = 30,
            badge = "Optimal",
            note = "Batas manis bitrate & resolusi agar tidak buram di Status WA.",
        ),
        ExportPreset(
            id = "wa_vid_chat",
            platform = SocialPlatform.WHATSAPP,
            mediaKind = MediaKind.VIDEO,
            name = "Video Chat HD",
            ratioLabel = "9:16",
            width = 1080,
            height = 1920,
            bitrateBps = 6_000_000,
            fps = 30,
            badge = "HD",
            note = "Gunakan ikon HD saat mengirim video di ruang chat.",
        ),

        // === TIKTOK FOTO ===
        ExportPreset(
            id = "tt_img_post",
            platform = SocialPlatform.TIKTOK,
            mediaKind = MediaKind.IMAGE,
            name = "Post / Carousel",
            ratioLabel = "9:16",
            width = 1080,
            height = 1920,
            defaultQuality = 95,
            badge = "Standar",
            note = "Dimensi vertikal resmi Mode Foto TikTok.",
        ),
        ExportPreset(
            id = "tt_img_portrait",
            platform = SocialPlatform.TIKTOK,
            mediaKind = MediaKind.IMAGE,
            name = "Foto 4:5",
            ratioLabel = "4:5",
            width = 1080,
            height = 1350,
            defaultQuality = 95,
            badge = "Feed",
            note = "Proporsi potret lebar untuk slide foto katalog.",
        ),
        ExportPreset(
            id = "tt_img_profile",
            platform = SocialPlatform.TIKTOK,
            mediaKind = MediaKind.IMAGE,
            name = "Profil TikTok",
            ratioLabel = "1:1",
            width = 500,
            height = 500,
            defaultQuality = 95,
            badge = "Avatar",
            note = "Tajam dan pas di lingkaran foto profil TikTok.",
        ),

        // === TIKTOK VIDEO ===
        ExportPreset(
            id = "tt_vid_fyp",
            platform = SocialPlatform.TIKTOK,
            mediaKind = MediaKind.VIDEO,
            name = "FYP Full HD",
            ratioLabel = "9:16",
            width = 1080,
            height = 1920,
            bitrateBps = 12_000_000,
            fps = 30,
            badge = "Terbaik",
            note = "Standar emas H.264 12 Mbps agar FYP tetap super jernih.",
        ),
        ExportPreset(
            id = "tt_vid_lite",
            platform = SocialPlatform.TIKTOK,
            mediaKind = MediaKind.VIDEO,
            name = "HD Hemat Data",
            ratioLabel = "9:16",
            width = 1080,
            height = 1920,
            bitrateBps = 8_000_000,
            fps = 30,
            badge = "Cepat",
            note = "Tetap 1080p dengan ukuran lebih kecil untuk unggah cepat.",
        ),

        // === INSTAGRAM FOTO ===
        ExportPreset(
            id = "ig_img_portrait",
            platform = SocialPlatform.INSTAGRAM,
            mediaKind = MediaKind.IMAGE,
            name = "Feed Portrait",
            ratioLabel = "4:5",
            width = 1080,
            height = 1350,
            defaultQuality = 94,
            badge = "Terbaik",
            note = "Rasio paling luas & tajam di tampilan Feed Instagram.",
        ),
        ExportPreset(
            id = "ig_img_square",
            platform = SocialPlatform.INSTAGRAM,
            mediaKind = MediaKind.IMAGE,
            name = "Feed Square",
            ratioLabel = "1:1",
            width = 1080,
            height = 1080,
            defaultQuality = 94,
            badge = "Klasik",
            note = "Kualitas persegi standar grid Instagram 1080×1080.",
        ),
        ExportPreset(
            id = "ig_img_story",
            platform = SocialPlatform.INSTAGRAM,
            mediaKind = MediaKind.IMAGE,
            name = "Story / Cover",
            ratioLabel = "9:16",
            width = 1080,
            height = 1920,
            defaultQuality = 95,
            badge = "Full",
            note = "Pas untuk IG Story atau sampul Reels tanpa terpotong.",
        ),
        ExportPreset(
            id = "ig_img_landscape",
            platform = SocialPlatform.INSTAGRAM,
            mediaKind = MediaKind.IMAGE,
            name = "Landscape",
            ratioLabel = "1.91:1",
            width = 1080,
            height = 566,
            defaultQuality = 94,
            badge = "Wide",
            note = "Rasio horizontal maksimum yang tidak dipaksa crop oleh IG.",
        ),

        // === INSTAGRAM VIDEO ===
        ExportPreset(
            id = "ig_vid_reels",
            platform = SocialPlatform.INSTAGRAM,
            mediaKind = MediaKind.VIDEO,
            name = "Reels / Story HD",
            ratioLabel = "9:16",
            width = 1080,
            height = 1920,
            bitrateBps = 10_000_000,
            fps = 30,
            badge = "Terbaik",
            note = "H.264 10 Mbps agar Reels tidak burem setelah diproses server IG.",
        ),
        ExportPreset(
            id = "ig_vid_feed",
            platform = SocialPlatform.INSTAGRAM,
            mediaKind = MediaKind.VIDEO,
            name = "Video Feed 4:5",
            ratioLabel = "4:5",
            width = 1080,
            height = 1350,
            bitrateBps = 8_000_000,
            fps = 30,
            badge = "Feed",
            note = "Optimal untuk postingan video Feed/Carousel Instagram.",
        ),
    )

    fun forPlatformAndKind(platform: SocialPlatform, kind: MediaKind): List<ExportPreset> =
        all.filter { it.platform == platform && it.mediaKind == kind }

    fun byId(id: String): ExportPreset? = all.firstOrNull { it.id == id }
}

fun formatFileSize(bytes: Long): String {
    if (bytes <= 0L) return "0 KB"
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    return if (mb >= 1.0) {
        String.format(Locale.US, "%.2f MB", mb)
    } else {
        String.format(Locale.US, "%.0f KB", kb)
    }
}

fun formatVideoDuration(durationMs: Long): String {
    val totalSec = (durationMs / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return String.format(Locale.US, "%d:%02d", mins, secs)
}
