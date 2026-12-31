package com.flow.launcher.core.common

import android.content.ComponentName
import java.text.Normalizer

/**
 * Uniquely identifies an Android launchable activity including its UserHandle serial number,
 * supporting personal and work profiles accurately.
 */
data class AppKey(
    val packageName: String,
    val className: String,
    val userSerialNumber: Long = 0L
) {
    val id: String
        get() = "$packageName/$className#$userSerialNumber"

    fun toComponentName(): ComponentName = ComponentName(packageName, className)

    companion object {
        fun parse(raw: String): AppKey? {
            val hashIdx = raw.lastIndexOf('#')
            val componentPart = if (hashIdx >= 0) raw.substring(0, hashIdx) else raw
            val serial = if (hashIdx >= 0) raw.substring(hashIdx + 1).toLongOrNull() ?: 0L else 0L
            val slashIdx = componentPart.indexOf('/')
            if (slashIdx <= 0 || slashIdx >= componentPart.lastIndex) return null
            return AppKey(
                packageName = componentPart.substring(0, slashIdx),
                className = componentPart.substring(slashIdx + 1),
                userSerialNumber = serial
            )
        }
    }
}

object VietnameseTextUtils {
    private val COMBINING_DIACRITICS = Regex("\\p{InCombiningDiacriticalMarks}+")
    private val WORD_SPLIT = Regex("[\\s._-]+")

    /**
     * Normalizes Vietnamese and Latin diacritics to ASCII lowercase.
     * Example: "Cài đặt" -> "cai dat", "Đồng hồ" -> "dong ho"
     */
    fun normalize(input: String): String {
        if (input.isEmpty()) return ""
        val sb = StringBuilder(input.length)
        for (i in input.indices) {
            val ch = input[i]
            if (ch.code < 128) {
                sb.append(ch.lowercaseChar())
            } else {
                val folded = foldVietnameseChar(ch)
                if (folded != ch || Character.getType(ch) != Character.NON_SPACING_MARK.toInt()) {
                    sb.append(folded)
                }
            }
        }
        return sb.toString().trim()
    }

    /**
     * Returns the alphabet index bucket for an app label: 'A'..'Z' or '#' for digits/symbols.
     */
    fun alphabetBucket(label: String): Char {
        val norm = normalize(label)
        val first = norm.firstOrNull { !it.isWhitespace() } ?: return '#'
        val upper = first.uppercaseChar()
        return if (upper in 'A'..'Z') upper else '#'
    }

    /**
     * Extracts initials/acronym from words and CamelCase tokens.
     * Example: "Facebook" -> "f", "YouTube" -> "yt", "Cài đặt" -> "cd", "Google Maps" -> "gm"
     */
    fun extractAcronym(label: String): String {
        val sb = StringBuilder(8)
        var prevWasSep = true
        var prevWasUpper = false
        for (i in label.indices) {
            val ch = label[i]
            val isSep = ch == ' ' || ch == '.' || ch == '_' || ch == '-'
            if (isSep) {
                prevWasSep = true
                prevWasUpper = false
            } else {
                val isUpper = ch.isUpperCase()
                if (prevWasSep || (isUpper && !prevWasUpper)) {
                    sb.append(foldVietnameseChar(ch))
                }
                prevWasSep = false
                prevWasUpper = isUpper
            }
        }
        return sb.toString()
    }

    private fun foldVietnameseChar(ch: Char): Char {
        if (ch.code < 128) return ch.lowercaseChar()
        return when (ch) {
            'đ', 'Đ' -> 'd'
            'à', 'á', 'ạ', 'ả', 'ã', 'â', 'ầ', 'ấ', 'ậ', 'ẩ', 'ẫ', 'ă', 'ằ', 'ắ', 'ặ', 'ẳ', 'ẵ',
            'À', 'Á', 'Ạ', 'Ả', 'Ã', 'Â', 'Ầ', 'Ấ', 'Ậ', 'Ẩ', 'Ẫ', 'Ă', 'Ằ', 'Ắ', 'Ặ', 'Ẳ', 'Ẵ' -> 'a'
            'è', 'é', 'ẹ', 'ẻ', 'ẽ', 'ê', 'ề', 'ế', 'ệ', 'ể', 'ễ',
            'È', 'É', 'Ẹ', 'Ẻ', 'Ẽ', 'Ê', 'Ề', 'Ế', 'Ệ', 'Ể', 'Ễ' -> 'e'
            'ì', 'í', 'ị', 'ỉ', 'ĩ', 'Ì', 'Í', 'Ị', 'Ỉ', 'Ĩ' -> 'i'
            'ò', 'ó', 'ọ', 'ỏ', 'õ', 'ô', 'ồ', 'ố', 'ộ', 'ổ', 'ỗ', 'ơ', 'ờ', 'ớ', 'ợ', 'ở', 'ỡ',
            'Ò', 'Ó', 'Ọ', 'Ỏ', 'Õ', 'Ô', 'Ồ', 'Ố', 'Ộ', 'Ổ', 'Ỗ', 'Ơ', 'Ờ', 'Ớ', 'Ợ', 'Ở', 'Ỡ' -> 'o'
            'ù', 'ú', 'ụ', 'ủ', 'ũ', 'ư', 'ừ', 'ứ', 'ự', 'ử', 'ữ',
            'Ù', 'Ú', 'Ụ', 'Ủ', 'Ũ', 'Ư', 'Ừ', 'Ứ', 'Ự', 'Ử', 'Ữ' -> 'u'
            'ỳ', 'ý', 'ỵ', 'ỷ', 'ỹ', 'Ỳ', 'Ý', 'Ỵ', 'Ỷ', 'Ỹ' -> 'y'
            else -> ch.lowercaseChar()
        }
    }

