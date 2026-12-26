package com.doudouflix.mobile.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object HistoryStore {
    private const val KEY = "watch_history_v1"

    private val _items = MutableStateFlow<List<HistoryData>>(emptyList())
    val items: StateFlow<List<HistoryData>> = _items.asStateFlow()

    fun init() {
        _items.value = MobilePrefs.getJson(KEY, emptyList<HistoryData>())
    }

    private fun persist() {
        MobilePrefs.putJson(KEY, _items.value)
    }

    fun idFor(apiName: String, showUrl: String, episodeData: String?): String =
        "$apiName|$showUrl|${episodeData.orEmpty()}"

    fun upsert(entry: HistoryData) {
        val updated = (_items.value.filterNot { it.id == entry.id } + entry)
            .sortedByDescending { it.updatedAt }
            .take(120)
        _items.value = updated
        persist()
    }

    fun find(apiName: String, showUrl: String, episodeData: String?): HistoryData? =
        _items.value.firstOrNull {
            it.apiName.equals(apiName, ignoreCase = true) &&
                it.url == showUrl &&
                it.episodeData.orEmpty() == episodeData.orEmpty()
        }

    fun saveEntry(
        apiName: String,
        showName: String,
        showUrl: String,
        posterUrl: String?,
        backdropUrl: String?,
        episodeName: String?,
        season: Int?,
        episode: Int?,
        episodeData: String?,
        positionMs: Long,
        durationMs: Long,
        source: String = "provider",
    ): HistoryData {
        val id = idFor(apiName, showUrl, episodeData)
        val existing = _items.value.firstOrNull { it.id == id }
        val entry = HistoryData(
            id = id,
            name = showName,
            url = showUrl,
            apiName = apiName,
            posterUrl = posterUrl ?: existing?.posterUrl,
            backdropUrl = backdropUrl ?: existing?.backdropUrl,
            episodeName = episodeName,
            season = season,
            episode = episode,
            episodeData = episodeData,
            positionMs = positionMs.coerceAtLeast(0L),
            durationMs = durationMs.coerceAtLeast(0L),
            updatedAt = System.currentTimeMillis(),
            source = source,
        )
        upsert(entry)
        return entry
    }

    fun resumePositionMs(entry: HistoryData?): Long {
        if (entry == null) return 0L
        val pos = entry.positionMs
        val dur = entry.durationMs
        if (pos <= 1_500L) return 0L
        if (dur > 0L && (pos >= dur - 10_000L || pos * 100L >= dur * 92L)) return 0L
        return pos
    }

    fun remove(id: String) {
        _items.value = _items.value.filterNot { it.id == id }
        persist()
    }

    fun clear() {
        _items.value = emptyList()
        persist()
    }
}
