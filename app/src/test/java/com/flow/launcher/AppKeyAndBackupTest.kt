package com.flow.launcher

import com.flow.launcher.core.common.AppKey
import com.flow.launcher.core.preferences.FlowThemePreset
import com.flow.launcher.core.preferences.LauncherSettings
import com.flow.launcher.domain.model.BackupFavorite
import com.flow.launcher.domain.model.BackupFolder
import com.flow.launcher.domain.model.BackupPayload
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class AppKeyAndBackupTest {

    @Test
    fun appKey_roundTripWithWorkProfileSerial() {
        val key = AppKey("com.example.chat", "com.example.chat.MainActivity", 10L)
        assertEquals("com.example.chat/com.example.chat.MainActivity#10", key.id)

        val parsed = AppKey.parse(key.id)
        assertNotNull(parsed)
        assertEquals(key, parsed)
        assertNull(AppKey.parse("invalid_key_without_slash"))
    }

    @Test
    fun backupPayload_jsonRoundTripPreservesSchemaAndData() {
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        val original = BackupPayload(
            schemaVersion = BackupPayload.CURRENT_SCHEMA_VERSION,
            exportedAtMillis = 1_700_000_000_000L,
            settings = LauncherSettings(themePreset = FlowThemePreset.OCEAN, maxFavoritesOnHome = 10),
            favorites = listOf(BackupFavorite("com.example.a/Main#0", 0)),
            folders = listOf(BackupFolder("Work", 0, true, listOf("com.example.a/Main#0")))
        )
        val encoded = json.encodeToString(original)
        val decoded = json.decodeFromString<BackupPayload>(encoded)

        assertEquals(BackupPayload.CURRENT_SCHEMA_VERSION, decoded.schemaVersion)
        assertEquals(FlowThemePreset.OCEAN, decoded.settings.themePreset)
        assertEquals(10, decoded.settings.maxFavoritesOnHome)
        assertEquals(1, decoded.favorites.size)
        assertEquals("Work", decoded.folders.first().name)
    }
}
