package com.doudouflix.mobile.ui

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.doudouflix.mobile.data.HistoryData
import com.doudouflix.mobile.data.HistoryStore
import com.doudouflix.mobile.data.ProviderService
import com.doudouflix.mobile.ui.components.MobileBottomBar
import com.doudouflix.mobile.ui.components.MobileTopBar
import com.doudouflix.mobile.ui.model.PlayRequest
import com.doudouflix.mobile.ui.screens.DownloadsScreen
import com.doudouflix.mobile.ui.screens.ExtensionsScreen
import com.doudouflix.mobile.ui.screens.HomeScreen
import com.doudouflix.mobile.ui.screens.LibraryScreen
import com.doudouflix.mobile.ui.screens.ProviderDetailsScreen
import com.doudouflix.mobile.ui.screens.SearchScreen
import com.doudouflix.mobile.ui.screens.SettingsScreen
import com.doudouflix.mobile.ui.screens.StremioDetailsScreen
import com.doudouflix.mobile.ui.screens.player.PlayerScreen
import com.doudouflix.mobile.ui.theme.DoudouBlack
import com.lagradost.cloudstream3.MovieLoadResponse
import com.lagradost.cloudstream3.TvType
import kotlinx.coroutines.launch

@Composable
fun DoudouFlixApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var route by remember { mutableStateOf<MobileRoute>(MobileRoute.Tab(MobileTab.HOME)) }
    val backStack = remember { mutableStateListOf<MobileRoute>() }
    var searchSeed by remember { mutableStateOf<SearchSeed?>(null) }

    fun selectTab(tab: MobileTab) {
        backStack.clear()
        route = MobileRoute.Tab(tab)
    }

    fun navigate(next: MobileRoute) {
        backStack.add(route)
        route = next
    }

    fun goBack() {
        if (backStack.isNotEmpty()) {
            route = backStack.removeAt(backStack.lastIndex)
        } else if (route is MobileRoute.Tab && (route as MobileRoute.Tab).tab != MobileTab.HOME) {
            route = MobileRoute.Tab(MobileTab.HOME)
        }
    }

    fun openSearch(query: String) {
        searchSeed = SearchSeed(query)
        navigate(MobileRoute.Tab(MobileTab.SEARCH))
    }

    fun resumeHistory(entry: HistoryData) {
        if (entry.apiName == "Téléphone" || entry.source == "local") {
            route = MobileRoute.Player(
                PlayRequest(
                    title = entry.name,
                    showName = entry.episodeName ?: entry.name,
                    apiName = "Téléphone",
                    showUrl = entry.url,
                    episodeName = entry.episodeName,
                    localUri = entry.url,
                    isLocal = true,
                    startPositionMs = HistoryStore.resumePositionMs(entry),
                ),
            )
            return
        }
        Toast.makeText(context, "Chargement des sources...", Toast.LENGTH_SHORT).show()
        scope.launch {
            val details = ProviderService.loadDetails(entry.apiName, entry.url).getOrNull()
            if (details == null) {
                Toast.makeText(context, "Impossible de reprendre ${entry.name}", Toast.LENGTH_SHORT).show()
                return@launch
            }
            val episodes = ProviderService.episodesOf(details)
            val episode = episodes.firstOrNull { it.data == entry.episodeData } ?: episodes.firstOrNull()
            if (episode == null) {
                Toast.makeText(context, "Épisode introuvable", Toast.LENGTH_SHORT).show()
                return@launch
            }
            val bundle = ProviderService.resolveLinks(entry.apiName, details, episode)
            val link = bundle.links.firstOrNull()
            if (link == null) {
                Toast.makeText(context, "Aucune source disponible pour cet épisode", Toast.LENGTH_SHORT).show()
                return@launch
            }
            val isMovie = details.type == TvType.Movie || details.type == TvType.AnimeMovie || details is MovieLoadResponse
            route = MobileRoute.Player(
                PlayRequest(
                    title = if (isMovie) details.name else "${details.name} • S${episode.season ?: 1}E${episode.episode ?: 1}",
                    showName = details.name,
                    apiName = entry.apiName,
                    showUrl = details.url,
                    posterUrl = entry.posterUrl ?: details.posterUrl,
                    backdropUrl = entry.backdropUrl ?: details.backgroundPosterUrl,
                    season = if (isMovie) null else episode.season,
                    episode = if (isMovie) null else episode.episode,
                    episodeName = if (isMovie) null else episode.name,
                    episodeData = episode.data,
                    url = link.url,
                    headers = link.headers,
                    referer = link.referer,
                    linkType = ProviderService.linkType(link).name,
                    subtitles = bundle.subtitles,
                    startPositionMs = HistoryStore.resumePositionMs(entry),
                ),
            )
        }
    }

    BackHandler(
        enabled = route !is MobileRoute.Player &&
            (backStack.isNotEmpty() || route != MobileRoute.Tab(MobileTab.HOME)),
    ) {
        goBack()
    }

    when (val current = route) {
        is MobileRoute.Player -> {
            PlayerScreen(
                request = current.request,
                onBack = { goBack() },
            )
        }

        else -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xFF0C0506), DoudouBlack, Color(0xFF050505)),
                        ),
                    ),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding(),
                ) {
                    when (current) {
                        is MobileRoute.Tab -> {
                            val (title, subtitle) = when (current.tab) {
                                MobileTab.HOME -> "DoudouFlix" to "MOBILE • CINEMA"
                                MobileTab.SEARCH -> "Explorer" to "PROVIDERS • STREMIO"
                                MobileTab.DOWNLOADS -> "Hors-ligne" to "TÉLÉCHARGEMENTS & TÉLÉPHONE"
                                MobileTab.LIBRARY -> "Ma Liste" to "FAVORIS & HISTORIQUE"
                                MobileTab.SETTINGS -> "Réglages" to "EXTENSIONS • STREMIO • HUB"
                            }
                            MobileTopBar(
                                title = title,
                                subtitle = subtitle,
                                showBack = false,
                                onBack = {},
                                onSearch = if (current.tab != MobileTab.SEARCH) {
                                    { selectTab(MobileTab.SEARCH) }
                                } else null,
                                onSettings = if (current.tab != MobileTab.SETTINGS) {
                                    { selectTab(MobileTab.SETTINGS) }
                                } else null,
                            )
                        }
                        is MobileRoute.ProviderDetails -> MobileTopBar(
                            title = current.providerName,
                            subtitle = "DÉTAILS • SOURCES",
                            showBack = true,
                            onBack = { goBack() },
                        )
                        is MobileRoute.StremioDetails -> MobileTopBar(
                            title = current.meta.name,
                            subtitle = "STREMIO • CINEMETA",
                            showBack = true,
                            onBack = { goBack() },
                        )
                        MobileRoute.Extensions -> MobileTopBar(
                            title = "Extensions",
                            subtitle = "DÉPÔTS & PROVIDERS",
                            showBack = true,
                            onBack = { goBack() },
                        )
                        is MobileRoute.Player -> Unit
                    }

                    Box(modifier = Modifier.weight(1f)) {
                        when (current) {
                            is MobileRoute.Tab -> when (current.tab) {
                                MobileTab.HOME -> HomeScreen(
                                    onOpenStremio = { navigate(MobileRoute.StremioDetails(it)) },
                                    onOpenSearch = { openSearch(it) },
                                    onResumeHistory = { resumeHistory(it) },
                                    onOpenDownloads = { selectTab(MobileTab.DOWNLOADS) },
                                    onOpenLibrary = { selectTab(MobileTab.LIBRARY) },
                                    onOpenExtensions = { navigate(MobileRoute.Extensions) },
                                )
                                MobileTab.SEARCH -> SearchScreen(
                                    seed = searchSeed,
                                    onOpenProvider = { providerName, url ->
                                        navigate(MobileRoute.ProviderDetails(providerName, url))
                                    },
                                    onOpenStremio = { navigate(MobileRoute.StremioDetails(it)) },
                                    onOpenExtensions = { navigate(MobileRoute.Extensions) },
                                )
                                MobileTab.DOWNLOADS -> DownloadsScreen(
                                    onPlay = { navigate(MobileRoute.Player(it)) },
                                )
                                MobileTab.LIBRARY -> LibraryScreen(
                                    onOpenProvider = { providerName, url ->
                                        navigate(MobileRoute.ProviderDetails(providerName, url))
                                    },
                                )
                                MobileTab.SETTINGS -> SettingsScreen(
                                    onOpenExtensions = { navigate(MobileRoute.Extensions) },
                                )
                            }
                            is MobileRoute.ProviderDetails -> ProviderDetailsScreen(
                                providerName = current.providerName,
                                url = current.url,
                                onPlay = { navigate(MobileRoute.Player(it)) },
                                onOpenProvider = { providerName, url ->
                                    navigate(MobileRoute.ProviderDetails(providerName, url))
                                },
                            )
                            is MobileRoute.StremioDetails -> StremioDetailsScreen(
                                meta = current.meta,
                                onOpenProvider = { providerName, url ->
                                    navigate(MobileRoute.ProviderDetails(providerName, url))
                                },
                                onOpenSearch = { openSearch(it) },
                                onOpenExtensions = { navigate(MobileRoute.Extensions) },
                            )
                            MobileRoute.Extensions -> ExtensionsScreen()
                            is MobileRoute.Player -> Unit
                        }
                    }

                    if (current is MobileRoute.Tab) {
                        MobileBottomBar(
                            selectedTab = current.tab,
                            onSelect = { selectTab(it) },
                        )
                    }
                }
            }
        }
    }
}
