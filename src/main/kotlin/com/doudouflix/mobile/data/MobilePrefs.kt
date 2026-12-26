package com.doudouflix.mobile.data

import android.content.Context
import com.lagradost.cloudstream3.CloudStreamApp
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.serializer

object MobilePrefs {
    private const val PREFS_NAME = "doudouflix_mobile"

    val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        isLenient = true
        coerceInputValues = true
    }

    private val prefs: android.content.SharedPreferences
        get() = (CloudStreamApp.context ?: error("Application context unavailable"))
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getString(key: String, default: String = ""): String = prefs.getString(key, default) ?: default

    fun putString(key: String, value: String) {
        prefs.edit().putString(key, value).apply()
    }

    fun getBoolean(key: String, default: Boolean = false): Boolean = prefs.getBoolean(key, default)

    fun putBoolean(key: String, value: Boolean) {
        prefs.edit().putBoolean(key, value).apply()
    }

    fun <T> get(key: String, serializer: KSerializer<T>, default: T): T {
        val raw = prefs.getString(key, null) ?: return default
        return runCatching { json.decodeFromString(serializer, raw) }.getOrDefault(default)
    }

    fun <T> put(key: String, serializer: KSerializer<T>, value: T) {
        runCatching { prefs.edit().putString(key, json.encodeToString(serializer, value)).apply() }
    }
}

inline fun <reified T> MobilePrefs.getJson(key: String, default: T): T =
    get(key, serializer<T>(), default)

inline fun <reified T> MobilePrefs.putJson(key: String, value: T) =
    put(key, serializer<T>(), value)
