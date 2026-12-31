package com.nextrobotics.swinefarm.tests.fpz

import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.pages.face.Zone
import com.nextrobotics.swinefarm.tests.support.FaceZones
import com.nextrobotics.swinefarm.tests.support.SentCommand
import com.nextrobotics.swinefarm.tests.support.near
import com.nextrobotics.swinefarm.tests.support.restoreState

/** Sai số của số liệu ghi một chữ số thập phân. */
internal const val LABEL_TOLERANCE = 0.051

internal fun sameZone(expected: Zone, actual: Zone, tolerance: Double = LABEL_TOLERANCE): Boolean =
    expected.values.zip(actual.values).all { (e, a) -> near(a, e, tolerance) }

/**
 * Kéo vùng đang hiện [shown] về [original]: thu gọn, dời, rồi kéo góc ra, để không lần kéo nào vượt mép ảnh.
 * [resize], [move] nhận vùng đang có và vùng đích, trả vùng hiện sau khi kéo. Mỗi lần kéo tính lại từ vùng đó nên sai số làm tròn px không cộng dồn.
 */
internal fun dragBack(original: Zone, shown: Zone, resize: (Zone, Zone) -> Zone, move: (Zone, Zone) -> Zone): Zone {
    fun same(a: Double, b: Double) = near(a, b, LABEL_TOLERANCE)
    val width = minOf(shown.w, original.w)
    val height = minOf(shown.h, original.h)
    val small = if (same(shown.w, width) && same(shown.h, height)) shown else resize(shown, shown.copy(w = width, h = height))
    val placed = if (same(small.x, original.x) && same(small.y, original.y)) small else move(small, Zone(original.x, original.y, width, height))
    return if (same(placed.w, original.w) && same(placed.h, original.h)) placed else resize(placed, original)
}

/**
 * Trả vùng gốc cho [camera] sau khi ca đã gửi vùng khác lên web. Chỉ coi là đã trả khi API đọc lại đúng vùng [original].
 * [read] trả response GET face-roi, null khi chưa đọc được. [poll] gọi điều kiện tới khi đúng hoặc hết số mili giây.
 */
internal class ZoneReturn(
    private val camera: String, private val original: Zone, private val limitMs: Long,
    private val read: () -> ApiResult?, private val poll: (Long, () -> Boolean) -> Boolean,
) {
    /** Vùng gốc sau khi kéo trả bằng chuột: lệch [original] không quá 1 px của ảnh. */
    private var dragged: Zone? = null

    /** Vùng đã gửi lưu mà chưa biết kết quả. */
    private var unsettled: Zone? = null

    /** Gọi ngay trước lệnh lưu [zone]: từ lúc này vùng trên web có thể đổi, kể cả khi lệnh báo lỗi. */
    fun sending(zone: Zone) {
        unsettled = zone
    }

    /** Gọi ngay trước lệnh lưu [zone] là vùng gốc đã kéo lại trên trang. */
    fun returning(zone: Zone) {
        dragged = zone
        sending(zone)
    }

    /** Lệnh lưu cuối đã có kết quả: API đã trả vùng mới, hoặc server đã từ chối. */
    fun settled() {
        unsettled = null
    }

    /** Vùng còn khác vùng gốc thì gọi [send] rồi chờ API xác nhận; không trả được thì báo lỗi nêu camera và vùng cần đặt lại. */
    fun putBack(send: () -> Unit) {
        val last = unsettled?.let { SentCommand(stateOf(it), limitMs) }
        val outcome = runCatching { restoreState(SentCommand(ORIGINAL, limitMs), last, ::state, poll, send) }
        val problem = outcome.getOrElse { it.message ?: it.javaClass.simpleName } ?: return
        throw AssertionError("Trả lại: camera $camera chưa về vùng gốc, cần dev đặt lại $original. $problem", outcome.exceptionOrNull())
    }

    /** API trả lời mà không có vùng hợp lệ thì vùng đã mất, khác với chưa đọc được. */
    private fun state(): String? = read()?.let { response ->
        runCatching { FaceZones.savedIn(response, 0) }.getOrNull()?.let(::stateOf) ?: "không có vùng hợp lệ"
    }

    private fun stateOf(zone: Zone): String = when {
        listOfNotNull(original, dragged).any { sameZone(it, zone) } -> ORIGINAL
        unsettled?.let { sameZone(it, zone) } == true -> "vùng ca vừa lưu"
        else -> "vùng khác"
    }

    private companion object {
        const val ORIGINAL = "vùng gốc"
    }
}
