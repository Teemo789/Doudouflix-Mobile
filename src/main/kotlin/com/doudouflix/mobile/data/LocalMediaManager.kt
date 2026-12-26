package com.doudouflix.mobile.data

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

data class LocalVideo(
    val id: Long,
    val uri: Uri,
    val title: String,
    val folder: String,
    val durationMs: Long,
    val sizeBytes: Long,
    val dateAdded: Long,
)

object LocalMediaManager {
    private val _videos = MutableStateFlow<List<LocalVideo>>(emptyList())
    val videos: StateFlow<List<LocalVideo>> = _videos.asStateFlow()

    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    fun requiredPermission(): String =
        if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_VIDEO else Manifest.permission.READ_EXTERNAL_STORAGE

    fun hasPermission(context: Context): Boolean =
        context.checkSelfPermission(requiredPermission()) == android.content.pm.PackageManager.PERMISSION_GRANTED

    suspend fun refresh(context: Context) = withContext(Dispatchers.IO) {
        if (!hasPermission(context)) {
            _error.value = "Autorisation médias requise"
            return@withContext
        }
        _loading.value = true
        _error.value = null
        try {
            val collection = MediaStore.Video.Media.EXTERNAL_CONTENT_URI
            val projection = buildList {
                add(MediaStore.Video.Media._ID)
                add(MediaStore.Video.Media.DISPLAY_NAME)
                add(MediaStore.Video.Media.DURATION)
                add(MediaStore.Video.Media.SIZE)
                add(MediaStore.Video.Media.DATE_ADDED)
                add(MediaStore.Video.Media.RELATIVE_PATH)
                if (Build.VERSION.SDK_INT < 29) add(MediaStore.Video.Media.DATA)
            }.toTypedArray()
            val sort = "${MediaStore.Video.Media.DATE_ADDED} DESC"
            val result = mutableListOf<LocalVideo>()
            context.contentResolver.query(collection, projection, null, null, sort)?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                val nameCol = cursor.getColumnIndex(MediaStore.Video.Media.DISPLAY_NAME)
                val durationCol = cursor.getColumnIndex(MediaStore.Video.Media.DURATION)
                val sizeCol = cursor.getColumnIndex(MediaStore.Video.Media.SIZE)
                val dateCol = cursor.getColumnIndex(MediaStore.Video.Media.DATE_ADDED)
                val relCol = cursor.getColumnIndex(MediaStore.Video.Media.RELATIVE_PATH)
                val dataCol = if (Build.VERSION.SDK_INT < 29) cursor.getColumnIndex(MediaStore.Video.Media.DATA) else -1
                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val name = cursor.getString(nameCol) ?: "Vidéo"
                    val duration = if (durationCol >= 0) cursor.getLong(durationCol) else 0L
                    val size = if (sizeCol >= 0) cursor.getLong(sizeCol) else 0L
                    val dateAdded = if (dateCol >= 0) cursor.getLong(dateCol) else 0L
                    val relativePath = if (relCol >= 0) cursor.getString(relCol) else null
                    val dataPath = if (dataCol >= 0) cursor.getString(dataCol) else null
                    val folder = relativePath?.trim('/')?.ifBlank { null }
                        ?: dataPath?.substringBeforeLast('/', "")?.substringAfterLast('/')
                        ?: "Stockage interne"
                    val uri = ContentUris.withAppendedId(collection, id)
                    result += LocalVideo(
                        id = id,
                        uri = uri,
                        title = name,
                        folder = folder,
                        durationMs = duration,
                        sizeBytes = size,
                        dateAdded = dateAdded,
                    )
                }
            }
            _videos.value = result
        } catch (t: Throwable) {
            _error.value = "Scan local impossible : ${t.message ?: "erreur"}"
        } finally {
            _loading.value = false
        }
    }
}