    /**
     * Common well-known shorthand aliases for fast local app search (offline).
     */
    private val KNOWN_SHORTHANDS = mapOf(
        "fb" to listOf("facebook"),
        "yt" to listOf("youtube"),
        "ig" to listOf("instagram"),
        "wa" to listOf("whatsapp"),
        "tg" to listOf("telegram"),
        "zl" to listOf("zalo"),
        "tt" to listOf("tiktok"),
        "gg" to listOf("google"),
        "gm" to listOf("gmail", "google maps"),
        "ch" to listOf("chrome"),
        "st" to listOf("settings", "cai dat"),
        "cd" to listOf("cai dat"),
        "ms" to listOf("messages", "messenger", "tin nhan"),
        "cam" to listOf("camera", "may anh")
    )

    /**
     * Scores how well [query] matches an app's [label] and [packageName].
     * Returns 0 if there is no match; higher score means better match.
     * Runs entirely locally with zero network dependency.
     */
    fun matchScore(
        query: String,
        label: String,
        packageName: String,
        launchCount: Int = 0
    ): Int {
        val q = normalize(query)
        if (q.isEmpty()) return 0

        val normLabel = normalize(label)
        val normPkg = packageName.lowercase()
        val usageBoost = (launchCount.coerceAtMost(50)) * 2

        // 1. Exact match
        if (normLabel == q) return 1000 + usageBoost

        // 2. Prefix match on full label
        if (normLabel.startsWith(q)) return 850 + usageBoost

        // 3. Word-start prefix match (zero-allocation scan, e.g. "dat" in "cai dat")
        if (hasWordStartingWith(normLabel, q)) return 750 + usageBoost

        // 4. Acronym match (e.g. "yt" -> YouTube, "cd" -> Cai dat, "gm" -> Google Maps)
        val acronym = extractAcronym(label)
        if (acronym.isNotEmpty() && acronym.startsWith(q)) return 700 + usageBoost

        // 5. Known shorthand match (e.g. "fb" -> Facebook)
        val shorthandTargets = KNOWN_SHORTHANDS[q]
        if (shorthandTargets != null && shorthandTargets.any { normLabel.contains(it) || normPkg.contains(it) }) {
            return 680 + usageBoost
        }

        // 6. Substring match in normalized label
        if (normLabel.contains(q)) return 550 + usageBoost

        // 7. Substring match in package name
        if (q.length >= 2 && normPkg.contains(q)) return 400 + usageBoost

        // 8. Ordered subsequence fuzzy match (e.g. "fb" in "facebook", "sptf" in "spotify")
        val subseqScore = subsequenceScore(q, normLabel)
        if (subseqScore > 0) return subseqScore + usageBoost

        // 9. Small Levenshtein typo tolerance for single-token queries >= 3 chars
        if (q.length >= 3 && !q.contains(' ')) {
            val maxDist = if (q.length >= 5) 2 else 1
            val words = normLabel.split(WORD_SPLIT)
            for (word in words) {
                if (word.length >= 3) {
                    val candidate = word.take(q.length + 1)
                    if (kotlin.math.abs(candidate.length - q.length) <= maxDist &&
                        levenshtein(q, candidate) <= maxDist
                    ) {
                        return 220 + usageBoost
                    }
                }
            }
        }

        return 0
    }

    private fun hasWordStartingWith(text: String, prefix: String): Boolean {
        var atWordStart = true
        for (i in text.indices) {
            val ch = text[i]
            val isSep = ch == ' ' || ch == '.' || ch == '_' || ch == '-'
            if (isSep) {
                atWordStart = true
            } else if (atWordStart) {
                if (text.regionMatches(i, prefix, 0, prefix.length)) return true
                atWordStart = false
            }
        }
        return false
    }

    private fun subsequenceScore(query: String, target: String): Int {
        var qi = 0
        var consecutive = 0
        var maxConsecutive = 0
        var firstMatchIdx = -1
        for (ti in target.indices) {
            if (qi < query.length && target[ti] == query[qi]) {
                if (firstMatchIdx == -1) firstMatchIdx = ti
                qi++
                consecutive++
                if (consecutive > maxConsecutive) maxConsecutive = consecutive
            } else {
                consecutive = 0
            }
        }
        if (qi != query.length) return 0
        val startBonus = if (firstMatchIdx == 0) 80 else 0
        return 250 + startBonus + maxConsecutive * 20 - (target.length - query.length).coerceAtMost(60)
    }

    private fun levenshtein(a: String, b: String): Int {
        if (a == b) return 0
        if (a.isEmpty()) return b.length
        if (b.isEmpty()) return a.length
        var prev = IntArray(b.length + 1) { it }
        var curr = IntArray(b.length + 1)
        for (i in 1..a.length) {
            curr[0] = i
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                curr[j] = minOf(
                    curr[j - 1] + 1,
                    prev[j] + 1,
                    prev[j - 1] + cost
                )
            }
            val tmp = prev
            prev = curr
            curr = tmp
        }
        return prev[b.length]
    }
}
