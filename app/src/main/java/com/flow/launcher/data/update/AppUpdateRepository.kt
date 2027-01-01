package com.flow.launcher.data.update

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton

enum class UpdateVisualKind {
    IMAGE_URL,
    HOME_LAYOUT,
    RECENTS_SYNC,
    AVATAR_THEME,
    AUTO_UPDATE,
    PERFORMANCE,
    PRIVACY_VAULT,
    GENERAL
}

data class UpdateVisualSlide(
    val title: String,
    val kind: UpdateVisualKind,
    val imageUrl: String? = null
)

data class AppUpdateInfo(
    val versionName: String,
    val tagName: String,
    val title: String,
    val releaseNotes: String,
    val visualSlides: List<UpdateVisualSlide> = emptyList(),
    val downloadUrl: String,
    val assetName: String,
    val assetSizeBytes: Long,
    val expectedSha256: String?,
    val htmlUrl: String
)

sealed interface AppUpdateState {
    data object Idle : AppUpdateState
    data object Checking : AppUpdateState
    data class UpToDate(val currentVersion: String) : AppUpdateState
    data class UpdateAvailable(val info: AppUpdateInfo) : AppUpdateState
    data class Downloading(
        val info: AppUpdateInfo,
        val progressPercent: Int,
        val downloadedBytes: Long,
        val totalBytes: Long
    ) : AppUpdateState
    data class Verifying(val info: AppUpdateInfo) : AppUpdateState
    data class ReadyToInstall(
        val info: AppUpdateInfo,
        val apkFilePath: String,
        val signatureMatchesCurrent: Boolean
    ) : AppUpdateState
    data class NeedsInstallPermission(
        val info: AppUpdateInfo,
        val apkFilePath: String
    ) : AppUpdateState
    data class Error(val message: String) : AppUpdateState
}

