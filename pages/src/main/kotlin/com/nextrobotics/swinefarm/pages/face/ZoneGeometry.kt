package com.nextrobotics.swinefarm.pages.face

import kotlin.math.max
import kotlin.math.min

/** CSS px cho ảnh và phần tử, % cho miền được lưu. */
data class Zone(val x: Double, val y: Double, val w: Double, val h: Double) {
    val values get() = listOf(x, y, w, h)
    /** Vùng theo % phủ cả khung hình: camera chưa vẽ vùng riêng. */
    val isFullFrame get() = x <= 0.5 && y <= 0.5 && w >= 99.0 && h >= 99.0
    val center get() = Point(x + w / 2, y + h / 2)
    val corner get() = Point(x + w, y + h)
    val grips get() = listOf(x, center.x, x + w).flatMap { u ->
        listOf(y, center.y, y + h).map { v -> Point(u, v) }
    } - center

    fun relativeTo(image: Zone) = Zone(
        (x - image.x) * 100 / image.w, (y - image.y) * 100 / image.h, w * 100 / image.w, h * 100 / image.h,
    )

    fun fitted(width: Double, height: Double, cover: Boolean = false): Zone {
        val scale = if (cover) max(w / width, h / height) else min(w / width, h / height)
        return Zone(center.x - width * scale / 2, center.y - height * scale / 2, width * scale, height * scale)
    }

    companion object {
        private val LABEL = Regex("""Position (\d+\.\d)%, (\d+\.\d)% · Size (\d+\.\d)% × (\d+\.\d)%""")
        fun parse(label: String): Zone? = LABEL.matchEntire(label)?.groupValues?.drop(1)?.map(String::toDouble)?.let(::from)
        fun from(v: List<Double>) = Zone(v[0], v[1], v[2], v[3])
    }
}

data class Point(val x: Double, val y: Double)
