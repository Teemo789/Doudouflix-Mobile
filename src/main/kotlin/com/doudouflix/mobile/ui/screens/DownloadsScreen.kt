package com.doudouflix.mobile.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doudouflix.mobile.data.DownloadData
import com.doudouflix.mobile.data.DownloadManager
import com.doudouflix.mobile.data.LocalMediaManager
import com.doudouflix.mobile.data.LocalVideo
import com.doudouflix.mobile.ui.components.MobileChipRow
import com.doudouflix.mobile.ui.components.MobileEmptyState
import com.doudouflix.mobile.ui.components.MobileSectionHeader
import com.doudouflix.mobile.ui.components.PosterImage
import com.doudouflix.mobile.ui.components.formatBytes
import com.doudouflix.mobile.ui.components.formatDuration
import com.doudouflix.mobile.ui.model.PlayRequest
import com.doudouflix.mobile.ui.theme.DoudouBorder
import com.doudouflix.mobile.ui.theme.DoudouMuted
import com.doudouflix.mobile.ui.theme.DoudouRed
import com.doudouflix.mobile.ui.theme.DoudouSurface
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun DownloadsScreen(
    onPlay: (PlayRequest) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val downloads by DownloadManager.items.collectAsState()
    val videos by LocalMediaManager.videos.collectAsState()
    val localLoading by LocalMediaManager.loading.collectAsState()
    val localError by LocalMediaManager.error.collectAsState()

    var section by rememberSaveable { mutableStateOf("Téléchargements") }
    var localQuery by rememberSaveable { mutableStateOf("") }
    var hasPermission by remember { mutableStateOf(LocalMediaManager.hasPermission(context)) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasPermission = granted
        if (granted) {
            scope.launch { LocalMediaManager.refresh(context) }
        }
    }

    LaunchedEffect(Unit) {
        if (LocalMediaManager.hasPermission(context)) {
            hasPermission = true
            LocalMediaManager.refresh(context)
        }
    }

    val filteredVideos = remember(videos, localQuery) {
        if (localQuery.isBlank()) videos else videos.filter {
            it.title.contains(localQuery, ignoreCase = true) ||
                it.folder.contains(localQuery, ignoreCase = true)
        }
    }
    val activeDownloads = downloads.filter { it.status == "DOWNLOADING" || it.status == "QUEUED" }
    val completedDownloads = downloads.filter { it.status == "COMPLETED" }
    val failedDownloads = downloads.filter { it.status == "FAILED" || it.status == "CANCELLED" }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Hors-ligne",
                    style = androidx.compose.material3.MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                )
                Text(
                    text = "Téléchargements et vidéos locales — lecture sans internet.",
                    color = DoudouMuted,
                    fontSize = 12.sp,
                )
            }
        }
        item {
            MobileChipRow(
                options = listOf("Téléchargements", "Téléphone (local)"),
                selected = section,
                onSelect = { section = it },
            )
        }

        if (section == "Téléchargements") {
            if (activeDownloads.isNotEmpty()) {
                item {
                    MobileSectionHeader("En cours (${activeDownloads.size})")
                }
                items(activeDownloads, key = { it.id }) { item ->
                    DownloadRow(
                        item = item,
                        onPlay = {
                            onPlay(
                                PlayRequest(
                                    title = item.title,
                                    showName = item.showName,
                                    apiName = item.apiName,
                                    showUrl = item.filePath,
                                    posterUrl = item.posterUrl,
                                    backdropUrl = item.backdropUrl,
                                    season = item.season,
                                    episode = item.episode,
                                    episodeName = item.title,
                                    episodeData = item.filePath,
                                    localPath = item.filePath,
                                    isLocal = true,
                                ),
                            )
                        },
                        onDelete = { DownloadManager.cancel(item.id) },
                    )
                }
            }
            if (completedDownloads.isNotEmpty()) {
                item { MobileSectionHeader("Prêts hors-ligne (${completedDownloads.size})") }
                items(completedDownloads, key = { it.id }) { item ->
                    DownloadRow(
                        item = item,
                        onPlay = {
                            onPlay(
                                PlayRequest(
                                    title = item.title,
                                    showName = item.showName,
                                    apiName = item.apiName,
                                    showUrl = item.filePath,
                                    posterUrl = item.posterUrl,
                                    backdropUrl = item.backdropUrl,
                                    season = item.season,
                                    episode = item.episode,
                                    episodeName = item.title,
                                    episodeData = item.filePath,
                                    localPath = item.filePath,
                                    isLocal = true,
                                ),
                            )
                        },
                        onDelete = { DownloadManager.delete(item.id, deleteFile = true) },
                    )
                }
            }
            if (failedDownloads.isNotEmpty()) {
                item { MobileSectionHeader("Échecs (${failedDownloads.size})") }
                items(failedDownloads, key = { it.id }) { item ->
                    DownloadRow(
                        item = item,
                        onPlay = null,
                        onDelete = { DownloadManager.delete(item.id, deleteFile = true) },
                    )
                }
            }
            if (downloads.isEmpty()) {
                item {
                    MobileEmptyState(
                        icon = Icons.Default.Download,
                        title = "Aucun téléchargement",
                        subtitle = "Ouvre un anime ou un film, choisis une source et appuie sur l'icône téléchargement.",
                    )
                }
            }
        } else {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = DoudouSurface,
                    border = BorderStroke(1.dp, DoudouBorder),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(11.dp),
                    ) {
                        Icon(Icons.Default.PhoneAndroid, null, tint = DoudouRed, modifier = Modifier.size(22.dp))
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Vidéos sur ce téléphone",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                            )
                            Text(
                                text = if (hasPermission) "${videos.size} vidéo(s) • ${formatBytes(videos.sumOf { it.sizeBytes })}"
                                else "Autorise l'accès pour retrouver ton anime local (ex. القناص 2011).",
                                color = DoudouMuted,
                                fontSize = 11.sp,
                            )
                        }
                        if (hasPermission) {
                            IconButton(onClick = { scope.launch { LocalMediaManager.refresh(context) } }) {
                                Icon(Icons.Default.Refresh, "Actualiser", tint = Color.White, modifier = Modifier.size(20.dp))
                            }
                        } else {
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(11.dp))
                                    .clickable {
                                        permissionLauncher.launch(LocalMediaManager.requiredPermission())
                                    },
                                shape = RoundedCornerShape(11.dp),
                                color = DoudouRed,
                            ) {
                                Text(
                                    text = "Autoriser",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                )
                            }
                        }
                    }
                }
            }
            if (hasPermission) {
                item {
                    OutlinedTextField(
                        value = localQuery,
                        onValueChange = { localQuery = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        placeholder = { Text("Rechercher dans tes vidéos locales...", color = DoudouMuted, fontSize = 12.sp) },
                        leadingIcon = { Icon(Icons.Default.Search, null, tint = DoudouMuted, modifier = Modifier.size(18.dp)) },
                        shape = RoundedCornerShape(15.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = DoudouRed,
                            unfocusedBorderColor = DoudouBorder,
                            focusedContainerColor = DoudouSurface,
                            unfocusedContainerColor = DoudouSurface,
                            cursorColor = DoudouRed,
                        ),
                    )
                }
                if (localLoading) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CircularProgressIndicator(color = DoudouRed, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Scan des vidéos locales...", color = DoudouMuted, fontSize = 12.sp)
                        }
                    }
                } else if (filteredVideos.isEmpty()) {
                    item {
                        MobileEmptyState(
                            icon = Icons.Default.VideoLibrary,
                            title = "Aucune vidéo locale",
                            subtitle = localError ?: "Aucune vidéo trouvée sur le téléphone.",
                        )
                    }
                } else {
                    items(filteredVideos, key = { it.id }) { video ->
                        val folderLabel = video.folder.split('/').filter { it.isNotBlank() }
                            .takeLast(2)
                            .joinToString(" / ")
                            .ifBlank { "Stockage interne" }
                        val showLabel = video.folder.substringAfterLast('/').ifBlank { folderLabel }
                        LocalVideoRow(
                            video = video,
                            folderLabel = folderLabel,
                            onPlay = {
                                onPlay(
                                    PlayRequest(
                                        title = video.title,
                                        showName = showLabel,
                                        apiName = "Téléphone",
                                        showUrl = video.uri.toString(),
                                        episodeName = folderLabel,
                                        localUri = video.uri.toString(),
                                        isLocal = true,
                                    ),
                                )
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DownloadRow(
    item: DownloadData,
    onPlay: (() -> Unit)?,
    onDelete: () -> Unit,
) {
    val progress = if (item.totalBytes > 0L) {
        (item.downloadedBytes.toFloat() / item.totalBytes.toFloat()).coerceIn(0f, 1f)
    } else if (item.status == "COMPLETED") 1f else 0f
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = DoudouSurface,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f)),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.dp),
        ) {
            PosterImage(
                url = item.posterUrl ?: item.backdropUrl,
                contentDescription = item.title,
                modifier = Modifier.size(width = 54.dp, height = 78.dp),
                shape = RoundedCornerShape(11.dp),
                fallbackIcon = Icons.Default.CloudOff,
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = item.title,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = buildString {
                        append(item.apiName)
                        if (item.totalBytes > 0) append(" • ${formatBytes(item.totalBytes)}")
                        else if (item.downloadedBytes > 0) append(" • ${formatBytes(item.downloadedBytes)}")
                    },
                    color = DoudouMuted,
                    fontSize = 10.sp,
                    maxLines = 1,
                )
                when (item.status) {
                    "DOWNLOADING", "QUEUED" -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color.White.copy(alpha = 0.12f)),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(progress.coerceAtLeast(0.02f))
                                    .height(5.dp)
                                    .background(DoudouRed),
                            )
                        }
                        Text(
                            text = "${(progress * 100).toInt()}% • ${formatBytes(item.downloadedBytes)}",
                            color = Color(0xFFFF8A80),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    "FAILED" -> Text("Échec du téléchargement", color = Color(0xFFFFB4AB), fontSize = 10.sp)
                    "CANCELLED" -> Text("Annulé", color = DoudouMuted, fontSize = 10.sp)
                    else -> {
                        val exists = remember(item.filePath) { File(item.filePath).isFile }
                        Text(
                            text = if (exists) "Prêt • ${formatBytes(item.downloadedBytes)}" else "Fichier introuvable",
                            color = if (exists) Color(0xFF86EFAC) else Color(0xFFFFB4AB),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
            if (onPlay != null && item.status == "COMPLETED") {
                Surface(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .clickable(onClick = onPlay),
                    shape = RoundedCornerShape(11.dp),
                    color = DoudouRed.copy(alpha = 0.18f),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.PlayArrow, "Lire", tint = DoudouRed, modifier = Modifier.size(21.dp))
                    }
                }
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Default.Delete, "Supprimer", tint = DoudouMuted, modifier = Modifier.size(19.dp))
            }
        }
    }
}

@Composable
private fun LocalVideoRow(
    video: LocalVideo,
    folderLabel: String,
    onPlay: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(15.dp),
        color = DoudouSurface,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(15.dp))
                .clickable(onClick = onPlay)
                .padding(11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(DoudouRed.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Default.VideoLibrary, null, tint = DoudouRed, modifier = Modifier.size(21.dp))
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = video.title,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = buildString {
                        append(folderLabel)
                        if (video.durationMs > 0) append(" • ${formatDuration(video.durationMs)}")
                        if (video.sizeBytes > 0) append(" • ${formatBytes(video.sizeBytes)}")
                    },
                    color = DoudouMuted,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(Icons.Default.PlayArrow, "Lire", tint = DoudouRed, modifier = Modifier.size(24.dp))
        }
    }
}
