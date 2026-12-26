package com.doudouflix.mobile.data

import android.content.Context
import com.lagradost.cloudstream3.CloudStreamApp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.net.URI
import java.util.UUID

object DownloadManager {
    private const val KEY = "downloads_v1"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val jobs = mutableMapOf<String, Job>()

    private val _items = MutableStateFlow<List<DownloadData>>(emptyList())
    val items: StateFlow<List<DownloadData>> = _items.asStateFlow()

    fun init() {
        _items.value = MobilePrefs.getJson(KEY, emptyList<DownloadData>()).map { item ->
            if (item.status == "DOWNLOADING" || item.status == "QUEUED") {
                if (File(item.filePath).isFile && File(item.filePath).length() > 0L) {
                    item.copy(status = "COMPLETED", downloadedBytes = File(item.filePath).length())
                } else {
                    item.copy(status = "FAILED")
                }
            } else {
                item
            }
        }
        persist()
    }

    private fun persist() {
        MobilePrefs.putJson(KEY, _items.value)
    }

    fun enqueue(
        title: String,
        showName: String,
        apiName: String,
        posterUrl: String?,
        backdropUrl: String?,
        url: String,
        headers: Map<String, String> = emptyMap(),
        season: Int? = null,
        episode: Int? = null,
    ): DownloadData? {
        if (url.isBlank()) return null
        val existing = _items.value.firstOrNull {
            it.url == url && it.showName == showName && it.season == season && it.episode == episode
        }
        if (existing != null) return existing
        val context = CloudStreamApp.context ?: return null
        val extension = if (url.contains(".m3u8", ignoreCase = true)) ".ts" else ".mp4"
        val safeBase = sanitize(showName + "_" + (if (season != null && episode != null) "S${season}E$episode" else title))
        val dir = File(context.filesDir, "downloads").apply { mkdirs() }
        val file = File(dir, safeBase + extension)
        val item = DownloadData(
            id = UUID.randomUUID().toString(),
            title = title,
            showName = showName,
            apiName = apiName,
            posterUrl = posterUrl,
            backdropUrl = backdropUrl,
            filePath = file.absolutePath,
            url = url,
            status = "QUEUED",
            headers = headers,
            season = season,
            episode = episode,
        )
        _items.value = listOf(item) + _items.value
        persist()
        jobs[item.id] = scope.launch { runDownload(item, file) }
        return item
    }

    fun cancel(id: String) {
        jobs.remove(id)?.cancel()
        update(id) { it.copy(status = "CANCELLED") }
    }

    fun delete(id: String, deleteFile: Boolean = true) {
        jobs.remove(id)?.cancel()
        val item = _items.value.firstOrNull { it.id == id } ?: return
        if (deleteFile) runCatching { File(item.filePath).delete() }
        _items.value = _items.value.filterNot { it.id == id }
        persist()
    }

    private fun update(id: String, transform: (DownloadData) -> DownloadData) {
        _items.value = _items.value.map { if (it.id == id) transform(it) else it }
        persist()
    }

    private suspend fun runDownload(item: DownloadData, target: File) {
        update(item.id) { it.copy(status = "DOWNLOADING") }
        try {
            val isHls = item.url.contains(".m3u8", ignoreCase = true)
            if (isHls) {
                downloadHls(item, target)
            } else {
                downloadDirect(item, target)
            }
            if (!target.isFile || target.length() == 0L) error("Fichier vide")
            update(item.id) {
                it.copy(
                    status = "COMPLETED",
                    downloadedBytes = target.length(),
                    totalBytes = target.length(),
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (t: Throwable) {
            runCatching { target.delete() }
            update(item.id) { it.copy(status = "FAILED") }
        } finally {
            jobs.remove(item.id)
        }
    }

    private fun buildRequest(url: String, headers: Map<String, String>): Request {
        val builder = Request.Builder()
            .url(url)
            .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) DoudouFlix/1.0")
        headers.forEach { (key, value) -> builder.header(key, value) }
        return builder.build()
    }

    private fun downloadDirect(item: DownloadData, target: File) {
        MobileHttp.downloadClient.newCall(buildRequest(item.url, item.headers)).execute().use { response ->
            if (!response.isSuccessful) error("HTTP ${response.code}")
            val body = response.body ?: error("Réponse vide")
            val total = body.contentLength()
            val tmp = File(target.parentFile, target.name + ".part")
            body.byteStream().use { input ->
                FileOutputStream(tmp).use { output ->
                    val buffer = ByteArray(64 * 1024)
                    var downloaded = 0L
                    var lastUpdate = 0L
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        val now = System.currentTimeMillis()
                        if (now - lastUpdate > 250L) {
                            lastUpdate = now
                            update(item.id) {
                                it.copy(downloadedBytes = downloaded, totalBytes = if (total > 0) total else it.totalBytes)
                            }
                        }
                    }
                }
            }
            if (target.exists()) target.delete()
            if (!tmp.renameTo(target)) {
                tmp.copyTo(target, overwrite = true)
                tmp.delete()
            }
        }
    }

    private fun downloadHls(item: DownloadData, target: File) {
        val playlistText = MobileHttp.getText(item.url, item.headers, timeoutSeconds = 25L)
            ?: error("Playlist inaccessible")
        val lines = playlistText.lines().map { it.trim() }
        val variant = lines.firstOrNull { it.isNotBlank() && !it.startsWith("#") }
        val mediaUrl: String
        val mediaText: String
        if (lines.any { it.startsWith("#EXT-X-STREAM-INF") } && variant != null) {
            mediaUrl = URI(item.url).resolve(variant).toString()
            mediaText = MobileHttp.getText(mediaUrl, item.headers, timeoutSeconds = 25L)
                ?: error("Playlist variante inaccessible")
        } else {
            mediaUrl = item.url
            mediaText = playlistText
        }
        val mediaLines = mediaText.lines().map { it.trim() }
        val segments = mediaLines.filter { it.isNotBlank() && !it.startsWith("#") }
        if (segments.isEmpty()) error("Aucun segment HLS")
        val tmp = File(target.parentFile, target.name + ".part")
        var downloaded = 0L
        FileOutputStream(tmp).use { output ->
            segments.forEachIndexed { index, segment ->
                val segmentUrl = URI(mediaUrl).resolve(segment).toString()
                val bytes = MobileHttp.getBytes(segmentUrl, item.headers) ?: error("Segment ${index + 1} inaccessible")
                output.write(bytes)
                downloaded += bytes.size
                update(item.id) { it.copy(downloadedBytes = downloaded) }
            }
        }
        if (target.exists()) target.delete()
        if (!tmp.renameTo(target)) {
            tmp.copyTo(target, overwrite = true)
            tmp.delete()
        }
    }

    private fun sanitize(value: String): String =
        value.replace(Regex("""[\\/:*?"<>|]"""), "_")
            .replace(Regex("""\s+"""), " ")
            .trim()
            .take(90)
            .ifBlank { "video" }
}
