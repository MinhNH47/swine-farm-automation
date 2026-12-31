package com.nextrobotics.swinefarm.tests.fmon

import com.nextrobotics.swinefarm.api.client.MonitoringClient
import com.nextrobotics.swinefarm.api.spec.MonitoringSpec.SavedZone
import com.nextrobotics.swinefarm.pages.face.Point
import com.nextrobotics.swinefarm.pages.fmon.ActiveZonePage
import com.nextrobotics.swinefarm.pages.fmon.MonitoringPage
import com.nextrobotics.swinefarm.tests.support.SentCommand
import com.nextrobotics.swinefarm.tests.support.near
import com.nextrobotics.swinefarm.tests.support.restoreState
import com.nextrobotics.swinefarm.tests.support.settled
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.assertNotNull
import kotlin.math.abs

/**
 * Thao tác của người dùng với pipeline và vùng hoạt động của camera [code] trên một tab; `place` là chỗ ghi trong thông báo lỗi.
 * Không gọi API nên bài offline chạy được trên trang tự viết.
 */
internal class MonitoringControls(private val view: MonitoringPage, private val zone: ActiveZonePage, private val code: String) {

    fun stop(place: String, limitMs: Long) {
        view.press(MonitoringPage.STOP)
        assertTrue(view.waitUntil(limitMs) { !view.isWatching() && view.buttonState(MonitoringPage.START)?.enabled == true },
            "$place: khung xanh không còn, Start Pipeline bấm được")
    }

    /** Mở hộp Active zone, chờ ảnh và vùng đang lưu cùng tới: vùng về sau sẽ ghi đè các đỉnh vừa vẽ. */
    fun openZone(place: String) {
        val answered = zone.openedBy(MonitoringClient.zonePath(code), DIALOG_LIMIT) { view.draw() }
        assertTrue(zone.waitUntil(DIALOG_LIMIT) { zone.photo.loaded() && zone.title(code) }, "$place: hộp Active zone mở đúng camera, có ảnh")
        assertTrue(answered, "$place: hộp nhận được phản hồi của request đọc vùng")
        assertNotNull(corners(), "$place: ảnh và vùng trong hộp đứng yên")
    }

    /** Các đỉnh trong hộp theo tỉ lệ 0–1 của ảnh; null khi ảnh chưa tải hoặc vùng còn đổi. */
    fun corners(): List<Point>? = zone.settled(STILL, DIALOG_LIMIT, zone.photo::loaded, zone::corners)

    /** Vẽ [corners] thay cho vùng trong hộp, chưa lưu. null khi hộp có đúng các đỉnh đó, ngược lại là lý do. */
    fun draw(corners: List<Point>): String? {
        if (zone.count() > 0) zone.click(ActiveZonePage.CLEAR)
        if (!zone.waitUntil(CORNER_LIMIT) { zone.count() == 0 }) return "Clear zone không xóa hết đỉnh"
        corners.forEachIndexed { index, corner ->
            zone.add(zone.point(corner.x, corner.y) ?: return "không đo được phần ảnh trong hộp")
            if (!zone.waitUntil(CORNER_LIMIT) { zone.count() == index + 1 }) return "không thêm được đỉnh ${index + 1}/${corners.size}"
        }
        val drawn = corners() ?: return "vùng vừa vẽ còn đổi"
        return if (sameCorners(corners, drawn)) null else "đỉnh không nằm ở chỗ vừa bấm"
    }

    fun save(place: String) {
        assertTrue(zone.waitUntil { zone.state(ActiveZonePage.SAVE)?.enabled == true }, "$place: Save zone bấm được")
        zone.click(ActiveZonePage.SAVE)
        assertTrue(zone.waitUntil(SAVE_LIMIT) { !zone.photo.visibleDialog() }, "$place: lưu xong, hộp đóng")
    }

    private companion object {
        const val DIALOG_LIMIT = 10_000L
        const val CORNER_LIMIT = 2_000L
        const val STILL = 500L
    }
}

/** Thời gian lưu vùng tối đa. */
internal const val SAVE_LIMIT = 10_000L

/** Cùng thứ tự đỉnh, mỗi tọa độ lệch không quá 1% ảnh, đủ cho sai số bấm chuột và làm tròn. */
internal fun sameCorners(expected: List<Point>, actual: List<Point>): Boolean =
    expected.size == actual.size && expected.zip(actual).all { (a, b) -> near(a.x, b.x, CORNER_GAP) && near(a.y, b.y, CORNER_GAP) }

private const val CORNER_GAP = 0.01

/** Các đỉnh theo tỉ lệ 0–1; null khi API ghi theo pixel, vì chưa biết cỡ khung hình. */
internal fun SavedZone.points(): List<Point>? {
    val largest = corners.flatten().maxOfOrNull(::abs) ?: return emptyList()
    val scale = if (largest <= 1) 1.0 else if (largest <= 100) 100.0 else return null
    return corners.map { (x, y) -> Point(x / scale, y / scale) }
}

/**
 * Đưa vùng của camera về [original] rồi đọc lại API để so; null khi đã về, ngược lại là lý do. [last] nhận ra vùng của lần lưu cuối,
 * [read] trả null khi chưa đọc được, [redraw] vẽ và lưu lại vùng ban đầu trên trang.
 */
internal fun restoreZone(
    original: SavedZone, last: (SavedZone) -> Boolean, read: () -> SavedZone?, poll: (Long, () -> Boolean) -> Boolean, redraw: () -> Unit,
): String? {
    fun stateOf(zone: SavedZone) = if (original.matches(zone)) "vùng ban đầu" else if (last(zone)) "vùng vừa lưu" else "vùng khác"
    val wanted = SentCommand(stateOf(original), SAVE_LIMIT)
    return restoreState(wanted, if (last(original)) wanted else SentCommand("vùng vừa lưu", SAVE_LIMIT), { read()?.let(::stateOf) }, poll, redraw)
}
