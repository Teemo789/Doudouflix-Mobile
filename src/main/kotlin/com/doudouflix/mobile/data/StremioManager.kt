package com.doudouflix.mobile.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

object StremioManager {
    private const val KEY_ADDONS = "stremio_addons_v1"
    private const val CINEMETA_MANIFEST = "https://v3-cinemeta.strem.io/manifest.json"
    private const val STREAMING_CATALOGS_MANIFEST =
        "https://7a82163c306e-stremio-netflix-catalog-addon.baby-beamup.club/manifest.json"

    private val _addons = MutableStateFlow<List<StremioAddon>>(emptyList())
    val addons: StateFlow<List<StremioAddon>> = _addons.asStateFlow()

    private val metaCache = ConcurrentHashMap<String, StremioMeta>()
    private val artworkCache = ConcurrentHashMap<String, StremioArtwork?>()

    private val defaultAddons = listOf(
        StremioAddon(
            manifestUrl = CINEMETA_MANIFEST,
            name = "Cinemeta",
            description = "Métadonnées, affiches et bannières officielles Stremio.",
            version = "3.0.16",
            enabled = true,
            providesCatalogs = true,
            providesMetadata = true,
            types = listOf("movie", "series"),
            catalogs = listOf(
                "movie|top|Populaires films",
                "series|top|Populaires séries",
                "movie|year|Nouveautés films",
                "series|year|Nouveautés séries",
            ),
        ),
        StremioAddon(
            manifestUrl = STREAMING_CATALOGS_MANIFEST,
            name = "Streaming Catalogs",
            description = "Tendances Netflix, HBO Max, Disney+, Prime Video et plus.",
            version = "1.1.1",
            enabled = true,
            providesCatalogs = true,
            types = listOf("movie", "series"),
            catalogs = emptyList(),
        ),
    )

    fun init() {
        val saved = MobilePrefs.getJson(KEY_ADDONS, emptyList<StremioAddon>())
        if (saved.isEmpty()) {
            _addons.value = defaultAddons
            persist()
        } else {
            _addons.value = saved
        }
    }

    private fun persist() {
        MobilePrefs.putJson(KEY_ADDONS, _addons.value)
    }

    fun normalizeManifestUrl(rawUrl: String): String {
        val trimmed = rawUrl.trim()
        if (trimmed.isBlank()) return ""
        val withScheme = when {
            trimmed.startsWith("http://", ignoreCase = true) ||
                trimmed.startsWith("https://", ignoreCase = true) -> trimmed
            trimmed.startsWith("stremio://", ignoreCase = true) -> "https://${trimmed.substring(10)}"
            else -> "https://$trimmed"
        }
        val withoutFragment = withScheme.substringBefore("#")
        val query = withoutFragment.substringAfter("?", "")
        val path = withoutFragment.substringBefore("?").trimEnd('/')
        val manifestPath = if (path.endsWith("/manifest.json", ignoreCase = true)) {
            path
        } else {
            "$path/manifest.json"
        }
        return if (query.isBlank()) manifestPath else "$manifestPath?$query"
    }

    fun baseUrl(manifestUrl: String): String =
        manifestUrl.substringBefore("?").removeSuffix("/manifest.json").trimEnd('/')

    private fun querySuffix(manifestUrl: String): String =
        manifestUrl.substringAfter("?", "").let { if (it.isBlank()) "" else "?$it" }

    suspend fun addAddon(rawUrl: String): Result<StremioAddon> = withContext(Dispatchers.IO) {
        val normalized = normalizeManifestUrl(rawUrl)
        if (normalized.isBlank()) return@withContext Result.failure(IllegalArgumentException("URL vide"))
        if (_addons.value.any { it.manifestUrl.equals(normalized, ignoreCase = true) }) {
            return@withContext Result.failure(IllegalArgumentException("Addon déjà installé"))
        }
        val text = MobileHttp.getText(normalized) ?: return@withContext Result.failure(IllegalArgumentException("Manifest inaccessible"))
        val addon = runCatching { parseManifest(normalized, text) }.getOrElse { return@withContext Result.failure(it) }
        _addons.value = _addons.value + addon
        persist()
        Result.success(addon)
    }

