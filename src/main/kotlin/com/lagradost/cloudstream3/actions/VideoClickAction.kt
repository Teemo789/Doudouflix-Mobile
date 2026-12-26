package com.lagradost.cloudstream3.actions

import android.content.Context
import com.lagradost.cloudstream3.SubtitleFile
import com.lagradost.cloudstream3.utils.Coroutines.atomicListOf
import com.lagradost.cloudstream3.utils.ExtractorLink
import com.lagradost.cloudstream3.utils.ExtractorLinkType
import com.lagradost.cloudstream3.utils.UiText

object VideoClickActionHolder {
    val allVideoClickActions = atomicListOf<VideoClickAction>()
}

abstract class VideoClickAction {
    abstract val name: UiText

    open val oneSource: Boolean = false
    open val isPlayer: Boolean = false
    open val sourceTypes: Set<ExtractorLinkType> = ExtractorLinkType.entries.toSet()

    var sourcePlugin: String? = null

    abstract fun shouldShow(context: Context?, video: Any?): Boolean

    open suspend fun run(
        context: Context,
        video: Any?,
        source: ExtractorLink,
        subtitle: SubtitleFile?,
        position: Int,
    ) {
    }
}
