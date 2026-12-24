package com.nextrobotics.swinefarm.tests.pig

import com.nextrobotics.swinefarm.api.spec.PigHistorySpec.Entry
import com.nextrobotics.swinefarm.pages.pig.PigCountingPage.Companion.BATCH
import com.nextrobotics.swinefarm.pages.pig.PigCountingPage.Companion.CAMERA
import com.nextrobotics.swinefarm.pages.pig.PigCountingPage.Companion.LIVE
import com.nextrobotics.swinefarm.pages.pig.PigCountingPage.Companion.PATH
import com.nextrobotics.swinefarm.pages.pig.PigCountingPage.Companion.RESET
import com.nextrobotics.swinefarm.pages.pig.PigCountingPage.Companion.RUNNING
import com.nextrobotics.swinefarm.pages.pig.PigCountingPage.Companion.START
import com.nextrobotics.swinefarm.pages.pig.PigCountingPage.Companion.STOP
import com.nextrobotics.swinefarm.pages.pig.PigCountingPage.Companion.SECTION
import java.time.Instant
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.*

abstract class PigSessionSupport : PigSupport() {
    protected class Attempt(val camera: String, val code: String, val before: Set<String>, val tab: Int, val issued: Instant) {
        var id: String? = null
        var finished = false
        var submitted = false
        var expected = 50
    }

    private var tab = 0

    protected fun secondTab() {
        openNewTab()
        tab = 1
        ui.navigate(PATH)
        ready()
    }

    protected fun activate(index: Int) {
        switchToTab(index)
        tab = index
    }

    private val attempts = mutableListOf<Attempt>()
    protected fun guard(camera: String, code: String, step: Int, active: Attempt? = null): Attempt {
        fixture("RESET_CONFIRM", step)
        signal("reserve-${attempts.size}", step, listOf(camera, code))
        if (ui.origin() != fixture("QA_ORIGIN") || ui.currentPath() != PATH ||
            !ui.selected(CAMERA).endsWith("($camera)") || cameras(step).none { it.cameraId == camera })
            blocked(step, "Sai origin, camera hoặc dịch vụ")
        val before = sessions(step)
        val running = before.filter { it.camera == camera && it.session.stop == null }
        if (if (active == null) running.isNotEmpty() else running.singleOrNull()?.id != active.id) blocked(step, "Đã có phiên trên camera")
        return Attempt(camera, code, before.map { it.id }.toSet(), tab, Instant.now()).also(attempts::add)
    }

    private fun owned(a: Attempt, step: Int): Entry {
        val rows = sessions(step).filter { it.camera == a.camera && it.id !in a.before }
        val row = rows.singleOrNull { it.batch == a.code && !it.session.start.toInstant().isBefore(a.issued.minusSeconds(1)) }
            ?: fail<Entry>("Bước $step: Không xác định duy nhất phiên mới, kiểm tra thủ công")
        if (a.id == null) a.id = row.id
        assertTrue(a.id == row.id && rows.none { it.id != row.id && it.session.stop == null }, "Bước $step: Có phiên ngoài phạm vi")
        return row
    }

    protected fun start(step: Int = 1, camera: String = fixture("CAMERA"), code: String = batch,
                        expected: Int = 50, prepared: Boolean = false, watch: () -> Unit = {}): Attempt {
        if (!prepared) {
            select(camera, step)
            prepare(code, expected.toString())
        }
        val a = guard(camera, code, step)
        a.expected = expected
        assertTrue(ui.enabled(START), "Bước $step: Start")
        watch()
        ui.press(START)
        assertTrue(ui.waitUntil { ui.visible(RUNNING) }, "Bước $step: RUNNING")
        val row = owned(a, step)
        assertTrue(row.session.stop == null && !row.session.saved && row.session.direction == "in" &&
            row.expected == expected, "Bước $step: Phiên API mới")
        return a
    }

    protected fun running(a: Attempt, step: Int) {
        assertTrue(ui.waitUntil(10_000) { ui.visible(RUNNING) && ui.value(BATCH) == a.code }, "Bước $step: Khôi phục phiên")
        assertTrue(ui.origin() == fixture("QA_ORIGIN") && ui.selected(CAMERA).endsWith("(${a.camera})") &&
            owned(a, step).session.stop == null, "Bước $step: Đúng phiên và camera")
    }

