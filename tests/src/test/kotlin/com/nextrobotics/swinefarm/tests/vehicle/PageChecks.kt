package com.nextrobotics.swinefarm.tests.vehicle

import com.nextrobotics.swinefarm.pages.events.EventsPage
import com.nextrobotics.swinefarm.pages.vehicle.VehicleAccessPage.Box
import com.nextrobotics.swinefarm.pages.vehicle.VehicleGatePage
import org.junit.jupiter.api.assertNotNull
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/** Đủ dài để thấy nút bật chỉ mờ tạm trong lúc trang tải trạng thái camera. */
private const val DIM_WATCH = 3_000L

/**
 * Bấm nút bật pipeline khi camera mất kết nối: nút bấm được thì sau khi bấm web phải báo lý do, [assertReason] kiểm câu báo.
 * Nút được đọc trước khi bấm, vì web tự làm mờ nút trong lúc gửi request và nút mờ kiểu đó không phải là web chặn. [press] bọc lần bấm.
 */
internal fun assertStartStopped(gate: VehicleGatePage, step: Int, press: (() -> Unit) -> Unit, assertReason: () -> Unit) {
    assertNotNull(gate.startZone(), "Bước $step: có nút bật pipeline")
    val usable = gate.waitUntil(DIM_WATCH) { gate.startZone()?.enabled == true }
    press { gate.pressStartZone() }
    if (usable) assertReason()
}

/**
 * Nhãn của event [id] ở bảng AI Events. Tìm theo mã vì hai event có thể cùng tên, và câu lỗi không nêu tên vì tên có biển số.
 */
internal fun eventLabels(events: EventsPage, id: String, step: Int): EventsPage.Labels {
    var found: EventsPage.Labels? = null
    events.waitUntil { events.labelsById(id).also { found = it } != null }
    val labels = found
    assertNotNull(labels, "Bước $step: bảng AI Events có đúng 1 dòng của event vừa sinh")
    return labels
}

/** Box chưa về 0 khi sang ngày mới. [passes] là số lượt của ngày mới, mỗi lượt làm một box tăng nhiều nhất 1. */
internal fun boxesNotReset(shown: Map<Box, Int?>, passes: Int): Map<Box, Int?> = shown.filterValues { it == null || it > passes }

private val DAY = DateTimeFormatter.ofPattern("dd/MM/uuuu")

/** Ngày [first] sau ngày [second], cùng dạng dd/mm/yyyy; false khi [first] không phải ngày. */
internal fun isLater(first: String, second: String): Boolean =
    runCatching { LocalDate.parse(first, DAY) }.getOrNull()?.let { it > LocalDate.parse(second, DAY) } == true
