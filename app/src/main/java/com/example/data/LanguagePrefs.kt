package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.prefsDataStore by preferencesDataStore(name = "budaun_homecare_ui_prefs")

class LanguagePrefs(private val context: Context) {
    private val langKey = stringPreferencesKey("ui_language")

    val languageFlow: Flow<String> = context.prefsDataStore.data.map { prefs ->
        prefs[langKey] ?: "hi" // Hindi-first default as requested
    }

    suspend fun setLanguage(lang: String) {
        val safeLang = if (lang == "en") "en" else "hi"
        context.prefsDataStore.edit { it[langKey] = safeLang }
    }
}