    protected fun confirmation(a: Attempt, step: Int, reset: Boolean, inspect: Boolean = false) {
        running(a, step)
        val action = if (reset) RESET else STOP
        val name = fixture(if (reset) "RESET_CONFIRM" else "STOP_CONFIRM", step)
        val count = if (inspect) ui.count() ?: fail<Int>("Bước $step: AI Count") else null
        ui.press(action)
        assertTrue(ui.waitUntil { ui.dialogOpen() && ui.dialogFits() }, "Bước $step: Hộp xác nhận")
        val text = ui.dialogText()
        assertTrue(text.contains(a.code) && text.contains(a.camera) && ui.confirmLabel() == name,
            "Bước $step: Lô, camera và thao tác")
        if (count != null) inspectDialog(a, count, reset)
        assertFalse(ui.canConfirm(), "Bước $step: Khóa ban đầu")
        ui.typeCode(a.code + "X")
        assertFalse(ui.canConfirm(), "Bước $step: Sai mã")
        ui.typeCode(a.code)
        assertTrue(ui.canConfirm(), "Bước $step: Khớp mã")
        assertColor(if (reset) "#E7000B" else "#155DFC", ui.confirmColor(), "Bước $step: Nền xác nhận")
    }

    private fun inspectDialog(a: Attempt, count: Int, reset: Boolean) {
        val prefix = if (reset) "RESET" else "STOP"
        val warning = fixture("${prefix}_WARNING", 3).replace("{count}", count.toString())
        assertEquals(fixture("${prefix}_TITLE", 3), ui.dialogTitle(), "Bước 3: Tiêu đề")
        assertTrue(ui.dialogText().contains(warning), "Bước 3: Câu hậu quả")
        val text = ui.summaryText(a.camera).replace(Regex("\\s+"), " ")
        assertTrue(text.contains(a.code) && text.contains(a.camera), "Bước 3: Lô và camera trong khung")
        val (icon, tile) = ui.dialogIconColors()
        assertColor(if (reset) "#E7000B" else "#155DFC", icon, "Bước 3: Icon")
        assertColor(if (reset) "#FEF2F2" else "#EFF6FF", tile, "Bước 3: Nền icon")
        assertColor(if (reset) "#FEF2F2" else "#F9FAFB", ui.summaryColor(a.camera, "background-color"), "Bước 3: Nền")
        assertColor(if (reset) "#FFC9C9" else "#E5E7EB", ui.summaryColor(a.camera, "border-top-color"), "Bước 3: Viền")
        if (reset) {
            assertTrue(ui.warningIcon(), "Bước 3: Tam giác")
            assertColor("#C10007", ui.summaryColor(a.camera, "color"), "Bước 3: Chữ")
            val numbers = text.replace(a.code, "").replace(a.camera, "")
            assertTrue(Regex("""(?<![\d,])$count(?![\d,])""").containsMatchIn(numbers), "Bước 3: Số bị hủy")
        } else {
            assertTrue(ui.centered() && ui.dialogIconRound(), "Bước 2: Hộp giữa và icon tròn")
            assertTrue(text.contains("${a.code} · ${a.camera}") &&
                Regex("""(?<![\d,])$count\s*/\s*50(?!\d)""").containsMatchIn(text), "Bước 3: Phiên và số đếm")
            val prompt = fixture("STOP_PROMPT", 3).replace("{batch}", a.code)
            assertTrue(ui.dialogText().contains(prompt) && ui.boldCode(a.code), "Bước 3: Yêu cầu gõ mã")
            assertTrue(ui.outlined(fixture("CANCEL", 3)), "Bước 3: Viền nút hủy")
        }
    }

    protected fun cancel(a: Attempt, step: Int, inspect: Boolean = false) {
        val initial = selection()
        confirmation(a, step, true, inspect)
        assertTrue(owned(a, step).session.stop == null, "Bước $step: Phiên còn chạy")
        a.submitted = true
        ui.accept()
        checkReset(initial, step)
        val rows = sessions(step)
        assertFalse(rows.any { it.id == a.id || it.camera == a.camera && it.session.stop == null },
            "Bước $step: Phiên hủy còn trên API hoặc camera còn chạy")
        a.finished = true
    }

