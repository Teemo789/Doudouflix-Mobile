package com.doudouflix.mobile.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.doudouflix.mobile.data.BookmarkData
import com.doudouflix.mobile.data.DownloadManager
import com.doudouflix.mobile.data.HistoryStore
import com.doudouflix.mobile.data.LibraryStore
import com.doudouflix.mobile.data.ProviderSearchItem
import com.doudouflix.mobile.data.ProviderService
import com.doudouflix.mobile.data.StremioArtwork
import com.doudouflix.mobile.data.StremioManager
import com.doudouflix.mobile.data.StremioMeta
import com.doudouflix.mobile.ui.components.MobileEmptyState
import com.doudouflix.mobile.ui.components.MobileLoadingState
import com.doudouflix.mobile.ui.components.MobilePill
import com.doudouflix.mobile.ui.components.MobileSectionHeader
import com.doudouflix.mobile.ui.components.PosterImage
import com.doudouflix.mobile.ui.components.formatBytes
import com.doudouflix.mobile.ui.model.PlayRequest
import com.doudouflix.mobile.ui.theme.DoudouBorder
import com.doudouflix.mobile.ui.theme.DoudouMuted
import com.doudouflix.mobile.ui.theme.DoudouRed
import com.doudouflix.mobile.ui.theme.DoudouSurface
import com.lagradost.cloudstream3.Episode
import com.lagradost.cloudstream3.LoadResponse
import com.lagradost.cloudstream3.MovieLoadResponse
import com.lagradost.cloudstream3.TvType
import com.lagradost.cloudstream3.utils.ExtractorLink
import kotlinx.coroutines.launch

