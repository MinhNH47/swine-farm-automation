package com.nextrobotics.swinefarm.tests.face

import com.nextrobotics.swinefarm.pages.common.AccessLogPage.Row
import com.nextrobotics.swinefarm.pages.face.FaceLogPage
import com.nextrobotics.swinefarm.tests.support.withMarkup
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import java.time.LocalDateTime

/** Đọc Access Log qua các trang trên bảng tự viết: không kết luận "không có" khi chưa đọc đủ. */
class FaceLogWalkOfflineTest {

    @Test
    @DisplayName("Tìm lượt ở trang sau; đọc đủ mà không có thì kết luận được")
    fun walksEveryPage() = walk { log, walk ->
        val found = walk.find { it.text(FaceLogPage.PERSON) == "P5" }
        assertAll(
            { assertEquals("P5", found.match?.text(FaceLogPage.PERSON)) },
            { assertEquals(4, found.before, "số dòng đọc trước dòng tìm thấy") },
            { assertEquals("P5", log.rows().first().text(FaceLogPage.PERSON), "bảng dừng ở trang có dòng") },
        )
        val missing = walk.find { it.text(FaceLogPage.PERSON) == "P9" }
        assertAll({ assertNull(missing.match) }, { assertEquals(6, missing.before) }, { assertTrue(missing.complete) })
        assertEquals((1..6).map { "P$it" }, walk.rows().map { it.text(FaceLogPage.PERSON) }.toList(), "đọc lại từ trang đầu")
    }

    @Test
    @DisplayName("Nút trang sau khóa sớm, hoặc bấm mà bảng không đổi: chưa đủ để kết luận không có")
    fun incompleteReadingIsNotAbsence() {
        walk(script = "next.disabled = true;") { _, walk -> assertIncomplete(walk) }
        walk(script = "show = () => {};") { _, walk -> assertIncomplete(walk) }
        walk(script = "document.getElementById('foot').remove();") { _, walk -> assertFalse(walk.find { false }.complete, "không có tổng ở chân bảng") }
    }

    private fun assertIncomplete(walk: FaceLogWalk) {
        val reading = walk.find { it.text(FaceLogPage.PERSON) == "P5" }
        assertAll({ assertNull(reading.match) }, { assertEquals(2, reading.before) }, { assertFalse(reading.complete) })
    }

    @Test
    @DisplayName("Gặp lượt cũ hơn phạm vi cần tìm thì dừng và kết luận được")
    fun stopsAfterRange() = walk { log, walk ->
        val wanted = LocalDateTime.of(2026, 12, 25, 10, 0, 1)
        val reading = walk.find(passed = { row -> FaceLogPage.moment(row)?.isBefore(wanted) == true }) { FaceLogPage.moment(it) == wanted }
        assertAll({ assertNull(reading.match) }, { assertEquals(3, reading.before) }, { assertTrue(reading.complete) })
        assertEquals("P3", log.rows().first().text(FaceLogPage.PERSON), "không đọc trang thừa")
    }

    @Test
    @DisplayName("Cột TIME phải có đúng một ngày dd/mm/yyyy và một giờ hh:mm:ss")
    fun readsMoment() {
        val expected = LocalDateTime.of(2026, 12, 25, 21, 38, 0)
        assertAll(
            { assertEquals(expected, FaceLogPage.moment(row("25/12/2026", "21:38:00"))) },
            { assertEquals(expected, FaceLogPage.moment(row("21:38:00 25/12/2026"))) },
            { listOf("21:38:00", "25/12/2026", "31/02/2026 21:38:00", "25/12/2026 9:38 PM", "25/12/2026 25:38:00").forEach { assertNull(FaceLogPage.moment(row(it)), it) } },
        )
    }

    private fun row(vararg lines: String) = Row(0, mapOf(FaceLogPage.TIME to lines.toList()))

    /** 6 lượt P1–P6, 2 dòng mỗi trang, mới nhất trước; [script] đổi cách trang hoạt động. */
    private fun walk(script: String = "", check: (FaceLogPage, FaceLogWalk) -> Unit) = withMarkup(PAGE.replace("/*script*/", script)) { page ->
        val log = FaceLogPage(page)
        check(log, FaceLogWalk(log) { it() })
    }

    private companion object {
        const val PAGE = """<main><div><div><h1>FaceID Access Control</h1></div></div>
            <table><thead><tr><th>TIME</th><th>CODE</th><th>PERSON</th><th>CAMERA</th><th>EVIDENCE</th></tr></thead><tbody id="body"></tbody></table>
            <p id="foot"></p><button id="first">First</button><button id="previous">Previous</button><button id="next">Next</button><button id="last">Last</button></main>
            <script>
                const times = ['10:00:04', '10:00:03', '10:00:02', '10:00:00', '09:00:01', '09:00:00'];
                const [first, previous, next, last] = ['first', 'previous', 'next', 'last'].map(id => document.getElementById(id));
                let page = 0;
                let show = to => {
                    page = to;
                    const rows = times.map((time, i) => '<tr><td>25/12/2026<br>' + time + '</td><td></td><td>P' + (i + 1) + '</td><td>CAM</td><td>Photo</td></tr>');
                    document.getElementById('body').innerHTML = rows.slice(page * 2, page * 2 + 2).join('');
                    document.getElementById('foot').textContent = 'Showing 2 of 6 records';
                    first.disabled = previous.disabled = page === 0;
                    next.disabled = last.disabled = page === 2;
                };
                first.onclick = () => show(0); previous.onclick = () => show(page - 1); next.onclick = () => show(page + 1); last.onclick = () => show(2);
                show(0);
                /*script*/
            </script>"""
    }
}
