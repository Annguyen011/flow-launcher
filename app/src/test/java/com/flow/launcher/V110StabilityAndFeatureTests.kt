package com.flow.launcher

import com.flow.launcher.core.common.QuickCalculator
import com.flow.launcher.core.common.UniversalSearchProviders
import com.flow.launcher.core.common.VietnameseTextUtils
import com.flow.launcher.core.platform.OemCompatibilityHelper
import com.flow.launcher.core.platform.OemFamily
import com.flow.launcher.core.platform.SystemActionResult
import com.flow.launcher.core.preferences.CustomThemeConfig
import com.flow.launcher.core.preferences.FlowThemePreset
import com.flow.launcher.core.preferences.FocusProfileConfig
import com.flow.launcher.core.preferences.FocusProfileMode
import com.flow.launcher.core.preferences.GestureAction
import com.flow.launcher.core.preferences.LauncherSettings
import com.flow.launcher.core.preferences.SmartIconStyle
import com.flow.launcher.data.notifications.NotificationBridge
import com.flow.launcher.data.update.AppUpdateRepository
import com.flow.launcher.data.update.UpdateVisualKind
import com.flow.launcher.feature.settings.StealthVaultCrypto
import com.flow.launcher.feature.settings.ThemeStudioCodec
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

    @Test
    fun themeStudioCodec_roundTripAndRejectsOversizedOrBadSchema() {
        val cfg = CustomThemeConfig(
            name = "Midnight Minimal",
            backgroundHex = 0xFF05070B,
            surfaceHex = 0xFF121620,
            accentHex = 0xFF6EE7B7,
            textHex = 0xFFFFFFFF,
            isLight = false,
            iconStyle = SmartIconStyle.OUTLINE
        )
        val encoded = ThemeStudioCodec.encode(cfg)
        val decoded = ThemeStudioCodec.decode(encoded).getOrThrow()
        assertEquals("Midnight Minimal", decoded.name)
        assertEquals(SmartIconStyle.OUTLINE, decoded.iconStyle)
        assertTrue(ThemeStudioCodec.decode("not json").isFailure)
        assertTrue(ThemeStudioCodec.decode("""{"schemaVersion":99,"name":"bad"}""").isFailure)
    }

    @Test
    fun universalSearch_findsVietnameseAndEnglishSystemSettings() {
        val wifi = UniversalSearchProviders.searchSystemSettings("wifi")
        assertTrue(wifi.any { it.id == "wifi" })
        val battery = UniversalSearchProviders.searchSystemSettings("pin")
        assertTrue(battery.any { it.id == "battery" })
        val display = UniversalSearchProviders.searchSystemSettings("man hinh")
        assertTrue(display.any { it.id == "display" })
    }

    @Test
    fun focusProfile_effectiveSettingsAppliesDedicatedThemeAndWidgets() {
        val base = LauncherSettings(
            themePreset = FlowThemePreset.LUCIAN_LAB,
            focusProfile = FocusProfileMode.STUDY,
            focusProfiles = mapOf(
                FocusProfileMode.STUDY to FocusProfileConfig(
                    themePreset = FlowThemePreset.NORDIC,
                    appKeys = setOf("notion.id/Main#0"),
                    showClock = true,
                    showCalendarWidget = true,
                    showWeatherWidget = false,
                    showMusicWidget = false
                )
            )
        )
        val eff = base.effectiveForActiveProfile()
        assertEquals(FlowThemePreset.NORDIC, eff.themePreset)
        assertTrue(eff.showCalendarWidget)
        assertFalse(eff.showWeatherWidget)
        assertFalse(eff.showMusicWidget)
    }

    @Test
    fun oemCompatibilityHelper_detectsOppoItelXiaomiSamsung() {
        assertEquals(OemFamily.TRANSSION_ITEL, OemCompatibilityHelper.detectOemFamily("itel", "itel P55s"))
        assertEquals(OemFamily.OPPO_REALME, OemCompatibilityHelper.detectOemFamily("OPPO", "CPH2083"))
        assertEquals(OemFamily.OPPO_REALME, OemCompatibilityHelper.detectOemFamily("realme", "RMX"))
        assertEquals(OemFamily.XIAOMI, OemCompatibilityHelper.detectOemFamily("Xiaomi", "Redmi"))
        assertEquals(OemFamily.SAMSUNG, OemCompatibilityHelper.detectOemFamily("samsung", "SM-A155F"))
        assertEquals(OemFamily.GENERIC, OemCompatibilityHelper.detectOemFamily("Google", "Pixel"))
    }

    @Test
    fun stealthVaultCrypto_hashesAndVerifiesPinWithoutPlaintext() {
        val hash = StealthVaultCrypto.hashPin("2468")
        assertFalse(hash.contains("2468"))
        assertEquals(64, hash.length)
        assertTrue(StealthVaultCrypto.verifyPin("2468", hash))
        assertFalse(StealthVaultCrypto.verifyPin("1234", hash))
        assertFalse(StealthVaultCrypto.verifyPin("12", hash))
    }

    @Test
    fun v112_defaultsRespectPrivacyAndRecentsSeparation() {
        val defaults = LauncherSettings()
        assertFalse("System notification dismissal for hidden apps must be opt-in", defaults.autoDismissHiddenSystemNotifications)
        assertFalse("Return to Home should be default after external app", defaults.returnToPreviousScreenAfterApp)
        assertTrue(GestureAction.entries.contains(GestureAction.OPEN_SYSTEM_RECENTS))
        assertTrue(GestureAction.entries.contains(GestureAction.OPEN_FLOW_RECENTS))
        assertEquals(3, SystemActionResult.entries.size)
    }

    @Test
    fun v112_notificationBridgeDefaultsAutoDismissOff() {
        NotificationBridge.setHiddenConfig(setOf("com.secret.app"), autoDismissSystem = false)
        assertTrue("com.secret.app" in NotificationBridge.hiddenPackages)
        assertFalse(NotificationBridge.autoDismissHiddenSystemNotifications)
        NotificationBridge.setHiddenConfig(emptySet(), autoDismissSystem = false)
    }

    @Test
    fun v123_inAppUpdaterSemverAndChecksumParsing() {
        assertTrue(AppUpdateRepository.isNewerVersion("v1.2.3", "1.2.2"))
        assertTrue(AppUpdateRepository.isNewerVersion("1.10.0", "1.2.9"))
        assertTrue(AppUpdateRepository.isNewerVersion("2.0.0", "1.9.9"))
        assertFalse(AppUpdateRepository.isNewerVersion("v1.2.3", "1.2.3"))
        assertFalse(AppUpdateRepository.isNewerVersion("v1.2.1", "1.2.3"))

        val sampleSums = """
            da2da66779801123476419f9aa879fc9124498149240564c67e0bc4718cdd2c3  FlowLauncher-v1.2.2-release-signed.apk
            6e254ea552ce58354f1128790ebc4561434eca18a257ccf0bcf21a03ee5ee65d  FlowLauncher-v1.2.2-release.aab
        """.trimIndent()
        assertEquals(
            "da2da66779801123476419f9aa879fc9124498149240564c67e0bc4718cdd2c3",
            AppUpdateRepository.extractSha256ForFile(sampleSums, "FlowLauncher-v1.2.2-release-signed.apk")
        )
        assertNull(AppUpdateRepository.extractSha256ForFile(sampleSums, "missing.apk"))

        val notes = """
            ## Release v1.2.6
            - **Kéo thẻ trực tiếp trên Home**: Sắp xếp bố cục màn hình chính dễ dàng.
            - **Đổi ảnh đại diện & Theme nhanh**: Chọn ảnh cá nhân từ máy.
            - **Tự động dọn file APK**: Giữ máy nhẹ sau khi cập nhật.
        """.trimIndent()
        val slides = AppUpdateRepository.parseVisualSlides(notes)
        assertEquals(3, slides.size)
        assertEquals(UpdateVisualKind.HOME_LAYOUT, slides[0].kind)
        assertEquals(UpdateVisualKind.AVATAR_THEME, slides[1].kind)
        assertEquals(UpdateVisualKind.AUTO_UPDATE, slides[2].kind)
    }
}
