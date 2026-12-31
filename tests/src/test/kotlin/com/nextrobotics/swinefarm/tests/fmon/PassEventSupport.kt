package com.nextrobotics.swinefarm.tests.fmon

import com.google.gson.JsonObject
import com.nextrobotics.swinefarm.api.client.EventApiClient
import com.nextrobotics.swinefarm.api.spec.EventResponseSpec
import com.nextrobotics.swinefarm.api.spec.MonitoringSpec.Entry
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.pages.common.NavBarPage
import com.nextrobotics.swinefarm.pages.events.EventDetailPage
import com.nextrobotics.swinefarm.pages.events.EventsPage
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import java.time.Duration
import kotlin.math.abs

/** Event sinh ra từ lượt của lần chạy này. Mọi so sánh dựa vào id chưa có trước khi người đi qua camera (PB-012). */
abstract class PassEventSupport : PassSupport() {

    /** Id của mọi event đang có, đọc trước lượt đầu tiên. */
    protected fun eventIds(step: Int): Set<String> = events(step).mapNotNull(EventResponseSpec::id).toSet()

    /** Event hệ thống không có camera là bình thường; không event nào có camera thì chưa đọc đúng trường. */
    private fun events(step: Int): List<JsonObject> {
        val events = EventResponseSpec.items(assertOk(EventApiClient(tokenOf()).use { it.list(EVENT_LIMIT) }, step, "API events"))
        if (events.isNotEmpty() && events.all { EventResponseSpec.camera(it) == null }) blocked(step, "API events không có trường camera")
        return events
    }

    /** Event mới của camera đang test, mọi dịch vụ AI. */
    private fun newEvents(old: Set<String>, step: Int): List<JsonObject> {
        val events = events(step)
        val added = events.filter { EventResponseSpec.id(it) !in old }
        if (events.size >= EVENT_LIMIT && added.size == events.size) blocked(step, "quá $EVENT_LIMIT event mới từ các camera, không đủ để đối chiếu")
        val own = added.filter { EventResponseSpec.camera(it) == code }
        if (own.any { EventResponseSpec.id(it) == null || EventResponseSpec.time(it) == null }) blocked(step, "event mới của $code thiếu id hoặc thời điểm")
        return own
    }

    /** Camera có thể chạy cả dịch vụ AI khác; khi dev đã xác nhận eventType của Face Monitoring thì chỉ tính các loại đó. */
    private fun isMonitoring(event: JsonObject): Boolean = eventTypes?.contains(EventResponseSpec.type(event)) != false

    private val eventTypes by lazy { EnvConfig.optional(EVENT_TYPES)?.split('|')?.map(String::trim) }

    /**
     * Từ [old] tới giờ camera có đúng các event Face Monitoring của [expected], mỗi lượt một event đúng mức.
     * Lượt không có trong [expected] mà sinh event cũng là lỗi. Trả id event theo thứ tự [expected].
     */
    protected fun assertEvents(old: Set<String>, expected: List<Pair<Entry, String>>, step: Int): List<String> {
        view.waitUntil(OPEN_LIMIT) { newEvents(old, step).count(::isMonitoring) >= expected.size }
        view.waitUntil(EXTRA_WINDOW) { newEvents(old, step).count(::isMonitoring) > expected.size }
        val added = newEvents(old, step)
        val shown = added.map { "${EventResponseSpec.severity(it)} (${EventResponseSpec.type(it)})" }
        val own = added.filter(::isMonitoring)
        val severities = expected.map { it.second }
        if (eventTypes == null && hasOtherService(severities, own.map { EventResponseSpec.type(it) to severityOf(it) })) {
            blocked(step, "cần $EVENT_TYPES để biết event nào của Face Monitoring, $code đang có $shown")
        }
        assertEquals(severities.sorted(), own.map(::severityOf).sorted(), "Bước $step: mức các event mới của $code, đang có $shown")
        return idsByPass(expected, own, step)
    }

    private fun severityOf(event: JsonObject) = EventResponseSpec.severity(event).orEmpty()

    /** Ghép event với lượt cùng mức theo thứ tự thời gian; TC không nêu giới hạn lệch giờ nên lệch nhiều chỉ ghi log. */
    private fun idsByPass(expected: List<Pair<Entry, String>>, events: List<JsonObject>, step: Int): List<String> {
        val waiting = events.sortedBy { EventResponseSpec.time(it) }.groupBy(::severityOf).mapValues { ArrayDeque(it.value) }
        val ids = expected.sortedBy { it.first.at }.associate { (entry, severity) ->
            val event = waiting.getValue(severity).removeFirst()
            val away = Duration.between(entry.at, EventResponseSpec.time(event)).toMillis()
            if (abs(away) > EVENT_GAP) log.info("Bước {}: event {} lệch {} ms so với lượt lúc {}", step, severity, away, CLOCK.format(entry.at))
            entry.id to EventResponseSpec.id(event).orEmpty()
        }
        return expected.map { ids.getValue(it.first.id) }
    }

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
        private const val EVENT_TYPES = "SF_TCFMON_EVENT_TYPES"

        /** Event và lượt do hai nơi ghi nên lệch vài giây là thường; lệch hơn mức này thì ghi log, tính bằng mili giây. */
        private const val EVENT_GAP = 2_000L
    }
}

/** [added] (loại, mức) có thừa so với [expected] và phần thừa là trọn một loại event, có thể của dịch vụ AI khác trên cùng camera. */
internal fun hasOtherService(expected: List<String>, added: List<Pair<String?, String>>): Boolean =
    added.map { it.first }.distinct().any { type -> added.any { it.first == type } && added.filter { it.first != type }.map { it.second }.sorted() == expected.sorted() }
