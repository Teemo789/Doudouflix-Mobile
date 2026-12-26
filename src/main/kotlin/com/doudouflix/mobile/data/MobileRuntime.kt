package com.doudouflix.mobile.data

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

object MobileRuntime {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var initialized = false

    fun init(context: Context) {
        if (initialized) return
        initialized = true
        StremioManager.init()
        RepositoryManager.init()
        HistoryStore.init()
        LibraryStore.init()
        DownloadManager.init()
        scope.launch {
            runCatching { MobilePluginManager.loadInstalled(context) }
            runCatching { RepositoryManager.syncCatalog() }
            runCatching { StremioManager.refreshAddonManifests() }
        }
    }
}
