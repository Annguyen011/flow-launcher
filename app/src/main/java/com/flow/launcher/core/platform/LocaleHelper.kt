package com.flow.launcher.core.platform

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.flow.launcher.core.preferences.AppLanguageOption

object LocaleHelper {
    fun applyLanguage(option: AppLanguageOption) {
        val locales = when (option) {
            AppLanguageOption.SYSTEM -> LocaleListCompat.getEmptyLocaleList()
            AppLanguageOption.VIETNAMESE -> LocaleListCompat.forLanguageTags("vi")
            AppLanguageOption.ENGLISH -> LocaleListCompat.forLanguageTags("en")
        }
        AppCompatDelegate.setApplicationLocales(locales)
    }
}
