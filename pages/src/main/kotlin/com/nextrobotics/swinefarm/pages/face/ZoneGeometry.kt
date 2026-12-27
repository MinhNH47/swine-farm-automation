package com.nextrobotics.swinefarm.pages.face

import com.microsoft.playwright.Locator
import kotlin.math.hypot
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

/** Vùng nhiều cạnh đang vẽ: [corners] tính theo tỉ lệ 0–1 của khung vẽ [frame], để so được giữa hai lần mở hộp hoặc hai hộp có kích thước khác nhau. */
data class DrawnZone(val frame: Zone, val corners: List<Point>) {
    fun onScreen(corner: Point) = Point(frame.x + frame.w * corner.x, frame.y + frame.h * corner.y)

    fun withCorner(from: Point, to: Point) = copy(corners = corners.map { if (it == from) to else it })

    /** true khi hai vùng có cùng số đỉnh và mỗi đỉnh có một đỉnh cách nó không quá [pixels], tính trên khung của vùng này. */
    fun matches(other: DrawnZone, pixels: Double): Boolean {
        fun near(a: Point, b: Point) = hypot((a.x - b.x) * frame.w, (a.y - b.y) * frame.h) <= pixels
        return corners.size == other.corners.size && corners.all { a -> other.corners.any { near(a, it) } } &&
            other.corners.all { b -> corners.any { near(it, b) } }
    }
}

/** null khi khung vẽ chưa có kích thước hoặc vùng chưa đủ 3 đỉnh. */
internal fun Locator.drawnZone(): DrawnZone? {
    val values = (evaluate(DRAWN_ZONE) as? List<*>)?.map { (it as Number).toDouble() } ?: return null
    return DrawnZone(Zone.from(values.take(4)), values.drop(4).chunked(2) { Point(it[0], it[1]) })
}

private const val DRAWN_ZONE = """polygon => {
    const frame = polygon.ownerSVGElement.getBoundingClientRect(), matrix = polygon.getScreenCTM();
    if (!matrix || !frame.width || !frame.height || polygon.points.numberOfItems < 3) return null;
    return [frame.x, frame.y, frame.width, frame.height].concat([...polygon.points].flatMap(point => {
        const p = point.matrixTransform(matrix);
        return [(p.x - frame.x) / frame.width, (p.y - frame.y) / frame.height];
    }));
}"""
