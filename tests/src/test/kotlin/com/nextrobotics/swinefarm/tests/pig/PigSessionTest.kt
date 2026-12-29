package com.nextrobotics.swinefarm.tests.pig

import com.nextrobotics.swinefarm.api.client.EventApiClient
import com.nextrobotics.swinefarm.api.client.PigCountingApiClient
import com.nextrobotics.swinefarm.api.spec.PigCountingSpec
import com.nextrobotics.swinefarm.core.config.EnvConfig
import java.time.format.DateTimeFormatter
import com.nextrobotics.swinefarm.api.spec.EventResponseSpec
import com.nextrobotics.swinefarm.api.spec.PigHistorySpec
import com.nextrobotics.swinefarm.api.spec.PigHistorySpec.Entry
import com.nextrobotics.swinefarm.api.spec.PigHistorySpec.vietnam
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.pages.common.PigCountingHistoryPage
import com.nextrobotics.swinefarm.pages.pig.PigCountingPage
import com.nextrobotics.swinefarm.pages.pig.PigCountingPage.Companion.BATCH
import com.nextrobotics.swinefarm.pages.pig.PigCountingPage.Companion.CAMERA
import com.nextrobotics.swinefarm.pages.pig.PigCountingPage.Companion.DIRECTION
import com.nextrobotics.swinefarm.pages.pig.PigCountingPage.Companion.EXPECTED
import com.nextrobotics.swinefarm.pages.pig.PigCountingPage.Companion.LIVE
import com.nextrobotics.swinefarm.pages.pig.PigCountingPage.Companion.PATH
import com.nextrobotics.swinefarm.pages.pig.PigCountingPage.Companion.RESET
import com.nextrobotics.swinefarm.pages.pig.PigCountingPage.Companion.RUNNING
import com.nextrobotics.swinefarm.pages.pig.PigCountingPage.Companion.SECTION
import com.nextrobotics.swinefarm.pages.pig.PigCountingPage.Companion.START
import com.nextrobotics.swinefarm.pages.pig.PigCountingPage.Companion.STOP
import com.nextrobotics.swinefarm.pages.pig.PigCountingPage.Companion.ZONE
import com.nextrobotics.swinefarm.tests.support.*
import com.nextrobotics.swinefarm.pages.events.EventsPage
import java.time.Instant
import java.time.Duration
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

class PigSessionTest : PigSessionSupport() {
    @Test
    @Tag("TCPIG_004")
    @Tag("NegativeCase")
    @DisplayName("TCPIG_004 Dữ liệu sai và biên đếm bằng không")
    fun TCPIG_004() {
        open()
        select()
        val camera = fixture("CAMERA")
        val errors = fixture("INVALID_MESSAGES").split("|")
        if (errors.size != 6 || errors.any(String::isBlank)) blocked(2, "Cần 6 thông báo theo thứ tự dữ liệu")
        fun invalid(code: String, raw: String, field: String, step: Int, message: String) {
            ui.fill(BATCH, code)
            ui.typeNumber(raw)
            val a = guard(camera, code, step)
            val refused = field == EXPECTED && raw.isNotEmpty() && ui.value(EXPECTED).isBlank()
            clearNetwork()
            if (ui.enabled(START)) ui.press(START) else {
                assertTrue(ui.locked(START), "Bước $step: Không thấy Start")
                ui.tryDisabled(START)
            }
            assertTrue(refused || ui.waitUntil { ui.fieldMessage(field, message) }, "Bước $step: Lỗi tại ô $field")
            assertFalse(ui.waitUntil(1000) { startedRequests().any {
                it.method == "POST" && it.path == "/api/pig-counting/sessions"
            } }, "Bước $step: Có request Start khi dữ liệu sai")
            assertFalse(sessions(step).any { it.camera == camera && it.id !in a.before }, "Bước $step: Tạo phiên sai")
            a.finished = true
        }
        invalid("", "50", BATCH, 2, errors[0])
        invalid("   ", "50", BATCH, 3, errors[1])
        listOf("", "-5", "2.5", "abc").forEachIndexed { i, raw -> invalid(batch, raw, EXPECTED, 4, errors[i + 2]) }
        val a = start(5, expected = 0)
        assertTrue(ui.visible(fixture("ZERO_HINT", 5)), "Bước 5: Số dự kiến 0")
        cancel(a, 6)
    }

