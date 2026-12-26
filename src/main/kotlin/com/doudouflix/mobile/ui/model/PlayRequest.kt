package com.doudouflix.mobile.ui.model

import com.lagradost.cloudstream3.SubtitleFile

data class PlayRequest(
    val title: String,
    val showName: String,
    val apiName: String,
    val showUrl: String,
    val posterUrl: String? = null,
    val backdropUrl: String? = null,
    val season: Int? = null,
    val episode: Int? = null,
    val episodeName: String? = null,
    val episodeData: String? = null,
    val url: String = "",
    val headers: Map<String, String> = emptyMap(),
    val referer: String? = null,
    val linkType: String = "",
    val subtitles: List<SubtitleFile> = emptyList(),
    val localPath: String? = null,
    val localUri: String? = null,
    val startPositionMs: Long = 0L,
    val isLocal: Boolean = false,
) {
    val streamHeaders: Map<String, String>
        get() = buildMap {
            put("User-Agent", "Mozilla/5.0 (Linux; Android 14) DoudouFlix/1.0")
            headers.forEach { (key, value) -> put(key, value) }
            if (!referer.isNullOrBlank()) put("Referer", referer)
        }
}
