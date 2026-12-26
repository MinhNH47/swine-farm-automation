package com.nextrobotics.swinefarm.api.spec

import com.nextrobotics.swinefarm.core.base.ApiResult

object CompatibilityProfileSpec {
    fun ids(response: ApiResult, field: String): List<String>? {
        if (!response.isSuccess) return null
        val root = response.json ?: return null
        val data = if (root.isJsonObject) root.asJsonObject.get("data") ?: root else root
        val list = when {
            data.isJsonArray -> data
            data.isJsonObject -> data.asJsonObject.entrySet().singleOrNull { it.value.isJsonArray }?.value
            else -> null
        } ?: return null
        return list.asJsonArray.map {
            if (!it.isJsonObject) return null
            it.asJsonObject.get(field)?.takeIf { id -> id.isJsonPrimitive }?.asString ?: return null
        }
    }
}
