package com.nextrobotics.swinefarm.tests.fmon

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import com.nextrobotics.swinefarm.api.client.MonitoringClient
import com.nextrobotics.swinefarm.api.spec.MonitoringSpec.Entry
import com.nextrobotics.swinefarm.pages.fmon.MonitoringVideoPage
import java.time.Duration
import java.time.Instant

class RecognitionTest : MonitoringSupport() {
    @Test
    @Tag("TCFMON_007") @Tag("HappyCase")
    @DisplayName("TCFMON_007 Năm lượt gần nhất đúng camera sau Refresh")
    fun TCFMON_007() {
        open()
        select()
        assertTrue(view.shows(MonitoringVideoPage.RECENT), "Bước 2: tiêu đề")
        assertColor(BLUE, video.pulse(), "Bước 2: icon nhịp")
        assertColor("#6A7282", video.refreshColor(), "Bước 2: Refresh")
        val recent = video.recent(types)
        val before = numbers(3)
        val rows = entries(4, true)
        if (entries(4).count { it.camera == code } < 6) blocked(3, "cần sáu lượt cùng camera")
        assertEquals(5, recent.size, "Bước 3: năm lượt")
        recent.forEach {
            val registered = it.key.last() == types.first()
            assertTrue(it.photo && it.clock?.monospace == true && (registered || it.key.first() == UNKNOWN), "Bước 3: ảnh, giờ và tên")
            assertColor("#6A7282", it.clock?.color, "Bước 3: giờ")
            assertPaint(if (registered) listOf("#DCFCE7", "#016630") else listOf("#FFE2E2", "#9F0712"), it.style, "Bước 3: Loại")
        }
        val expected = rows.map { it.key() }
        assertTrue(rows.zipWithNext().all { it.first.at >= it.second.at } && expected == recent.map { it.key }, "Bước 4: lượt mới nhất trước")
        clearNetwork()
        val request = video.refresh(MonitoringClient.LOG)
        assertRefreshGet(5)
        assertTrue(request?.status == 200 && request.query["service"] == MonitoringClient.SERVICE &&
            request.query["cameraId"] == code, "Bước 5: Refresh đúng service và camera")
        assertTrue(entries(5, true).map { it.id } == rows.map { it.id } && before == numbers(5), "Bước 5: giữ mốc lượt khi pipeline dừng")
        openLog(6)
        filterCamera(6)
        assertTrue(table.rows().take(5).map { it.key() } == expected, "Bước 6: khớp nhật ký")
        blocked(2, "chưa đo vị trí Refresh và đối chiếu ảnh từng lượt")
    }

    private fun pass(step: Int, instruction: String, names: List<String>, logTab: Boolean = false): List<Entry> {
        requireConfig(checkpointKey)
        val base = entries(step, true)
        val document = view.documentIdentity()
        val before = numbers(step)
        val badge = if (logTab) table.badge() ?: blocked(step, "thiếu badge") else null
        val observations = mutableListOf<Pair<Instant, List<List<String>>>>()
        fun visibleKeys(): List<List<String>> = if (logTab) {
            table.rows().take(5).map { it.key() + it.text("CAMERA") }
        } else video.recent(types).map { it.key }
        val initial = visibleKeys()
        val expected = names.map { it to types[if (it == UNKNOWN) 1 else 0] }
        fun sample() {
            val keys = visibleKeys()
            if (keys != initial && view.values().firstOrNull() == before.first() + names.size &&
                (badge == null || table.badge() == badge + names.size)
            ) observations += Instant.now() to keys
        }
        val request = requestAction("pass-$step", listOf(instruction, "Ghi giờ vào vùng, xác nhận sau khi rời."))
        val limit = System.nanoTime() + Duration.ofMinutes(10).toNanos()
        var entered: Instant? = null
        while (entered == null && System.nanoTime() < limit) {
            sample()
            entered = checkpoints().await(request, Duration.ofMillis(100))
        }
        val start = entered ?: blocked(step, "thiếu xác nhận người tại camera")
        val end = start.plusSeconds(5)
        val left = Duration.between(Instant.now(), end).toMillis()
        if (left > 0) view.waitUntil(left) {
            sample()
            Instant.now() >= end
        }
        val current = entries(step, true)
        val added = arrivals(base, current)
        assertTrue(added.size == names.size && added.all { it.at in start.truncatedTo(java.time.temporal.ChronoUnit.SECONDS)..end } &&
            added.map { it.person to it.type }.sortedBy { it.first } == expected.sortedBy { it.first }, "Bước $step: đúng người và số lượt mới")
        val expectedKeys = added.map { if (logTab) it.key() + it.camera else it.key() }
        val shifted = (expectedKeys + initial).take(5)
        if (shifted == initial) blocked(step, "không phân biệt lượt cùng giây khi cửa sổ không đổi")
        assertTrue(observedOnTime(observations, shifted, start), "Bước $step: dòng đúng giờ, camera và số mới trong 5 giây")
        assertTrue(visibleKeys() == shifted && view.documentIdentity() == document, "Bước $step: thứ tự lượt, không tải lại")
        return added
    }

    @Test
    @Tag("TCFMON_008") @Tag("AccuracyAcceptanceCase")
    @DisplayName("TCFMON_008 Nhận diện A, B, cả hai và người đeo khẩu trang")
    fun TCFMON_008() {
        open()
        select(active = true)
        val before = numbers(1)
        val all = pass(2, "A vào 3 giây rồi ra", listOf(person)) +
            pass(3, "B vào rồi ra", listOf(UNKNOWN)) +
            pass(4, "A và B cùng vào rồi ra", listOf(person, UNKNOWN)) +
            pass(5, "A đeo khẩu trang vào rồi ra", listOf(UNKNOWN))
        assertEquals(listOf(5, 2, 3), numbers(6).zip(before) { x, y -> x - y }.take(3), "Bước 6: mức tăng")
        openLog(7)
        val rows = table.rows().take(5)
        assertTrue(rows.map { it.key() } == entries(7, true).also { actual ->
            assertTrue(actual.map { it.id }.sorted() == all.map { it.id }.sorted(), "Bước 7: năm ID mới")
        }.map { it.key() }, "Bước 7: năm lượt mới")
        rows.forEachIndexed { i, row ->
            val registered = row.text("PERSON") == person
            val reason = when {
                i == 0 -> requireConfig("SF_TCFMON_MASK_REASON")
                registered -> "Recognised by FaceID"
                else -> "Face not recognised"
            }
            assertTrue(row.text("CAMERA") == code && row.text("RESULT") == (if (registered) "Approved" else "Unknown") &&
                row.text("REASON") == reason && table.hasEye(row) && !table.lockedEye(row), "Bước 7: kết quả, lý do và mắt")
        }
        blocked(7, "cần đối chiếu nội dung ảnh từng lượt")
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
        if (zone.frames() != "3" || (0 until zone.count()).any { zone.center(it).x > middle.x }) blocked(1, "cần vùng trái và 3 khung")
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
        assertEquals(numbers(1).first(), table.badge(), "Bước 1: badge trước khi vào")
        pass(3, "A đi qua vùng rồi ra", listOf(person), true)
    }
}

internal fun arrivals(before: List<Entry>, after: List<Entry>) = after.filter { row -> before.none { it.id == row.id } }

internal fun observedOnTime(samples: List<Pair<Instant, List<List<String>>>>, expected: List<List<String>>, start: Instant) =
    samples.any { (at, keys) -> at in start..start.plusSeconds(5) && keys == expected }
