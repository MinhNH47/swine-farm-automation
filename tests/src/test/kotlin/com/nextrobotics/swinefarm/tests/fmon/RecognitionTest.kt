package com.nextrobotics.swinefarm.tests.fmon

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull
import com.nextrobotics.swinefarm.api.client.MonitoringClient
import com.nextrobotics.swinefarm.api.spec.MonitoringSpec
import com.nextrobotics.swinefarm.api.spec.MonitoringSpec.Entry
import com.nextrobotics.swinefarm.api.spec.ResponseSpec
import com.nextrobotics.swinefarm.pages.fmon.MonitoringLogPage
import com.nextrobotics.swinefarm.pages.fmon.MonitoringVideoPage
import com.nextrobotics.swinefarm.tests.support.leftOf
import java.time.Duration

class RecognitionTest : PassEventSupport() {
    @Test
    @Tag("TCFMON_007") @Tag("HappyCase")
    @DisplayName("TCFMON_007 Recent recognitions chỉ có tối đa 5 lượt mới nhất của camera đang chọn, Loại đúng màu, khớp Access Log; Refresh tải lại")
    fun TCFMON_007() {
        open()
        val camera = camera()
        select(camera = camera)
        val response = assertOk(api { logPage(code) }, 3, "access-log của camera")
        if ((ResponseSpec.total(response.json) ?: entries(3).count { it.camera == code }) <= MonitoringClient.RECENT) blocked(3, "cần sáu lượt cùng camera")
        independently(
            {
                assertTrue(view.shows(MonitoringVideoPage.RECENT), "Bước 2: tiêu đề")
                assertColor(BLUE, video.pulse(), "Bước 2: icon nhịp")
                assertColor(GRAY_TEXT, video.refreshColor(), "Bước 2: Refresh")
                assertTrue(leftOf(video.recentTitleBox(), video.refreshBox()), "Bước 2: Refresh ở góc phải của khối")
            },
            { whileSteady(3) { _, _ -> assertRecentRows() } },
            {
                val request = video.refresh(MonitoringClient.LOG)
                assertNotNull(request, "Bước 5: Refresh gửi GET nhật ký")
                assertEquals(listOf(MonitoringClient.SERVICE, code), listOf(request.query["service"], request.query["cameraId"]), "Bước 5: service, cameraId")
                assertEquals(200, request.status, "Bước 5: mã trả về")
            },
            { whileSteady(6) { _, _ -> assertRecentInLog(camera, 6) } },
            ::finishWithBlockers,
        )
    }

    /** Khối nhận dạng gần đây và API đọc sát nhau, để cùng một lượt mới nhất. */
    private fun assertRecentRows() {
        val shown = fullRecent()
        val recent = video.recent(types)
        val newest = entries(4, true).sortedByDescending { it.at }
        independently(
            {
                assertEquals(MonitoringClient.RECENT, recent.size, "Bước 3: số dòng")
                recent.zip(newest).forEach { (row, entry) -> assertRecent(row, entry, 3) }
            },
            {
                assertTrue(shown.map { it.comparable() } == newest.map { it.key(4).comparable() },
                    "Bước 4: 5 dòng khớp 5 lượt mới nhất của API, mới nhất ở trên (không in dữ liệu)")
            },
        )
    }

    private fun fullRecent(): List<List<String>> {
        view.waitUntil(OPEN_LIMIT) { recentKeys().size == MonitoringClient.RECENT }
        return recentKeys()
    }

    /** Đọc lại khối nhận dạng gần đây ngay trước khi sang Access Log, vì có thể đã có lượt mới từ bước 3. */
    private fun assertRecentInLog(camera: Camera, step: Int) {
        view.openLive()
        select(step, camera = camera)
        val shown = fullRecent()
        openLog(step)
        val rows = walk().first(MonitoringClient.RECENT) { it.text(MonitoringLogPage.CAMERA) == code }
            ?: blocked(step, "đã đọc ${MonitoringLogWalk.MAX_PAGES} trang, chưa đủ ${MonitoringClient.RECENT} lượt của $code")
        assertTrue(rows.map { it.key() } == shown, "Bước $step: 5 dòng mới nhất của camera ở Access Log trùng danh sách (không in dữ liệu)")
    }

