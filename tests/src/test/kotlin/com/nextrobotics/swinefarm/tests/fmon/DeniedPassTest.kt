package com.nextrobotics.swinefarm.tests.fmon

import com.nextrobotics.swinefarm.api.spec.MonitoringSpec.Entry
import com.nextrobotics.swinefarm.pages.events.EventsPage
import com.nextrobotics.swinefarm.pages.fmon.MonitoringLogPage
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import java.time.Duration

/** Người không được phép qua camera giám sát: hồ sơ hết hạn, đã khóa, và người lạ đứng lâu trong vùng. */
class DeniedPassTest : PassEventSupport() {

    @Test
    @Tag("TCFMON_024") @Tag("NegativeCase")
    @DisplayName("TCFMON_024 Người có hồ sơ hết hạn hoặc đã khóa qua vùng hoạt động ra Denied, event Critical kèm ảnh, không tính vào box Registered")
    fun TCFMON_024() {
        requirePeople()
        open()
        select(active = true)
        val before = numbers(1)
        val old = eventIds(1)
        val expired = observePass(2, "person-h", "Người H có hồ sơ hết hạn (nhãn Expired) đi vào vùng hoạt động, đứng 3 giây rồi đi ra", listOf(NOT_REGISTERED)).entries.single()
        val locked = observePass(3, "person-k", "Người K có hồ sơ còn hạn nhưng đã khóa (nhãn Disabled) đi vào vùng, đứng 3 giây rồi đi ra", listOf(NOT_REGISTERED)).entries.single()
        val passes = listOf(locked, expired)
        assertIncreases(before, listOf(2, 0, 2), 4)
        independently(
            {
                assertFirstDenied(passes, 5)
                devTexts("SF_TCFMON_DENIED_REASONS", 5, "lý do của hồ sơ đã khóa|hồ sơ hết hạn")?.let { reasons ->
                    assertEquals(reasons, passes.map { rowOf(it, 5).text(MonitoringLogPage.REASON) }, "Bước 5: lý do của lượt hồ sơ đã khóa, hồ sơ hết hạn")
                }
            },
            {
                val ids = assertEvents(old, passes.map { it to CRITICAL }, 6)
                val events = openEvents(6)
                ids.forEach { assertListed(events, it, CRITICAL, 6, NEW) }
                ids.forEach { assertEventPhoto(events, it, 6) }
            },
            { assertDenied(passes, 7) },
            ::finishWithBlockers,
        )
    }

    @Test
    @Tag("TCFMON_025") @Tag("EdgeCase")
    @DisplayName("TCFMON_025 Người lạ đứng liên tục 30 giây trong vùng chỉ có 1 lượt và 1 event Critical; ra khỏi vùng rồi vào lại thì thêm 1 lượt và 1 event")
    fun TCFMON_025() {
        requirePeople()
        val stranger = listOf(nobody(Kind.STRANGER))
        open()
        select(active = true)
        val strangers = numbers(1)[STRANGERS]
        val old = eventIds(1)
        val stay = observePass(
            2, "stranger-30s", "Người B chưa đăng ký đi vào vùng hoạt động, đứng liên tục 30 giây, luôn thấy rõ mặt, rồi ra hẳn khỏi khung hình", stranger, stay = STAY,
        )
        openNewTab()
        val events = EventsPage().open()
        val first = stay.entries.single() to CRITICAL
        assertTrue(events.waitForRows(), "Bước 3: danh sách AI Events hiện ở tab khác")
        assertEvents(old, listOf(first), 3).forEach { assertListed(events, it, CRITICAL, 3, NEW) }

        switchToTab(0)
        val back = observePass(4, "stranger-returns", "Người B ở ngoài khung hình ít nhất 10 giây, vào lại vùng, đứng 5 giây rồi ra", stranger, earliest = stay.entered + STAY + AWAY)
        val passes = back.entries + stay.entries

        switchToTab(1)
        events.reload()
        assertTrue(events.waitForRows(), "Bước 5: danh sách AI Events hiện lại")
        assertEvents(old, passes.map { it to CRITICAL }, 5).forEach { assertListed(events, it, CRITICAL, 5) }

        switchToTab(0)
        view.waitUntil(LIVE_LIMIT) { numbers(6)[STRANGERS] == strangers + 2 }
        assertEquals(strangers + 2, numbers(6)[STRANGERS], "Bước 6: box Strangers")
        listOf(back, stay).forEach { pass ->
            val away = Duration.between(pass.entered, pass.entries.single().at)
            assertTrue(away in CLOCK_SKEW.negated()..(PASS_LIMIT + CLOCK_SKEW), "Bước 6: thời điểm lượt cách lúc vào vùng ${away.toMillis()} ms")
        }
        independently(
            { assertFirstDenied(passes, 6) },
            {
                assertDenied(passes, 7)
                assertEvents(old, passes.map { it to CRITICAL }, 7)
            },
            ::finishWithBlockers,
        )
    }

    /** Các dòng đầu của Access Log đúng là [passes], mới nhất trước, Denied, có ảnh bằng chứng. */
    private fun assertFirstDenied(passes: List<Entry>, step: Int) {
        openLog(step)
        val rows = passes.map { rowOf(it, step) }
        assertEquals(passes.indices.toList(), rows.map { it.index }, "Bước $step: các lượt vừa ghi là những dòng đầu của bảng")
        rows.forEach { assertEvidence(it, Kind.STRANGER.result, step) }
    }

    /** API nhật ký của mọi camera: từ đầu TC, camera có đúng các lượt [passes], đều Denied. */
    private fun assertDenied(passes: List<Entry>, step: Int) {
        val oldest = passes.minOf { it.at }
        val names = requireConfig("SF_TCFMON_LOG_FIELDS")
        val stored = read(assertOk(api { logPage() }, step, "access-log"), names, step).filter { it.camera == code && it.at >= oldest }
        assertEquals(passes.map { it.id }.toSet(), stored.map { it.id }.toSet(), "Bước $step: các lượt của $code từ đầu TC")
        assertEquals(List(passes.size) { Kind.STRANGER.result }, stored.map { it.result }, "Bước $step: kết quả của các lượt")
    }

    private companion object {
        /** Bước 2, 3 của TCFMON_024 chỉ yêu cầu không có nhãn đã đăng ký; dòng có thể ghi tên hồ sơ. */
        val NOT_REGISTERED = PassSupport.Visitor(setOf(Kind.STRANGER, Kind.UNCLEAR)) { _, _ -> }
        const val NEW = "New"

        /** Vị trí box Strangers. */
        const val STRANGERS = 2
        val STAY: Duration = Duration.ofSeconds(30)
        val AWAY: Duration = Duration.ofSeconds(10)
    }
}