@Composable
fun ProviderDetailsScreen(
    providerName: String,
    url: String,
    onPlay: (PlayRequest) -> Unit,
    onOpenProvider: (providerName: String, url: String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var details by remember(providerName, url) { mutableStateOf<LoadResponse?>(null) }
    var loading by remember(providerName, url) { mutableStateOf(true) }
    var error by remember(providerName, url) { mutableStateOf<String?>(null) }
    var artwork by remember(providerName, url) { mutableStateOf<StremioArtwork?>(null) }
    var retryNonce by remember { mutableIntStateOf(0) }

    var selectedEpisode by remember { mutableStateOf<Episode?>(null) }
    var linksLoading by remember { mutableStateOf(false) }
    var linkBundle by remember { mutableStateOf<com.doudouflix.mobile.data.LinkBundle?>(null) }
    var linksError by remember { mutableStateOf<String?>(null) }

    val libraryItems by LibraryStore.items.collectAsState()

    LaunchedEffect(providerName, url, retryNonce) {
        loading = true
        error = null
        val result = ProviderService.loadDetails(providerName, url)
        result.onSuccess { response ->
            details = response
            runCatching {
                val typeHint = when {
                    response.type == TvType.Movie || response.type == TvType.AnimeMovie -> "movie"
                    else -> "series"
                }
                artwork = StremioManager.resolveArtwork(response.name, response.year, typeHint)
            }
        }.onFailure { exception ->
            error = exception.message ?: "Chargement impossible"
        }
        loading = false
    }

    val episodes = remember(details) {
        details?.let { ProviderService.episodesOf(it) }.orEmpty()
    }
    val isMovie = details?.let { it.type == TvType.Movie || it.type == TvType.AnimeMovie || it is MovieLoadResponse } == true
    val bookmarkId = details?.let { LibraryStore.idFor(providerName, it.url) }
    val isBookmarked = libraryItems.any { it.id == bookmarkId }

    fun openEpisode(episode: Episode) {
        selectedEpisode = episode
        linksLoading = true
        linksError = null
        linkBundle = null
        scope.launch {
            val response = details
            if (response == null) {
                linksError = "Détails indisponibles"
                linksLoading = false
                return@launch
            }
            runCatching { ProviderService.resolveLinks(providerName, response, episode) }
                .onSuccess { bundle ->
                    linkBundle = bundle
                    if (bundle.links.isEmpty()) linksError = bundle.error ?: "Aucune source trouvée"
                }
                .onFailure { exception ->
                    linksError = exception.message ?: "Erreur de résolution des sources"
                }
            linksLoading = false
        }
    }

    if (loading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            MobileLoadingState("Chargement des détails...")
        }
        return
    }
    val response = details
    if (response == null || error != null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            MobileEmptyState(
                icon = Icons.Default.Refresh,
                title = "Détails indisponibles",
                subtitle = error ?: "Impossible de charger cette page.",
                actionLabel = "Réessayer",
                onAction = { retryNonce++ },
            )
        }
        return
    }

    val backdrop = artwork?.background ?: response.backgroundPosterUrl ?: response.posterUrl
    val poster = response.posterUrl ?: artwork?.poster
    val rating = response.score?.let { score ->
        runCatching { String.format(java.util.Locale.US, "%.1f", score.toDouble(10)) }.getOrNull()
    } ?: artwork?.rating

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(236.dp),
            ) {
                PosterImage(
                    url = backdrop,
                    contentDescription = response.name,
                    modifier = Modifier.fillMaxSize(),
                    shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = 0.12f), Color.Black.copy(alpha = 0.55f), Color(0xFF060606)),
                            ),
                        ),
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(13.dp),
                ) {
                    PosterImage(
                        url = poster,
                        contentDescription = response.name,
                        modifier = Modifier.size(width = 96.dp, height = 138.dp),
                        shape = RoundedCornerShape(14.dp),
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            MobilePill(
                                text = providerName,
                                containerColor = DoudouRed.copy(alpha = 0.24f),
                                contentColor = Color(0xFFFF8A80),
                            )
                            if (response.year != null) MobilePill(response.year.toString())
                            MobilePill(if (isMovie) "Film" else response.type.name)
                        }
                        Text(
                            text = response.name,
                            color = Color.White,
                            fontWeight = FontWeight.Black,
                            fontSize = 21.sp,
                            lineHeight = 24.sp,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (!rating.isNullOrBlank()) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Default.Star, null, tint = Color(0xFFFFD54F), modifier = Modifier.size(14.dp))
                                Text(rating, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                Text("• ${if (episodes.size > 1) "${episodes.size} épisodes" else "1 média"}", color = DoudouMuted, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(enabled = episodes.isNotEmpty()) {
                            episodes.firstOrNull()?.let { openEpisode(it) }
                        },
                    shape = RoundedCornerShape(14.dp),
                    color = DoudouRed,
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Default.PlayArrow, null, tint = Color.White, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isMovie) "Lire le film" else "Lire S${episodes.firstOrNull()?.season ?: 1}E${episodes.firstOrNull()?.episode ?: 1}",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            maxLines = 1,
                        )
                    }
                }
                Surface(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            val bookmark = BookmarkData(
                                id = LibraryStore.idFor(providerName, response.url),
                                name = response.name,
                                url = response.url,
                                apiName = providerName,
                                posterUrl = poster,
                                backdropUrl = backdrop,
                                type = response.type.name,
                                year = response.year,
                                score = response.score?.let { runCatching { it.toDouble(10) }.getOrNull() },
                            )
                            val added = LibraryStore.toggle(bookmark)
                            Toast.makeText(
                                context,
                                if (added) "Ajouté à Ma Liste" else "Retiré de Ma Liste",
                                Toast.LENGTH_SHORT,
                            ).show()
                        },
                    shape = RoundedCornerShape(14.dp),
                    color = DoudouSurface,
                    border = BorderStroke(1.dp, if (isBookmarked) DoudouRed else DoudouBorder),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            contentDescription = "Ma Liste",
                            tint = if (isBookmarked) DoudouRed else Color.White,
                            modifier = Modifier.size(21.dp),
                        )
                    }
                }
                Surface(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { episodes.firstOrNull()?.let { openEpisode(it) } },
                    shape = RoundedCornerShape(14.dp),
                    color = DoudouSurface,
                    border = BorderStroke(1.dp, DoudouBorder),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Download, "Sources & téléchargement", tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }

        val plot = artwork?.description?.takeIf { it.isNotBlank() } ?: response.plot
        if (!plot.isNullOrBlank()) {
            item {
                Text(
                    text = plot,
                    color = Color.White.copy(alpha = 0.82f),
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                    maxLines = 8,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 18.dp),
                )
            }
        }

        val genres = artwork?.genres?.takeIf { it.isNotEmpty() } ?: response.tags.orEmpty()
        if (genres.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    genres.take(4).forEach { genre -> MobilePill(genre) }
                }
            }
        }

        item {
            Column(modifier = Modifier.padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                MobileSectionHeader(if (isMovie) "Film" else "Épisodes (${episodes.size})")
            }
        }

        items(episodes.distinctBy { it.data }, key = { "${it.season}:${it.episode}:${it.data}" }) { episode ->
            EpisodeRow(
                episode = episode,
                isMovie = isMovie,
                onClick = { openEpisode(episode) },
            )
        }
    }

    selectedEpisode?.let { episode ->
        SourcePickerDialog(
            title = response.name,
            episode = episode,
            isMovie = isMovie,
            loading = linksLoading,
            bundle = linkBundle,
            error = linksError,
            onDismiss = {
                selectedEpisode = null
                linkBundle = null
                linksError = null
            },
            onPlay = { link ->
                val bundle = linkBundle
                val history = HistoryStore.find(providerName, response.url, episode.data)
                val request = PlayRequest(
                    title = if (isMovie) response.name else "${response.name} • S${episode.season ?: 1}E${episode.episode ?: 1}",
                    showName = response.name,
                    apiName = providerName,
                    showUrl = response.url,
                    posterUrl = poster,
                    backdropUrl = backdrop,
                    season = if (isMovie) null else episode.season,
                    episode = if (isMovie) null else episode.episode,
                    episodeName = if (isMovie) null else episode.name,
                    episodeData = episode.data,
                    url = link.url,
                    headers = link.headers,
                    referer = link.referer,
                    linkType = ProviderService.linkType(link).name,
                    subtitles = bundle?.subtitles.orEmpty(),
                    startPositionMs = HistoryStore.resumePositionMs(history),
                )
                selectedEpisode = null
                linkBundle = null
                onPlay(request)
            },
            onDownload = { link ->
                val headers = buildMap {
                    link.headers.forEach { (key, value) -> put(key, value) }
                    if (!link.referer.isNullOrBlank()) put("Referer", link.referer)
                }
                val label = if (isMovie) response.name else "${response.name} S${episode.season ?: 1}E${episode.episode ?: 1}"
                val task = DownloadManager.enqueue(
                    title = label,
                    showName = response.name,
                    apiName = providerName,
                    posterUrl = poster,
                    backdropUrl = backdrop,
                    url = link.url,
                    headers = headers,
                    season = if (isMovie) null else episode.season,
                    episode = if (isMovie) null else episode.episode,
                )
                Toast.makeText(
                    context,
                    if (task != null) "Téléchargement lancé : $label" else "Téléchargement impossible",
                    Toast.LENGTH_SHORT,
                ).show()
            },
        )
    }
}