    @Test
    @Tag("TCPIG_005")
    @Tag("E2ECase")
    @DisplayName("TCPIG_005 Bắt đầu, đếm trực tiếp và khóa thông tin")
    fun TCPIG_005() {
        open()
        val before = boxes(1)
        val tag = fixture("AI_TAG", 3)
        val expectedHint = fixture("COUNT_HINT", 4)
        val a = start(2)
        assertEquals(0, ui.count(), "Bước 2: AI Count ban đầu")
        assertColor("#00A63E", ui.textStyle(RUNNING, "background-color"), "Bước 3: Trạng thái")
        assertColor("#FFFFFF", ui.textStyle(RUNNING, "color"), "Bước 3: Chữ")
        assertTrue(ui.visible(LIVE) && ui.visible(a.camera) && ui.visible("Pig Counting Camera"), "Bước 3: Khung LIVE")
        assertTrue(ui.cardIcon("Pig Counting Camera", PigCountingPage.PIG_ICON) && ui.cameraInCorner(a.camera),
            "Bước 3: Icon heo và mã camera góc dưới trái")
        assertColor("#111827", ui.streamColor(), "Bước 3: Nền video")
        assertColor("#22D3EE", ui.regionStroke(), "Bước 3: Màu vùng")
        assertTrue(ui.dashed(), "Bước 3: Viền đứt")
        assertTrue(ui.visible(tag), "Bước 3: Tag lớp AI")
        val tagColor = ui.textStyle(tag, "background-color")
        assertColor("#9810FA", tagColor, "Bước 3: Màu tag")
        assertEquals(0.8, tagColor.a / 255.0 * ui.tagOpacity(tag), 0.005, "Bước 3: Độ mờ")
        val doc = ui.documentIdentity()
        timed(signal("play", 4), 10, 4) { count() > 0 }
        assertTrue(doc == ui.documentIdentity() && ui.visible(expectedHint), "Bước 4: Tăng không F5 và dự kiến 50")
        assertTrue(listOf(ZONE, CAMERA, BATCH, EXPECTED, DIRECTION).all(ui::fieldLocked), "Bước 5: Khóa cấu hình")
        assertTrue(ui.locked(START) && ui.enabled(STOP) && ui.enabled(RESET) && !ui.visible(fixture("SAVE", 5)), "Bước 5: Nút")
        running(a, 6)
        openHistory()
        val row = history.records().first()
        assertTrue(row[0] == a.id && row[5] == "–" && row[8] == "—" && row[9] == "—" && history.eyeLocked(0),
            "Bước 7: Dòng chạy")
        assertEquals(before, boxes(7), "Bước 7: Tổng chưa tăng")
        ui.press(SECTION)
        cancel(a, 8)
    }

