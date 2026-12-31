package com.flow.launcher.core.common

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.flow.launcher.core.preferences.FocusProfileMode
import com.flow.launcher.domain.model.AppItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Calendar

data class SystemSettingShortcut(
    val id: String,
    val titleVi: String,
    val titleEn: String,
    val keywords: List<String>,
    val intentAction: String
)

data class ContactSearchResult(
    val id: String,
    val displayName: String,
    val phoneNumber: String
)

data class SmartHomeSuggestionSet(
    val badgeTitleVi: String,
    val badgeTitleEn: String,
    val subtitleVi: String,
    val subtitleEn: String,
    val suggestedApps: List<AppItem>,
    val highlightMorningWidgets: Boolean
)

object UniversalSearchProviders {

    val systemSettingsCatalog: List<SystemSettingShortcut> = listOf(
        SystemSettingShortcut(
            id = "wifi",
            titleVi = "Wi-Fi & Mạng",
            titleEn = "Wi-Fi & Network",
            keywords = listOf("wifi", "wi-fi", "mang", "internet", "network"),
            intentAction = Settings.ACTION_WIFI_SETTINGS
        ),
        SystemSettingShortcut(
            id = "bluetooth",
            titleVi = "Bluetooth",
            titleEn = "Bluetooth",
            keywords = listOf("bluetooth", "bt", "tai nghe", "loa"),
            intentAction = Settings.ACTION_BLUETOOTH_SETTINGS
        ),
        SystemSettingShortcut(
            id = "display",
            titleVi = "Màn hình & Độ sáng",
            titleEn = "Display & Brightness",
            keywords = listOf("man hinh", "do sang", "display", "brightness", "screen", "font"),
            intentAction = Settings.ACTION_DISPLAY_SETTINGS
        ),
        SystemSettingShortcut(
            id = "sound",
            titleVi = "Âm thanh & Rung",
            titleEn = "Sound & Vibration",
            keywords = listOf("am thanh", "volume", "sound", "rung", "nhac chuong", "ringtone"),
            intentAction = Settings.ACTION_SOUND_SETTINGS
        ),
        SystemSettingShortcut(
            id = "battery",
            titleVi = "Pin & Tiết kiệm pin",
            titleEn = "Battery & Power",
            keywords = listOf("pin", "battery", "sac", "power", "tiet kiem pin"),
            intentAction = Intent.ACTION_POWER_USAGE_SUMMARY
        ),
        SystemSettingShortcut(
            id = "storage",
            titleVi = "Bộ nhớ & Lưu trữ",
            titleEn = "Storage",
            keywords = listOf("bo nho", "luu tru", "storage", "dung luong"),
            intentAction = Settings.ACTION_INTERNAL_STORAGE_SETTINGS
        ),
        SystemSettingShortcut(
            id = "apps",
            titleVi = "Quản lý ứng dụng",
            titleEn = "Installed Apps",
            keywords = listOf("ung dung", "apps", "quan ly app", "go cai dat"),
            intentAction = Settings.ACTION_APPLICATION_SETTINGS
        ),
        SystemSettingShortcut(
            id = "security",
            titleVi = "Bảo mật & Quyền riêng tư",
            titleEn = "Security & Privacy",
            keywords = listOf("bao mat", "mat khau", "van tay", "security", "privacy"),
            intentAction = Settings.ACTION_SECURITY_SETTINGS
        ),
        SystemSettingShortcut(
            id = "location",
            titleVi = "Vị trí (GPS)",
            titleEn = "Location (GPS)",
            keywords = listOf("vi tri", "gps", "location", "dinh vi"),
            intentAction = Settings.ACTION_LOCATION_SOURCE_SETTINGS
        ),
        SystemSettingShortcut(
            id = "date_time",
            titleVi = "Ngày & Giờ",
            titleEn = "Date & Time",
            keywords = listOf("ngay gio", "mui gio", "date", "time", "clock"),
            intentAction = Settings.ACTION_DATE_SETTINGS
        ),
        SystemSettingShortcut(
            id = "accessibility",
            titleVi = "Hỗ trợ tiếp cận",
            titleEn = "Accessibility",
            keywords = listOf("tiep can", "tro nang", "accessibility"),
            intentAction = Settings.ACTION_ACCESSIBILITY_SETTINGS
        ),
        SystemSettingShortcut(
            id = "home_default",
            titleVi = "Ứng dụng Màn hình chính mặc định",
            titleEn = "Default Home App",
            keywords = listOf("launcher", "man hinh chinh", "default home", "mac dinh"),
            intentAction = Settings.ACTION_HOME_SETTINGS
        ),
        SystemSettingShortcut(
            id = "developer",
            titleVi = "Tùy chọn nhà phát triển",
            titleEn = "Developer Options",
            keywords = listOf("nha phat trien", "developer", "usb debug", "adb"),
            intentAction = Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS
        )
    )

