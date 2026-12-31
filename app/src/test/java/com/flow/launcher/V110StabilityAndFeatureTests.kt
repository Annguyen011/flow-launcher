package com.flow.launcher

import com.flow.launcher.core.common.QuickCalculator
import com.flow.launcher.core.common.VietnameseTextUtils
import com.flow.launcher.core.preferences.LauncherSettings
import com.flow.launcher.data.apps.AppRepository
import com.flow.launcher.data.notifications.NotificationPrivacyFilter
import com.flow.launcher.data.settings.BackupRestoreManager
import com.flow.launcher.data.widgets.BuiltInWidgetsRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream

class V110StabilityAndFeatureTests {

    @Test
    fun quickCalculator_evaluatesValidExpressionsAndRejectsInvalid() {
        assertEquals("110", QuickCalculator.evaluate("25 * 4 + 10"))
        assertEquals("50", QuickCalculator.evaluate("(120 + 80) / 4"))
        assertEquals("30", QuickCalculator.evaluate("200 * 15%"))
        assertEquals("2.5", QuickCalculator.evaluate("5 / 2"))
        assertNull(QuickCalculator.evaluate("10 / 0"))
        assertNull(QuickCalculator.evaluate("facebook"))
        assertNull(QuickCalculator.evaluate("12345"))
        assertNull(QuickCalculator.evaluate("(10 + 5"))
    }

    @Test
    fun notificationPrivacyFilter_detectsOtpInVietnameseAndEnglish() {
        assertTrue(
            NotificationPrivacyFilter.containsSensitiveOtp(
                "VCB Digibank",
                "Ma xac thuc OTP giao dich cua quy khach la 482910"
            )
        )
        assertTrue(
            NotificationPrivacyFilter.containsSensitiveOtp(
                "Google",
                "Your verification code is 993812"
            )
        )
        assertFalse(
            NotificationPrivacyFilter.containsSensitiveOtp(
                "Calendar",
                "Standup meeting at room 402"
            )
        )
    }

    @Test
    fun settingsSanitized_clampsOutOfBoundsAndNanValues() {
        val corrupted = LauncherSettings(
            iconSizeDp = -50,
            fontScale = 99f,
            wallpaperScrimAlpha = 5f,
            maxFavoritesOnHome = 500,
            weatherLat = Double.NaN,
            weatherLon = 999.0,
            weatherCity = "   "
        ).sanitized()

        assertEquals(24, corrupted.iconSizeDp)
        assertEquals(1.4f, corrupted.fontScale, 0.001f)
        assertEquals(0.85f, corrupted.wallpaperScrimAlpha, 0.001f)
        assertEquals(20, corrupted.maxFavoritesOnHome)
        assertTrue(BuiltInWidgetsRepository.isValidCoordinates(corrupted.weatherLat, corrupted.weatherLon))
        assertEquals("Ho Chi Minh City", corrupted.weatherCity)
    }

    @Test
    fun backupStreamReader_enforcesStrictSizeLimitWithoutUnboundedRead() {
        val small = ByteArrayInputStream("{\"schemaVersion\":1}".toByteArray())
        assertEquals("{\"schemaVersion\":1}", BackupRestoreManager.readBoundedUtf8(small, maxBytes = 100))

        val oversized = ByteArrayInputStream(ByteArray(2048) { 'a'.code.toByte() })
        assertNull(BackupRestoreManager.readBoundedUtf8(oversized, maxBytes = 512))
    }

    @Test
    fun weatherCoordinates_validatesBoundsAndNonFinite() {
        assertTrue(BuiltInWidgetsRepository.isValidCoordinates(10.8231, 106.6297))
        assertFalse(BuiltInWidgetsRepository.isValidCoordinates(95.0, 106.0))
        assertFalse(BuiltInWidgetsRepository.isValidCoordinates(10.0, -200.0))
        assertFalse(BuiltInWidgetsRepository.isValidCoordinates(Double.POSITIVE_INFINITY, 0.0))
    }

    @Test
    fun smartHomeTimeBuckets_coverAll24Hours() {
        assertEquals(0, AppRepository.currentTimeBucket(7))   // Morning
        assertEquals(1, AppRepository.currentTimeBucket(14))  // Work/Day
        assertEquals(2, AppRepository.currentTimeBucket(19))  // Evening
        assertEquals(3, AppRepository.currentTimeBucket(23))  // Night
        assertEquals(3, AppRepository.currentTimeBucket(2))   // Night
    }

    @Test
    fun vietnameseSearch_handles500AppsWithEmojiAndLongLabelsUnder100ms() {
        val apps = (1..500).map { i ->
            "🚀 Ứng dụng rất dài số $i với tên tiếng Việt có dấu" to "com.example.longapp$i"
        } + listOf(
            "Cài đặt hệ thống" to "com.android.settings",
            "Zalo" to "com.zing.zalo"
        )

        // Warmup 1 pass
        VietnameseTextUtils.matchScore("zl", "Zalo", "com.zing.zalo")

        val startNs = System.nanoTime()
        val matches = apps.mapNotNull { (label, pkg) ->
            val score = VietnameseTextUtils.matchScore("cai dat", label, pkg)
            if (score > 0) label to score else null
        }.sortedByDescending { it.second }
        val elapsedMs = (System.nanoTime() - startNs) / 1_000_000.0

        assertEquals("Cài đặt hệ thống", matches.first().first)
        assertTrue("500-app search took ${elapsedMs}ms, expected < 100ms", elapsedMs < 100.0)
        assertEquals('#', VietnameseTextUtils.alphabetBucket("🚀 Rocket"))
        assertEquals('#', VietnameseTextUtils.alphabetBucket(""))
    }
}
