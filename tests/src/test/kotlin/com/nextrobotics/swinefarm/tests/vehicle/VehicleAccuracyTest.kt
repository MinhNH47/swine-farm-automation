package com.nextrobotics.swinefarm.tests.vehicle

import com.nextrobotics.swinefarm.api.spec.VehicleLogSpec
import com.nextrobotics.swinefarm.api.spec.VehicleWhitelistSpec
import com.nextrobotics.swinefarm.core.utils.TimeText
import com.nextrobotics.swinefarm.pages.vehicle.VehicleLogPage
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull
import java.nio.file.Files
import java.nio.file.Path
import java.time.Duration
import java.time.Instant

/** Dev phát video xe đi qua: đếm lượt và so mốc giờ với bảng của quan sát viên. */
@Tag("TCVEH") @Tag("partial")
class VehicleAccuracyTest : VehiclePassSupport() {

    @Test
    @Tag("TCVEH_052") @Tag("EdgeCase")
    @DisplayName("TCVEH_052 Mỗi xe chỉ tạo 1 lượt khi dừng 60 giây hoặc lùi; người đi bộ không tạo lượt")
    fun TCVEH_052() {
        val area = flowGate()
        val plate = flowPlate()
        openFlow(area)
        openLog()
        val before = turns(area, 1)
        val start = badge(1)
        var badge = start
        GROUPS.forEachIndexed { index, (scenario, added) ->
            val step = index + 2
            repeat(PASSES) { turn -> observeTurn(area, plate, step, turn + 1, scenario, added > 0) }
            val expected = badge + added
            assertTrue(vehicle.waitUntil(EVENT_WINDOW) { badge(step) == expected }, "Bước $step: badge sau $PASSES lượt $scenario đạt $expected")
            vehicle.waitUntil(LIVE_LIMIT) { badge(step) > expected }
            assertEquals(expected, badge(step), "Bước $step: không có dòng thừa sau $PASSES lượt")
            badge = expected
        }
        val fresh = turns(area, 6).filterNot(before::contains)
        assertEquals(badge - start, fresh.size, "Bước 6: số lượt mới trên API bằng số badge tăng thêm")
    }

    private fun observeTurn(area: Gate, plate: String, step: Int, turn: Int, scenario: String, vehicleExpected: Boolean) {
        var observed = emptyList<Pair<String?, Instant>>()
        for (attempt in 1..ATTEMPTS) {
            val before = turns(area, step)
            confirm(step, "group-$step-turn-$turn-attempt-$attempt",
                listOf(plate, "$OTHERS_STOPPED. Lượt $turn/$PASSES: $scenario. Xác nhận khi đã rời hẳn khu vực"))
            vehicle.waitUntil(EVENT_WINDOW) {
                observed = turns(area, step).filterNot(before::contains)
                observed.isNotEmpty()
            }
            val correct = if (vehicleExpected) {
                observed.singleOrNull()?.first?.let { VehicleWhitelistSpec.samePlate(it, plate) } == true
            } else observed.isEmpty()
            if (correct) return
        }
        assertTrue(false, "Bước $step: lượt $turn không có kết quả đúng sau $ATTEMPTS lần")
    }

    private fun badge(step: Int): Int {
        val count = accessLog.badgeCount()
        assertNotNull(count, "Bước $step: badge có số")
        return count
    }

    /** Biển số và giờ của từng dòng nhật ký, theo request ở Data input. */
    private fun turns(area: Gate, step: Int): List<Pair<String?, Instant>> =
        VehicleLogSpec.entries(assertOk(api { log(LOG_LIMIT, area.areaId) }, step, "API nhật ký"))
            .map { it.plate to (it.time ?: blocked(step, "có dòng nhật ký chưa nhận ra giờ trong response")) }

