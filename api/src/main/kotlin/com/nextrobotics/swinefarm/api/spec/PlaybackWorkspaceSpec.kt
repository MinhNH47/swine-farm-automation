package com.nextrobotics.swinefarm.api.spec

import com.nextrobotics.swinefarm.core.base.ApiResult
import java.time.LocalDate

object PlaybackWorkspaceSpec {
    data class Selection(val cameraId: String?, val date: LocalDate?)

    fun selection(response: ApiResult): Selection? {
        if (response.status !in 200..299) return null
        val state = response.json?.takeIf { it.isJsonObject }?.asJsonObject?.objectAt("state") ?: return null
        val date = state.text("date")?.let { value -> runCatching { LocalDate.parse(value) }.getOrNull() ?: return null }
        return Selection(state.text("cameraId"), date)
    }
}