    fun removeAddon(manifestUrl: String) {
        _addons.value = _addons.value.filterNot { it.manifestUrl.equals(manifestUrl, ignoreCase = true) }
        persist()
    }

    fun toggleAddon(manifestUrl: String, enabled: Boolean) {
        _addons.value = _addons.value.map {
            if (it.manifestUrl.equals(manifestUrl, ignoreCase = true)) it.copy(enabled = enabled) else it
        }
        persist()
    }

    suspend fun refreshAddonManifests() = withContext(Dispatchers.IO) {
        val updated = _addons.value.map { addon ->
            val text = MobileHttp.getText(addon.manifestUrl, timeoutSeconds = 8L) ?: return@map addon
            runCatching {
                val parsed = parseManifest(addon.manifestUrl, text)
                parsed.copy(enabled = addon.enabled)
            }.getOrDefault(addon)
        }
        _addons.value = updated
        persist()
    }

    private fun parseManifest(manifestUrl: String, text: String): StremioAddon {
        val obj = JSONObject(text)
        val resourceNames = mutableListOf<String>()
        val resources = obj.optJSONArray("resources")
        if (resources != null) {
            for (i in 0 until resources.length()) {
                val item = resources.opt(i)
                when (item) {
                    is String -> resourceNames += item
                    is JSONObject -> resourceNames += item.optString("name")
                }
            }
        }
        val types = obj.optJSONArray("types").stringList()
        val catalogs = mutableListOf<String>()
        val catalogArray = obj.optJSONArray("catalogs")
        if (catalogArray != null) {
            for (i in 0 until catalogArray.length()) {
                val catalog = catalogArray.optJSONObject(i) ?: continue
                val type = catalog.optString("type")
                val id = catalog.optString("id")
                val name = catalog.optString("name").ifBlank { id }
                if (type.isNotBlank() && id.isNotBlank()) catalogs += "$type|$id|$name"
            }
        }
        return StremioAddon(
            manifestUrl = manifestUrl,
            name = obj.optString("name").ifBlank { "Addon" },
            description = obj.optString("description"),
            version = obj.optString("version"),
            logoUrl = obj.optString("logo").takeIf { it.isNotBlank() },
            enabled = true,
            providesCatalogs = catalogs.isNotEmpty() || resourceNames.any { it == "catalog" },
            providesMetadata = resourceNames.any { it == "meta" },
            providesStreams = resourceNames.any { it == "stream" },
            providesSubtitles = resourceNames.any { it == "subtitles" },
            types = types,
            catalogs = catalogs,
        )
    }

    fun enabledCatalogs(): List<StremioCatalog> = _addons.value
        .filter { it.enabled && it.providesCatalogs }
        .flatMap { addon ->
            addon.catalogs.mapNotNull { raw ->
                val parts = raw.split("|")
                if (parts.size < 2) return@mapNotNull null
                StremioCatalog(
                    addonUrl = addon.manifestUrl,
                    addonName = addon.name,
                    type = parts[0],
                    id = parts[1],
                    name = parts.getOrElse(2) { parts[1] },
                )
            }
        }

    suspend fun fetchCatalog(
        addonUrl: String,
        type: String,
        catalogId: String,
        limit: Int = 30,
    ): List<StremioMeta> = withContext(Dispatchers.IO) {
        val base = baseUrl(addonUrl)
        if (base.isBlank()) return@withContext emptyList()
        val query = querySuffix(addonUrl)
        val url = "$base/catalog/$type/$catalogId.json$query"
        val text = MobileHttp.getText(url, timeoutSeconds = 15L) ?: return@withContext emptyList()
        runCatching {
            val obj = JSONObject(text)
            val metas = obj.optJSONArray("metas") ?: return@runCatching emptyList()
            val result = mutableListOf<StremioMeta>()
            for (i in 0 until minOf(metas.length(), limit)) {
                val metaObj = metas.optJSONObject(i) ?: continue
                parseMeta(metaObj, type)?.let { result += it }
            }
            result
        }.getOrDefault(emptyList())
    }