    private fun assertRecent(row: MonitoringVideoPage.Recent, entry: Entry, step: Int) {
        assertTrue(row.photo, "Bước $step: ảnh nhỏ")
        assertTrue(row.clock?.monospace == true, "Bước $step: giờ chữ đơn cách")
        assertColor(GRAY_TEXT, row.clock?.color, "Bước $step: giờ")
        val kind = Kind.entries.firstOrNull { label(it) == row.key.last() }
        assertNotNull(kind, "Bước $step: dòng có một trong 3 nhãn Loại")
        (TYPE_COLORS[kind] ?: unclearColors)?.let { assertPaint(it, row.style, "Bước $step: nhãn Loại của lượt ${kind.result}") }
        // Lượt của hồ sơ hết hạn, bị khóa cũng không có nhãn đã đăng ký; TC chưa nêu dòng đó ghi tên hay không.
        if (kind == Kind.REGISTERED) assertTrue(row.key.first() == entry.person, "Bước $step: tên hồ sơ (không in dữ liệu)")
        else if (entry.person.isEmpty()) assertNobody(row.key.first(), step, "dòng nhận dạng gần đây")
    }

    private val unclearColors by lazy { devTexts("SF_TCFMON_UNCLEAR_RECENT_COLORS", 3, "màu nền, chữ của Loại không xác định ở Recent recognitions") }

    @Test
    @Tag("TCFMON_008") @Tag("AccuracyAcceptanceCase")
    @DisplayName("TCFMON_008 Người thật qua camera: có hồ sơ ra Approved không event, chưa đăng ký ra Denied event Critical, đeo khẩu trang ra Unknown event Medium; dòng và box tự tăng")
    fun TCFMON_008() {
        requirePeople()
        val known = registered(person)
        val unknown = nobody(Kind.STRANGER)
        open()
        select(active = true)
        val boxes = Boxes(1)
        val old = eventIds(1)
        val alone = observePass(2, "person-a", "Người A có hồ sơ Active đi vào vùng hoạt động, đứng 3 giây rồi đi ra", listOf(known)).entries.single()
        val stranger = observePass(3, "person-b", "Người B chưa đăng ký đi vào vùng, thấy rõ mặt, rồi đi ra", listOf(unknown)).entries.single()
        val together = observePass(4, "a-and-b", "Người A và người B cùng đi vào vùng rồi cùng đi ra", listOf(known, unknown)).entries
        val masked = observePass(5, "masked", "Người A đeo khẩu trang đi vào vùng rồi đi ra", listOf(nobody(Kind.UNCLEAR))).entries.single()

        independently(
            { boxes.assertGrown(mapOf(SIGHTINGS to 5, REGISTERED to 2, STRANGERS to 2), 6) },
            {
                openLog(7)
                (listOf(alone, stranger, masked) + together).forEach { entry -> whileRowsSteady(7) { assertLogged(entry, 7) } }
            },
            {
                val denied = listOf(stranger, together.single { it.result == Kind.STRANGER.result })
                val ids = assertEvents(old, denied.map { it to CRITICAL } + (masked to MEDIUM), 8)
                val events = openEvents(8)
                ids.zip(listOf(CRITICAL, CRITICAL, MEDIUM)).forEach { (id, severity) -> assertListed(events, id, severity, 8) }
                ids.take(denied.size).forEach { assertEventPhoto(events, it, 8) }
            },
            ::finishWithBlockers,
        )
    }