    @Test
    @Tag("TCPIG_006")
    @Tag("AccuracyAcceptanceCase")
    @DisplayName("TCPIG_006 Xác minh cách đếm: chỉ heo đi qua vùng đếm đúng chiều của phiên mới được cộng; heo đi ngược chiều không cộng; 2 phiên song song trên 2 camera đếm riêng; số đếm là số nguyên.")
    fun TCPIG_006() {
        open()
        val sample = sampleCount()
        val other = fixture("CAMERA2")
        if (other == fixture("CAMERA")) blocked(1, "SF_TCPIG_CAMERA2 cần khác SF_TCPIG_CAMERA")
        val status = statusField()
        measuredCounts(sample) { attempt ->
            log.info("Bước 1: lần thử {} trên hai camera", attempt)
            val code = attemptCode(attempt)
            val first = start(code = code)
            assertEquals(0, count(), "Bước 1: camera thứ nhất về 0")
            if (attempt == 1) secondTab() else activate(1)
            val second = start(2, other, "TCQ" + code.removePrefix("TCP"))
            assertEquals(0, count(), "Bước 2: camera thứ hai về 0")
            activate(0)
            running(first, 2)
            signal("both-videos-finished-$attempt", 3, listOf(first.camera, second.camera))
            val forward = ui.count() ?: fail<Int>("Bước 4: số nguyên ở camera thứ nhất")
            activate(1)
            running(second, 4)
            val reverse = ui.count() ?: fail<Int>("Bước 4: số nguyên ở camera thứ hai")
            resetMeasured(second, status)
            activate(0)
            resetMeasured(first, status)
            log.info("Bước 4: lần {}, đúng chiều {}, ngược chiều {}, mẫu {}", attempt, forward, reverse, sample)
            forward to reverse
        }
    }

