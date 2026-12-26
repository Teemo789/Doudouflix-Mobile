package com.doudouflix.mobile.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doudouflix.mobile.data.BookmarkData
import com.doudouflix.mobile.data.HistoryData
import com.doudouflix.mobile.data.HistoryStore
import com.doudouflix.mobile.data.LibraryStore
import com.doudouflix.mobile.ui.components.MobileChipRow
import com.doudouflix.mobile.ui.components.MobileEmptyState
import com.doudouflix.mobile.ui.components.MobilePill
import com.doudouflix.mobile.ui.components.MobileSectionHeader
import com.doudouflix.mobile.ui.components.PosterImage
import com.doudouflix.mobile.ui.components.formatBytes
import com.doudouflix.mobile.ui.theme.DoudouBorder
import com.doudouflix.mobile.ui.theme.DoudouMuted
import com.doudouflix.mobile.ui.theme.DoudouRed
import com.doudouflix.mobile.ui.theme.DoudouSurface

@Composable
fun LibraryScreen(
    onOpenProvider: (providerName: String, url: String) -> Unit,
) {
    val bookmarks by LibraryStore.items.collectAsState()
    val history by HistoryStore.items.collectAsState()
    var section by rememberSaveable { mutableStateOf("Ma Liste") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Ma Liste",
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                )
                Text(
                    text = "${bookmarks.size} favori(s) • ${history.size} élément(s) dans l'historique",
                    color = DoudouMuted,
                    fontSize = 12.sp,
                )
            }
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                LibraryStatCard("Favoris", bookmarks.size.toString(), Modifier.weight(1f))
                LibraryStatCard("Historique", history.size.toString(), Modifier.weight(1f))
                LibraryStatCard(
                    "Reprise",
                    history.count { it.positionMs > 1500L && (it.durationMs <= 0L || it.positionMs * 100L < it.durationMs * 92L) }.toString(),
                    Modifier.weight(1f),
                )
            }
        }
        item {
            MobileChipRow(
                options = listOf("Ma Liste", "Historique"),
                selected = section,
                onSelect = { section = it },
            )
        }

        if (section == "Ma Liste") {
            if (bookmarks.isEmpty()) {
                item {
                    MobileEmptyState(
                        icon = Icons.Default.Bookmark,
                        title = "Ta liste est vide",
                        subtitle = "Ajoute des films et animes depuis leurs détails avec le bouton marque-page.",
                    )
                }
            } else {
                items(bookmarks, key = { it.id }) { bookmark ->
                    BookmarkRow(
                        bookmark = bookmark,
                        onClick = { onOpenProvider(bookmark.apiName, bookmark.url) },
                        onDelete = { LibraryStore.remove(bookmark.id) },
                    )
                }
            }
        } else {
            if (history.isEmpty()) {
                item {
                    MobileEmptyState(
                        icon = Icons.Default.History,
                        title = "Aucun historique",
                        subtitle = "Les contenus que tu lances apparaîtront ici avec ta progression.",
                    )
                }
            } else {
                item {
                    MobileSectionHeader(
                        title = "Historique récent",
                        action = "Vider",
                        onAction = { HistoryStore.clear() },
                    )
                }
                items(history, key = { it.id }) { entry ->
                    HistoryRow(
                        entry = entry,
                        onClick = { onOpenProvider(entry.apiName, entry.url) },
                        onDelete = { HistoryStore.remove(entry.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun LibraryStatCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(15.dp),
        color = DoudouSurface,
        border = BorderStroke(1.dp, DoudouBorder),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(value, color = DoudouRed, fontWeight = FontWeight.Black, fontSize = 18.sp)
            Text(label, color = DoudouMuted, fontSize = 10.sp, maxLines = 1)
        }
    }
}

@Composable
private fun BookmarkRow(
    bookmark: BookmarkData,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = DoudouSurface,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable(onClick = onClick)
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.dp),
        ) {
            PosterImage(
                url = bookmark.posterUrl,
                contentDescription = bookmark.name,
                modifier = Modifier.size(width = 58.dp, height = 82.dp),
                shape = RoundedCornerShape(12.dp),
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = bookmark.name,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MobilePill(
                        text = bookmark.apiName,
                        containerColor = DoudouRed.copy(alpha = 0.18f),
                        contentColor = Color(0xFFFF8A80),
                    )
                    if (bookmark.year != null) MobilePill(bookmark.year.toString())
                    if (!bookmark.type.isNullOrBlank()) MobilePill(bookmark.type ?: "")
                }
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Default.Delete, "Retirer", tint = DoudouMuted, modifier = Modifier.size(19.dp))
            }
        }
    }
}

@Composable
private fun HistoryRow(
    entry: HistoryData,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    val progress = if (entry.durationMs > 0L) {
        (entry.positionMs.toFloat() / entry.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = DoudouSurface,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable(onClick = onClick)
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.dp),
        ) {
            PosterImage(
                url = entry.backdropUrl ?: entry.posterUrl,
                contentDescription = entry.name,
                modifier = Modifier.size(width = 68.dp, height = 72.dp),
                shape = RoundedCornerShape(12.dp),
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = entry.name,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = buildString {
                        if (entry.season != null && entry.episode != null) append("S${entry.season}E${entry.episode}")
                        if (!entry.episodeName.isNullOrBlank()) {
                            if (isNotEmpty()) append(" • ")
                            append(entry.episodeName)
                        }
                        if (isNotEmpty()) append(" • ")
                        append(entry.apiName)
                    },
                    color = DoudouMuted,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (entry.durationMs > 0L) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.White.copy(alpha = 0.12f)),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progress.coerceAtLeast(0.02f))
                                .height(4.dp)
                                .background(DoudouRed),
                        )
                    }
                }
            }
            Icon(Icons.Default.PlayArrow, "Ouvrir", tint = DoudouRed, modifier = Modifier.size(23.dp))
            IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Default.Delete, "Supprimer", tint = DoudouMuted, modifier = Modifier.size(18.dp))
            }
        }
    }
}
