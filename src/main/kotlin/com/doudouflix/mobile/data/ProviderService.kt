package com.doudouflix.mobile.data

import com.fasterxml.jackson.core.type.TypeReference
import com.lagradost.cloudstream3.AnimeLoadResponse
import com.lagradost.cloudstream3.Episode
import com.lagradost.cloudstream3.LoadResponse
import com.lagradost.cloudstream3.MainAPI
import com.lagradost.cloudstream3.MovieLoadResponse
import com.lagradost.cloudstream3.SearchResponse
import com.lagradost.cloudstream3.SubtitleFile
import com.lagradost.cloudstream3.TvSeriesLoadResponse
import com.lagradost.cloudstream3.TvType
import com.lagradost.cloudstream3.mapper
import com.lagradost.cloudstream3.utils.ExtractorLink
import com.lagradost.cloudstream3.utils.ExtractorLinkType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

data class ProviderSearchItem(
    val providerName: String,
    val name: String,
    val url: String,
    val apiName: String,
    val type: TvType?,
    val posterUrl: String?,
    val year: Int?,
    val score: Double?,
)

data class LinkBundle(
    val links: List<ExtractorLink>,
    val subtitles: List<SubtitleFile>,
    val error: String? = null,
)

object ProviderService {
    fun providers(): List<MainAPI> = MobilePluginManager.providers()

    fun provider(name: String): MainAPI? = MobilePluginManager.provider(name)

    suspend fun search(
        query: String,
        providerNames: Set<String>? = null,
    ): List<ProviderSearchItem> = coroutineScope {
        if (query.isBlank()) return@coroutineScope emptyList()
        val active = providers().filter { providerNames == null || it.name in providerNames }
        active.map { provider ->
            async(Dispatchers.IO) {
                runCatching {
                    val results = withTimeoutOrNull(15_000L) {
                        runCatching { provider.search(query) }.getOrNull()
                            ?: runCatching { provider.search(query, 1)?.items }.getOrNull()
                            ?: runCatching { provider.quickSearch(query) }.getOrNull()
                            ?: emptyList()
                    } ?: emptyList()
                    results.map { mapSearch(provider.name, it) }
                }.getOrDefault(emptyList())
            }
        }.awaitAll().flatten()
    }

    private fun mapSearch(providerName: String, response: SearchResponse): ProviderSearchItem {
        val year = when (response) {
            is com.lagradost.cloudstream3.MovieSearchResponse -> response.year
            is com.lagradost.cloudstream3.TvSeriesSearchResponse -> response.year
            is com.lagradost.cloudstream3.AnimeSearchResponse -> response.year
            else -> null
        }
        return ProviderSearchItem(
            providerName = providerName,
            name = response.name,
            url = response.url,
            apiName = response.apiName.ifBlank { providerName },
            type = response.type,
            posterUrl = response.posterUrl,
            year = year,
            score = response.score?.let { runCatching { it.toDouble(10) }.getOrNull() },
        )
    }

    suspend fun loadDetails(providerName: String, url: String): Result<LoadResponse> =
        withContext(Dispatchers.IO) {
            val provider = provider(providerName)
                ?: return@withContext Result.failure(IllegalStateException("Provider introuvable : $providerName"))
            runCatching {
                val result = withTimeoutOrNull(25_000L) { provider.load(url) }
                    ?: error("Délai dépassé pour ${provider.name}")
                result
            }
        }

    @Suppress("DEPRECATION_ERROR")
    private fun syntheticEpisode(
        name: String?,
        data: String,
    ): Episode = Episode(data = data, name = name)

    fun episodesOf(response: LoadResponse): List<Episode> = when (response) {
        is TvSeriesLoadResponse -> response.episodes
        is AnimeLoadResponse -> response.episodes.values.flatten().distinctBy { it.data }
        is MovieLoadResponse -> listOf(syntheticEpisode(response.name, response.dataUrl.ifBlank { response.url }))
        else -> listOf(syntheticEpisode(response.name, response.url))
    }

    private fun patchEpisodeData(data: String, response: LoadResponse): String {
        if (data.startsWith("{") && data.endsWith("}")) {
            return runCatching {
                val map = mapper.readValue(data, object : TypeReference<MutableMap<String, Any>>() {})
                if (!map.containsKey("title")) map["title"] = response.name
                if (!map.containsKey("tvtype")) map["tvtype"] = ""
                mapper.writeValueAsString(map)
            }.getOrDefault(data)
        }
        return data
    }

    suspend fun resolveLinks(
        providerName: String,
        response: LoadResponse,
        episode: Episode,
    ): LinkBundle = withContext(Dispatchers.IO) {
        val provider = provider(providerName)
            ?: return@withContext LinkBundle(emptyList(), emptyList(), "Provider introuvable : $providerName")
        val links = mutableListOf<ExtractorLink>()
        val subtitles = mutableListOf<SubtitleFile>()
        val error = runCatching {
            val data = patchEpisodeData(episode.data, response)
            val completed = withTimeoutOrNull(30_000L) {
                provider.loadLinks(
                    data = data,
                    isCasting = false,
                    subtitleCallback = { subtitle -> subtitles += subtitle },
                    callback = { link -> links += link },
                )
            }
            if (completed == null) throw IllegalStateException("Délai dépassé pour les sources")
        }.exceptionOrNull()?.let { "${it.javaClass.simpleName}: ${it.message ?: "erreur"}" }
        val sortedLinks = links
            .filter { it.url.isNotBlank() }
            .distinctBy { "${it.url}|${it.quality}" }
            .sortedWith(
                compareByDescending<ExtractorLink> { it.quality }
                    .thenBy { it.extractorData.isNullOrBlank() }
                    .thenBy { it.name.lowercase() },
            )
        LinkBundle(
            links = sortedLinks,
            subtitles = subtitles.filter { it.url.isNotBlank() }.distinctBy { it.url },
            error = if (sortedLinks.isEmpty()) error ?: "Aucune source trouvée" else error,
        )
    }

    fun linkType(link: ExtractorLink): ExtractorLinkType =
        link.type.takeIf { it != ExtractorLinkType.VIDEO } ?: when {
            link.url.contains(".m3u8", ignoreCase = true) -> ExtractorLinkType.M3U8
            link.url.contains(".mpd", ignoreCase = true) -> ExtractorLinkType.DASH
            else -> ExtractorLinkType.VIDEO
        }
}