    suspend fun homeCatalogs(): List<Pair<StremioCatalog, List<StremioMeta>>> = withContext(Dispatchers.IO) {
        val catalogs = enabledCatalogs()
        val preferred = listOf(
            "movie|top",
            "series|top",
            "movie|year",
            "series|year",
        )
        val ordered = catalogs
            .withIndex()
            .sortedBy { (_, catalog) ->
                val rank = preferred.indexOf("${catalog.type}|${catalog.id}")
                if (rank >= 0) rank else 50 + catalogs.indexOf(catalog)
            }
            .map { it.value }
            .take(4)
        val rows = mutableListOf<Pair<StremioCatalog, List<StremioMeta>>>()
        for (catalog in ordered) {
            val metas = fetchCatalog(catalog.addonUrl, catalog.type, catalog.id, limit = 25)
            if (metas.isNotEmpty()) rows += catalog to metas
        }
        rows
    }

    suspend fun searchMeta(query: String): List<StremioMeta> = withContext(Dispatchers.IO) {
        if (query.isBlank()) return@withContext emptyList()
        val encoded = URLEncoder.encode(query, "UTF-8").replace("+", "%20")
        val base = "https://v3-cinemeta.strem.io"
        val combined = mutableListOf<StremioMeta>()
        for (type in listOf("series", "movie")) {
            val url = "$base/catalog/$type/top/search=$encoded.json"
            val text = MobileHttp.getText(url, timeoutSeconds = 10L) ?: continue
            runCatching {
                val metas = JSONObject(text).optJSONArray("metas") ?: return@runCatching
                for (i in 0 until metas.length()) {
                    val obj = metas.optJSONObject(i) ?: continue
                    parseMeta(obj, type)?.let { combined += it }
                }
            }
        }
        combined.distinctBy { "${it.type}:${it.id}" }
    }

    suspend fun getMeta(id: String, type: String): StremioMeta? = withContext(Dispatchers.IO) {
        val key = "$type:$id"
        metaCache[key]?.let { return@withContext it }
        val url = "https://v3-cinemeta.strem.io/meta/$type/$id.json"
        val text = MobileHttp.getText(url, timeoutSeconds = 10L) ?: return@withContext null
        val meta = runCatching {
            val obj = JSONObject(text).optJSONObject("meta") ?: return@runCatching null
            parseMeta(obj, type)
        }.getOrNull()
        if (meta != null) metaCache[key] = meta
        meta
    }

