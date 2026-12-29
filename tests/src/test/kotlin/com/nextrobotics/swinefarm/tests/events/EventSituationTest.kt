package com.nextrobotics.swinefarm.tests.events

import com.nextrobotics.swinefarm.api.spec.EventResponseSpec
import com.nextrobotics.swinefarm.core.utils.TimeText
import com.nextrobotics.swinefarm.pages.common.NavBarPage
import com.nextrobotics.swinefarm.pages.events.EventSourceLogPage
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull
import java.nio.file.Files
import java.time.Instant
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

/** Mức của event theo tình huống AI phát hiện. Dev phát video mẫu theo từng tệp ready. */
class EventSituationTest : EventsTestSupport() {

    private class Situation(val number: Int, val text: String)

    /** Nơi ghi lượt mức Low: trang, tab, cột giờ, cột kết quả và chữ của kết quả đạt. */
    private class SourceLog(
        val situation: Situation, val menu: String, val tab: String, val time: String, val result: String, val passed: String,
    )

    @Test
    @Tag("TCEVT_035")
    @Tag("manual")
    @Tag("real-data")
    @Tag("AccuracyAcceptanceCase")
    @Tag("Windows")
    @DisplayName("TCEVT_035 Xác minh mỗi tình huống do AI và hệ thống phát hiện sinh event đúng mức theo bảng phân mức: 3 tình huống Critical, 3 High, 3 Medium hiện ở AI Events, 3 lượt Low chỉ có trong nhật ký; event mở được ảnh hoặc video bằng chứng.")
    fun TCEVT_035() {
        isolatedFeed(1)
        openList(1)
        operatorDone(1, "san-sang", "Chuẩn bị video mẫu cho 12 tình huống. Trong lúc chạy chỉ 12 tình huống này được sinh event.",
            "Mỗi tệp ready sau là một tình huống. Phát xong thì ghi giờ phát vào tệp confirmed, ví dụ 2026-12-16T21:14:32+07:00.")
        val eventIds = mutableMapOf<Situation, String>()
        LEVELS.forEachIndexed { index, (severity, situations) ->
            val step = index + 1
            val before = events.rows().map { it.id }.toSet()
            situations.forEach { eventIds[it] = newEvent(step, it, before + eventIds.values) }
            val rows = events.rows().filter { it.id !in before }
            assertEquals(situations.associate { eventIds.getValue(it) to severity }, rows.associate { it.id to it.values[2] },
                "Bước $step: 3 event mới đều có mức $severity")
        }

        // Bước 4
        val numbers = EventSamples.evidenceIds(eventIds.keys.map { it.number })
        assertEquals(5, numbers.size, "Bước 4: đủ 5 tình huống có bằng chứng")
        for (number in numbers) {
            val situation = eventIds.keys.single { it.number == number }
            openDetail(4, eventIds.getValue(situation))
            assertTrue(detail.waitUntil(OPEN_LIMIT) { detail.hasClip() || detail.photosLoaded() }, "Bước 4: thiếu ảnh hoặc clip")
            if (detail.hasClip()) {
                assertTrue(detail.playAvailable(), "Bước 4: thiếu nút phát clip")
                detail.play()
                assertTrue(detail.waitUntil(OPEN_LIMIT) { (detail.evidencePlaybackPosition() ?: 0.0) > 0 },
                    "Bước 4: clip không phát")
            }
            val id = eventIds.getValue(situation)
            val request = handOver(4, "bang-chung-$number", listOf(
                "Event $id, tình huống $number: ${situation.text}",
                "Ghi một dòng $id|giờ ISO-8601 có múi giờ|đúng hoặc sai vào tệp .confirmed",
            ))
            var answer: Boolean? = null
            var warned = false
            detail.waitUntil(600_000) {
                if (Files.isRegularFile(request.confirmed)) {
                    val text = try { Files.readString(request.confirmed) } catch (_: java.io.IOException) { "" }
                    answer = evidenceAnswer(text, id, request.issued, Instant.now())
                    if (answer == null && !warned) {
                        log.warn("Bước 4: kiểm tra ID, giờ và kết luận ở {}", request.label)
                        warned = true
                    }
                }
                answer != null
            }
            assertTrue(answer ?: blocked(4, "chưa có xác nhận hợp lệ cho $id"), "Bước 4: bằng chứng sai tình huống $number, event $id")
        }
        events.open()
        assertTrue(events.waitForRows(), "Bước 4: quay lại AI Events")
        // Bước 5
        val issued = Instant.now().truncatedTo(ChronoUnit.SECONDS)
        assertLowStaysOut(5)
        independently(
            // Bước 6
            *SOURCE_LOGS.map { source -> { assertLogged(6, source, issued) } }.toTypedArray(),
            {
                // Bước 7
                val items = firstPage(7).items
                val shown = items.associate { EventResponseSpec.id(it) to EventResponseSpec.severity(it) }
                val expected = LEVELS.flatMap { (severity, situations) -> situations.map { eventIds.getValue(it) to severity } }
                assertEquals(expected, expected.map { (id, _) -> id to shown[id] }, "Bước 7: mức của 9 event trong API")
                assertFalse(LOW in shown.values, "Bước 7: API không có event mức Low")
            },
        )
        finishWithBlockers()
    }

