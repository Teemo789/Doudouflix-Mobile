package com.doudouflix.mobile.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doudouflix.mobile.data.MobilePluginManager
import com.doudouflix.mobile.data.ProviderSearchItem
import com.doudouflix.mobile.data.ProviderService
import com.doudouflix.mobile.data.StremioManager
import com.doudouflix.mobile.data.StremioMeta
import com.doudouflix.mobile.ui.SearchSeed
import com.doudouflix.mobile.ui.components.MobileChipRow
import com.doudouflix.mobile.ui.components.MobileEmptyState
import com.doudouflix.mobile.ui.components.PosterImage
import com.doudouflix.mobile.ui.theme.DoudouBorder
import com.doudouflix.mobile.ui.theme.DoudouMuted
import com.doudouflix.mobile.ui.theme.DoudouRed
import com.doudouflix.mobile.ui.theme.DoudouSurface
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

@Composable
fun SearchScreen(
    seed: SearchSeed?,
    onOpenProvider: (providerName: String, url: String) -> Unit,
    onOpenStremio: (StremioMeta) -> Unit,
    onOpenExtensions: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var query by rememberSaveable { mutableStateOf("") }
    var providerFilter by rememberSaveable { mutableStateOf("Tous") }
    var typeFilter by rememberSaveable { mutableStateOf("Tous") }
    var providerResults by remember { mutableStateOf<List<ProviderSearchItem>>(emptyList()) }
    var stremioResults by remember { mutableStateOf<List<StremioMeta>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var searched by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    val providersVersion by MobilePluginManager.providersVersion.collectAsState()
    val providers = remember(providersVersion) { MobilePluginManager.providers() }
    val providerOptions = remember(providersVersion) { listOf("Tous") + providers.map { it.name } }

    fun runSearch(rawQuery: String = query) {
        val clean = rawQuery.trim()
        if (clean.isBlank()) return
        query = clean
        loading = true
        error = null
        searched = true
        scope.launch {
            val selectedNames = if (providerFilter == "Tous") null else setOf(providerFilter)
            val (providerSearch, stremioSearch) = coroutineScope {
                val p = async { runCatching { ProviderService.search(clean, selectedNames) }.getOrDefault(emptyList()) }
                val s = async { runCatching { StremioManager.searchMeta(clean) }.getOrDefault(emptyList()) }
                p.await() to s.await()
            }
            providerResults = providerSearch
            stremioResults = stremioSearch
            if (providerSearch.isEmpty() && stremioSearch.isEmpty()) {
                error = if (providers.isEmpty()) "Installe des extensions pour chercher des sources." else "Aucun résultat."
            }
            loading = false
        }
    }

    LaunchedEffect(seed?.nonce) {
        val currentSeed = seed ?: return@LaunchedEffect
        query = currentSeed.query
        if (currentSeed.query.isNotBlank()) {
            runSearch(currentSeed.query)
        }
    }

    val visibleProviderResults = remember(providerResults, typeFilter) {
        providerResults.filter { item ->
            when (typeFilter) {
                "Anime" -> item.type?.name?.contains("Anime", ignoreCase = true) == true ||
                    item.type?.name?.contains("OVA", ignoreCase = true) == true
                "Film" -> item.type?.name?.contains("Movie", ignoreCase = true) == true
                "Série" -> item.type?.name?.contains("TvSeries", ignoreCase = true) == true ||
                    item.type?.name?.contains("Cartoon", ignoreCase = true) == true
                else -> true
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Explorer",
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                )
                Text(
                    text = "${providers.size} provider(s) chargé(s) • catalogue Stremio connecté",
                    color = DoudouMuted,
                    fontSize = 12.sp,
                )
            }
        }
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = { Text("Films, séries, animes...", color = DoudouMuted, fontSize = 13.sp) },
                leadingIcon = {
                    Icon(Icons.Default.Search, null, tint = DoudouMuted, modifier = Modifier.size(18.dp))
                },
                trailingIcon = {
                    if (query.isNotBlank()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Default.Close, "Effacer", tint = DoudouMuted, modifier = Modifier.size(17.dp))
                        }
                    }
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { runSearch() }),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = DoudouRed,
                    unfocusedBorderColor = DoudouBorder,
                    focusedContainerColor = DoudouSurface,
                    unfocusedContainerColor = DoudouSurface,
                    cursorColor = DoudouRed,
                ),
            )
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(enabled = !loading && query.isNotBlank()) { runSearch() },
                    shape = RoundedCornerShape(14.dp),
                    color = if (loading || query.isBlank()) DoudouSurface else DoudouRed,
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (loading) {
                            CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(8.dp))
                        } else {
                            Icon(Icons.Default.ArrowForward, null, tint = Color.White, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(7.dp))
                        }
                        Text(
                            text = if (loading) "Recherche..." else "Rechercher",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                        )
                    }
                }
            }
        }
        item {
            MobileChipRow(
                options = listOf("Tous", "Anime", "Film", "Série"),
                selected = typeFilter,
                onSelect = { typeFilter = it },
            )
        }
        if (providerOptions.size > 1) {
            item {
                MobileChipRow(
                    options = providerOptions,
                    selected = providerFilter,
                    onSelect = { providerFilter = it },
                )
            }
        }
        if (!searched) {
            if (providers.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = DoudouSurface,
                        border = androidx.compose.foundation.BorderStroke(1.dp, DoudouBorder),
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.Extension, null, tint = DoudouRed, modifier = Modifier.size(20.dp))
                                Text("Installer des extensions", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            }
                            Text(
                                text = "Ajoute le dépôt 3rabi et installe Anime3rb, Aflaam, Akwam, WeCima et plus pour chercher et lire des sources.",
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
                                Text(
                                    "Ouvrir les extensions",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                )
                            }
                        }
                    }
                }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Recherches rapides", color = DoudouMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    val suggestions = listOf("Jujutsu Kaisen", "Hunter x Hunter", "Dune", "Frieren", "One Piece")
                    suggestions.chunked(2).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            rowItems.forEach { suggestion ->
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(13.dp))
                                        .clickable {
                                            query = suggestion
                                            runSearch(suggestion)
                                        },
                                    shape = RoundedCornerShape(13.dp),
                                    color = DoudouSurface,
                                    border = androidx.compose.foundation.BorderStroke(1.dp, DoudouBorder),
                                ) {
                                    Text(
                                        text = suggestion,
                                        color = Color.White.copy(alpha = 0.9f),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            if (rowItems.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        } else {
            if (loading && providerResults.isEmpty() && stremioResults.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        CircularProgressIndicator(color = DoudouRed, strokeWidth = 3.dp, modifier = Modifier.size(30.dp))
                        Text("Recherche sur les providers et Stremio...", color = DoudouMuted, fontSize = 12.sp)
                    }
                }
            }
            if (visibleProviderResults.isNotEmpty()) {
                item {
                    Text(
                        text = "SOURCES PROVIDERS (${visibleProviderResults.size})".uppercase(),
                        color = DoudouMuted,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp,
                    )
                }
                items(visibleProviderResults.distinctBy { "${it.providerName}|${it.url}" }) { item ->
                    ProviderResultRow(item = item, onClick = { onOpenProvider(item.providerName, item.url) })
                }
            }
            if (stremioResults.isNotEmpty()) {
                item {
                    Text(
                        text = "STREMIO / CINEMETA (${stremioResults.size})".uppercase(),
                        color = DoudouMuted,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
                items(stremioResults.distinctBy { "${it.type}:${it.id}" }) { meta ->
                    StremioResultRow(meta = meta, onClick = { onOpenStremio(meta) })
                }
            }
            if (!loading && visibleProviderResults.isEmpty() && stremioResults.isEmpty()) {
                item {
                    MobileEmptyState(
                        icon = Icons.Default.Search,
                        title = "Aucun résultat",
                        subtitle = error ?: "Essaie un autre titre ou une autre catégorie.",
                        actionLabel = if (providers.isEmpty()) "Installer des extensions" else null,
                        onAction = if (providers.isEmpty()) onOpenExtensions else null,
                    )
                }
            }
        }
    }
}