    @Test
    @Tag("TCVEH_055") @Tag("AccuracyAcceptanceCase")
    @DisplayName("TCVEH_055 Nhật ký có đủ 8 mốc giờ của 2 lượt; 4 mốc đối chiếu lệch tối đa 30 giây so với video")
    fun TCVEH_055() {
        val marks = requireConfig("SF_TCVEH_LOG_MARKS").split('|').map(String::trim)
        if (marks.size != MARK_COUNT) blocked(3, "SF_TCVEH_LOG_MARKS cần đủ $MARK_COUNT tên trường")
        val table = Path.of(requireConfig("SF_TCVEH_OBSERVER_FILE"))
        val area = flowGate()
        val plate = flowPlate()
        openFlow(area)
        val (first) = (1..2).map { turn ->
            pass(area, plate, 1, "video-$turn", "Phát video lượt $turn, đồng hồ trên hình đã đồng bộ giờ máy chủ. $FULL_PASS", sameVehicle = turn > 1)
        }
        fun logged(step: Int) = entries(area, first, step, API_ROWS).sortedBy { it.time }
        assertTrue(vehicle.waitUntil(OPEN_LIMIT) { logged(1).size >= 2 }, "Bước 1: 2 lượt được ghi")
        assertEquals(2, logged(1).size, "Bước 1: mỗi lượt 1 dòng nhật ký")

        confirm(2, "observer", listOf(
            "Quan sát viên ghi bảng đối chiếu vào $table, UTF-8, dòng đầu là tiêu đề:", ObserverTable.header(),
            "Mỗi lượt một dòng, giờ dạng ${ObserverTable.TIME_FORMAT}. Chỉ xác nhận sau khi đã lưu tệp",
        ), OBSERVER_LIMIT)
        if (!Files.isRegularFile(table)) blocked(2, "không có tệp ở SF_TCVEH_OBSERVER_FILE")
        val observed = ObserverTable.parse(Files.readString(table)) ?: blocked(2, "bảng đối chiếu thiếu mốc hoặc sai dạng giờ")
        if (observed.size != 2) blocked(2, "bảng đối chiếu cần đúng 2 lượt, đang có ${observed.size}")

        val entries = logged(3)
        assertEquals(2, entries.size, "Bước 3: API có 2 lượt")
        val times = entries.mapIndexed { turn, entry ->
            assertEquals(emptyList<String>(), marks.filter { entry.value(it).isNullOrBlank() }, "Bước 3: mốc giờ còn thiếu của lượt ${turn + 1}")
            marks.map { TimeText.parseInstant(entry.value(it).orEmpty()) ?: blocked(3, "chưa nhận ra dạng giờ của trường $it") }
        }
        assertEquals(emptyList<String>(), ObserverTable.tooFar(observed, times.map { it.slice(OBSERVED) }, LIMIT), "Bước 4: mốc lệch quá 30 giây")
        assertRows(first, entries)
        finishWithBlockers()
    }

    private fun assertRows(pass: Pass, entries: List<VehicleLogSpec.Entry>) {
        openLog(5)
        val rows = entries.map { entry -> accessLog.rows().firstOrNull { isRowOf(it, pass, entry) } }
        assertTrue(null !in rows, "Bước 5: bảng có 2 dòng, giờ khớp API")
        val spray = devTexts("SF_TCVEH_LOG_SPRAY_SECONDS", 5, "tên trường số giây phun khử trùng")?.first()
        val isolation = devTexts("SF_TCVEH_LOG_ISOLATION_SECONDS", 5, "tên trường số giây cách ly")?.first()
        val column = extraColumns(5)?.last()
        fun shown(entry: VehicleLogSpec.Entry, field: String): String =
            formatted(entry.value(field)?.toDoubleOrNull()?.toInt() ?: blocked(5, "response không có trường số $field"))
        rows.filterNotNull().zip(entries).forEach { (row, entry) ->
            if (spray != null) assertEquals(shown(entry, spray), row.first(VehicleLogPage.DISINFECTION), "Bước 5: thời lượng phun")
            if (isolation != null && column != null) assertTrue(shown(entry, isolation) in row.text(column), "Bước 5: thời gian cách ly ghi ${row.text(column)}")
        }
    }

    private companion object {
        const val PASSES = 10
        const val MARK_COUNT = 8

        /** Vị trí 4 mốc của quan sát viên trong SF_TCVEH_LOG_MARKS. */
        val OBSERVED = listOf(0, 3, 6, 7)
        val LIMIT: Duration = Duration.ofSeconds(30)
        const val ATTEMPTS = 3
        val OBSERVER_LIMIT: Duration = Duration.ofMinutes(30)
        val GROUPS = listOf(
            "xe dừng giữa vùng 60 giây rồi đi tiếp" to PASSES,
            "xe tiến vào, lùi ra rồi tiến lại" to PASSES,
            "xe tải đi qua" to PASSES,
            "người đi bộ qua vùng" to 0,
        )
    }
}
