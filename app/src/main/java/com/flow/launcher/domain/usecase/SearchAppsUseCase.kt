package com.flow.launcher.domain.usecase

import com.flow.launcher.core.common.VietnameseTextUtils
import com.flow.launcher.domain.model.AppItem
import javax.inject.Inject

/**
 * High-speed local application search supporting:
 * - Diacritic-insensitive Vietnamese ("cai dat" -> "Cài đặt")
 * - Acronyms & shorthands ("fb" -> Facebook, "yt" -> YouTube)
 * - Fuzzy subsequence & typo tolerance
 * - Launch frequency priority
 */
class SearchAppsUseCase @Inject constructor() {
    operator fun invoke(
        apps: List<AppItem>,
        query: String,
        includeHidden: Boolean = false
    ): List<AppItem> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            return apps
                .filter { includeHidden || !it.isHidden }
                .sortedWith(
                    compareByDescending<AppItem> { it.launchCount }
                        .thenBy { it.displayLabel.lowercase() }
                )
        }

        return apps
            .asSequence()
            .filter { includeHidden || !it.isHidden }
            .mapNotNull { app ->
                val score = VietnameseTextUtils.matchScore(
                    query = trimmed,
                    label = app.displayLabel,
                    packageName = app.packageName,
                    launchCount = app.launchCount
                )
                if (score > 0) app to score else null
            }
            .sortedWith(compareByDescending<Pair<AppItem, Int>> { it.second }.thenBy { it.first.displayLabel.lowercase() })
            .map { it.first }
            .toList()
    }
}
