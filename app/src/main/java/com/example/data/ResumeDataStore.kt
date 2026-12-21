package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.resumeDataStore: DataStore<Preferences> by preferencesDataStore(name = "quran_resume_prefs")

data class UserAccessibilityPrefs(
    val arabicFontSizeSp: Float = 31f,
    val playbackSpeed: Float = 1.0f,
    val themeMode: String = "SYSTEM" // SYSTEM, LIGHT, DARK
)

class ResumeDataStore(private val context: Context) {

    private object Keys {
        val LAST_SURAH_ID = intPreferencesKey("last_surah_id")
        val LAST_VERSE_NUMBER = intPreferencesKey("last_verse_number")
        val LAST_POSITION_MS = longPreferencesKey("last_position_ms")
        val LAST_RECITER_ID = stringPreferencesKey("last_reciter_id")
        val ARABIC_FONT_SIZE_SP = floatPreferencesKey("arabic_font_size_sp")
        val PLAYBACK_SPEED = floatPreferencesKey("playback_speed")
        val THEME_MODE = stringPreferencesKey("theme_mode")
    }

    val resumeStateFlow: Flow<ResumeState> = context.resumeDataStore.data.map { prefs ->
        ResumeState(
            surahId = prefs[Keys.LAST_SURAH_ID] ?: 1,
            verseNumber = prefs[Keys.LAST_VERSE_NUMBER] ?: 1,
            positionMs = prefs[Keys.LAST_POSITION_MS] ?: 0L,
            reciterId = prefs[Keys.LAST_RECITER_ID] ?: ReciterCatalog.OFFLINE_RECITER_ID
        )
    }

    val accessibilityPrefsFlow: Flow<UserAccessibilityPrefs> = context.resumeDataStore.data.map { prefs ->
        UserAccessibilityPrefs(
            arabicFontSizeSp = prefs[Keys.ARABIC_FONT_SIZE_SP] ?: 31f,
            playbackSpeed = prefs[Keys.PLAYBACK_SPEED] ?: 1.0f,
            themeMode = prefs[Keys.THEME_MODE] ?: "SYSTEM"
        )
    }

    suspend fun savePlaybackPosition(
        surahId: Int,
        verseNumber: Int,
        positionMs: Long,
        reciterId: String
    ) {
        context.resumeDataStore.edit { prefs ->
            prefs[Keys.LAST_SURAH_ID] = surahId
            prefs[Keys.LAST_VERSE_NUMBER] = verseNumber
            prefs[Keys.LAST_POSITION_MS] = positionMs.coerceAtLeast(0L)
            prefs[Keys.LAST_RECITER_ID] = reciterId
        }
    }

    suspend fun saveReciter(reciterId: String) {
        context.resumeDataStore.edit { prefs ->
            prefs[Keys.LAST_RECITER_ID] = reciterId
        }
    }

    suspend fun saveFontSize(sizeSp: Float) {
        context.resumeDataStore.edit { prefs ->
            prefs[Keys.ARABIC_FONT_SIZE_SP] = sizeSp.coerceIn(26f, 46f)
        }
    }

    suspend fun savePlaybackSpeed(speed: Float) {
        context.resumeDataStore.edit { prefs ->
            prefs[Keys.PLAYBACK_SPEED] = speed.coerceIn(0.75f, 1.25f)
        }
    }

    suspend fun saveThemeMode(mode: String) {
        context.resumeDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode
        }
    }
}
