package com.doudouflix.mobile.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doudouflix.mobile.data.HistoryData
import com.doudouflix.mobile.data.HistoryStore
import com.doudouflix.mobile.data.MobilePluginManager
import com.doudouflix.mobile.data.StremioCatalog
import com.doudouflix.mobile.data.StremioManager
import com.doudouflix.mobile.data.StremioMeta
import com.doudouflix.mobile.ui.components.MobileLoadingState
import com.doudouflix.mobile.ui.components.MobileSectionHeader
import com.doudouflix.mobile.ui.components.PosterImage
import com.doudouflix.mobile.ui.theme.DoudouBorder
import com.doudouflix.mobile.ui.theme.DoudouMuted
import com.doudouflix.mobile.ui.theme.DoudouRed
import com.doudouflix.mobile.ui.theme.DoudouRedDark
import com.doudouflix.mobile.ui.theme.DoudouSurface
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    onOpenStremio: (StremioMeta) -> Unit,
    onOpenSearch: (String) -> Unit,
    onResumeHistory: (HistoryData) -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenExtensions: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var rows by remember { mutableStateOf<List<Pair<StremioCatalog, List<StremioMeta>>>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var refreshNonce by remember { mutableIntStateOf(0) }

    val providersVersion by MobilePluginManager.providersVersion.collectAsState()
    val providers = remember(providersVersion) { MobilePluginManager.providers() }
    val history by HistoryStore.items.collectAsState()
    val addons by StremioManager.addons.collectAsState()

    LaunchedEffect(refreshNonce) {
        loading = true
        loadError = null
        runCatching { StremioManager.homeCatalogs() }
            .onSuccess { rows = it }
            .onFailure { loadError = it.message ?: "Catalogue Stremio indisponible" }
        loading = false
    }

    val heroMetas = remember(rows) {
        val all = rows.flatMap { it.second }
        val withBackdrop = all.filter { !it.background.isNullOrBlank() || !it.poster.isNullOrBlank() }
        (withBackdrop.ifEmpty { all }).distinctBy { "${it.type}:${it.id}" }.take(5)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item {
            if (heroMetas.isNotEmpty()) {
                HeroCarousel(
                    heroMetas = heroMetas,
                    onOpenStremio = onOpenStremio,
                    onOpenSearch = onOpenSearch,
                )
            } else {
                EmptyHeroCard(
                    loading = loading,
                    error = loadError,
                    onRetry = { refreshNonce++ },
                    onOpenExtensions = onOpenExtensions,
                )
            }
        }

        if (history.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    MobileSectionHeader(title = "Continuer à regarder", action = "Ma liste", onAction = onOpenLibrary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(history.take(12), key = { it.id }) { entry ->
                            HistoryCard(entry = entry, onClick = { onResumeHistory(entry) })
                        }
                    }
                }
            }
        }

        item {
            ProvidersBanner(
                providerCount = providers.size,
                addonCount = addons.count { it.enabled },
                onOpenExtensions = onOpenExtensions,
                onOpenSearch = { onOpenSearch("") },
            )
        }

        if (providers.isNotEmpty()) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(providers.map { it.name }.take(12)) { name ->
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onOpenSearch("") },
                            shape = RoundedCornerShape(12.dp),
                            color = DoudouSurface,
                            border = androidx.compose.foundation.BorderStroke(1.dp, DoudouBorder),
                        ) {
                            Text(
                                text = name,
                                color = Color.White.copy(alpha = 0.88f),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            )
                        }
                    }
                }
            }
        }

        if (rows.isEmpty() && loading) {
            item { MobileLoadingState("Chargement des catalogues Stremio...") }
        }

        items(rows.size, key = { "catalog_${rows[it].first.addonUrl}_${rows[it].first.type}_${rows[it].first.id}" }) { index ->
            val (catalog, metas) = rows[index]
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                MobileSectionHeader(
                    title = catalog.name,
                    action = catalog.addonName.takeIf { it.isNotBlank() && it != "Cinemeta" },
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(metas, key = { "${it.type}:${it.id}" }) { meta ->
                        StremioPosterCard(meta = meta, onClick = { onOpenStremio(meta) })
                    }
                }
            }
        }

        if (rows.isEmpty() && !loading) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = DoudouSurface,
                    border = androidx.compose.foundation.BorderStroke(1.dp, DoudouBorder),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "Catalogue Stremio hors-ligne",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                        )
                        Text(
                            text = "Vérifie ta connexion ou réessaie pour charger Cinemeta et les catalogues Stremio.",
                            color = DoudouMuted,
                            fontSize = 12.sp,
                        )
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { refreshNonce++ },
                            shape = RoundedCornerShape(12.dp),
                            color = DoudouRed.copy(alpha = 0.18f),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(Icons.Default.Refresh, null, tint = DoudouRed, modifier = Modifier.size(15.dp))
                                Text("Réessayer", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }

        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .clickable(onClick = onOpenDownloads),
                shape = RoundedCornerShape(22.dp),
                color = DoudouSurface,
                border = androidx.compose.foundation.BorderStroke(1.dp, DoudouBorder),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(13.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(DoudouRed.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Default.CloudOff, null, tint = DoudouRed, modifier = Modifier.size(23.dp))
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = "Hors-ligne & téléphone",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                        )
                        Text(
                            text = "Tes téléchargements et les vidéos locales de ton téléphone, même sans internet.",
                            color = DoudouMuted,
                            fontSize = 11.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }

}