@Composable
private fun EpisodeRow(
    episode: Episode,
    isMovie: Boolean,
    onClick: () -> Unit,
) {
    val code = if (isMovie) "FILM" else "S${episode.season ?: 1}E${episode.episode ?: 1}"
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = DoudouSurface,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f)),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(9.dp),
                color = DoudouRed.copy(alpha = 0.18f),
            ) {
                Text(
                    text = code,
                    color = Color(0xFFFF8A80),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = episode.name?.takeIf { it.isNotBlank() } ?: code,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!episode.description.isNullOrBlank()) {
                    Text(
                        text = episode.description ?: "",
                        color = DoudouMuted,
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(DoudouRed.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Default.PlayArrow, "Lire", tint = DoudouRed, modifier = Modifier.size(19.dp))
            }
        }
    }
}

@Composable
private fun SourcePickerDialog(
    title: String,
    episode: Episode,
    isMovie: Boolean,
    loading: Boolean,
    bundle: com.doudouflix.mobile.data.LinkBundle?,
    error: String?,
    onDismiss: () -> Unit,
    onPlay: (ExtractorLink) -> Unit,
    onDownload: (ExtractorLink) -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth().heightIn(max = 620.dp),
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFF101010),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f)),
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = title,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = if (isMovie) "Sources du film" else "S${episode.season ?: 1}E${episode.episode ?: 1} • ${episode.name.orEmpty()}",
                            color = DoudouMuted,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, "Fermer", tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                }

                when {
                    loading -> {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(26.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            CircularProgressIndicator(color = DoudouRed, strokeWidth = 3.dp, modifier = Modifier.size(28.dp))
                            Text("Résolution des sources...", color = DoudouMuted, fontSize = 12.sp)
                        }
                    }
                    bundle == null || bundle.links.isEmpty() -> {
                        Text(
                            text = error ?: "Aucune source trouvée pour cet épisode.",
                            color = Color(0xFFFFB4AB),
                            fontSize = 12.sp,
                            modifier = Modifier.padding(vertical = 12.dp),
                        )
                    }
                    else -> {
                        if (!bundle.subtitles.isEmpty()) {
                            Text(
                                text = "${bundle.subtitles.size} sous-titre(s) disponible(s)",
                                color = Color(0xFF86EFAC),
                                fontSize = 11.sp,
                            )
                        }
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth().heightIn(max = 440.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(bundle.links) { link ->
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(13.dp),
                                    color = Color.White.copy(alpha = 0.05f),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.07f)),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                if (link.quality > 0) {
                                                    MobilePill(
                                                        text = "${link.quality}p",
                                                        containerColor = DoudouRed.copy(alpha = 0.22f),
                                                        contentColor = Color(0xFFFF8A80),
                                                    )
                                                }
                                                Text(
                                                    text = link.name.ifBlank { link.source },
                                                    color = Color.White,
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontSize = 12.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                            Text(
                                                text = "${link.source} • ${ProviderService.linkType(link).name}",
                                                color = DoudouMuted,
                                                fontSize = 10.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        Surface(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable { onDownload(link) },
                                            shape = RoundedCornerShape(10.dp),
                                            color = Color.White.copy(alpha = 0.08f),
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(Icons.Default.Download, "Télécharger", tint = Color.White, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                        Surface(
                                            modifier = Modifier
                                                .height(36.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable { onPlay(link) },
                                            shape = RoundedCornerShape(10.dp),
                                            color = DoudouRed,
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 11.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            ) {
                                                Icon(Icons.Default.PlayArrow, "Lire", tint = Color.White, modifier = Modifier.size(17.dp))
                                                Text("Lire", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StremioDetailsScreen(
    meta: StremioMeta,
    onOpenProvider: (providerName: String, url: String) -> Unit,
    onOpenSearch: (String) -> Unit,
    onOpenExtensions: () -> Unit,
) {
    val providersVersion by com.doudouflix.mobile.data.MobilePluginManager.providersVersion.collectAsState()
    val providers = remember(providersVersion) { ProviderService.providers() }
    var sourceResults by remember(meta.id) { mutableStateOf<List<ProviderSearchItem>>(emptyList()) }
    var loadingSources by remember(meta.id) { mutableStateOf(false) }
    var sourceError by remember(meta.id) { mutableStateOf<String?>(null) }
    var retryNonce by remember { mutableIntStateOf(0) }

    LaunchedEffect(meta.id, providersVersion, retryNonce) {
        if (providers.isEmpty()) {
            sourceResults = emptyList()
            sourceError = "Aucune extension installée"
            return@LaunchedEffect
        }
        loadingSources = true
        sourceError = null
        runCatching { ProviderService.search(meta.name) }
            .onSuccess { sourceResults = it }
            .onFailure { sourceError = it.message ?: "Recherche impossible" }
        loadingSources = false
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Box(modifier = Modifier.fillMaxWidth().height(238.dp)) {
                PosterImage(
                    url = meta.background ?: meta.poster,
                    contentDescription = meta.name,
                    modifier = Modifier.fillMaxSize(),
                    shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = 0.1f), Color.Black.copy(alpha = 0.55f), Color(0xFF060606)),
                            ),
                        ),
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(13.dp),
                ) {
                    PosterImage(
                        url = meta.poster,
                        contentDescription = meta.name,
                        modifier = Modifier.size(width = 96.dp, height = 138.dp),
                        shape = RoundedCornerShape(14.dp),
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            MobilePill(
                                text = "STREMIO",
                                containerColor = Color(0xFFF59E0B).copy(alpha = 0.24f),
                                contentColor = Color(0xFFFBBF24),
                            )
                            if (!meta.releaseInfo.isNullOrBlank()) MobilePill(meta.releaseInfo)
                        }
                        Text(
                            text = meta.name,
                            color = Color.White,
                            fontWeight = FontWeight.Black,
                            fontSize = 21.sp,
                            lineHeight = 24.sp,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (!meta.imdbRating.isNullOrBlank()) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Default.Star, null, tint = Color(0xFFFFD54F), modifier = Modifier.size(14.dp))
                                Text(meta.imdbRating, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                if (meta.videos.isNotEmpty()) {
                                    Text("• ${meta.videos.size} vidéos", color = DoudouMuted, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
        if (!meta.description.isNullOrBlank()) {
            item {
                Text(
                    text = meta.description ?: "",
                    color = Color.White.copy(alpha = 0.82f),
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                    maxLines = 10,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 18.dp),
                )
            }
        }
        if (meta.genres.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    meta.genres.take(4).forEach { genre -> MobilePill(genre) }
                }
            }
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onOpenSearch(meta.name) },
                    shape = RoundedCornerShape(14.dp),
                    color = DoudouRed,
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Default.PlayArrow, null, tint = Color.White, modifier = Modifier.size(19.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Chercher des sources", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
                Surface(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { retryNonce++ },
                    shape = RoundedCornerShape(14.dp),
                    color = DoudouSurface,
                    border = BorderStroke(1.dp, DoudouBorder),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Refresh, "Actualiser", tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
        item {
            MobileSectionHeader(
                title = if (providers.isEmpty()) "Extensions" else "Sources providers",
                action = if (providers.isEmpty()) "Installer" else "${providers.size} actifs",
                onAction = if (providers.isEmpty()) onOpenExtensions else null,
            )
        }
        when {
            providers.isEmpty() -> {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp),
                        shape = RoundedCornerShape(18.dp),
                        color = DoudouSurface,
                        border = BorderStroke(1.dp, DoudouBorder),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                "Installe des extensions CloudStream pour obtenir les sources vidéo de ce titre Stremio.",
                                color = DoudouMuted,
                                fontSize = 12.sp,
                            )
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(onClick = onOpenExtensions),
                                shape = RoundedCornerShape(12.dp),
                                color = DoudouRed,
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(Icons.Default.Extension, null, tint = Color.White, modifier = Modifier.size(16.dp))
                                    Text("Gérer les extensions", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }
            loadingSources -> {
                item { MobileLoadingState("Recherche des sources pour « ${meta.name} »...") }
            }
            sourceResults.isEmpty() -> {
                item {
                    Text(
                        text = sourceError ?: "Aucune source trouvée sur les providers actifs.",
                        color = DoudouMuted,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                    )
                }
            }
            else -> {
                items(sourceResults.distinctBy { "${it.providerName}|${it.url}" }) { item ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onOpenProvider(item.providerName, item.url) },
                        shape = RoundedCornerShape(16.dp),
                        color = DoudouSurface,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f)),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(11.dp),
                        ) {
                            PosterImage(
                                url = item.posterUrl ?: meta.poster,
                                contentDescription = item.name,
                                modifier = Modifier.size(width = 56.dp, height = 80.dp),
                                shape = RoundedCornerShape(11.dp),
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = item.name,
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = buildString {
                                        append(item.providerName)
                                        if (item.year != null) append(" • ${item.year}")
                                    },
                                    color = DoudouMuted,
                                    fontSize = 11.sp,
                                )
                            }
                            Icon(Icons.Default.PlayArrow, "Ouvrir", tint = DoudouRed, modifier = Modifier.size(24.dp))
                        }
                    }
                }
            }
        }
    }
}
