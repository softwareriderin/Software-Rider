package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException

private val Context.softwareRiderDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "software_rider_prefs"
)

data class SavedPage(
    val url: String,
    val title: String,
    val savedAtMillis: Long,
)

class BookmarkRepository(private val context: Context) {

    private val bookmarksKey = stringPreferencesKey("saved_bookmarks_json")
    private val desktopModeKey = booleanPreferencesKey("desktop_mode_enabled")

    val bookmarksFlow: Flow<List<SavedPage>> = context.softwareRiderDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(androidx.datastore.preferences.core.emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            decodeBookmarks(prefs[bookmarksKey].orEmpty())
        }

    val desktopModeFlow: Flow<Boolean> = context.softwareRiderDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(androidx.datastore.preferences.core.emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            prefs[desktopModeKey] ?: false
        }

    suspend fun toggleBookmark(url: String, title: String): Boolean {
        var isNowSaved = false
        val normalizedUrl = normalizeUrl(url)
        context.softwareRiderDataStore.edit { prefs ->
            val current = decodeBookmarks(prefs[bookmarksKey].orEmpty()).toMutableList()
            val existingIndex = current.indexOfFirst { normalizeUrl(it.url) == normalizedUrl }
            if (existingIndex >= 0) {
                current.removeAt(existingIndex)
                isNowSaved = false
            } else {
                current.add(
                    0,
                    SavedPage(
                        url = url,
                        title = title.ifBlank { url },
                        savedAtMillis = System.currentTimeMillis(),
                    ),
                )
                isNowSaved = true
            }
            prefs[bookmarksKey] = encodeBookmarks(current)
        }
        return isNowSaved
    }

    suspend fun removeBookmark(url: String) {
        val normalizedUrl = normalizeUrl(url)
        context.softwareRiderDataStore.edit { prefs ->
            val current = decodeBookmarks(prefs[bookmarksKey].orEmpty())
                .filterNot { normalizeUrl(it.url) == normalizedUrl }
            prefs[bookmarksKey] = encodeBookmarks(current)
        }
    }

    suspend fun clearAllBookmarks() {
        context.softwareRiderDataStore.edit { prefs ->
            prefs[bookmarksKey] = "[]"
        }
    }

    suspend fun setDesktopMode(enabled: Boolean) {
        context.softwareRiderDataStore.edit { prefs ->
            prefs[desktopModeKey] = enabled
        }
    }

    private fun encodeBookmarks(items: List<SavedPage>): String {
        val array = JSONArray()
        items.forEach { item ->
            val obj = JSONObject()
                .put("url", item.url)
                .put("title", item.title)
                .put("savedAt", item.savedAtMillis)
            array.put(obj)
        }
        return array.toString()
    }

    private fun decodeBookmarks(raw: String): List<SavedPage> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val url = obj.optString("url").takeIf { it.isNotBlank() } ?: continue
                    add(
                        SavedPage(
                            url = url,
                            title = obj.optString("title").ifBlank { url },
                            savedAtMillis = obj.optLong("savedAt", 0L),
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    companion object {
        fun normalizeUrl(url: String): String {
            return url.trim().trimEnd('/').lowercase()
        }
    }
}
