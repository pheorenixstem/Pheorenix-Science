package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "physica_prefs")

class LanguagePreferences(private val context: Context) {
    private val keyLangCode = stringPreferencesKey("selected_lang_code")
    private val keyLangName = stringPreferencesKey("selected_lang_name")
    private val keyLangNative = stringPreferencesKey("selected_lang_native")
    private val keyCalcDegrees = booleanPreferencesKey("calc_use_degrees")

    val selectedLanguage: Flow<LanguageOption> = context.dataStore.data.map { prefs ->
        LanguageOption(
            code = prefs[keyLangCode] ?: "en",
            name = prefs[keyLangName] ?: "English",
            nativeName = prefs[keyLangNative] ?: "English",
        )
    }

    val useDegrees: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[keyCalcDegrees] ?: true
    }

    suspend fun setLanguage(option: LanguageOption) {
        context.dataStore.edit { prefs ->
            prefs[keyLangCode] = option.code
            prefs[keyLangName] = option.name
            prefs[keyLangNative] = option.nativeName
        }
    }

    suspend fun setUseDegrees(useDegrees: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[keyCalcDegrees] = useDegrees
        }
    }
}
