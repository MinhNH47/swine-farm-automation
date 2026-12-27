package com.nextrobotics.swinefarm.tests.fmon

import com.nextrobotics.swinefarm.pages.common.AccessLogPage.Row
import com.nextrobotics.swinefarm.pages.fmon.MonitoringLogPage
import com.nextrobotics.swinefarm.pages.fmon.MonitoringLogPage.Companion.COLUMNS
import com.nextrobotics.swinefarm.pages.fmon.MonitoringLogPage.Companion.PERSON
import com.nextrobotics.swinefarm.pages.fmon.MonitoringLogPage.Companion.TIME
import com.nextrobotics.swinefarm.pages.fmon.MonitoringLogPage.Companion.moment
import com.nextrobotics.swinefarm.tests.support.withMarkup
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import java.time.LocalDateTime

/** Tab Access Log của Face Monitoring trên bảng tự viết: đọc cột, chuyển trang, hộp ảnh bằng chứng. */
class MonitoringLogOfflineTest {

    @Test
    @DisplayName("Tìm lượt ở trang sau; đọc đủ mà không có thì kết luận được")
    fun walksEveryPage() = walk { log, walk ->
        val found = walk.find { it.text(PERSON) == "P5" }
        assertAll(
            { assertEquals("P5", found.match?.text(PERSON)) },
            { assertEquals(4, found.read, "số dòng đọc trước dòng tìm thấy") },
            { assertEquals("P5", log.passes().first().text(PERSON), "bảng dừng ở trang có dòng") },
        )
        val missing = walk.find { it.text(PERSON) == "P9" }
        assertAll({ assertNull(missing.match) }, { assertEquals(6, missing.read) }, { assertTrue(missing.complete) })
    }

    @Test
    @DisplayName("Đọc từ trang cuối: lượt cũ nhất trước, dừng khi gặp lượt mới hơn")
    fun walksFromTheOldest() = walk { log, walk ->
        assertEquals((6 downTo 1).map { "P$it" }, walk.pages(oldestFirst = true).flatten().map { it.text(PERSON) }.toList())
        val wanted = LocalDateTime.of(2026, 12, 25, 10, 0, 1)
        val reading = walk.find(oldestFirst = true, passed = { moment(it)?.isAfter(wanted) == true }) { moment(it) == wanted }
        assertAll({ assertNull(reading.match) }, { assertEquals(3, reading.read) }, { assertTrue(reading.complete) })
        assertEquals("P3", log.passes().first().text(PERSON), "không đọc trang thừa")
    }

    @Test
    @DisplayName("Nút trang sau khóa sớm, bảng không đổi, thiếu badge hay có lượt mới chen vào: chưa đủ để kết luận không có")
    fun incompleteReadingIsNotAbsence() {
        fun read(script: String, check: (MonitoringLogWalk.Reading) -> Unit) = walk(script) { _, walk -> check(walk.find { it.text(PERSON) == "P9" }) }
        read("next.disabled = true;") { assertAll({ assertEquals(2, it.read) }, { assertFalse(it.complete) }) }
        read("show = () => {};") { assertAll({ assertEquals(2, it.read) }, { assertFalse(it.complete) }) }
        read("badge.remove();") { assertFalse(it.complete) }
        read("next.addEventListener('click', () => { badge.textContent = '7'; });") { assertFalse(it.complete, "tổng đổi trong lúc đọc") }
    }

    @Test
    @DisplayName("Đọc cột theo vị trí khi chữ tiêu đề khác TC; thiếu cột thì giữ chữ đang hiện")
    fun readsColumnsByPosition() {
        walk("document.querySelector('th:nth-child(6)').textContent = 'STATUS';") { log, _ ->
            assertEquals("STATUS", log.headers()[5])
            assertEquals("Approved", log.passes().first().text(MonitoringLogPage.RESULT))
        }
        walk("document.querySelectorAll('tr').forEach(row => row.children[4].remove());") { log, _ ->
            assertEquals(COLUMNS - MonitoringLogPage.GATE, log.passes().first().cells.keys.toList())
        }
    }

    @Test
    @DisplayName("Đầu khối: badge, tiêu đề đậm, chấm, Receiving; nút tải chỉ có icon cũng bị thấy")
    fun readsTheHeader() {
        walk { log, _ ->
            assertAll(
                { assertEquals(6, log.badge()) },
                { assertTrue(log.bold()) },
                { assertTrue(log.icon().matches("#2B7FFF")) },
                { assertTrue(log.dot().matches("#00C950")) },
                { assertTrue(log.receiving().matches("#008236")) },
                { assertTrue(log.badgePaint().background.matches("#F3F4F6")) },
                { assertTrue(log.noSubtitle()) },
                { assertFalse(log.hasDownload()) },
            )
        }
        walk("document.getElementById('head').insertAdjacentHTML('beforeend', '<button><svg class=\"lucide lucide-download\" width=\"16\" height=\"16\"></svg></button><p>Sub</p>');") { log, _ ->
            assertAll({ assertTrue(log.hasDownload()) }, { assertFalse(log.noSubtitle()) })
        }
    }

