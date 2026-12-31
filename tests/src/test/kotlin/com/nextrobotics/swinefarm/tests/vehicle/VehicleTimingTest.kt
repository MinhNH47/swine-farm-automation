package com.nextrobotics.swinefarm.tests.vehicle

import com.nextrobotics.swinefarm.api.spec.EventResponseSpec
import com.nextrobotics.swinefarm.api.spec.VehicleLogSpec
import com.nextrobotics.swinefarm.pages.common.AccessLogPage.Row
import com.nextrobotics.swinefarm.pages.vehicle.VehicleGatePage.Step
import com.nextrobotics.swinefarm.pages.vehicle.VehicleLogPage
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import java.time.Instant

/** Lượt liên tiếp dùng cùng một xe, phân biệt bằng giờ phát, mốc ghi nhật ký và mã event. */
@Tag("TCVEH") @Tag("partial")
class VehicleTimingTest : VehiclePassSupport() {
    private data class Turn(
        val pass: Pass,
        val entry: VehicleLogSpec.Entry,
        val decision: String,
        val spray: IntRange,
        val isolation: Int? = null,
        val reason: Reason = Reason.DISINFECTION,
    )

    @Test
    @Tag("TCVEH_054") @Tag("EdgeCase")
    @DisplayName("TCVEH_054 Phun ngắt không quá 10 giây được cộng thời gian, ngắt lâu hơn không cộng")
    fun TCVEH_054() {
        val area = flowGate()
        val plate = flowPlate()
        openFlow(area)
        val first = pass(area, plate, 2, "luot-1",
            "$WASHED; phun 35 giây, ngắt 8 giây, phun tiếp 30 giây; $ISOLATED. Xác nhận lúc xe rời khu cách ly",
            distinctTurn = true)
        val approved = completed(first, APPROVED, 60..73, step = 3, limit = API_ROWS)
        val second = pass(area, plate, 4, "luot-2",
            "Xe đã rời hẳn khu vực rồi vào lại. $WASHED; phun 35 giây, ngắt 20 giây, phun tiếp 30 giây; dừng trước khu cách ly. Xác nhận lúc phiên đóng",
            sameVehicle = true, distinctTurn = true)
        val denied = completed(second, DENIED, 0..59, step = 5, limit = API_ROWS)
        checkTurns(listOf(approved, denied), 6, 7, 8, API_ROWS)
    }

    @Test
    @Tag("TCVEH_063") @Tag("EdgeCase")
    @DisplayName("TCVEH_063 Chỉ tính thời gian phun khử trùng sau khi xe đã dừng hẳn")
    fun TCVEH_063() {
        val area = flowGate()
        val plate = flowPlate()
        openFlow(area)
        val rolling = observeZero(area, plate, 2, "luot-1-lan-banh", 25,
            "$WASHED; bắt đầu phun và vẫn lăn bánh 25 giây. Xác nhận mốc xe dừng hẳn rồi tiếp tục phun 40 giây")
        val first = pass(area, plate, 3, "luot-1-xong",
            "Lượt 1 phun tiếp đủ 40 giây kể từ khi dừng, dừng lượt trước khu cách ly. Xác nhận lúc phiên đóng",
            previous = rolling)
        val denied = completed(first, DENIED, 0..40, step = 3)
        val second = pass(area, plate, 4, "luot-2",
            "Xe đã rời hẳn khu vực rồi vào lại. $WASHED; phun liên tục 95 giây, xe lăn bánh 25 giây đầu, dừng 70 giây; $ISOLATED. Xác nhận lúc xe rời khu cách ly",
            sameVehicle = true, distinctTurn = true)
        val approved = completed(second, APPROVED, 60..70, step = 4)
        checkTurns(listOf(denied, approved), 5, 6, 7)
    }

    @Test
    @Tag("TCVEH_064") @Tag("EdgeCase")
    @DisplayName("TCVEH_064 Có người đứng cạnh xe chưa phun thì không tính giờ, kể cả khi chưa vẽ vùng khử trùng")
    fun TCVEH_064() {
        val area = flowGate(sprayZone = false)
        val plate = flowPlate()
        openFlow(area)
        val first = observeZero(area, plate, 2, "luot-1", 65,
            "$WASHED; xe dừng 65 giây trong nhà khử trùng, một người đứng cạnh, không phun. Dừng trước khu cách ly, xác nhận mốc xe rời nhà khử trùng")
        val denied = completed(first, DENIED, 0..0, step = 3)
        val beforeSpray = observeZero(area, plate, 4, "luot-2-truoc-phun", 20,
            "Xe đã rời hẳn khu vực rồi vào lại. $WASHED; một người đứng cạnh xe đã dừng 20 giây, chưa phun. Xác nhận mốc bắt đầu phun rồi phun 70 giây",
            sameVehicle = true)
        val second = pass(area, plate, 4, "luot-2-xong",
            "Lượt 2 phun đủ 70 giây; $ISOLATED. Xác nhận lúc xe rời khu cách ly",
            previous = beforeSpray)
        val approved = completed(second, APPROVED, 60..70, step = 4)
        checkTurns(listOf(denied, approved), 5, 6, 7)
    }

