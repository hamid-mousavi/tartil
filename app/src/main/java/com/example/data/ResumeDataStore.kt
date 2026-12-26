package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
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
    val themeMode: String = "SYSTEM", // SYSTEM, LIGHT, DARK
    val hasRequestedMicPermission: Boolean = false,
    val autoPlayNextEnabled: Boolean = false,
    val isContinuousQuranMode: Boolean = false
)

data class SavedDhikrState(
    val dhikrId: String = "tasbih_zahra",
    val count: Int = 0
)

class ResumeDataStore(private val context: Context) {

    private object Keys {
        val LAST_SURAH_ID = intPreferencesKey("last_surah_id")
        val LAST_VERSE_NUMBER = intPreferencesKey("last_verse_number")
        val LAST_POSITION_MS = longPreferencesKey("last_position_ms")
        val LAST_RECITER_ID = stringPreferencesKey("last_reciter_id")
        val LAST_DUA_ID = intPreferencesKey("last_dua_id")
        val LAST_DUA_PHRASE_INDEX = intPreferencesKey("last_dua_phrase_index")
        val LAST_DUA_POSITION_MS = longPreferencesKey("last_dua_position_ms")
        val ARABIC_FONT_SIZE_SP = floatPreferencesKey("arabic_font_size_sp")
        val PLAYBACK_SPEED = floatPreferencesKey("playback_speed")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val HAS_REQUESTED_MIC_PERMISSION = booleanPreferencesKey("has_requested_mic_permission")
        val AUTO_PLAY_NEXT = booleanPreferencesKey("auto_play_next")
        val CONTINUOUS_QURAN_MODE = booleanPreferencesKey("continuous_quran_mode")
        val SELECTED_DHIKR_ID = stringPreferencesKey("selected_dhikr_id")
        val SELECTED_DHIKR_COUNT = intPreferencesKey("selected_dhikr_count")
    }

    val resumeStateFlow: Flow<ResumeState> = context.resumeDataStore.data.map { prefs ->
        ResumeState(
            surahId = prefs[Keys.LAST_SURAH_ID] ?: 1,
            verseNumber = prefs[Keys.LAST_VERSE_NUMBER] ?: 1,
            positionMs = prefs[Keys.LAST_POSITION_MS] ?: 0L,
            reciterId = prefs[Keys.LAST_RECITER_ID] ?: ReciterCatalog.OFFLINE_RECITER_ID
        )
    }

    val duaResumeStateFlow: Flow<DuaResumeState> = context.resumeDataStore.data.map { prefs ->
        DuaResumeState(
            duaId = prefs[Keys.LAST_DUA_ID] ?: 1,
            phraseIndex = prefs[Keys.LAST_DUA_PHRASE_INDEX] ?: 1,
            positionMs = prefs[Keys.LAST_DUA_POSITION_MS] ?: 0L
        )
    }

    val accessibilityPrefsFlow: Flow<UserAccessibilityPrefs> = context.resumeDataStore.data.map { prefs ->
        UserAccessibilityPrefs(
            arabicFontSizeSp = prefs[Keys.ARABIC_FONT_SIZE_SP] ?: 31f,
            playbackSpeed = prefs[Keys.PLAYBACK_SPEED] ?: 1.0f,
            themeMode = prefs[Keys.THEME_MODE] ?: "SYSTEM",
            hasRequestedMicPermission = prefs[Keys.HAS_REQUESTED_MIC_PERMISSION] ?: false,
            autoPlayNextEnabled = prefs[Keys.AUTO_PLAY_NEXT] ?: false,
            isContinuousQuranMode = prefs[Keys.CONTINUOUS_QURAN_MODE] ?: false
        )
    }

    val dhikrStateFlow: Flow<SavedDhikrState> = context.resumeDataStore.data.map { prefs ->
        SavedDhikrState(
            dhikrId = prefs[Keys.SELECTED_DHIKR_ID] ?: "tasbih_zahra",
            count = (prefs[Keys.SELECTED_DHIKR_COUNT] ?: 0).coerceAtLeast(0)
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

    suspend fun saveDuaPlaybackPosition(
        duaId: Int,
        phraseIndex: Int,
        positionMs: Long
    ) {
        context.resumeDataStore.edit { prefs ->
            prefs[Keys.LAST_DUA_ID] = duaId
            prefs[Keys.LAST_DUA_PHRASE_INDEX] = phraseIndex.coerceAtLeast(1)
            prefs[Keys.LAST_DUA_POSITION_MS] = positionMs.coerceAtLeast(0L)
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

    suspend fun markMicPermissionRequested() {
        context.resumeDataStore.edit { prefs ->
            prefs[Keys.HAS_REQUESTED_MIC_PERMISSION] = true
        }
    }

    suspend fun saveAutoPlayNext(enabled: Boolean) {
        context.resumeDataStore.edit { prefs ->
            prefs[Keys.AUTO_PLAY_NEXT] = enabled
        }
    }

    suspend fun saveContinuousQuranMode(enabled: Boolean) {
        context.resumeDataStore.edit { prefs ->
            prefs[Keys.CONTINUOUS_QURAN_MODE] = enabled
        }
    }

    suspend fun saveDhikrState(dhikrId: String, count: Int) {
        context.resumeDataStore.edit { prefs ->
            prefs[Keys.SELECTED_DHIKR_ID] = dhikrId
            prefs[Keys.SELECTED_DHIKR_COUNT] = count.coerceAtLeast(0)
        }
    }
}