    @Test
    @DisplayName("Icon mắt mờ do độ mờ hoặc màu nhạt; bấm icon thường mở hộp, icon mờ không mở")
    fun readsTheEvidence() = walk { log, _ ->
        val (first, second) = log.passes()
        assertAll({ assertTrue(log.hasPhoto(first)) }, { assertTrue(log.hasEye(second)) }, { assertFalse(log.hasPhoto(second)) })
        log.pressEye(second)
        assertFalse(log.waitUntil(300) { log.viewerVisible() })
        assertTrue(log.openEvidence(first))
        val box = log.evidenceBox()
        assertAll(
            { assertTrue(box.titleBold) },
            { assertEquals("faceid/captures_sightings_20261225_100004_CAM-1_t12_unknown.jpg", box.path) },
            { assertTrue(box.pathStyle?.monospace == true) },
            { assertTrue(box.closeColor?.matches("#99A1AF") == true) },
            { assertEquals(1, box.buttons) },
            { assertEquals("Unknown Face · Unknown", log.evidence().title) },
            { assertTrue("CAM-1 · 10:00:04" in log.evidence().lines) },
        )
        assertTrue(log.closeEvidence())
    }

    @Test
    @DisplayName("Màu icon mắt nhạt mà không đổi độ mờ cũng là icon bị khóa")
    fun readsAPaleEye() = walk("document.querySelector('svg.lucide-eye').style.color = 'rgb(209, 213, 220)';") { log, _ ->
        assertTrue(log.eyeIsDim(log.passes().first()))
    }

    @Test
    @DisplayName("Cột TIME phải có đúng một ngày dd/mm/yyyy và một giờ hh:mm:ss")
    fun readsMoment() {
        val expected = LocalDateTime.of(2026, 12, 25, 21, 38, 0)
        assertAll(
            { assertEquals(expected, moment(row("25/12/2026", "21:38:00"))) },
            { assertEquals("21:38:00", MonitoringLogPage.clock(row("25/12/2026 21:38:00"))) },
            { listOf("21:38:00", "25/12/2026", "31/02/2026 21:38:00", "25/12/2026 9:38 PM", "25/12/2026 25:38:00").forEach { assertNull(moment(row(it)), it) } },
        )
    }

    private fun row(vararg lines: String) = Row(0, mapOf(TIME to lines.toList()))

    /** 6 lượt P1–P6, 2 dòng mỗi trang, mới nhất trước; [script] đổi cách trang hoạt động. */
    private fun walk(script: String = "", check: (MonitoringLogPage, MonitoringLogWalk) -> Unit) = withMarkup(PAGE.replace("/*script*/", script)) { page ->
        val log = MonitoringLogPage(page)
        check(log, MonitoringLogWalk(log) { it() })
    }

    private companion object {
        val PAGE = """<main><div><div><h1>Face Monitoring</h1><p>Sub</p></div></div><section>
            <div id="head"><div><svg class="lucide" style="color:#2B7FFF" width="16" height="16"></svg><b>Access Log</b> <span id="badge" style="background:#F3F4F6;color:#4A5565">6</span></div>
              <div><span class="rounded-full" style="background:#00C950;display:inline-block;width:8px;height:8px"></span><span style="color:#008236">Receiving</span></div></div>
            <table><thead><tr>${COLUMNS.joinToString("") { "<th>$it</th>" }}</tr></thead><tbody id="body"></tbody></table>
            <button id="first">First</button><button id="previous">Previous</button><button id="next">Next</button><button id="last">Last</button></section></main>
            <div id="viewer" role="dialog" style="display:none"><h2>Unknown Face · Unknown</h2><button onclick="viewer.style.display='none'"><svg class="lucide lucide-x" style="color:#99A1AF" width="16" height="16"></svg></button>
              <div>CAM-1 · 10:00:04</div><div style="font-family:monospace;color:#99A1AF">faceid/captures_sightings_20261225_100004_CAM-1_t12_unknown.jpg</div></div>
            <script>
                const times = ['10:00:04', '10:00:03', '10:00:02', '10:00:00', '09:00:01', '09:00:00'];
                const [first, previous, next, last, viewer, badge] = ['first', 'previous', 'next', 'last', 'viewer', 'badge'].map(id => document.getElementById(id));
                const eye = '<svg class="lucide lucide-eye" style="color:#6A7282" width="16" height="16"></svg>';
                const open = '<button onclick="viewer.style.display=\'block\'">' + eye + '</button>', locked = '<button disabled style="opacity:0.4">' + eye + '</button>';
                let page = 0;
                let show = to => {
                    page = to;
                    const rows = times.map((time, i) => '<tr><td>25/12/2026<br>' + time + '</td><td>P' + (i + 1) + '</td><td>Registered</td><td>CAM-1</td><td>Gate</td><td>Approved</td><td>R</td><td>' + (i % 2 ? locked : open) + '</td></tr>');
                    document.getElementById('body').innerHTML = rows.slice(page * 2, page * 2 + 2).join('');
                    first.disabled = previous.disabled = page === 0;
                    next.disabled = last.disabled = page === 2;
                };
                first.onclick = () => show(0); previous.onclick = () => show(page - 1); next.onclick = () => show(page + 1); last.onclick = () => show(2);
                show(0);
                /*script*/
            </script>"""
    }
}
