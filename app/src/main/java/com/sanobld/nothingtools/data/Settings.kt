package com.sanobld.nothingtools.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.store by preferencesDataStore("settings")

/** The few settings of the app, saved with DataStore. */
class Settings(private val context: Context) {
    private val themeKey = stringPreferencesKey("theme")
    private val accentKey = stringPreferencesKey("accent")
    private val unitsKey = stringPreferencesKey("units")

    /** "system", "light" or "dark". */
    val theme: Flow<String> = context.store.data.map { it[themeKey] ?: "system" }
    /** Key of an [com.sanobld.nothingtools.ui.theme.Accent]. */
    val accent: Flow<String> = context.store.data.map { it[accentKey] ?: "red" }
    /** "metric" or "imperial". */
    val units: Flow<String> = context.store.data.map { it[unitsKey] ?: "metric" }

    suspend fun setTheme(v: String) = context.store.edit { it[themeKey] = v }
    suspend fun setAccent(v: String) = context.store.edit { it[accentKey] = v }
    suspend fun setUnits(v: String) = context.store.edit { it[unitsKey] = v }
}
