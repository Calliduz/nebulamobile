package com.example.nebula_mobile.data.local

import android.content.Context
import android.content.SharedPreferences
import com.example.nebula_mobile.data.repository.NebulaMovie
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PreferenceManager @Inject constructor(
    @ApplicationContext context: Context,
    private val moshi: Moshi
) {
    private val prefs: SharedPreferences = context.getSharedPreferences("nebula_prefs", Context.MODE_PRIVATE)
    
    private val movieListAdapter = moshi.adapter<List<NebulaMovie>>(
        Types.newParameterizedType(List::class.java, NebulaMovie::class.java)
    )
    
    private val progressAdapter = moshi.adapter<Map<String, PlaybackProgress>>(
        Types.newParameterizedType(Map::class.java, String::class.java, PlaybackProgress::class.java)
    )

    // --- History & Favorites ---

    fun addToHistory(movie: NebulaMovie) {
        val history = getHistory().toMutableList()
        history.removeAll { it.id == movie.id }
        history.add(0, movie)
        if (history.size > 50) history.removeAt(history.size - 1)
        prefs.edit().putString("history", movieListAdapter.toJson(history)).apply()
    }

    fun removeFromHistory(movieId: String) {
        val history = getHistory().toMutableList()
        history.removeAll { it.id == movieId }
        prefs.edit().putString("history", movieListAdapter.toJson(history)).apply()

        // Also remove progress associated with this movie
        val progressMap = getProgressMap().toMutableMap()
        val keysToRemove = progressMap.keys.filter { it == movieId || it.startsWith("$movieId-") }
        keysToRemove.forEach { progressMap.remove(it) }
        prefs.edit().putString("playback_progress", progressAdapter.toJson(progressMap)).apply()
    }

    fun clearAllHistory() {
        prefs.edit().remove("history").remove("playback_progress").apply()
    }

    fun getHistory(): List<NebulaMovie> {
        val json = prefs.getString("history", null) ?: return emptyList()
        return try { movieListAdapter.fromJson(json) ?: emptyList() } catch (e: Exception) { emptyList() }
    }

    fun toggleMyList(movie: NebulaMovie) {
        val list = getMyList().toMutableList()
        val index = list.indexOfFirst { it.id == movie.id }
        if (index != -1) {
            list.removeAt(index)
        } else {
            list.add(0, movie)
        }
        prefs.edit().putString("my_list", movieListAdapter.toJson(list)).apply()
    }

    fun removeFromMyList(movieId: String) {
        val list = getMyList().toMutableList()
        list.removeAll { it.id == movieId }
        prefs.edit().putString("my_list", movieListAdapter.toJson(list)).apply()
    }

    fun clearAllMyList() {
        prefs.edit().remove("my_list").apply()
    }

    fun getMyList(): List<NebulaMovie> {
        val json = prefs.getString("my_list", null) ?: return emptyList()
        return try { movieListAdapter.fromJson(json) ?: emptyList() } catch (e: Exception) { emptyList() }
    }

    // --- Playback Progress (Continue Watching) ---

    fun saveProgress(movieId: String, type: String, season: Int?, episode: Int?, position: Long, duration: Long) {
        val progressMap = getProgressMap().toMutableMap()
        val key = if (type == "tv") "$movieId-S${season}E$episode" else movieId
        
        progressMap[key] = PlaybackProgress(
            movieId = movieId,
            type = type,
            season = season,
            episode = episode,
            position = position,
            duration = duration,
            timestamp = System.currentTimeMillis()
        )
        
        prefs.edit().putString("playback_progress", progressAdapter.toJson(progressMap)).apply()
    }

    fun getProgress(movieId: String, type: String, season: Int?, episode: Int?): PlaybackProgress? {
        val key = if (type == "tv") "$movieId-S${season}E$episode" else movieId
        return getProgressMap()[key]
    }

    fun getAllProgress(): List<PlaybackProgress> {
        return getProgressMap().values.sortedByDescending { it.timestamp }
    }

    private fun getProgressMap(): Map<String, PlaybackProgress> {
        val json = prefs.getString("playback_progress", null) ?: return emptyMap()
        return try { progressAdapter.fromJson(json) ?: emptyMap() } catch (e: Exception) { emptyMap() }
    }
}

data class PlaybackProgress(
    val movieId: String,
    val type: String,
    val season: Int?,
    val episode: Int?,
    val position: Long,
    val duration: Long,
    val timestamp: Long
)