@Composable
private fun HeroCarousel(
    heroMetas: List<StremioMeta>,
    onOpenStremio: (StremioMeta) -> Unit,
    onOpenSearch: (String) -> Unit,
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        items(heroMetas, key = { "hero_${it.type}:${it.id}" }) { meta ->
            Box(
                modifier = Modifier
                    .width(318.dp)
                    .height(224.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .clickable { onOpenStremio(meta) },
            ) {
                PosterImage(
                    url = meta.background ?: meta.poster,
                    contentDescription = meta.name,
                    modifier = Modifier.fillMaxSize(),
                    shape = RoundedCornerShape(26.dp),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.08f),
                                    Color.Black.copy(alpha = 0.42f),
                                    Color.Black.copy(alpha = 0.94f),
                                ),
                            ),
                        ),
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Surface(shape = RoundedCornerShape(8.dp), color = DoudouRed) {
                            Text(
                                text = if (meta.type == "movie") "FILM" else "SÉRIE",
                                color = Color.White,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            )
                        }
                        if (!meta.releaseInfo.isNullOrBlank()) {
                            Text(
                                text = meta.releaseInfo,
                                color = Color.White.copy(alpha = 0.82f),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        if (!meta.imdbRating.isNullOrBlank()) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                Icon(Icons.Default.Star, null, tint = Color(0xFFFFD54F), modifier = Modifier.size(11.dp))
                                Text(
                                    text = meta.imdbRating,
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                    Text(
                        text = meta.name,
                        color = Color.White,
                        fontWeight = FontWeight.Black,
                        fontSize = 22.sp,
                        lineHeight = 25.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(11.dp))
                                .clickable { onOpenStremio(meta) },
                            shape = RoundedCornerShape(11.dp),
                            color = Color.White,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(Icons.Default.PlayArrow, null, tint = Color.Black, modifier = Modifier.size(15.dp))
                                Text("Détails", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            }
                        }
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(11.dp))
                                .clickable { onOpenSearch(meta.name) },
                            shape = RoundedCornerShape(11.dp),
                            color = Color.White.copy(alpha = 0.16f),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(Icons.Default.Search, null, tint = Color.White, modifier = Modifier.size(14.dp))
                                Text("Sources", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyHeroCard(
    loading: Boolean,
    error: String?,
    onRetry: () -> Unit,
    onOpenExtensions: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(224.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF9F0712), DoudouRedDark, Color(0xFF120304)))),
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(20.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(shape = RoundedCornerShape(20.dp), color = Color.Black.copy(alpha = 0.3f)) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Default.AutoAwesome, null, tint = Color.White, modifier = Modifier.size(13.dp))
                        Text(
                            "DOUDOUFLIX MOBILE",
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.1.sp,
                        )
                    }
                }
                Text(
                    text = "Ton cinéma.\nSans limites.",
                    style = MaterialTheme.typography.displaySmall,
                    color = Color.White,
                )
                Text(
                    text = when {
                        loading -> "Chargement des catalogues Stremio..."
                        error != null -> "Catalogue indisponible : $error"
                        else -> "Installe des extensions et charge Stremio pour commencer."
                    },
                    color = Color.White.copy(alpha = 0.8f),
                    fontSize = 12.sp,
                    maxLines = 2,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onOpenExtensions),
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 15.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Default.Extension, null, tint = Color.Black, modifier = Modifier.size(17.dp))
                        Text("Extensions", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
                if (!loading && error != null) {
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(onClick = onRetry),
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White.copy(alpha = 0.16f),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 15.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Default.Refresh, null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Text("Réessayer", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryCard(
    entry: HistoryData,
    onClick: () -> Unit,
) {
    val progress = if (entry.durationMs > 0L) {
        (entry.positionMs.toFloat() / entry.durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    Column(
        modifier = Modifier.width(180.dp).clickable(onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 10f)
                .clip(RoundedCornerShape(15.dp)),
        ) {
            PosterImage(
                url = entry.backdropUrl ?: entry.posterUrl,
                contentDescription = entry.name,
                modifier = Modifier.fillMaxSize(),
                shape = RoundedCornerShape(15.dp),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.52f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Default.PlayArrow, "Reprendre", tint = Color.White, modifier = Modifier.size(22.dp))
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .height(4.dp)
                    .background(Color.White.copy(alpha = 0.22f)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress.coerceAtLeast(0.04f))
                        .height(4.dp)
                        .background(DoudouRed),
                )
            }
        }
        Text(
            text = entry.name,
            color = Color.White,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = buildString {
                if (entry.season != null && entry.episode != null) append("S${entry.season}E${entry.episode} • ")
                append(if (entry.durationMs > 0L) "${(progress * 100).toInt()}%" else entry.apiName)
            },
            color = DoudouMuted,
            fontSize = 10.sp,
            maxLines = 1,
        )
    }
}

@Composable
private fun ProvidersBanner(
    providerCount: Int,
    addonCount: Int,
    onOpenExtensions: () -> Unit,
    onOpenSearch: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = DoudouSurface,
        border = androidx.compose.foundation.BorderStroke(1.dp, DoudouBorder),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(15.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(DoudouRed.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Default.Extension, null, tint = DoudouRed, modifier = Modifier.size(22.dp))
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (providerCount > 0) "$providerCount providers actifs" else "Aucun provider chargé",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                )
                Text(
                    text = "$addonCount addon(s) Stremio • extensions .cs3",
                    color = DoudouMuted,
                    fontSize = 11.sp,
                )
            }
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(11.dp))
                    .clickable(onClick = if (providerCount > 0) onOpenSearch else onOpenExtensions),
                shape = RoundedCornerShape(11.dp),
                color = DoudouRed.copy(alpha = 0.18f),
            ) {
                Text(
                    text = if (providerCount > 0) "Chercher" else "Installer",
                    color = Color(0xFFFF8A80),
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun StremioPosterCard(
    meta: StremioMeta,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier.width(124.dp).clickable(onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(RoundedCornerShape(16.dp)),
        ) {
            PosterImage(
                url = meta.poster ?: meta.background,
                contentDescription = meta.name,
                modifier = Modifier.fillMaxSize(),
                shape = RoundedCornerShape(16.dp),
            )
            if (!meta.imdbRating.isNullOrBlank()) {
                Surface(
                    modifier = Modifier.align(Alignment.BottomStart).padding(7.dp),
                    shape = RoundedCornerShape(7.dp),
                    color = Color.Black.copy(alpha = 0.6f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(Icons.Default.Star, null, tint = Color(0xFFFFD54F), modifier = Modifier.size(10.dp))
                        Text(
                            text = meta.imdbRating,
                            color = Color.White,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
        Text(
            text = meta.name,
            color = Color.White,
            fontWeight = FontWeight.SemiBold,
            fontSize = 11.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (!meta.releaseInfo.isNullOrBlank()) {
            Text(
                text = meta.releaseInfo,
                color = DoudouMuted,
                fontSize = 10.sp,
                maxLines = 1,
            )
        }
    }
}
