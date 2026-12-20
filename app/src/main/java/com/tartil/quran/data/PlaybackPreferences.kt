package com.tartil.quran.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first

private val Context.dataStore by preferencesDataStore("quran_playback")
class PlaybackPreferences(private val context: Context) {
    private val surahKey = intPreferencesKey("surah")
    private val verseKey = intPreferencesKey("verse")
    private val positionKey = longPreferencesKey("position_ms")
    suspend fun save(surah: Int, verse: Int, positionMs: Long) { context.dataStore.edit { it[surahKey] = surah; it[verseKey] = verse; it[positionKey] = positionMs } }
    suspend fun load(): Triple<Int, Int, Long> { val p = context.dataStore.data.first(); return Triple(p[surahKey] ?: 1, p[verseKey] ?: 1, p[positionKey] ?: 0L) }
}
