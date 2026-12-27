package com.nextrobotics.swinefarm.tests.fmon

import com.google.gson.JsonObject
import com.nextrobotics.swinefarm.api.client.EventApiClient
import com.nextrobotics.swinefarm.api.spec.EventResponseSpec
import com.nextrobotics.swinefarm.api.spec.MonitoringSpec.Entry
import com.nextrobotics.swinefarm.pages.common.NavBarPage
import com.nextrobotics.swinefarm.pages.events.EventDetailPage
import com.nextrobotics.swinefarm.pages.events.EventsPage
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.assertNotNull
import java.time.Duration

/** Event sinh ra từ lượt của lần chạy này. Mọi so sánh dựa vào id chưa có trước khi người đi qua camera (PB-012). */
abstract class PassEventSupport : PassSupport() {

    /** Id của mọi event đang có, đọc trước lượt đầu tiên. */
    protected fun eventIds(step: Int): Set<String> = events(step).mapNotNull(EventResponseSpec::id).toSet()

    private fun events(step: Int): List<JsonObject> {
        val events = EventResponseSpec.items(assertOk(EventApiClient(tokenOf()).use { it.list(EVENT_LIMIT) }, step, "API events"))
        if (events.any { EventResponseSpec.id(it) == null || EventResponseSpec.camera(it) == null || EventResponseSpec.time(it) == null }) {
            blocked(step, "API events thiếu id, camera hoặc thời điểm")
        }
        return events
    }

    private fun newEvents(old: Set<String>, step: Int): List<JsonObject> {
        val events = events(step)
        val added = events.filter { EventResponseSpec.id(it) !in old }
        if (events.size >= EVENT_LIMIT && added.size == events.size) blocked(step, "quá $EVENT_LIMIT event mới từ các camera, không đủ để đối chiếu")
        return added.filter { EventResponseSpec.camera(it) == code }
    }

    /**
     * Từ [old] tới giờ camera có đúng các event của [expected], mỗi lượt một event đúng mức, cùng thời điểm với lượt.
     * Lượt không có trong [expected] mà sinh event cũng là lỗi. Trả id event theo thứ tự [expected].
     */
    protected fun assertEvents(old: Set<String>, expected: List<Pair<Entry, String>>, step: Int): List<String> {
        view.waitUntil(OPEN_LIMIT) { newEvents(old, step).size >= expected.size }
        view.waitUntil(EXTRA_WINDOW) { newEvents(old, step).size > expected.size }
        val added = newEvents(old, step)
        val shown = added.map { "${EventResponseSpec.severity(it)} (${EventResponseSpec.type(it)})" }
        assertEquals(expected.map { it.second }.sorted(), added.map { EventResponseSpec.severity(it).orEmpty() }.sorted(), "Bước $step: mức các event mới của $code, đang có $shown")
        return expected.map { (entry, severity) ->
            val event = added.singleOrNull { EventResponseSpec.severity(it) == severity && isSameMoment(it, entry) }
            assertNotNull(event, "Bước $step: đúng một event $severity cùng thời điểm với lượt lúc ${CLOCK.format(entry.at)}")
            requireNotNull(EventResponseSpec.id(event))
        }
    }

    private fun isSameMoment(event: JsonObject, entry: Entry): Boolean =
        EventResponseSpec.time(event)?.let { Duration.between(it, entry.at).abs() <= EVENT_GAP } == true

    /** Từ Face Monitoring sang AI Events bằng sidebar. */
    protected fun openEvents(step: Int): EventsPage {
        navBar.clickMenu(NavBarPage.EVENTS_MENU_EN)
        return EventsPage().also { assertTrue(it.waitForRows(), "Bước $step: danh sách AI Events hiện") }
    }

    /** Bảng AI Events ghi đúng mức, trạng thái của event [id]; [status] null khi TC không nêu. */
    protected fun assertListed(events: EventsPage, id: String, severity: String, step: Int, status: String? = null) {
        assertTrue(events.waitUntil(OPEN_LIMIT) { events.hasEventId(id) }, "Bước $step: bảng có event $severity của lượt")
        assertEquals(severity, cell(events, id, "SEVERITY"), "Bước $step: mức event trên bảng")
        if (status != null) assertEquals(status, cell(events, id, "STATUS"), "Bước $step: trạng thái event trên bảng")
    }

    private fun cell(events: EventsPage, id: String, column: String): String? {
        val index = events.columns().indexOfFirst { it.equals(column, ignoreCase = true) }
        return events.rows().singleOrNull { it.id == id }?.values?.getOrNull(index)
    }

    /** Mở chi tiết event [id], xem được ảnh bằng chứng rồi về lại danh sách. */
    protected fun assertEventPhoto(events: EventsPage, id: String, step: Int) {
        val detail = events.onSameTab(::EventDetailPage)
        assertTrue(events.viewById(id), "Bước $step: bấm được icon mắt của event")
        assertEquals(id, detail.waitForDetail(OPEN_LIMIT), "Bước $step: mở đúng chi tiết event")
        assertTrue(detail.waitForEvidenceImage(), "Bước $step: event có ảnh bằng chứng")
        detail.back()
        assertTrue(events.waitForRows(), "Bước $step: về lại danh sách AI Events")
    }

    protected companion object {
        const val CRITICAL = "Critical"
        const val MEDIUM = "Medium"
        private const val EVENT_LIMIT = 50
        private const val EXTRA_WINDOW = 5_000L

        /** Event và lượt do hai nơi ghi nên thời điểm có thể lệch. */
        private val EVENT_GAP: Duration = Duration.ofSeconds(2)
    }
}