    /** Mã của event mới do [situation] sinh ra, chờ bảng AI Events tự thêm dòng. */
    private fun newEvent(step: Int, situation: Situation, known: Set<String>): String {
        play(step, situation)
        var found = emptyList<String>()
        events.waitUntil(DETECTION_LIMIT) {
            found = events.rows().map { it.id }.filter { it !in known }
            found.isNotEmpty()
        }
        assertEquals(1, found.size, "Bước $step: số event mới của tình huống ${situation.number} (${situation.text})")
        return found.single()
    }

    private fun play(step: Int, situation: Situation) {
        // Đã yêu cầu ngắt thì luôn yêu cầu nối lại, kể cả khi ca Fail giữa chừng
        if (situation == CAMERA_LOSS) onTeardown("nối lại camera của tình huống ${situation.number}") {
            assertNotNull(awaitOperator(step, "noi-lai-camera",
                "Nối lại camera đã ngắt ở tình huống ${situation.number}, ghi giờ nối vào tệp confirmed, ví dụ 2026-12-16T21:14:32+07:00."),
                "Trả lại: chưa có xác nhận đã nối lại camera ngắt ở tình huống ${situation.number}")
        }
        operatorDone(step, "tinh-huong-${situation.number}", "Phát tình huống ${situation.number}: ${situation.text}.")
    }

    private fun assertLowStaysOut(step: Int) {
        // Chờ chuông cộng xong event của tình huống 9
        pauseUntil(Instant.now().plusSeconds(2))
        val rows = events.rows().map { it.id }
        val badge = layout.bellBadgeText()
        SOURCE_LOGS.forEach { play(step, it.situation) }
        val changed = events.waitUntil(LOW_WATCH) { events.rows().map { it.id } != rows || layout.bellBadgeText() != badge }
        assertFalse(changed, "Bước $step: AI Events không có dòng mới, số trên chuông không tăng trong 10 giây")
        if (badge?.endsWith('+') == true) block("Bước $step chưa đọc được số trên chuông vì badge rút gọn thành $badge")
    }

    private fun assertLogged(step: Int, source: SourceLog, issued: Instant) {
        val page = EventSourceLogPage()
        navBar.clickMenu(source.menu)
        layout.selectApplicationTab(source.tab)
        assertTrue(page.waitForRows(OPEN_LIMIT), "Bước $step: ${source.menu} mở được ${source.tab}")
        val headers = page.headers()
        assertTrue(headers.containsAll(listOf(source.time, source.result)), "Bước $step: ${source.menu} có cột ${source.time}, ${source.result}, đang có $headers")
        val results = page.rows().filter { row -> loggedAt(row.text(source.time))?.let { it >= issued } == true }.map { it.first(source.result) }
        assertTrue(results.isNotEmpty() && results.all { it == source.passed }) {
            "Bước $step: ${source.menu} có lượt của tình huống ${source.situation.number} với kết quả ${source.passed}, đang có $results"
        }
    }

    private fun loggedAt(text: String): Instant? =
        runCatching { LocalDateTime.parse(text, LOG_TIME).atZone(TimeText.VN_ZONE).toInstant() }.getOrNull()

    private companion object {
        /** Mất kết nối camera được báo trong tối đa 60 giây, các tình huống khác nhanh hơn. */
        const val DETECTION_LIMIT = 60_000L
        const val LOW_WATCH = 10_000L
        val LOG_TIME: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm:ss")

        val CAMERA_LOSS = Situation(3, "ngắt kết nối 1 camera")
        val LEVELS = listOf(
            CRITICAL to listOf(
                Situation(1, "xe phun khử trùng thiếu thời gian"),
                Situation(2, "người lạ thấy rõ mặt ở camera Face Monitoring"),
                CAMERA_LOSS,
            ),
            HIGH to listOf(
                Situation(4, "người mặc thiếu ủng"),
                Situation(5, "người mặc sai màu áo"),
                Situation(6, "phiên đếm heo có số AI đếm khác số dự kiến"),
            ),
            MEDIUM to listOf(
                Situation(7, "xe chưa đăng ký ở cổng"),
                Situation(8, "người đeo khẩu trang ở cổng FaceID"),
                Situation(9, "lượt PPE bị che khuất, không thấy rõ đồng phục"),
            ),
        )
        val SOURCE_LOGS = listOf(
            SourceLog(Situation(10, "người đã đăng ký được chấp thuận ở cổng FaceID"), NavBarPage.FACEID_MENU_EN,
                EventSourceLogPage.ACCESS_LOG, "TIME", "ACCESS STATUS", "Approved"),
            SourceLog(Situation(11, "người mặc đúng đồng phục"), "PPE Compliance",
                EventSourceLogPage.ACCESS_LOG, "TIME", "PPE STATUS", "Compliant"),
            SourceLog(Situation(12, "phiên đếm heo có số AI đếm bằng số dự kiến"), PIG_COUNTING,
                EventSourceLogPage.COUNTING_HISTORY, "START TIME", "COUNT STATUS", "Matched"),
        )
    }
}

internal fun evidenceAnswer(text: String, id: String, issued: Instant, now: Instant): Boolean? {
    val fields = text.trim().split('|').map(String::trim)
    if (fields.size != 3 || fields.first() != id) return null
    val time = runCatching { Instant.parse(fields[1]) }.getOrNull() ?: return null
    if (time !in issued.truncatedTo(ChronoUnit.SECONDS)..now) return null
    return when (fields.last().lowercase()) {
        "đúng", "dung" -> true
        "sai" -> false
        else -> null
    }
}
