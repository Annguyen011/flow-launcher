package com.flow.launcher

import com.flow.launcher.core.common.VietnameseTextUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VietnameseTextUtilsTest {

    @Test
    fun normalize_removesVietnameseDiacriticsAndHandlesDStroke() {
        assertEquals("cai dat", VietnameseTextUtils.normalize("Cài đặt"))
        assertEquals("dong ho", VietnameseTextUtils.normalize("Đồng hồ"))
        assertEquals("tin nhan", VietnameseTextUtils.normalize("Tin nhắn"))
        assertEquals("may anh", VietnameseTextUtils.normalize("Máy ảnh"))
    }

    @Test
    fun alphabetBucket_mapsDiacriticsAndSymbolsCorrectly() {
        assertEquals('D', VietnameseTextUtils.alphabetBucket("Đồng hồ"))
        assertEquals('A', VietnameseTextUtils.alphabetBucket("Ảnh"))
        assertEquals('C', VietnameseTextUtils.alphabetBucket("Cài đặt"))
        assertEquals('#', VietnameseTextUtils.alphabetBucket("1Password"))
        assertEquals('#', VietnameseTextUtils.alphabetBucket("@Notes"))
    }

    @Test
    fun matchScore_findsFbYtAndCaiDat() {
        val fbScore = VietnameseTextUtils.matchScore("fb", "Facebook", "com.facebook.katana")
        val ytScore = VietnameseTextUtils.matchScore("yt", "YouTube", "com.google.android.youtube")
        val settingsScore = VietnameseTextUtils.matchScore("cai dat", "Cài đặt", "com.android.settings")
        val unrelated = VietnameseTextUtils.matchScore("fb", "Calculator", "com.android.calculator2")

        assertTrue("Expected 'fb' to match Facebook", fbScore > 0)
        assertTrue("Expected 'yt' to match YouTube", ytScore > 0)
        assertTrue("Expected 'cai dat' to match Cài đặt", settingsScore > 0)
        assertEquals(0, unrelated)
    }

    @Test
    fun matchScore_prioritizesFrequentlyUsedApps() {
        val lowUsage = VietnameseTextUtils.matchScore("ma", "Maps", "com.google.android.apps.maps", launchCount = 1)
        val highUsage = VietnameseTextUtils.matchScore("ma", "Mail", "com.example.mail", launchCount = 40)
        assertTrue(highUsage > lowUsage)
    }

    @Test
    fun searchPerformance_over250AppsUnder100ms() {
        val apps = (1..250).map { i ->
            "Ứng dụng số $i" to "com.example.app$i"
        } + listOf(
            "Facebook" to "com.facebook.katana",
            "YouTube" to "com.google.android.youtube",
            "Cài đặt" to "com.android.settings"
        )

        val startNs = System.nanoTime()
        val results = apps.mapNotNull { (label, pkg) ->
            val score = VietnameseTextUtils.matchScore("cai dat", label, pkg)
            if (score > 0) label to score else null
        }.sortedByDescending { it.second }
        val elapsedMs = (System.nanoTime() - startNs) / 1_000_000.0

        assertEquals("Cài đặt", results.first().first)
        assertTrue("Search took ${elapsedMs}ms, expected < 100ms", elapsedMs < 100.0)
    }
}
