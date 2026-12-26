package com.doudouflix.mobile.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object LibraryStore {
    private const val KEY = "library_bookmarks_v1"

    private val _items = MutableStateFlow<List<BookmarkData>>(emptyList())
    val items: StateFlow<List<BookmarkData>> = _items.asStateFlow()

    fun init() {
        _items.value = MobilePrefs.getJson(KEY, emptyList<BookmarkData>())
    }

    private fun persist() {
        MobilePrefs.putJson(KEY, _items.value)
    }

    fun idFor(apiName: String, url: String): String = "$apiName|$url"

    fun isBookmarked(apiName: String, url: String): Boolean =
        _items.value.any { it.id == idFor(apiName, url) }

    fun bookmark(apiName: String, url: String): BookmarkData? =
        _items.value.firstOrNull { it.id == idFor(apiName, url) }

    fun toggle(bookmark: BookmarkData): Boolean {
        val existing = _items.value.firstOrNull { it.id == bookmark.id }
        return if (existing != null) {
            _items.value = _items.value.filterNot { it.id == bookmark.id }
            persist()
            false
        } else {
            _items.value = listOf(bookmark) + _items.value
            persist()
            true
        }
    }

    fun remove(id: String) {
        _items.value = _items.value.filterNot { it.id == id }
        persist()
    }
}
