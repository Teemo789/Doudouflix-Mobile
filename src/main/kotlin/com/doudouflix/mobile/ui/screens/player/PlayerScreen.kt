package com.doudouflix.mobile.ui.screens.player

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.net.Uri
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.PlayerView
import com.doudouflix.mobile.data.HistoryStore
import com.doudouflix.mobile.data.MobileHttp
import com.doudouflix.mobile.ui.model.PlayRequest
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.io.File

@OptIn(UnstableApi::class)
@Composable
fun PlayerScreen(
    request: PlayRequest,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    BackHandler { onBack() }

    val existingHistory = remember(request) {
        if (request.isLocal) null else HistoryStore.find(request.apiName, request.showUrl, request.episodeData)
    }
    val initialPosition = remember(request) {
        if (request.startPositionMs > 0L) request.startPositionMs else HistoryStore.resumePositionMs(existingHistory)
    }

    var player by remember { mutableStateOf<ExoPlayer?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var buffering by remember { mutableStateOf(true) }

    DisposableEffect(Unit) {
        val activity = context.findActivity()
        val previousOrientation = activity?.requestedOrientation
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            activity?.requestedOrientation = previousOrientation ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    fun persistProgress() {
        val exo = player ?: return
        val pos = exo.currentPosition.coerceAtLeast(0L)
        val dur = exo.duration.takeIf { it > 0L } ?: existingHistory?.durationMs ?: 0L
        if (pos <= 0L) return
        HistoryStore.saveEntry(
            apiName = request.apiName,
            showName = if (request.isLocal) request.title else request.showName,
            showUrl = request.showUrl,
            posterUrl = request.posterUrl,
            backdropUrl = request.backdropUrl,
            episodeName = request.episodeName ?: if (request.isLocal) request.showName else null,
            season = request.season,
            episode = request.episode,
            episodeData = request.episodeData ?: request.localPath ?: request.localUri,
            positionMs = pos,
            durationMs = dur,
            source = if (request.isLocal) "local" else "provider",
        )
    }

    DisposableEffect(request.url, request.localPath, request.localUri) {
        errorMessage = null
        buffering = true
        val headers = request.streamHeaders
        val httpDataSourceFactory = OkHttpDataSource.Factory(MobileHttp.client)
            .setDefaultRequestProperties(headers)
        val dataSourceFactory = DefaultDataSource.Factory(context, httpDataSourceFactory)
        val mediaSourceFactory = DefaultMediaSourceFactory(context).setDataSourceFactory(dataSourceFactory)
        val exo = ExoPlayer.Builder(context)
            .setMediaSourceFactory(mediaSourceFactory)
            .build()

        val uri: Uri = when {
            !request.localUri.isNullOrBlank() -> Uri.parse(request.localUri)
            !request.localPath.isNullOrBlank() -> Uri.fromFile(File(request.localPath))
            else -> Uri.parse(request.url)
        }
        val mimeType = when {
            request.localPath?.endsWith(".ts", ignoreCase = true) == true -> MimeTypes.VIDEO_MP2T
            request.localPath?.endsWith(".m3u8", ignoreCase = true) == true -> MimeTypes.APPLICATION_M3U8
            request.linkType == "M3U8" || request.url.contains(".m3u8", ignoreCase = true) -> MimeTypes.APPLICATION_M3U8
            request.linkType == "DASH" || request.url.contains(".mpd", ignoreCase = true) -> MimeTypes.APPLICATION_MPD
            else -> null
        }
        val mediaItemBuilder = MediaItem.Builder().setUri(uri)
        if (mimeType != null) mediaItemBuilder.setMimeType(mimeType)
        val subtitleConfigs = request.subtitles.mapNotNull { subtitle ->
            if (subtitle.url.isBlank()) return@mapNotNull null
            val subUri = if (subtitle.url.startsWith("http", ignoreCase = true)) {
                Uri.parse(subtitle.url)
            } else {
                Uri.fromFile(File(subtitle.url))
            }
            val subMime = when {
                subtitle.url.endsWith(".vtt", ignoreCase = true) -> MimeTypes.TEXT_VTT
                subtitle.url.endsWith(".ssa", ignoreCase = true) || subtitle.url.endsWith(".ass", ignoreCase = true) ->
                    MimeTypes.TEXT_SSA
                else -> MimeTypes.APPLICATION_SUBRIP
            }
            MediaItem.SubtitleConfiguration.Builder(subUri)
                .setMimeType(subMime)
                .setLanguage(subtitle.lang)
                .setLabel(subtitle.lang)
                .setSelectionFlags(if (subtitle.lang.contains("fr", true) || subtitle.lang.contains("ar", true)) {
                    C.SELECTION_FLAG_DEFAULT
                } else {
                    0
                })
                .build()
        }
        if (subtitleConfigs.isNotEmpty()) {
            mediaItemBuilder.setSubtitleConfigurations(subtitleConfigs)
        }
        exo.setMediaItem(mediaItemBuilder.build(), initialPosition.coerceAtLeast(0L))
        exo.addListener(object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                errorMessage = error.message ?: error.errorCodeName
                buffering = false
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                buffering = playbackState == Player.STATE_BUFFERING
                if (playbackState == Player.STATE_ENDED) {
                    persistProgress()
                }
            }
        })
        exo.prepare()
        exo.playWhenReady = true

        if (!request.isLocal) {
            HistoryStore.saveEntry(
                apiName = request.apiName,
                showName = request.showName,
                showUrl = request.showUrl,
                posterUrl = request.posterUrl,
                backdropUrl = request.backdropUrl,
                episodeName = request.episodeName,
                season = request.season,
                episode = request.episode,
                episodeData = request.episodeData,
                positionMs = initialPosition,
                durationMs = existingHistory?.durationMs ?: 0L,
            )
        }
        player = exo

        onDispose {
            runCatching { persistProgress() }
            runCatching { exo.release() }
            player = null
        }
    }

    LaunchedEffect(player) {
        while (isActive) {
            delay(5000L)
            runCatching { persistProgress() }
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                PlayerView(ctx).apply {
                    useController = true
                    setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING)
                    setKeepContentOnPlayerReset(true)
                    setShutterBackgroundColor(android.graphics.Color.BLACK)
                }
            },
            update = { view ->
                view.player = player
            },
        )

        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.55f),
            ) {
                IconButton(onClick = {
                    runCatching { persistProgress() }
                    onBack()
                }) {
                    Icon(
                        imageVector = Icons.Default.ArrowBack,
                        contentDescription = "Retour",
                        tint = Color.White,
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = request.title,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!request.episodeName.isNullOrBlank()) {
                    Text(
                        text = request.episodeName,
                        color = Color.White.copy(alpha = 0.72f),
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        if (buffering && errorMessage == null) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color.Black.copy(alpha = 0.55f))
                    .padding(18.dp),
            ) {
                CircularProgressIndicator(color = Color(0xFFE50914), strokeWidth = 3.dp)
            }
        }

        errorMessage?.let { message ->
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xDD1A0909))
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "Lecture impossible",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                )
                Spacer(Modifier.size(8.dp))
                Text(
                    text = message,
                    color = Color(0xFFFFB4AB),
                    fontSize = 12.sp,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
