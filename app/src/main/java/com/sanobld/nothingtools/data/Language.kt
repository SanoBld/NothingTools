package com.sanobld.nothingtools.data

import android.app.Activity
import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import java.util.Locale

/**
 * Language of the app: "system", "en" or "fr".
 * Android 13+: the per-app language of the system (also in Settings > Apps > Nothing Tools > Language).
 * Older: kept here and applied to the activity's context.
 */
object Language {
    private const val PREFS = "nt_prefs"
    private const val KEY = "lang"

    fun get(ctx: Context): String =
        if (Build.VERSION.SDK_INT >= 33) {
            ctx.getSystemService(LocaleManager::class.java)?.applicationLocales?.takeIf { !it.isEmpty }?.get(0)?.language ?: "system"
        } else ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "system") ?: "system"

    fun set(activity: Activity, lang: String) {
        if (Build.VERSION.SDK_INT >= 33) {
            // The system recreates the activity in the new language
            activity.getSystemService(LocaleManager::class.java)?.applicationLocales =
                if (lang == "system") LocaleList.getEmptyLocaleList() else LocaleList.forLanguageTags(lang)
        } else {
            activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, lang).apply()
            activity.recreate()
        }
    }

    /** Context in the chosen language (Android 12 and older only). */
    fun wrap(base: Context): Context {
        if (Build.VERSION.SDK_INT >= 33) return base
        val lang = base.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "system") ?: "system"
        if (lang == "system") return base
        val locale = Locale.forLanguageTag(lang)
        Locale.setDefault(locale)
        val config = Configuration(base.resources.configuration).apply { setLocale(locale) }
        return base.createConfigurationContext(config)
    }
}