    @Test
    @Tag("TCVEH_065") @Tag("EdgeCase")
    @DisplayName("TCVEH_065 Đúng mốc 60 giây khử trùng và 120 giây cách ly thì đạt, thiếu 1 giây thì không đạt")
    fun TCVEH_065() {
        val area = flowGate()
        val plate = flowPlate()
        openFlow(area)
        val first = pass(area, plate, 2, "luot-1",
            "Chỉ dùng công cụ giả lập. $WASHED; phun 60 giây, cách ly 120 giây. Xác nhận lúc xe rời khu cách ly",
            distinctTurn = true)
        val approved = completed(first, APPROVED, 60..60, 120, step = 2)
        val second = pass(area, plate, 3, "luot-2",
            "Chỉ dùng công cụ giả lập. Xe đã rời hẳn khu vực rồi vào lại. $WASHED; phun 59 giây, dừng trước khu cách ly. Xác nhận lúc phiên đóng",
            sameVehicle = true, distinctTurn = true)
        val sprayFailed = completed(second, DENIED, 59..59, step = 3)
        val third = pass(area, plate, 4, "luot-3",
            "Chỉ dùng công cụ giả lập. Xe đã rời hẳn khu vực rồi vào lại. $WASHED; phun 60 giây, cách ly 119 giây. Xác nhận lúc xe rời khu cách ly",
            sameVehicle = true, distinctTurn = true)
        val isolationFailed = completed(third, DENIED, 60..60, 119, step = 4, reason = Reason.ISOLATION)
        checkTurns(listOf(approved, sprayFailed, isolationFailed), 5, 6, 7, compareIsolation = true)
    }

    private fun observeZero(
        area: Gate, plate: String, step: Int, label: String, duration: Long, scenario: String, sameVehicle: Boolean = false,
    ): Pass {
        val actual = actualLabel(step)
        val samples = mutableListOf<Pair<Instant, Int>>()
        val pass = pass(area, plate, step, label, scenario, sameVehicle = sameVehicle, distinctTurn = true, observe = {
            if (actual != null && plate in gate.plateLines()) {
                seconds(gate.stepValue(Step.DISINFECTION, actual))?.let { samples += Instant.now() to it }
            }
        })
        if (actual != null) {
            val observed = samples.filter { (at, _) -> at.isAfter(pass.done.minusSeconds(duration)) && at.isBefore(pass.done) }
            val span = observed.firstOrNull()?.first?.let { java.time.Duration.between(it, observed.last().first).seconds } ?: 0L
            if (span < duration - 5) block("Bước $step thiếu mẫu thời gian thực tế trong giai đoạn chưa được tính giờ")
            assertTrue(observed.all { it.second == 0 }, "Bước $step: thời gian thực tế không tăng trong giai đoạn chưa đủ điều kiện")
        }
        return pass
    }

    private fun completed(
        pass: Pass, decision: String, spray: IntRange, isolation: Int? = null, step: Int,
        limit: Int = LATEST_ROWS, reason: Reason = Reason.DISINFECTION,
    ): Turn {
        val entry = entryOf(pass.area, pass, step, limit)
        assertStep(Step.DISINFECTION, if (decision == DENIED && reason == Reason.DISINFECTION) Outcome.FAILED else Outcome.PASSED,
            step, checkColor = false)
        actualLabel(step)?.let { label ->
            assertTrue(vehicle.waitUntil { seconds(gate.stepValue(Step.DISINFECTION, label))?.let { it in spray } == true },
                "Bước $step: thời gian phun thực tế trong khoảng $spray giây")
        }
        if (isolation != null) {
            assertStep(Step.ISOLATION, if (decision == APPROVED) Outcome.PASSED else Outcome.FAILED, step, checkColor = false)
            actualLabel(step)?.let { label ->
                assertTrue(vehicle.waitUntil { seconds(gate.stepValue(Step.ISOLATION, label)) == isolation },
                    "Bước $step: thời gian cách ly thực tế $isolation giây")
            }
        }
        return Turn(pass, entry, decision, spray, isolation, reason)
    }

    private fun actualLabel(step: Int): String? =
        devTexts("SF_TCVEH_EN_ACTUAL_DURATION", step, "nhãn thời lượng thực tế trong thẻ giám sát", 1)?.single()