    private fun attemptCode(attempt: Int) = if (attempt == 1) batch else
        "TCP" + java.time.ZonedDateTime.now(vietnam).format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))

    private fun sampleCount() = fixture("SAMPLE").toIntOrNull()?.takeIf { it in 1..(Int.MAX_VALUE - 5) }
        ?: blocked(1, "SF_TCPIG_SAMPLE cần số nguyên dương")

    private fun statusField() = EnvConfig.optional("SF_DASH_PIG_STATUS_FIELD")
        ?: blocked(1, "thiếu SF_DASH_PIG_STATUS_FIELD")

    private fun resetMeasured(a: Attempt, status: String) {
        val original = selection()
        confirmation(a, 5, true)
        assertTrue(owned(a, 5).session.stop == null, "Bước 5: chỉ hủy phiên của lượt chạy")
        a.submitted = true
        ui.accept()
        checkReset(original, 5)
        val response = PigCountingApiClient(tokenOf()).use { it.sessions(0) }
        assertEquals(200, response.status, "Bước 5: đọc phiên sau Reset")
        assertEquals("Cancelled", PigCountingSpec.status(response, requireNotNull(a.id), status), "Bước 5: trạng thái phiên hủy")
        assertFalse(sessions(5).any { it.camera == a.camera && it.session.stop == null }, "Bước 5: camera còn phiên chạy")
        a.finished = true
    }

    @Test
    @Tag("TCPIG_007")
    @Tag("NegativeCase")
    @DisplayName("TCPIG_007 Chặn trùng camera và tách phiên cùng lô")
    fun TCPIG_007() {
        open()
        val first = start()
        secondTab()
        select()
        prepare("TCQ$stamp")
        assertTrue(sessions(2).single { it.camera == first.camera && it.session.stop == null }.id == first.id,
            "Bước 2: Đúng phiên đầu")
        val duplicate = guard(first.camera, "TCQ$stamp", 2, first)
        assertTrue(ui.enabled(START), "Bước 2: Phải thử Start")
        ui.press(START)
        assertTrue(ui.waitUntil { ui.visible(fixture("BUSY", 2)) }, "Bước 2: Thông báo camera bận")
        val after = sessions(2).filter { it.camera == first.camera }
        assertTrue(after.none { it.id !in duplicate.before } &&
            after.singleOrNull { it.session.stop == null }?.id == first.id, "Bước 2: Có phiên mới hoặc mất phiên cũ")
        duplicate.finished = true
        activate(0)
        val one = save(first, 3)
        val two = save(start(4), 5)
        openHistory()
        val rows = history.records()
        if (history.totalRows() != rows.size) blocked(6, "Cần đọc thêm trang")
        assertEquals(rows.size, rows.distinctBy { it[0] }.size, "Bước 6: ID duy nhất")
        assertTrue(one.id != two.id && rows.count { it[1] == batch } == 2, "Bước 6: Hai dòng")
        listOf(one, two).forEach { saved ->
            assertTrue(saved.id.matches(Regex("CNT-[0-9]+")), "Bước 6: Mã phiên")
            val row = rows.single { it.first() == saved.id }
            assertEquals(batch, row[1], "Bước 6: Cả hai phiên đúng mã lô")
            checkSaved(row, saved, 6)
        }
    }

    @Test
    @Tag("TCPIG_008")
    @Tag("HappyCase")
    @DisplayName("TCPIG_008 Nhập mã và hủy hộp dừng")
    fun TCPIG_008() {
        open()
        val a = start()
        confirmation(a, 2, false, inspect = true)
        ui.press(fixture("CANCEL", 6))
        assertTrue(ui.waitUntil { !ui.dialogOpen() }, "Bước 6: Đóng hộp")
        running(a, 6)
        val initial = count()
        signal("continue", 6)
        assertTrue(ui.waitUntil { count() > initial }, "Bước 6: Tiếp tục đếm")
        cancel(a, 7)
    }

    @Test
    @Tag("TCPIG_009")
    @Tag("E2ECase")
    @DisplayName("TCPIG_009 Xác minh bấm Stop và gõ đúng mã lô thì phiên dừng và tự lưu: AI Count và giờ kết thúc được chốt, khung STOPPED không còn LIVE; khối tóm tắt hiện đủ thông tin phiên, Diff = AI Count − Expected, AI Count không sửa tay, lý do chênh lệch lưu cùng phiên; phiên vào Counting History với Count Status, box tăng, phiên chênh lệch sinh event Pig Counting mức High.")
    fun TCPIG_009() {
        open()
        val sample = sampleCount()
        val status = statusField()
        measuredSessions(sample) { attempt ->
            if (attempt > 1) {
                navBar.clickMenu(MENU)
                ready()
            }
            log.info("Bước 1: lần thử {} với mẫu {}", attempt, sample)
            val before = boxes(1)
            assertEquals(3, before.size, "Bước 1: ghi đủ ba box")
            val a = start(code = attemptCode(attempt), expected = sample + 5)
            signal("play-$attempt", 2, listOf(a.code))
            val saved = save(a, 2, automatic = true)
            assertTrue(ui.enabled(START) && ui.locked(STOP), "Bước 3: Start mở và Stop khóa")
            assertTrue(ui.visible(a.camera) && ui.dashed() && !ui.visible(fixture("AI_TAG", 3)),
                "Bước 3: giữ mã camera và ROI, bỏ tag AI")
            log.info("Bước 4: lần {}, AI đếm {}, mẫu {}", attempt, saved.session.count, sample)
            saved.session.count to { checkSession(a, saved, before, status) }
        }
    }

    private fun checkSession(a: Attempt, saved: Entry, before: List<Long>, status: String) {
        val session = saved.session
        val end = requireNotNull(session.stop)
        val time = DateTimeFormatter.ofPattern("HH:mm:ss")
        val seconds = Duration.between(session.start, end).seconds
        val difference = session.count - a.expected
        val discrepancy = difference != 0
        val fields = linkedMapOf(fixture("SESSION_LABEL", 4) to saved.id, BATCH to a.code, CAMERA to a.camera,
            DIRECTION to PigCountingPage.INBOUND, EXPECTED to a.expected.toString(), "AI Count" to session.count.toString(),
            "Difference" to difference.toString())
        val times = mapOf("Start Time" to session.start.atZoneSameInstant(vietnam).format(time),
            "Stop Time" to end.atZoneSameInstant(vietnam).format(time), "Duration" to "%02d:%02d".format(seconds / 60, seconds % 60))
        assertEquals(a.expected, saved.expected, "Bước 4: Expected Count của phiên")
        assertEquals(difference, saved.diff, "Bước 4: chênh lệch")
        assertTrue(ui.visible(saved.status), "Bước 4: trạng thái đếm")
        assertColor("#2B7FFF", ui.resultTickColor(), "Bước 4: dấu tick tròn")
        if (discrepancy) {
            assertColor("#FFE2E2", ui.textStyle(saved.status, "background-color"), "Bước 4: nền Discrepancy")
            assertColor("#9F0712", ui.textStyle(saved.status, "color"), "Bước 4: chữ Discrepancy")
            assertColor("#E7000B", ui.differenceColor(), "Bước 4: màu Difference")
        }
        for ((key, expected) in fields + times) {
            assertEquals(expected, ui.resultValue(key).replace('−', '-'), "Bước 4: $key")
        }
        assertTrue(fields.keys.maxOf { requireNotNull(ui.resultX(it)) } < times.keys.minOf { requireNotNull(ui.resultX(it)) },
            "Bước 4: thời gian ở cột phải")
        assertFalse(ui.showsConfidence(), "Bước 4: không có độ tin cậy")
        assertTrue(ui.countStaysReadOnly(), "Bước 4: AI Count không sửa được")
        val reason = if (discrepancy) "Ly do ${a.code}" else null
        if (reason != null) {
            val note = fixture("NOTE", 5)
            ui.fill(note, reason)
            assertEquals(reason, ui.value(note), "Bước 5: nhập lý do")
            ui.press(fixture("SAVE_REASON", 5))
        }
        val reasonField = fixture("REASON_FIELD", 5)
        fun result(step: Int): Pair<String?, String?>? {
            val response = PigCountingApiClient(tokenOf()).use { it.sessions(0) }
            assertEquals(200, response.status, "Bước $step: đọc phiên đã lưu")
            return PigHistorySpec.resultFields(response, saved.id, status, reasonField)
        }
        if (discrepancy) assertTrue(ui.waitUntil { result(5)?.second == reason }, "Bước 5: lý do đã lưu")
        history.openHistory()
        assertTrue(history.waitForTable(), "Bước 6: Counting History")
        val first = history.records().first()
        assertEquals(a.code, first[1], "Bước 6: đúng mã lô")
        checkSaved(first, saved, 6)
        if (end.atZoneSameInstant(vietnam).toLocalDate() != today) blocked(7, "Qua ngày")
        assertEquals(listOf(before[0] + 1, before[1] + session.count, before[2] + (if (discrepancy) 1 else 0)), boxes(7), "Bước 7: ba box")
        val stored = result(7)
        assertEquals(saved.status, stored?.first, "Bước 7: trạng thái")
        assertEquals(reason.orEmpty(), stored?.second.orEmpty(), "Bước 7: lý do")
        if (!discrepancy) return
        navBar.clickMenu("AI Events")
        event(a, 8, true, severity = "High")
    }

    @Test
    @Tag("TCPIG_010")
    @Tag("HappyCase")
    @Tag("partial")
    @DisplayName("TCPIG_010 Hủy và dùng lại mã lô")
    fun TCPIG_010() {
        open()
        val a = start()
        signal("play", 2)
        cancel(a, 4, inspect = true)
        assertEquals(0, count(), "Bước 5: Đếm về 0")
        assertFalse(ui.visible(RUNNING) || ui.visible(LIVE), "Bước 5: Khung chưa về trạng thái nghỉ")
        openHistory()
        val rows = history.records()
        if (rows.size != history.totalRows()) blocked(6, "Chưa đọc đủ History")
        assertFalse(rows.any { it.first() == a.id }, "Bước 6: Còn phiên hủy")
        event(a, 6, false)
        ui.press(SECTION)
        cancel(start(7), 8)
        blocked(6, "Chưa có khóa nối UI event với phiên bị hủy")
    }

    @Test
    @Tag("TCPIG_012")
    @Tag("RecoveryCase")
    @DisplayName("TCPIG_012 Khôi phục sau F5, điều hướng và đăng nhập lại")
    fun TCPIG_012() {
        open()
        val a = start()
        val before = count()
        ui.reload()
        running(a, 2)
        assertTrue(count() >= before, "Bước 2: Số giảm sau F5")
        val next = count()
        navBar.clickMenu("Dashboard")
        assertTrue(ui.waitUntil { ui.currentPath() != PATH }, "Bước 3: Rời trang")
        navBar.clickMenu(MENU)
        running(a, 3)
        assertTrue(count() >= next, "Bước 3: Số giảm")
        navBar.logout()
        open()
        running(a, 4)
        assertTrue(ui.enabled(STOP) && ui.enabled(RESET), "Bước 4: Nút")
        cancel(a, 5)
    }

    @Test
    @Tag("TCPIG_013")
    @Tag("RecoveryCase")
    @DisplayName("TCPIG_013 Tạm dừng khi mất camera và tiếp tục thủ công")
    fun TCPIG_013() {
        open()
        val pause = fixture("PAUSED")
        val resume = fixture("RESUME")
        val a = start()
        signal("play", 1)
        assertTrue(ui.waitUntil { count() > 0 }, "Bước 1: Chưa tăng")
        val warning = fixture("OFFLINE_WARNING", 2)
        signal("staff-on-site", 2)
        val held = count()
        withRecovery("Bước 4: Chưa xác nhận camera Online, cần người tại trại kiểm tra ngay", restore = {
            val reconnected = signal("reconnect", 4, listOf(a.camera))
            timed(reconnected, 60, 4) { cameras(4).any { it.cameraId == a.camera } }
        }) {
            val disconnected = signal("disconnect", 2, listOf(a.camera))
            timed(disconnected, 35, 2) { ui.visible(pause) && ui.visible(warning) }
            val remaining = Duration.between(Instant.now(), disconnected.plusSeconds(40)).toMillis()
            assertTrue(remaining > 0 && !ui.waitUntil(remaining) { count() != held || !ui.visible(pause) },
                "Bước 2: Đếm thay đổi khi tạm dừng")
            event(a, 3, true, disconnected)
        }
        ui.navigate(PATH)
        ready()
        assertTrue(ui.visible(pause) && ui.enabled(resume) && count() == held, "Bước 4: Chờ tiếp tục")
        ui.press(resume)
        running(a, 5)
        signal("continue", 5)
        assertTrue(ui.waitUntil { count() > held }, "Bước 5: Tăng từ mốc cũ")
        val saved = save(a, 6)
        openHistory()
        checkSaved(history.records().first(), saved, 6)
    }

    private fun timed(at: Instant, seconds: Long, step: Int, condition: () -> Boolean) {
        val remaining = Duration.between(Instant.now(), at.plusSeconds(seconds)).toMillis()
        if (remaining <= 0) blocked(step, "Xác nhận hiện trường đến muộn")
        val deadline = System.nanoTime() + remaining * 1_000_000
        assertTrue(ui.waitUntil(remaining) { condition() && System.nanoTime() <= deadline },
            "Bước $step: Trạng thái không đạt trong $seconds giây")
    }

    @Test
    @Tag("TCPIG_016")
    @Tag("SecurityPermissionCase")
    @Tag("partial")
    @DisplayName("TCPIG_016 Operator chỉ xem thiết lập và phiên đếm")
    fun TCPIG_016() {
        open(Role.OPERATOR)
        boxes(1)
        assertTrue(ui.visible(PigCountingHistoryPage.HISTORY), "Bước 1: Tab")
        select()
        prepare()
        val actions = listOf(START, STOP, RESET, fixture("ROI"))
        assertTrue(actions.all(ui::locked), "Bước 3: Khóa thao tác")
        val attempt = guard(fixture("CAMERA"), batch, 3)
        for (action in actions) {
            ui.tryDisabled(action)
            assertFalse(ui.waitUntil(500) { ui.dialogOpen() || ui.visible(RUNNING) }, "Bước 3: Nút khóa có tác dụng")
        }
        assertFalse(sessions(3).any { it.id !in attempt.before && it.camera == fixture("CAMERA") }, "Bước 3: Tạo phiên ngoài quyền")
        attempt.finished = true
        blocked(4, "Chờ body tạo, dừng và hoàn nguyên khi Operator ghi thành công")
    }

    private fun count() = ui.count() ?: fail<Int>("Bước 1: AI Count phải là số nguyên")

    private fun checkSaved(row: List<String>, saved: Entry, step: Int) {
        assertTrue(row[0] == saved.id && row[5] != "–" && row[6].toInt() == saved.expected &&
            row[7].replace(",", "").toInt() == saved.session.count && row[8].replace('−', '-').toInt() == saved.diff &&
            row[9] == saved.status, "Bước $step: Dòng kết quả")
    }

    private fun event(a: Attempt, step: Int, required: Boolean, since: Instant = a.issued, severity: String = "Medium") {
        val offline = step == 3
        val field = if (offline) null else fixture("EVENT_SESSION", step)
        val items = EventApiClient(tokenOf()).use { api ->
            pages(step, { offset -> api.list(mapOf("limit" to 200, "offset" to offset)) },
                { EventResponseSpec.list(it)?.items }, EventResponseSpec::id)
        }
        val matches = items.filter { e ->
            val type = EventResponseSpec.type(e) ?: blocked(step, "Thiếu loại event")
            if (type != (if (offline) "Camera Offline" else MENU)) return@filter false
            val time = EventResponseSpec.time(e) ?: blocked(step, "Thiếu giờ event")
            val camera = EventResponseSpec.camera(e) ?: blocked(step, "Thiếu camera")
            val id = field?.let { EventResponseSpec.string(e, it) ?: blocked(step, "Thiếu ID liên kết") }
            camera == a.camera && (offline || id == a.id) && time >= since.minusSeconds(1) && time <= Instant.now()
        }
        if (required) assertTrue(matches.any {
            EventResponseSpec.severity(it) == severity && EventResponseSpec.status(it) == "New"
        }, "Bước $step: Thiếu $severity New")
        if (step == 6) {
            assertTrue(matches.isEmpty(), "Bước 6: Có sự kiện phiên hủy")
            return
        }
        val codes = matches.map { EventResponseSpec.code(it) ?: blocked(step, "Thiếu mã sự kiện") }
        if (codes.isEmpty()) blocked(step, "Cần khóa liên kết trực tiếp trên UI khi API không cung cấp mã")
        val events = if (step == 8) EventsPage() else EventsPage().open()
        if (step == 8) {
            assertTrue(events.waitForRows(), "Bước 8: bảng AI Events")
            assertTrue(events.scanNewestRows { _, row ->
                row.code in codes && row.values.containsAll(listOf(MENU, severity, "New"))
            } == true, "Bước 8: event Pig Counting High New")
            return
        }
        if (!events.heading() || !events.chooseAllTime()) blocked(step, "Chưa mở được toàn bộ lịch sử")
        val found = events.scanNewestRows { _, row ->
            row.code in codes && (!required || row.values.containsAll(listOf(severity, "New")))
        } ?: blocked(step, "Thiếu trang sự kiện")
        assertEquals(required, found, "Bước $step: Hiển thị trên AI Events")
    }
}

/** Chỉ kết quả đếm sai mới trả về để thử lại. Lỗi API, UI hoặc thiếu điều kiện thoát ngay. */
internal fun measuredCounts(sample: Int, measure: (Int) -> Pair<Int, Int>): Int {
    for (attempt in 1..3) {
        val counts = measure(attempt)
        if (counts == (sample to 0)) return attempt
        if (attempt == 3) assertEquals(sample to 0, counts, "Bước 4: AI Count sau 3 lần thử")
    }
    error("Không xác định số lần thử")
}

internal fun measuredSessions(sample: Int, measure: (Int) -> Pair<Int, () -> Unit>): Int =
    measuredCounts(sample) { attempt ->
        val (count, verify) = measure(attempt)
        verify()
        count to 0
    }
