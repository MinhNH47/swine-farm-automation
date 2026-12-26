package com.nextrobotics.swinefarm.tests.dashboard

import com.nextrobotics.swinefarm.api.client.EventApiClient
import com.nextrobotics.swinefarm.api.spec.DashboardSpec
import com.nextrobotics.swinefarm.api.spec.NavEventSpec
import com.nextrobotics.swinefarm.api.spec.ResponseSpec
import com.nextrobotics.swinefarm.data.factory.TestDataFactory
import com.nextrobotics.swinefarm.data.model.EventPayload
import com.nextrobotics.swinefarm.pages.events.EventDetailPage
import com.nextrobotics.swinefarm.pages.events.EventsPage
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

@Tag("TCDASH")
class DashboardHighEventsTest : DashboardTestSupport() {
    @Test
    @Tag("TCDASH_038")
    @Tag("HappyCase")
    @DisplayName("TCDASH_038 Bảng Sự kiện High chỉ có event High, Status New trong 24 giờ; event mới lên đầu trong 5 giây, tối đa 50 dòng")
    fun TCDASH_038() {
        val title = fixture(1, "SF_DASH_HIGH_TITLE_EN", "Cần tiêu đề EN của Bảng Sự kiện High")
        mqtt(2, isolated = true)
        openDashboard()
        assertTrue(dashboard.waitUntil { dashboard.highBox(title) != null && dashboard.liveCount() != null }, "Bước 1: Bảng Sự kiện High phải hiện")
        assertLabels(1, title)

        val medium = event("high M", MEDIUM)
        val critical = event("high C")
        val old = event("high cu", HIGH, TestDataFactory.vnIso(now().minusHours(24).minusMinutes(5)))
        val first = event("high 1", HIGH)
        val outside = listOf(medium, critical, old)
        clearNetwork()
        val started = publishTimed(2, medium, critical, old, first)
        assertTrue(observedWithin(started) { top(title) == first.detectedObject }, "Bước 3: Event High mới phải lên đầu bảng trong 5 giây")
        fun outsideShown() = outside.any { it.detectedObject in names(title) }
        assertFalse(observedWithin(started) { outsideShown() } || outsideShown(), "Bước 3: Bảng có event Medium, Critical hoặc High cũ hơn 24 giờ")
        assertSeedRows(3, critical)
        assertLabels(3, title)
        assertNoReload(3)

        status(4, first, EventsPage.RESOLVED)
        assertTrue(old.detectedObject in events.findTimes(setOf(old.detectedObject)), "Bước 4: AI Events phải có event High cũ hơn 24 giờ")
        backToDashboard(5)
        assertTrue(dashboard.waitUntil(10_000) {
            dashboard.liveRow(critical.detectedObject) != null && dashboard.highBox(title) != null && first.detectedObject !in names(title)
        }, "Bước 5: Event đã Resolved còn trong bảng sau 10 giây")

        val base = now().minusSeconds(HIGH_COUNT.toLong())
        val batch = (1..HIGH_COUNT).map { number ->
            event("high max " + number.toString().padStart(2, '0'), HIGH, TestDataFactory.vnIso(base.plusSeconds(number.toLong())))
        }
        val newest = batch.asReversed().take(HIGH_CAP).map(EventPayload::detectedObject)
        assertTrue(observedWithin(publishTimed(6, *batch.toTypedArray())) { names(title) == newest },
            "Bước 7: Bảng phải có đúng 50 event mới nhất, event publish cuối ở trên cùng, không còn event 01")
        assertLabels(7, title)
        assertTrue(dashboard.scrollHighToBottom(title), "Bước 7: Cuộn trong bảng tới dòng cuối")
        assertFalse(dashboard.highHasPagination(title), "Bước 7: Bảng có nút sang trang")

        dashboard.clickHighRow(title, batch.last().detectedObject)
        val id = present(EventDetailPage().waitForDetail(), "Bước 8: Bấm dòng phải mở trang chi tiết event")
        val stored = EventApiClient(tokenOf()).use { it.list(50) }
        assertEquals(NavEventSpec.find(stored, batch.last().detectedObject)?.id, id, "Bước 8: Mở sai event")
        val api = response(9)
        devText(9, "SF_DASH_HIGH_FIELD", "danh sách event High")?.let { field ->
            val rows = present(DashboardSpec.rows(api, field), "Bước 9: API thiếu danh sách event High tại $field")
            assertEquals(HIGH_CAP, rows.size, "Bước 9: Số event High")
            assertTrue(rows.zip(newest).all { (row, name) -> ResponseSpec.hasValue(row, name) }, "Bước 9: Event mới nhất phải đứng trước")
        }
        finishWithBlockers()
    }

    /** Tên event của từng dòng, trên xuống dưới; dòng không do test tạo giữ chữ đầu dòng. */
    private fun names(title: String): List<String> =
        dashboard.highRows(title).map { row -> row.firstOrNull { it.startsWith(NAME_PREFIX) } ?: row.firstOrNull().orEmpty() }

    private fun top(title: String): String? = names(title).firstOrNull()

    private fun assertLabels(step: Int, title: String) =
        assertTrue(dashboard.highRows(title).all { HIGH in it && NEW in it }, "Bước $step: Mọi dòng của bảng phải có mức High và Status New")

    companion object {
        private const val HIGH_CAP = 50
        private const val HIGH_COUNT = HIGH_CAP + 1
        private const val NAME_PREFIX = "TCDASH "
    }
}