    private fun checkTurns(
        turns: List<Turn>, logStep: Int, eventStep: Int, apiStep: Int,
        limit: Int = LATEST_ROWS, compareIsolation: Boolean = false,
    ) {
        openLog(logStep)
        val snapshots = turns.map { turn ->
            val rows = accessLog.rows().filter { isRowOf(it, turn.pass, turn.entry) }
            assertEquals(1, rows.size, "Bước $logStep: mỗi lượt có đúng một dòng theo biển và giờ")
            rows.single().also { row ->
                assertRow(row, logStep, mapOf(VehicleLogPage.DECISION to turn.decision))
                if (turn.decision == DENIED) assertReason(row, turn.reason, logStep)
                val actualSpray = seconds(row.first(VehicleLogPage.DISINFECTION))
                assertTrue(actualSpray != null && actualSpray in turn.spray, "Bước $logStep: thời gian phun đúng theo lượt")
                if (compareIsolation) assertIsolationOnWeb(turn, row, logStep)
            }
        }
        assertEquals(turns.size, snapshots.distinctBy { it.index }.size, "Bước $logStep: các lượt khớp các dòng khác nhau")
        checkEvents(turns, eventStep)
        turns.zip(snapshots).forEach { (turn, row) ->
            val entry = entryOf(turn.pass.area, turn.pass, apiStep, limit, through = turns.nextStart(turn))
            assertApiDecision(entry, turn.decision, apiStep)
            devTexts("SF_TCVEH_LOG_SPRAY_SECONDS", apiStep, "tên trường số giây phun", 1)?.single()?.let { field ->
                assertEquals(seconds(row.first(VehicleLogPage.DISINFECTION)), entry.value(field)?.toIntOrNull(), "Bước $apiStep: thời lượng phun khớp nhật ký")
            }
            if (compareIsolation) assertIsolationOnApi(turn, entry, apiStep)
        }
        finishWithBlockers()
    }

    private fun assertIsolationOnWeb(turn: Turn, row: Row, step: Int) {
        val column = extraColumns(step)?.last() ?: return
        assertTrue(column in row.cells, "Bước $step: nhật ký có cột thời lượng cách ly")
        val actual = row.first(column)
        if (turn.isolation != null) {
            assertEquals(turn.isolation, seconds(actual), "Bước $step: thời lượng cách ly đúng theo lượt")
        } else {
            noIsolation(step)?.first()?.let { expected -> assertEquals(expected, actual, "Bước $step: lượt kết thúc trước cách ly") }
        }
    }

    private fun assertIsolationOnApi(turn: Turn, entry: VehicleLogSpec.Entry, step: Int) {
        val field = devTexts("SF_TCVEH_LOG_ISOLATION_SECONDS", step, "tên trường số giây cách ly", 1)?.single() ?: return
        if (turn.isolation != null) {
            assertEquals(turn.isolation, entry.value(field)?.toIntOrNull(), "Bước $step: thời lượng cách ly của lượt khớp nhật ký")
        } else {
            val expected = noIsolation(step)?.last() ?: return
            val matched = if (expected == "null") entry.isNull(field) else entry.value(field) == expected
            assertTrue(matched, "Bước $step: API khớp nhật ký cho lượt kết thúc trước cách ly")
        }
    }

    private fun noIsolation(step: Int): List<String>? =
        devTexts("SF_TCVEH_LOG_NO_ISOLATION", step, "giá trị UI và API khi lượt kết thúc trước khu cách ly", 2)

    private fun List<Turn>.nextStart(turn: Turn): Instant? = getOrNull(indexOf(turn) + 1)?.pass?.since

    private fun checkEvents(turns: List<Turn>, step: Int) {
        openEvents(step)
        pauseUntil(Instant.now().plusMillis(EVENT_WINDOW))
        val events = apiEvents(step)
        val used = mutableSetOf<String>()
        turns.forEach { turn ->
            val until = turns.nextStart(turn)
            val scope = scopeOf(turn.pass.area, turn.pass)
            val named = events.filter { event ->
                val at = EventResponseSpec.time(event)
                EventResponseSpec.id(event) !in turn.pass.known && scope.names(event.toString()) &&
                    (at == null || at >= turn.pass.since && (until == null || at < until))
            }
            if (named.any { EventResponseSpec.time(it) == null || EventResponseSpec.camera(it).isNullOrBlank() && EventResponseSpec.zone(it).isNullOrBlank() }) {
                blocked(step, "event có cùng biển chưa đủ giờ hoặc camera/khu vực để xác định lượt")
            }
            val own = named.filter(scope::inArea)
            assertEquals(if (turn.decision == APPROVED) 0 else 1, own.size, "Bước $step: số event theo biển, khu vực và giờ của lượt")
            own.singleOrNull()?.let { event ->
                val id = EventResponseSpec.id(event) ?: blocked(step, "event của lượt thiếu mã")
                assertTrue(used.add(id), "Bước $step: mỗi lượt dùng một mã event riêng")
                val labels = eventLabels(this.events, id, step)
                assertEquals(listOf(CRITICAL, NEW), listOf(labels.severity, labels.status), "Bước $step: event Critical, Status New")
            }
        }
    }

    private fun seconds(value: String?): Int? {
        val match = value?.trim()?.let(TIME::matchEntire) ?: return null
        val minute = match.groupValues[1].toIntOrNull() ?: 0
        val second = match.groupValues[2].toIntOrNull() ?: return null
        return minute * 60 + second
    }

    private companion object {
        const val APPROVED = "Approved"
        const val DENIED = "Denied"
        const val CRITICAL = "Critical"
        const val NEW = "New"
        val TIME = Regex("""(?:(\d+)m\s+)?(\d+)s""")
    }
}
