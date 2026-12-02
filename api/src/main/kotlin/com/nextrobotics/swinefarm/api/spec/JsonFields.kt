package com.nextrobotics.swinefarm.api.spec

import com.google.gson.JsonObject

/** Giá trị chuỗi (đã bỏ khoảng trắng hai đầu) của [key]; null khi thiếu, rỗng hoặc không phải chuỗi. */
internal fun JsonObject.text(key: String): String? =
    get(key)?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }?.asString?.trim()?.takeIf { it.isNotEmpty() }

/** Object con tại [key]; null khi thiếu hoặc không phải object. */
internal fun JsonObject.objectAt(key: String): JsonObject? = get(key)?.takeIf { it.isJsonObject }?.asJsonObject