    protected fun save(a: Attempt, step: Int, note: Boolean = false, watch: () -> Unit = {}): Entry {
        val saveName = fixture("SAVE", step)
        confirmation(a, step, false)
        assertTrue(owned(a, step).session.stop == null, "Bước $step: Phiên chưa dừng")
        a.submitted = true
        ui.accept()
        assertTrue(ui.waitUntil { !ui.dialogOpen() && ui.visible(STOPPED) }, "Bước $step: STOPPED")
        assertFalse(ui.visible(LIVE), "Bước $step: Còn LIVE")
        assertColor("#DBEAFE", ui.textStyle(STOPPED, "background-color"), "Bước $step: Nền")
        assertColor("#1447E6", ui.textStyle(STOPPED, "color"), "Bước $step: Chữ")
        val finalCount = ui.count() ?: fail<Int>("Bước $step: Thiếu AI Count khi dừng")
        val status = if (finalCount == a.expected) "Matched" else "Discrepancy"
        val opposite = if (finalCount == a.expected) "Discrepancy" else "Matched"
        assertTrue(ui.waitUntil { ui.visible(status) && !ui.visible(opposite) }, "Bước $step: Trạng thái sau Stop")
        if (note) {
            assertTrue(ui.enabled(START) && ui.locked(STOP), "Bước 3: Start mở và Stop khóa")
            assertTrue(ui.visible(a.camera) && ui.dashed() && !ui.visible(fixture("AI_TAG", 3)),
                "Bước 3: Giữ mã camera và ROI, bỏ tag AI")
            if (finalCount != a.expected) {
                assertColor("#FFE2E2", ui.textStyle(status, "background-color"), "Bước 4: Nền Discrepancy")
                assertColor("#9F0712", ui.textStyle(status, "color"), "Bước 4: Chữ Discrepancy")
            }
            val label = fixture("NOTE", step)
            ui.fill(label, "Ghi chu ${a.code}")
            assertEquals("Ghi chu ${a.code}", ui.value(label), "Bước 5: Ghi chú")
        }
        assertTrue(ui.enabled(saveName), "Bước $step: Lưu kết quả")
        watch()
        ui.press(saveName)
        var saved = owned(a, step)
        assertTrue(ui.waitUntil {
            if (!saved.session.saved) saved = owned(a, step)
            saved.session.saved && saved.session.stop != null
        }, "Bước $step: Phiên chưa lưu")
        assertEquals(finalCount, saved.session.count, "Bước $step: AI Count khi dừng")
        assertFalse(sessions(step).any { it.camera == a.camera && it.session.stop == null }, "Bước $step: Camera chưa rảnh")
        a.finished = true
        return saved
    }

    @AfterEach
    fun restoreSessions() {
        val failures = attempts.asReversed().filterNot { it.finished }.mapNotNull { a ->
            runCatching {
                val rows = sessions(1).filter { it.camera == a.camera && it.id !in a.before }
                if (rows.none { it.id == a.id } && a.id != null && a.submitted && rows.none { it.session.stop == null }) return@runCatching
                val entry = owned(a, 1)
                if (entry.session.saved) error("Phiên đã lưu ngoài dự kiến, giữ lại để kiểm tra")
                activate(a.tab)
                if (!a.submitted && ui.currentPath() == PATH && history.isVisible()) {
                    ui.press(SECTION)
                    ui.waitUntil { ui.visible(RUNNING) }
                }
                if (!a.submitted && ui.currentPath() == PATH && !ui.dialogOpen() && ui.visible(RUNNING) &&
                    ui.value(BATCH) == a.code && ui.selected(CAMERA).endsWith("(${a.camera})")) {
                    cancel(a, 1)
                } else {
                    signal("inspect-${attempts.indexOf(a)}", 1, listOf(a.camera, entry.id))
                    assertFalse(sessions(1).any { it.id == a.id || it.camera == a.camera && it.session.stop == null }, "Bước 1: Cần hoàn nguyên")
                }
            }.exceptionOrNull()
        }
        assertTrue(failures.isEmpty(), "Bước 1: Cần kiểm tra thủ công ${failures.size} phiên, không thử lại lệnh ghi")
    }

    companion object {
        private const val STOPPED = "STOPPED"
    }
}