    suspend fun resolveArtwork(
        title: String,
        year: Int? = null,
        typeHint: String? = null,
    ): StremioArtwork? {
        val cleanTitle = title.trim()
        if (cleanTitle.isBlank()) return null
        val cacheKey = "${cleanTitle.lowercase(Locale.ROOT)}|${year ?: 0}|${typeHint ?: ""}"
        if (artworkCache.containsKey(cacheKey)) return artworkCache[cacheKey]

        val normalizedTitle = normalizeTitle(cleanTitle)
        val candidates = mutableListOf<StremioMeta>()
        val preferredTypes = when {
            typeHint == "movie" -> listOf("movie")
            typeHint == "series" -> listOf("series")
            else -> listOf("series", "movie")
        }
        val queries = listOf(cleanTitle, cleanTitle.substringBefore(":").trim(), cleanTitle.substringBefore(" - ").trim())
            .filter { it.isNotBlank() }
            .distinct()

        for (query in queries) {
            val found = searchMeta(query)
            candidates += found
            if (candidates.any { normalizeTitle(it.name) == normalizedTitle }) break
        }

        val best = candidates
            .distinctBy { "${it.type}:${it.id}" }
            .map { meta ->
                val normalized = normalizeTitle(meta.name)
                val exact = normalized == normalizedTitle
                val contains = normalized.contains(normalizedTitle) || normalizedTitle.contains(normalized)
                val yearBonus = if (year != null && meta.releaseInfo?.startsWith(year.toString()) == true) 2 else 0
                val typeBonus = if (preferredTypes.firstOrNull() == meta.type) 1 else 0
                meta to ((if (exact) 10 else if (contains) 5 else 0) + yearBonus + typeBonus)
            }
            .sortedByDescending { it.second }
            .firstOrNull()
            ?.takeIf { it.second >= 2 }
            ?.first

        val fullMeta = best?.let { getMeta(it.id, it.type) ?: it }
        val artwork = fullMeta?.let {
            StremioArtwork(
                poster = it.poster,
                background = it.background,
                description = it.description?.takeIf { value -> value.isNotBlank() },
                rating = it.imdbRating,
                releaseInfo = it.releaseInfo,
                genres = it.genres,
                metaId = it.id,
                metaType = it.type,
            )
        }
        artworkCache[cacheKey] = artwork
        return artwork
    }

    private fun parseMeta(obj: JSONObject, fallbackType: String): StremioMeta? {
        val id = obj.optString("id")
        val name = obj.optString("name")
        if (id.isBlank() || name.isBlank()) return null
        val type = obj.optString("type").ifBlank { fallbackType }
        val rawPoster = obj.optString("poster").takeIf { it.isNotBlank() }
        val rawBackground = obj.optString("background").takeIf { it.isNotBlank() }
        val poster = if (id.startsWith("tt") && (rawPoster == null || rawPoster.contains("metahub.space"))) {
            "https://images.metahub.space/poster/medium/$id/img"
        } else {
            rawPoster
        }
        val background = if (id.startsWith("tt") && (rawBackground == null || rawBackground.contains("metahub.space"))) {
            "https://images.metahub.space/background/large/$id/img"
        } else {
            rawBackground
        }
        val videos = mutableListOf<StremioVideo>()
        val videoArray = obj.optJSONArray("videos")
        if (videoArray != null) {
            for (i in 0 until videoArray.length()) {
                val video = videoArray.optJSONObject(i) ?: continue
                val videoId = video.optString("id")
                if (videoId.isBlank()) continue
                videos += StremioVideo(
                    id = videoId,
                    season = video.optNullableInt("season"),
                    episode = video.optNullableInt("episode"),
                    title = video.optString("title").takeIf { it.isNotBlank() },
                    overview = video.optString("overview").takeIf { it.isNotBlank() },
                    thumbnail = video.optString("thumbnail").takeIf { it.isNotBlank() },
                )
            }
        }
        return StremioMeta(
            id = id,
            type = type,
            name = name,
            poster = poster,
            background = background,
            logo = obj.optString("logo").takeIf { it.isNotBlank() },
            description = obj.optString("description").takeIf { it.isNotBlank() },
            releaseInfo = obj.optString("releaseInfo").takeIf { it.isNotBlank() },
            imdbRating = obj.optString("imdbRating").takeIf { it.isNotBlank() },
            genres = obj.optJSONArray("genres").stringList(),
            videos = videos,
        )
    }

    private fun normalizeTitle(value: String): String =
        value.lowercase(Locale.ROOT)
            .replace(Regex("""[^\p{L}\p{N}]+"""), " ")
            .trim()

    private fun JSONArray?.stringList(): List<String> {
        if (this == null) return emptyList()
        return buildList {
            for (i in 0 until length()) {
                val value = optString(i)
                if (value.isNotBlank()) add(value)
            }
        }
    }

    private fun JSONObject.optNullableInt(key: String): Int? {
        if (!has(key) || isNull(key)) return null
        return optInt(key)
    }
}
