package com.doudouflix.mobile.data

import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

object MobileHttp {
    val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    val downloadClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    fun getText(
        url: String,
        headers: Map<String, String> = emptyMap(),
        timeoutSeconds: Long = 20L,
    ): String? = runCatching {
        val builder = Request.Builder()
            .url(url)
            .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) DoudouFlix/1.0")
        headers.forEach { (key, value) -> builder.header(key, value) }
        val clientToUse = if (timeoutSeconds <= 25L) {
            client
        } else {
            client.newBuilder().readTimeout(timeoutSeconds, TimeUnit.SECONDS).build()
        }
        clientToUse.newCall(builder.build()).execute().use { response ->
            if (!response.isSuccessful) null else response.body?.string()
        }
    }.getOrNull()

    fun getBytes(
        url: String,
        headers: Map<String, String> = emptyMap(),
        onProgress: ((downloaded: Long, total: Long) -> Unit)? = null,
    ): ByteArray? = runCatching {
        val builder = Request.Builder()
            .url(url)
            .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) DoudouFlix/1.0")
        headers.forEach { (key, value) -> builder.header(key, value) }
        downloadClient.newCall(builder.build()).execute().use { response ->
            if (!response.isSuccessful) return@use null
            val body = response.body ?: return@use null
            val total = body.contentLength()
            val bytes = body.byteStream().use { it.readBytes() }
            onProgress?.invoke(bytes.size.toLong(), total)
            bytes
        }
    }.getOrNull()
}