    fun searchSystemSettings(query: String, limit: Int = 4): List<SystemSettingShortcut> {
        val norm = VietnameseTextUtils.normalize(query).trim()
        if (norm.length < 2) return emptyList()
        return systemSettingsCatalog.filter { item ->
            val vi = VietnameseTextUtils.normalize(item.titleVi)
            val en = VietnameseTextUtils.normalize(item.titleEn)
            vi.contains(norm) || en.contains(norm) || item.keywords.any { it.contains(norm) || norm.contains(it) }
        }.take(limit)
    }

    fun openSystemSetting(context: Context, shortcut: SystemSettingShortcut): Boolean {
        return runCatching {
            val intent = Intent(shortcut.intentAction).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrElse {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
                true
            }.getOrDefault(false)
        }
    }

    fun hasContactsPermission(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED
    }

    suspend fun searchContacts(
        context: Context,
        query: String,
        limit: Int = 5
    ): List<ContactSearchResult> = withContext(Dispatchers.IO) {
        val norm = VietnameseTextUtils.normalize(query).trim()
        if (norm.length < 2 || !hasContactsPermission(context)) return@withContext emptyList()
        val results = mutableListOf<ContactSearchResult>()
        val seen = HashSet<String>()
        runCatching {
            val projection = arrayOf(
                ContactsContract.CommonDataKinds.Phone._ID,
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER
            )
            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                projection,
                null,
                null,
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC"
            )?.use { cursor ->
                val idCol = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone._ID)
                val nameCol = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                val numCol = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                var scanned = 0
                while (cursor.moveToNext() && results.size < limit && scanned < 600) {
                    scanned++
                    val name = if (nameCol >= 0) cursor.getString(nameCol).orEmpty() else ""
                    val num = if (numCol >= 0) cursor.getString(numCol).orEmpty().trim() else ""
                    if (name.isBlank() || num.isBlank()) continue
                    val normName = VietnameseTextUtils.normalize(name)
                    val compactNum = num.filter { it.isDigit() || it == '+' }
                    if (normName.contains(norm) || compactNum.contains(norm)) {
                        val dedupeKey = "$normName|$compactNum"
                        if (seen.add(dedupeKey)) {
                            val id = if (idCol >= 0) cursor.getString(idCol).orEmpty() else dedupeKey
                            results += ContactSearchResult(id = id, displayName = name, phoneNumber = num)
                        }
                    }
                }
            }
        }
        results
    }

    fun dialContact(context: Context, phoneNumber: String) {
        runCatching {
            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(phoneNumber)}")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun smsContact(context: Context, phoneNumber: String) {
        runCatching {
            val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${Uri.encode(phoneNumber)}")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    /**
     * Smart Home contextual suggestion engine (100% offline):
     * Combines active Focus Profile, time-of-day bucket, learned local habits, and lightweight category keywords.
     */
    fun buildSmartHomeSuggestions(
        visibleApps: List<AppItem>,
        learnedHabitKeys: List<String>,
        focusProfile: FocusProfileMode,
        profileAppKeys: Set<String>,
        hourOfDay: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    ): SmartHomeSuggestionSet {
        val byKey = visibleApps.associateBy { it.id }

        val (badgeVi, badgeEn, subVi, subEn, keywords, morningWidgets) = when {
            focusProfile == FocusProfileMode.STUDY -> ContextMeta(
                "Học tập • Thông minh",
                "Study Mode • Smart",
                "Notion, ChatGPT & ứng dụng học tập",
                "Notion, ChatGPT & study tools",
                listOf("notion", "chatgpt", "openai", "anki", "duolingo", "docs", "translate", "dich", "note", "ghi chu", "pdf", "quizlet", "classroom", "obsidian", "chrome"),
                false
            )
            focusProfile == FocusProfileMode.WORK -> ContextMeta(
                "Làm việc • Thông minh",
                "Work Mode • Smart",
                "Lịch, email & công cụ công việc",
                "Calendar, mail & work tools",
                listOf("gmail", "mail", "calendar", "lich", "slack", "teams", "zoom", "meet", "drive", "docs", "sheets", "notion", "zalo", "outlook"),
                true
            )
            focusProfile == FocusProfileMode.LEISURE -> ContextMeta(
                "Giải trí • Thông minh",
                "Leisure Mode • Smart",
                "Nhạc, video & giải trí",
                "Music, video & media",
                listOf("youtube", "spotify", "netflix", "zing", "nhac", "music", "podcast", "tiktok", "reddit", "game", "camera", "gallery", "anh"),
                false
            )
            focusProfile == FocusProfileMode.SLEEP -> ContextMeta(
                "Nghỉ ngơi • Yên tĩnh",
                "Sleep Mode • Calm",
                "Báo thức & công cụ thiết yếu",
                "Alarms & essentials only",
                listOf("clock", "dong ho", "alarm", "bao thuc", "calm", "meditat", "phone", "dien thoai"),
                false
            )
            hourOfDay in 5..10 -> ContextMeta(
                "Buổi sáng • Đề xuất",
                "Morning • Smart",
                "Lịch, thời tiết & thói quen sáng",
                "Calendar, weather & morning habits",
                listOf("calendar", "lich", "weather", "thoi tiet", "clock", "dong ho", "gmail", "mail", "news", "bao", "maps", "ban do"),
                true
            )
            hourOfDay in 11..17 -> ContextMeta(
                "Trong ngày • Đề xuất",
                "Workday • Smart",
                "Công việc, học tập & ghi chú",
                "Productivity, study & notes",
                listOf("notion", "chatgpt", "gmail", "calendar", "docs", "drive", "note", "ghi chu", "chrome", "zalo", "slack"),
                false
            )
            hourOfDay in 18..21 -> ContextMeta(
                "Buổi tối • Đề xuất",
                "Evening • Smart",
                "Thư giãn, nhạc & liên lạc",
                "Unwind, media & messaging",
                listOf("youtube", "spotify", "music", "nhac", "messenger", "zalo", "telegram", "maps", "camera"),
                false
            )
            else -> ContextMeta(
                "Đêm khuya • Đề xuất",
                "Night • Smart",
                "Đồng hồ, báo thức & đọc nhẹ",
                "Clock, alarms & night reading",
                listOf("clock", "dong ho", "alarm", "kindle", "book", "sach", "spotify", "note"),
                false
            )
        }

        val ordered = LinkedHashMap<String, AppItem>()
        // 1. User's explicit per-profile apps first
        profileAppKeys.forEach { key -> byKey[key]?.let { ordered[key] = it } }
        // 2. Learned local habits for this time bucket
        learnedHabitKeys.forEach { key -> byKey[key]?.let { ordered.putIfAbsent(key, it) } }
        // 3. Context keyword matches
        visibleApps.forEach { app ->
            if (ordered.size >= 6) return@forEach
            val normLabel = VietnameseTextUtils.normalize(app.displayLabel)
            val normPkg = app.packageName.lowercase()
            if (keywords.any { kw -> normLabel.contains(kw) || normPkg.contains(kw) }) {
                ordered.putIfAbsent(app.id, app)
            }
        }
        // 4. Fill remaining slots with top frequently used apps
        if (ordered.size < 4) {
            visibleApps.sortedByDescending { it.launchCount }.forEach { app ->
                if (ordered.size < 4) ordered.putIfAbsent(app.id, app)
            }
        }

        return SmartHomeSuggestionSet(
            badgeTitleVi = badgeVi,
            badgeTitleEn = badgeEn,
            subtitleVi = subVi,
            subtitleEn = subEn,
            suggestedApps = ordered.values.take(5).toList(),
            highlightMorningWidgets = morningWidgets
        )
    }

    private data class ContextMeta(
        val badgeVi: String,
        val badgeEn: String,
        val subVi: String,
        val subEn: String,
        val keywords: List<String>,
        val morningWidgets: Boolean
    )
}