@Composable
private fun ProviderResultRow(
    item: ProviderSearchItem,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = DoudouSurface,
        border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.05f)),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PosterImage(
                url = item.posterUrl,
                contentDescription = item.name,
                modifier = Modifier.size(width = 64.dp, height = 90.dp),
                shape = RoundedCornerShape(12.dp),
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = item.name,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = buildString {
                        append(item.providerName)
                        if (item.year != null) append(" • ${item.year}")
                        if (item.type != null) append(" • ${item.type!!.name}")
                    },
                    color = DoudouMuted,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (item.score != null) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        Icon(Icons.Default.Star, null, tint = Color(0xFFFFD54F), modifier = Modifier.size(12.dp))
                        Text(
                            text = String.format(java.util.Locale.US, "%.1f", item.score),
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
            Icon(Icons.Default.PlayArrow, "Ouvrir", tint = DoudouRed, modifier = Modifier.size(25.dp))
        }
    }
}

@Composable
private fun StremioResultRow(
    meta: StremioMeta,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFF15110A),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.22f)),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PosterImage(
                url = meta.poster,
                contentDescription = meta.name,
                modifier = Modifier.size(width = 64.dp, height = 90.dp),
                shape = RoundedCornerShape(12.dp),
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = meta.name,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = buildString {
                        append("Stremio")
                        if (!meta.releaseInfo.isNullOrBlank()) append(" • ${meta.releaseInfo}")
                        if (!meta.imdbRating.isNullOrBlank()) append(" • ★ ${meta.imdbRating}")
                    },
                    color = Color(0xFFFBBF24),
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = meta.genres.take(3).joinToString(" • ").ifBlank { meta.type.replaceFirstChar { it.uppercase() } },
                    color = DoudouMuted,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(Icons.Default.ArrowForward, "Ouvrir", tint = Color(0xFFFBBF24), modifier = Modifier.size(22.dp))
        }
    }
}