    /** Dòng của lượt mới ở Access Log: Loại, kết quả đúng cặp, lý do đúng nhóm người, có ảnh bằng chứng. */
    private fun assertLogged(entry: Entry, step: Int) {
        val row = rowOf(entry, step)
        val kind = Kind.entries.firstOrNull { label(it) == typeOf(entry, step) }
        assertNotNull(kind, "Bước $step: Loại của lượt")
        val name = row.text(MonitoringLogPage.PERSON)
        if (kind == Kind.REGISTERED) assertTrue(name == person, "Bước $step: tên hồ sơ của lượt Approved (không in dữ liệu)")
        else assertNobody(name, step, "lượt ${kind.result}")
        val reason = when (kind) {
            Kind.REGISTERED -> listOf("Recognised by FaceID")
            Kind.STRANGER -> devTexts("SF_TCFMON_STRANGER_REASON", step, "lý do của người chưa đăng ký")
            Kind.UNCLEAR -> devTexts("SF_TCFMON_MASK_REASON", step, "lý do của người đeo khẩu trang")
        }
        reason?.let { assertEquals(it.single(), row.text(MonitoringLogPage.REASON), "Bước $step: lý do của lượt ${kind.result}") }
        assertEvidence(row, kind.result, step)
    }

    @Test
    @Tag("TCFMON_014") @Tag("AccuracyAcceptanceCase")
    @DisplayName("TCFMON_014 Kiểm tâm mặt ngoài vùng và ngưỡng ba khung")
    fun TCFMON_014() {
        open()
        select(active = true)
        val baseline = numbers(1)
        val ids = entries(1, true).map { it.id }
        view.draw()
        val zone = com.nextrobotics.swinefarm.pages.fmon.ActiveZonePage()
        assertTrue(zone.waitUntil { zone.photo.loaded() && zone.count() >= 3 }, "Bước 1: vùng đã lưu")
        val middle = zone.point(.5, .5) ?: blocked(1, "thiếu kích thước ảnh")
        if (MonitoringSpec.minFrames(api { this.zone(code) }) != 3 || (0 until zone.count()).any { zone.center(it).x > middle.x }) blocked(1, "cần vùng trái và 3 khung")
        zone.click(com.nextrobotics.swinefarm.pages.fmon.ActiveZonePage.CLOSE)
        assertTrue(numbers(1) == baseline && entries(1, true).map { it.id } == ids, "Bước 1: mốc ổn định")
        requireConfig(checkpointKey)
        val initial = video.recent(types).map { it.key }
        for (step in 2..3) {
            val action = if (step == 2) "A qua nửa phải" else "A lướt nhanh qua mép vùng"
            assertTrue(video.recent(types).map { it.key } == initial, "Bước $step: không có lượt ngoài mốc")
            val request = requestAction("outside-$step", listOf(action, "Xác nhận sau khi rời khung, ghi mốc vào."))
            val until = System.nanoTime() + Duration.ofMinutes(10).toNanos()
            var confirmed = false
            while (!confirmed && System.nanoTime() < until) {
                assertTrue(video.recent(types).map { it.key } == initial && view.values() == baseline,
                    "Bước $step: không thêm dòng hoặc tăng box")
                confirmed = checkpoints().await(request, Duration.ofMillis(100)) != null
            }
            if (!confirmed) blocked(step, "thiếu xác nhận người tại camera")
            assertTrue(!view.waitUntil(5000) { video.recent(types).map { it.key } != initial || view.values() != baseline },
                "Bước $step: không thêm lượt sau khi người rời khung")
            assertTrue(entries(step, true).map { it.id } == ids, "Bước $step: không thêm lượt")
        }
        assertTrue(video.recent(types).map { it.key } == initial && numbers(4) == baseline, "Bước 4: mốc chưa đổi")
        pass(4, "A đứng trong vùng 3 giây rồi ra", listOf(person))
        assertEquals(baseline.first() + 1, numbers(5).first(), "Bước 5: tổng tăng một")
        blocked(3, "thiếu nguồn đối chứng tâm mặt và số khung xử lý liên tiếp")
    }

    @Test
    @Tag("TCFMON_019") @Tag("HappyCase")
    @DisplayName("TCFMON_019 Receiving tự cập nhật lượt đầu, badge và tổng")
    fun TCFMON_019() {
        open()
        camera(active = true)
        openLog()
        assertNotNull(table.badge(), "Bước 1: ghi được badge trước khi vào")
        pass(3, "A đi qua vùng rồi ra", listOf(person), true)
    }

    private companion object {
        val TYPE_COLORS = mapOf(
            Kind.REGISTERED to listOf("#DCFCE7", "#016630"),
            Kind.STRANGER to listOf("#FFE2E2", "#9F0712"),
        )
    }
}
