package com.doudouflix.mobile.data

import kotlinx.serialization.Serializable

@Serializable
data class RepoConfig(
    val name: String = "",
    val url: String,
    val iconUrl: String? = null,
    val description: String? = null,
)

@Serializable
data class InstalledExtension(
    val internalName: String,
    val name: String,
    val version: Int,
    val filePath: String,
    val repoUrl: String? = null,
    val iconUrl: String? = null,
    val description: String? = null,
    val language: String? = null,
    val enabled: Boolean = true,
)

@Serializable
data class StremioAddon(
    val manifestUrl: String,
    val name: String = "Addon",
    val description: String = "",
    val version: String = "",
    val logoUrl: String? = null,
    val enabled: Boolean = true,
    val providesCatalogs: Boolean = false,
    val providesMetadata: Boolean = false,
    val providesStreams: Boolean = false,
    val providesSubtitles: Boolean = false,
    val types: List<String> = emptyList(),
    val catalogs: List<String> = emptyList(),
)

@Serializable
data class BookmarkData(
    val id: String,
    val name: String,
    val url: String,
    val apiName: String,
    val posterUrl: String? = null,
    val backdropUrl: String? = null,
    val type: String? = null,
    val year: Int? = null,
    val score: Double? = null,
    val addedAt: Long = System.currentTimeMillis(),
)

@Serializable
data class HistoryData(
    val id: String,
    val name: String,
    val url: String,
    val apiName: String,
    val posterUrl: String? = null,
    val backdropUrl: String? = null,
    val episodeName: String? = null,
    val season: Int? = null,
    val episode: Int? = null,
    val episodeData: String? = null,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val updatedAt: Long = System.currentTimeMillis(),
    val source: String = "provider",
)

@Serializable
data class DownloadData(
    val id: String,
    val title: String,
    val showName: String,
    val apiName: String,
    val posterUrl: String? = null,
    val backdropUrl: String? = null,
    val filePath: String,
    val url: String,
    val status: String = "QUEUED",
    val totalBytes: Long = 0L,
    val downloadedBytes: Long = 0L,
    val createdAt: Long = System.currentTimeMillis(),
    val season: Int? = null,
    val episode: Int? = null,
    val headers: Map<String, String> = emptyMap(),
)

data class StremioMeta(
    val id: String,
    val type: String,
    val name: String,
    val poster: String?,
    val background: String?,
    val logo: String?,
    val description: String?,
    val releaseInfo: String?,
    val imdbRating: String?,
    val genres: List<String>,
    val videos: List<StremioVideo> = emptyList(),
)

data class StremioVideo(
    val id: String,
    val season: Int?,
    val episode: Int?,
    val title: String?,
    val overview: String?,
    val thumbnail: String?,
)

data class StremioCatalog(
    val addonUrl: String,
    val addonName: String,
    val type: String,
    val id: String,
    val name: String,
)

data class StremioArtwork(
    val poster: String?,
    val background: String?,
    val description: String?,
    val rating: String?,
    val releaseInfo: String?,
    val genres: List<String>,
    val metaId: String,
    val metaType: String,
)
