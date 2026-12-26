package com.doudouflix.mobile.ui

import com.doudouflix.mobile.data.StremioMeta
import com.doudouflix.mobile.ui.model.PlayRequest

enum class MobileTab {
    HOME,
    SEARCH,
    DOWNLOADS,
    LIBRARY,
    SETTINGS,
}

sealed interface MobileRoute {
    data class Tab(val tab: MobileTab) : MobileRoute
    data class ProviderDetails(val providerName: String, val url: String) : MobileRoute
    data class StremioDetails(val meta: StremioMeta) : MobileRoute
    data class Player(val request: PlayRequest) : MobileRoute
    data object Extensions : MobileRoute
}

data class SearchSeed(val query: String, val nonce: Long = System.nanoTime())