@Singleton
class AppUpdateRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val json = Json { ignoreUnknownKeys = true }

    fun canRequestPackageInstalls(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching { context.packageManager.canRequestPackageInstalls() }.getOrDefault(false)
        } else {
            true
        }
    }

    fun createUnknownSourcesSettingsIntent(): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        } else {
            Intent(Settings.ACTION_SECURITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun createInstallApkIntent(apkFile: File): Intent {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    /**
     * Automatically deletes downloaded APK update files from cacheDir/updates/ once installed
     * (or canceled) so updates leave 0 bytes of leftover storage on the device.
     */
    suspend fun cleanupDownloadedUpdates(onlyOlderOrEqualToVersion: String? = null) = withContext(Dispatchers.IO) {
        val updatesDir = File(context.cacheDir, "updates")
        if (!updatesDir.exists()) return@withContext
        updatesDir.listFiles()?.forEach { file ->
            val shouldDelete = when {
                onlyOlderOrEqualToVersion == null -> true
                file.name.endsWith(".part", ignoreCase = true) -> true
                file.name.startsWith("FlowLauncher-") && file.name.endsWith(".apk", ignoreCase = true) -> {
                    val fileVer = file.name.removePrefix("FlowLauncher-").removeSuffix(".apk")
                    !isNewerVersion(fileVer, onlyOlderOrEqualToVersion)
                }
                else -> true
            }
            if (shouldDelete) {
                runCatching { file.delete() }
            }
        }
    }

    suspend fun checkForUpdate(currentVersion: String): AppUpdateState = withContext(Dispatchers.IO) {
        val payload = fetchTextBounded(LATEST_RELEASE_API, MAX_METADATA_BYTES)
            ?: return@withContext AppUpdateState.Error("Không thể kết nối GitHub để kiểm tra phiên bản.")

        val root = runCatching { json.parseToJsonElement(payload) as? JsonObject }.getOrNull()
            ?: return@withContext AppUpdateState.Error("Dữ liệu phản hồi từ GitHub không hợp lệ.")

        val tagName = root["tag_name"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        if (tagName.isBlank()) {
            return@withContext AppUpdateState.Error("Không tìm thấy thông tin phiên bản mới nhất.")
        }
        val remoteVersion = tagName.removePrefix("v").removePrefix("V")
        if (!isNewerVersion(remoteVersion, currentVersion)) {
            return@withContext AppUpdateState.UpToDate(currentVersion)
        }

        val assets = root["assets"] as? JsonArray ?: JsonArray(emptyList())
        var apkUrl: String? = null
        var apkName: String? = null
        var apkSize = 0L
        var shaUrl: String? = null
        val imageAssets = mutableListOf<Pair<String, String>>()

        for (item in assets) {
            val obj = item as? JsonObject ?: continue
            val name = obj["name"]?.jsonPrimitive?.contentOrNull ?: continue
            val dl = obj["browser_download_url"]?.jsonPrimitive?.contentOrNull ?: continue
            val size = obj["size"]?.jsonPrimitive?.longOrNull ?: 0L

            if (name.equals("SHA256SUMS.txt", ignoreCase = true)) {
                shaUrl = dl
            } else if (name.endsWith("-release-signed.apk", ignoreCase = true)) {
                apkUrl = dl
                apkName = name
                apkSize = size
            } else if (apkUrl == null && name.endsWith(".apk", ignoreCase = true) && !name.contains("debug", ignoreCase = true)) {
                apkUrl = dl
                apkName = name
                apkSize = size
            } else if (
                (name.endsWith(".png", ignoreCase = true) ||
                    name.endsWith(".jpg", ignoreCase = true) ||
                    name.endsWith(".jpeg", ignoreCase = true) ||
                    name.endsWith(".webp", ignoreCase = true)) &&
                isTrustedImageUrl(dl)
            ) {
                imageAssets.add(name to dl)
            }
        }

        if (apkUrl.isNullOrBlank() || apkName.isNullOrBlank()) {
            return@withContext AppUpdateState.Error("Bản phát hành $tagName chưa có file APK hợp lệ.")
        }

        // Only allow official HTTPS GitHub release URLs
        if (!apkUrl.startsWith("https://github.com/Annguyen011/flow-launcher/releases/")) {
            return@withContext AppUpdateState.Error("Đường dẫn tải APK không hợp lệ.")
        }

        val expectedSha = shaUrl?.let { url ->
            fetchTextBounded(url, 64 * 1024)?.let { txt -> extractSha256ForFile(txt, apkName) }
        }

        val rawBody = root["body"]?.jsonPrimitive?.contentOrNull?.take(3_000).orEmpty()
        val slides = parseVisualSlides(rawBody, imageAssets)
        val info = AppUpdateInfo(
            versionName = remoteVersion,
            tagName = tagName,
            title = root["name"]?.jsonPrimitive?.contentOrNull?.take(120) ?: "Flow Launcher $tagName",
            releaseNotes = rawBody.take(1_200),
            visualSlides = slides,
            downloadUrl = apkUrl,
            assetName = apkName,
            assetSizeBytes = apkSize,
            expectedSha256 = expectedSha,
            htmlUrl = root["html_url"]?.jsonPrimitive?.contentOrNull
                ?: "https://github.com/Annguyen011/flow-launcher/releases/latest"
        )
        AppUpdateState.UpdateAvailable(info)
    }

    /**
     * Safely downloads and downscales an official GitHub preview image for the visual What's New carousel.
     */
    suspend fun loadPreviewBitmap(imageUrl: String): Bitmap? = withContext(Dispatchers.IO) {
        if (!isTrustedImageUrl(imageUrl)) return@withContext null
        var conn: HttpURLConnection? = null
        try {
            conn = (URL(imageUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8_000
                readTimeout = 10_000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", USER_AGENT)
            }
            if (conn.responseCode !in 200..299) return@withContext null
            val bytes = ByteArrayOutputStream()
            conn.inputStream.use { input ->
                val buf = ByteArray(16 * 1024)
                var total = 0
                while (true) {
                    val n = input.read(buf)
                    if (n <= 0) break
                    total += n
                    if (total > MAX_PREVIEW_IMAGE_BYTES) return@withContext null
                    bytes.write(buf, 0, n)
                }
            }
            val raw = bytes.toByteArray()
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(raw, 0, raw.size, bounds)
            var sample = 1
            while (bounds.outWidth / (sample * 2) >= 720 || bounds.outHeight / (sample * 2) >= 720) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            BitmapFactory.decodeByteArray(raw, 0, raw.size, opts)
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    suspend fun downloadAndVerifyUpdate(
        info: AppUpdateInfo,
        onProgress: (percent: Int, downloadedBytes: Long, totalBytes: Long) -> Unit
    ): AppUpdateState = withContext(Dispatchers.IO) {
        val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
        // Clean previous update files so cache stays lightweight
        updatesDir.listFiles()?.forEach { runCatching { it.delete() } }
        val tempFile = File(updatesDir, "FlowLauncher-update.apk.part")
        val finalFile = File(updatesDir, "FlowLauncher-${info.versionName}.apk")

        var conn: HttpURLConnection? = null
        try {
            conn = (URL(info.downloadUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 20_000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", USER_AGENT)
            }
            val code = conn.responseCode
            if (code !in 200..299) {
                return@withContext AppUpdateState.Error("Tải bản cập nhật thất bại (HTTP $code).")
            }

            val contentLength = conn.contentLengthLong.takeIf { it > 0L } ?: info.assetSizeBytes
            if (contentLength > MAX_APK_BYTES) {
                return@withContext AppUpdateState.Error("Kích thước file APK vượt quá giới hạn an toàn.")
            }

            val digest = MessageDigest.getInstance("SHA-256")
            var downloaded = 0L
            var lastReportedPct = -1

            BufferedInputStream(conn.inputStream).use { input ->
                FileOutputStream(tempFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        downloaded += read
                        if (downloaded > MAX_APK_BYTES) {
                            return@withContext AppUpdateState.Error("File tải về vượt quá giới hạn 30 MB.")
                        }
                        output.write(buffer, 0, read)
                        digest.update(buffer, 0, read)
                        val pct = if (contentLength > 0L) {
                            ((downloaded * 100L) / contentLength).toInt().coerceIn(0, 100)
                        } else 0
                        if (pct != lastReportedPct) {
                            lastReportedPct = pct
                            onProgress(pct, downloaded, contentLength)
                        }
                    }
                }
            }

            if (downloaded < 100_000L) {
                tempFile.delete()
                return@withContext AppUpdateState.Error("File tải về không đầy đủ.")
            }

            val actualSha = digest.digest().joinToString("") { "%02x".format(it) }
            if (!info.expectedSha256.isNullOrBlank() && !actualSha.equals(info.expectedSha256, ignoreCase = true)) {
                tempFile.delete()
                return@withContext AppUpdateState.Error("Lỗi kiểm tra mã băm SHA-256 — bản tải về bị lỗi hoặc không khớp.")
            }

            if (finalFile.exists()) finalFile.delete()
            if (!tempFile.renameTo(finalFile)) {
                tempFile.copyTo(finalFile, overwrite = true)
                tempFile.delete()
            }

            val sigMatches = verifyApkSignatureMatchesInstalled(finalFile)
            AppUpdateState.ReadyToInstall(
                info = info,
                apkFilePath = finalFile.absolutePath,
                signatureMatchesCurrent = sigMatches
            )
        } catch (e: Exception) {
            runCatching { tempFile.delete() }
            AppUpdateState.Error("Lỗi khi tải bản cập nhật: ${e.message ?: "Mất kết nối mạng"}")
        } finally {
            conn?.disconnect()
        }
    }

    private fun verifyApkSignatureMatchesInstalled(apkFile: File): Boolean {
        return runCatching {
            val pm = context.packageManager
            val installedDigests = getInstalledAppSignatureSha256(pm)
            if (installedDigests.isEmpty()) return@runCatching true
            val archiveDigests = getArchiveSignatureSha256(pm, apkFile.absolutePath)
            if (archiveDigests.isEmpty()) return@runCatching true
            installedDigests.any { it in archiveDigests }
        }.getOrDefault(true)
    }

    private fun getInstalledAppSignatureSha256(pm: PackageManager): Set<String> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val pi = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
            val signers = pi.signingInfo?.apkContentsSigners ?: return emptySet()
            signers.map { sha256Hex(it.toByteArray()) }.toSet()
        } else {
            @Suppress("DEPRECATION")
            val pi = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES)
            @Suppress("DEPRECATION")
            pi.signatures?.map { sha256Hex(it.toByteArray()) }?.toSet().orEmpty()
        }
    }

    private fun getArchiveSignatureSha256(pm: PackageManager, apkPath: String): Set<String> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val pi = pm.getPackageArchiveInfo(apkPath, PackageManager.GET_SIGNING_CERTIFICATES) ?: return emptySet()
            val signers = pi.signingInfo?.apkContentsSigners ?: return emptySet()
            signers.map { sha256Hex(it.toByteArray()) }.toSet()
        } else {
            @Suppress("DEPRECATION")
            val pi = pm.getPackageArchiveInfo(apkPath, PackageManager.GET_SIGNATURES) ?: return emptySet()
            @Suppress("DEPRECATION")
            pi.signatures?.map { sha256Hex(it.toByteArray()) }?.toSet().orEmpty()
        }
    }

    private fun sha256Hex(bytes: ByteArray): String {
        return MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
    }

    private fun fetchTextBounded(urlStr: String, maxBytes: Int): String? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                connectTimeout = 10_000
                readTimeout = 10_000
                instanceFollowRedirects = true
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", USER_AGENT)
            }
            if (conn.responseCode !in 200..299) return null
            val out = ByteArrayOutputStream()
            conn.inputStream.use { input ->
                val buf = ByteArray(8 * 1024)
                var total = 0
                while (true) {
                    val n = input.read(buf)
                    if (n <= 0) break
                    total += n
                    if (total > maxBytes) return null
                    out.write(buf, 0, n)
                }
            }
            out.toString("UTF-8")
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    companion object {
        private const val LATEST_RELEASE_API = "https://api.github.com/repos/Annguyen011/flow-launcher/releases/latest"
        private const val USER_AGENT = "FlowLauncher-Android-Updater"
        private const val MAX_METADATA_BYTES = 512 * 1024
        private const val MAX_APK_BYTES = 30L * 1024L * 1024L
        private const val MAX_PREVIEW_IMAGE_BYTES = 2 * 1024 * 1024
        private val MARKDOWN_IMAGE_REGEX = Regex("!\\[([^\\]]*)]\\((https://[^)\\s]+)\\)")

        fun isTrustedImageUrl(url: String): Boolean {
            return url.startsWith("https://github.com/Annguyen011/flow-launcher/") ||
                url.startsWith("https://raw.githubusercontent.com/Annguyen011/flow-launcher/") ||
                url.startsWith("https://user-images.githubusercontent.com/") ||
                url.startsWith("https://github.com/user-attachments/assets/")
        }

        /**
         * Turns a GitHub Release body + optional image assets into a short visual slide deck
         * (zero long paragraphs — only preview images / bespoke UI illustrations + short 3-6 word titles).
         */
        fun parseVisualSlides(
            releaseNotes: String,
            imageAssets: List<Pair<String, String>> = emptyList()
        ): List<UpdateVisualSlide> {
            val slides = mutableListOf<UpdateVisualSlide>()

            // 1. Attached preview images on the GitHub Release (e.g., preview-home.png)
            imageAssets.take(4).forEach { (name, url) ->
                val cleanTitle = name.substringBeforeLast('.')
                    .removePrefix("preview-")
                    .removePrefix("preview_")
                    .replace('-', ' ')
                    .replace('_', ' ')
                    .trim()
                    .replaceFirstChar { it.uppercase() }
                    .take(36)
                    .ifBlank { "Tính năng mới" }
                slides.add(UpdateVisualSlide(title = cleanTitle, kind = UpdateVisualKind.IMAGE_URL, imageUrl = url))
            }

            // 2. Embedded markdown images in release notes: ![Caption](https://...)
            for (match in MARKDOWN_IMAGE_REGEX.findAll(releaseNotes)) {
                if (slides.size >= 4) break
                val caption = match.groupValues[1].trim().take(36).ifBlank { "Xem trước" }
                val url = match.groupValues[2].trim()
                if (isTrustedImageUrl(url) && slides.none { it.imageUrl == url }) {
                    slides.add(UpdateVisualSlide(title = caption, kind = UpdateVisualKind.IMAGE_URL, imageUrl = url))
                }
            }

            // 3. Extract concise visual feature highlights from bullet lines (when fewer than 3 image slides)
            if (slides.isEmpty()) {
                val bulletLines = releaseNotes.lineSequence()
                    .map { it.trim() }
                    .filter { it.startsWith("- ") || it.startsWith("* ") }
                    .filterNot { it.contains("SHA-256", ignoreCase = true) || it.contains("DN:", ignoreCase = true) }
                    .toList()

                for (line in bulletLines) {
                    if (slides.size >= 4) break
                    val stripped = line.removePrefix("- ").removePrefix("* ")
                        .replace("**", "")
                        .replace("`", "")
                        .substringBefore(":")
                        .substringBefore("—")
                        .substringBefore("(")
                        .trim()
                    if (stripped.length < 4) continue
                    val shortTitle = stripped.take(38).trim()
                    val kind = classifyHighlightKind(line)
                    if (slides.none { it.title.equals(shortTitle, ignoreCase = true) }) {
                        slides.add(UpdateVisualSlide(title = shortTitle, kind = kind))
                    }
                }
            }

            if (slides.isEmpty()) {
                slides.add(UpdateVisualSlide(title = "Cải thiện & Sửa lỗi", kind = UpdateVisualKind.AUTO_UPDATE))
            }
            return slides.take(4)
        }

        private fun classifyHighlightKind(text: String): UpdateVisualKind {
            val l = text.lowercase()
            return when {
                l.contains("avatar") || l.contains("đại diện") || l.contains("theme") || l.contains("giao diện") -> UpdateVisualKind.AVATAR_THEME
                l.contains("đa nhiệm") || l.contains("recents") || l.contains("multi") || l.contains("media") || l.contains("nhạc") -> UpdateVisualKind.RECENTS_SYNC
                l.contains("kéo thẻ") || l.contains("đồng hồ") || l.contains("home") || l.contains("màn hình chính") -> UpdateVisualKind.HOME_LAYOUT
                l.contains("cập nhật") || l.contains("update") || l.contains("dọn") || l.contains("xóa file") || l.contains("apk") -> UpdateVisualKind.AUTO_UPDATE
                l.contains("nhanh") || l.contains("mượt") || l.contains("ram") || l.contains("pin") || l.contains("tối ưu") -> UpdateVisualKind.PERFORMANCE
                l.contains("ẩn") || l.contains("vault") || l.contains("bảo mật") || l.contains("quyền") -> UpdateVisualKind.PRIVACY_VAULT
                else -> UpdateVisualKind.GENERAL
            }
        }

        fun isNewerVersion(remoteVersion: String, currentVersion: String): Boolean {
            val remoteParts = parseSemver(remoteVersion)
            val currentParts = parseSemver(currentVersion)
            val maxLen = maxOf(remoteParts.size, currentParts.size)
            for (i in 0 until maxLen) {
                val r = remoteParts.getOrElse(i) { 0 }
                val c = currentParts.getOrElse(i) { 0 }
                if (r != c) return r > c
            }
            return false
        }

        private fun parseSemver(version: String): List<Int> {
            return version.trim()
                .removePrefix("v")
                .removePrefix("V")
                .substringBefore('-')
                .split('.')
                .mapNotNull { it.toIntOrNull() }
        }

        fun extractSha256ForFile(checksumText: String, fileName: String): String? {
            return checksumText.lineSequence()
                .map { it.trim() }
                .firstOrNull { line -> line.endsWith(fileName) }
                ?.split(Regex("\\s+"))
                ?.firstOrNull()
                ?.takeIf { it.length == 64 && it.all { ch -> ch in '0'..'9' || ch in 'a'..'f' || ch in 'A'..'F' } }
        }
    }
}
