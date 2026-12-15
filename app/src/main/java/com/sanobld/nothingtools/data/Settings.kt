package com.sanobld.nothingtools.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.store by preferencesDataStore("settings")

/** The few settings of the app, saved with DataStore. */
class Settings(private val context: Context) {
    private val themeKey = stringPreferencesKey("theme")
    private val hapticsKey = booleanPreferencesKey("haptics")
    private val unitsKey = stringPreferencesKey("units")
    private val redFadeKey = booleanPreferencesKey("red_fade")
    private val showAllKey = booleanPreferencesKey("show_unavailable")

    /** "system", "light" or "dark". */
    val theme: Flow<String> = context.store.data.map { it[themeKey] ?: "system" }
    /** Vibrations on taps, dials and rulers. */
    val haptics: Flow<Boolean> = context.store.data.map { it[hapticsKey] ?: true }
    /** "metric" or "imperial". */
    val units: Flow<String> = context.store.data.map { it[unitsKey] ?: "metric" }

    /** Show the tools whose sensor this phone does not have (hidden by default). */
    val showUnavailable: Flow<Boolean> = context.store.data.map { it[showAllKey] ?: false }

    /** Soft fade when the compass or level screen turns red. */
    val redFade: Flow<Boolean> = context.store.data.map { it[redFadeKey] ?: true }

    suspend fun setRedFade(v: Boolean) = context.store.edit { it[redFadeKey] = v }
    suspend fun setShowUnavailable(v: Boolean) = context.store.edit { it[showAllKey] = v }
    suspend fun setTheme(v: String) = context.store.edit { it[themeKey] = v }
    suspend fun setHaptics(v: Boolean) = context.store.edit { it[hapticsKey] = v }
    suspend fun setUnits(v: String) = context.store.edit { it[unitsKey] = v }
}
