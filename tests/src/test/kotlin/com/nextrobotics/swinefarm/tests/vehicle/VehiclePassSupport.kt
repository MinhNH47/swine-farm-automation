package com.nextrobotics.swinefarm.tests.vehicle

import com.google.gson.JsonObject
import com.nextrobotics.swinefarm.api.client.EventApiClient
import com.nextrobotics.swinefarm.api.spec.EventResponseSpec
import com.nextrobotics.swinefarm.api.spec.VehicleGateSpec.ZoneType
import com.nextrobotics.swinefarm.api.spec.VehicleLogSpec
import com.nextrobotics.swinefarm.api.spec.VehicleWhitelistSpec
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.core.utils.CssColor
import com.nextrobotics.swinefarm.core.utils.TimeText
import com.nextrobotics.swinefarm.pages.common.LayoutPage
import com.nextrobotics.swinefarm.pages.common.NavBarPage
import com.nextrobotics.swinefarm.pages.events.EventsPage
import com.nextrobotics.swinefarm.pages.vehicle.VehicleAccessPage
import com.nextrobotics.swinefarm.pages.vehicle.VehicleAccessPage.Box
import com.nextrobotics.swinefarm.pages.vehicle.VehicleAccessPage.Tab
import com.nextrobotics.swinefarm.pages.vehicle.VehicleGatePage
import com.nextrobotics.swinefarm.pages.vehicle.VehicleGatePage.Duration
import com.nextrobotics.swinefarm.pages.vehicle.VehicleGatePage.Panel
import com.nextrobotics.swinefarm.pages.vehicle.VehicleGatePage.Step
import com.nextrobotics.swinefarm.pages.vehicle.VehicleLogPage
import com.nextrobotics.swinefarm.pages.common.AccessLogPage.Row
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.assertNotNull
import java.time.Instant
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.concurrent.TimeUnit
import java.time.Duration as Elapsed

/**
 * Lượt xe do dev phát: test ghi tệp `ready` kèm biển số và kịch bản, chờ tệp `confirmed` có mốc giờ kết thúc giai đoạn.
 * Không gửi MQTT hay ghi API để giả lượt xe; dev không xác nhận thì TC Blocked.
 */
abstract class VehiclePassSupport : VehicleTestSupport() {
    protected val events = EventsPage()
    protected val layout = LayoutPage()

    /** Ba giá trị đầu theo thứ tự của `SF_TCVEH_EN_OUTCOMES`, `SF_TCVEH_LOG_VALUES`; không xác định có khóa riêng. */
    protected enum class Outcome { PASSED, FAILED, NOT_APPLICABLE, UNDETERMINED }

    /** Thứ tự trùng với các chữ khai báo trong `SF_TCVEH_EN_REASONS`. */
    protected enum class Reason { ALL_PASSED, PREWASH, DISINFECTION, ISOLATION, UNREGISTERED, EXPIRED, LOCKED, UNREADABLE, UNOBSERVED, WASH_UNOBSERVED, ISOLATION_UNOBSERVED }

    /**
     * [since] là lúc yêu cầu dev phát, [done] là mốc dev ghi khi xe rời khu của giai đoạn.
     * [known] là mã event và giờ lượt đã có trước khi phát lượt không đọc được biển, để không nhận nhầm của lượt khác.
     */
    protected class Pass(val area: Gate, val plate: String, val since: Instant, val done: Instant, val known: Set<String> = emptySet()) {
        /** Lượt không đọc được biển: chỉ nhận được theo khu vực và mốc giờ. */
        val unread: Boolean get() = plate == UNREAD_PLATE

        fun hasPlateOf(entry: VehicleLogSpec.Entry): Boolean {
            val logged = entry.plate.orEmpty()
            return if (unread) logged.isBlank() || logged.equals(UNREAD_PLATE, ignoreCase = true) else VehicleWhitelistSpec.samePlate(logged, plate)
        }
    }

    /** 5 box đọc trong ngày [day]. Qua 00:00 box đếm lại từ 0 nên chỉ so được trong cùng ngày. */
    protected class BoxCounts(val day: LocalDate, private val values: Map<Box, Int?>) {
        operator fun get(box: Box): Int? = values[box]
    }

    /**
     * Điều phải hiện trong 5 giây sau mốc dev. [what] bắt đầu bằng "Bước N:"; [shown] phải còn sai trước khi phát lượt.
     * [day] khác null khi điều này chỉ đúng trong ngày đó.
     */
    protected class Live(val what: String, val day: LocalDate? = null, val shown: () -> Boolean)

    /** Điều kiện chung của đợt 4, kiểm trước khi mở web. */
    protected fun requireDevReady() {
        if (!EnvConfig.boolean("SF_TCVEH_DEV_READY", false)) blocked(1, "cần dev sẵn sàng phát lượt xe (SF_TCVEH_DEV_READY=true)")
        requireConfig(checkpointKey)
    }

    /** Khu vực đủ 3 bước, pipeline đang chạy, camera khử trùng có Vùng khử trùng. */
    protected fun flowGate(set: GateSet = GateSet.THREE_STEPS, sprayZone: Boolean = true): Gate {
        requireDevReady()
        val area = gateOf(set, running = true)
        val expected = if (sprayZone) ZoneType.entries.toSet() else setOf(ZoneType.VEHICLE)
        if (zonesOf(area.codes[DISINFECTION_CAMERA], 1).map { it.type }.toSet() != expected) {
            blocked(1, if (sprayZone) "camera cần Vùng phương tiện và Vùng khử trùng" else "camera chỉ được có Vùng phương tiện")
        }
        return area
    }

    /** TCVEH_019 và 051 dùng khu vực đã chạy; chỉ kiểm hai camera đã vẽ vùng. */
    protected fun useRunningGate(area: Gate) {
        if (area.codes.dropLast(1).any { !isRunning(it, 1) }) blocked(1, "pipeline của hai camera đã vẽ vùng cần đang chạy")
        chooseZone(area)
    }

    /** Mở trang, chọn khu vực và kiểm thời gian yêu cầu 1 phút, 2 phút; sai thì Blocked, không tự đổi. */
    protected fun openFlow(area: Gate, role: Role = Role.SYSTEM_ADMIN): BoxCounts {
        openModule(role)
        chooseZone(area)
        val required = Duration.entries.map { gate.duration(it)?.value }
        if (required != listOf("1", "2")) blocked(1, "khu vực cần khử trùng 1 phút, cách ly 2 phút, đang là $required")
        return boxCounts(1)
    }

    protected fun boxCounts(step: Int): BoxCounts {
        val day = today
        return BoxCounts(day, boxes(step))
    }

    /** Biển số xe tải dùng chung cho các lượt của xe đã đăng ký. */
    protected fun flowPlate(): String {
        val saved = requireVehicle(FLOW_PLATE)
        if (saved.status != "active" || saved.vendor != VENDOR || saved.driver != requireConfig(DRIVER)) {
            blocked(1, "xe ở $FLOW_PLATE cần Active, vendor $VENDOR, tài xế như $DRIVER")
        }
        return saved.plate
    }

    /**
     * Nhờ dev phát lượt rồi kiểm mọi [live] trong 5 giây tính từ mốc dev, thêm dòng đầu Recent results nếu có [recentStep].
     * Khối biển số, giám sát không ghi giờ lượt: trang đã đúng điều kiện từ trước thì Blocked vì có thể là kết quả của lượt cũ.
     * [sameVehicle] là lượt sau của cùng xe trong TC; [previous] là giai đoạn trước của cùng một lượt.
     */
    protected fun pass(
        area: Gate, plate: String, step: Int, label: String, scenario: String, vararg live: Live,
        recentStep: Int? = null, sameVehicle: Boolean = false, previous: Pass? = null,
        distinctTurn: Boolean = false, observe: () -> Unit = {},
    ): Pass {
        val known = previous?.known ?: if (plate == UNREAD_PLATE || distinctTurn) recorded(area, step) else emptySet()
        val since = previous?.since ?: if (distinctTurn) Instant.now().truncatedTo(ChronoUnit.SECONDS) else Instant.now().minus(CLOCK_SKEW)
        fun requireFresh() {
            if (!sameVehicle && previous == null && plate in gate.plateLines()) blocked(step, "trang đang hiện lượt cũ của cùng xe, cần xe khác qua cổng trước")
            live.firstOrNull { it.shown() }?.let { blocked(step, "trang đã đúng trước khi phát lượt, không phân biệt được lượt mới (${it.what})") }
        }
        if (gate.hasTitle(Panel.PLATE, Panel.PLATE.en) && !vehicle.waitUntil(OPEN_LIMIT, ::plateLoaded)) blocked(step, "khối biển số chưa tải xong")
        requireFresh()
        // Kiểm lại sau khi ghi tệp ready: kết quả của lượt cũ có thể vừa tải xong.
        val pass = Pass(area, plate, since, confirm(step, label, listOf(plate, scenario), requested = ::requireFresh, observe = observe), known)
        val recent = recentStep?.let { Live("Bước $it: dòng đầu Recent results là lượt vừa phát") { recentIs(area, pass, it) } }
        assertLive(pass, step, live.toList() + listOfNotNull(recent))
        return pass
    }

    /** Mã event và giờ của các lượt đã có, xem [Pass.known]. */
    private fun recorded(area: Gate, step: Int): Set<String> =
        apiEvents(step).mapNotNull(EventResponseSpec::id).toSet() + logged(area, step, LOG_LIMIT).map { it.time.toString() }

    private fun plateLoaded(): Boolean =
        gate.plateLines().isNotEmpty() || gate.showsUnregistered() || VehicleGatePage.NO_RESULT in gate.panelLines(Panel.PLATE)

    /** Kiểm mọi điều kiện trong cùng một lần chờ. Tệp của dev đến quá 5 giây thì không đo được, ghi blocker thay vì Đạt. */
    private fun assertLive(pass: Pass, step: Int, checks: List<Live>) {
        if (checks.isEmpty()) return
        val deadline = pass.done.plusMillis(LIVE_LIMIT)
        val left = Elapsed.between(Instant.now(), deadline).toMillis()
        val waiting = checks.toMutableList()
        vehicle.waitUntil(if (left > 0) left else LATE_WINDOW) { waiting.removeAll { it.shown() }; waiting.isEmpty() }
        val late = Instant.now().isAfter(deadline)
        val (recounted, missing) = waiting.partition { it.day != null && it.day != today }
        assertEquals(emptyList<String>(), missing.map { it.what }, "Bước $step: chưa hiện trong 5 giây sau mốc dev")
        if (recounted.isNotEmpty()) blockNewDay(step)
        if (late) block("Bước $step chưa đo được mức 5 giây: tệp confirmed đến muộn hoặc đọc trang quá 5 giây sau mốc dev")
    }

    private fun recentIs(area: Gate, pass: Pass, step: Int): Boolean {
        val time = entries(area, pass, step).singleOrNull()?.time ?: return false
        val lines = gate.recentLines().firstOrNull().orEmpty()
        return pass.plate in lines && lines.windowed(2).any { it == TimeText.vietnamLines(time) }
    }

    // ── Nhật ký ───────────────────────────────────────────────────────────────

    /** Các dòng của xe từ lúc phát lượt; [limit] theo request ở Data input của TC. */
    protected fun entries(area: Gate, pass: Pass, step: Int, limit: Int = LOG_LIMIT): List<VehicleLogSpec.Entry> {
        val found = logged(area, step, limit).filter(pass::hasPlateOf)
        if (found.any { it.time == null }) blocked(step, "chưa nhận ra giờ lượt trong response nhật ký")
        return found.filter { it.time?.isBefore(pass.since) == false && it.time.toString() !in pass.known }
    }

    private fun logged(area: Gate, step: Int, limit: Int): List<VehicleLogSpec.Entry> =
        VehicleLogSpec.entries(assertOk(api { log(limit, area.areaId) }, step, "API nhật ký"))

    /** Lượt tìm theo biển số và mốc giờ, có đúng một dòng. */
    protected fun entryOf(area: Gate, pass: Pass, step: Int, limit: Int = LOG_LIMIT, through: Instant? = null): VehicleLogSpec.Entry {
        fun matches() = entries(area, pass, step, limit).filter { through == null || it.time?.isBefore(through) == true }
        assertTrue(vehicle.waitUntil(OPEN_LIMIT) { matches().isNotEmpty() }, "Bước $step: lượt vừa phát được ghi")
        val found = matches()
        assertEquals(1, found.size, "Bước $step: lượt vừa phát chỉ có 1 dòng")
        return found.single()
    }

    /** Dòng đầu nhật ký là lượt [pass], sau khi API xác nhận lượt đã ghi. */
    protected fun topRow(area: Gate, pass: Pass, step: Int): Row {
        val entry = entryOf(area, pass, step)
        openLog(step)
        assertTrue(vehicle.waitUntil { accessLog.firstRow()?.let { isRowOf(it, pass, entry) } == true }, "Bước $step: dòng đầu là lượt vừa phát")
        return accessLog.rows().first()
    }

    /** So cả giờ vì các TC dùng chung một xe. */
    protected fun isRowOf(row: Row, pass: Pass, entry: VehicleLogSpec.Entry): Boolean =
        row.first(VehicleLogPage.PLATE) == pass.plate && row.lines(VehicleLogPage.TIME) == entry.time?.let(TimeText::vietnamLines)

    protected fun assertRow(row: Row, step: Int, expected: Map<String, String>) =
        assertEquals(expected, expected.mapValues { row.first(it.key) }, "Bước $step: dòng ${row.index + 1} của nhật ký")

    protected fun reasonOf(row: Row): String = row.lines(VehicleLogPage.DECISION).drop(1).joinToString(" ")

    protected fun assertReason(row: Row, reason: Reason, step: Int) {
        val actual = reasonOf(row)
        assertTrue(actual.isNotEmpty(), "Bước $step: DECISION có lý do")
        val expected = if (reason == Reason.ISOLATION_UNOBSERVED) {
            devTexts("SF_TCVEH_EN_ISOLATION_UNOBSERVED", step, "lý do không quan sát được khu cách ly", 1)?.single()
        } else {
            devTexts("SF_TCVEH_EN_REASONS", step, "các lý do Decision", Reason.entries.size - 1)?.get(reason.ordinal)
        }
        if (expected != null) assertEquals(expected, actual, "Bước $step: lý do DECISION")
    }

    /** Cột kết quả xịt rửa, kết quả cách ly, thời gian cách ly; null nghĩa là TC không nêu giá trị nên chỉ kiểm có cột. */
    protected fun assertExtraColumns(row: Row, prewash: Outcome?, isolation: Outcome?, step: Int, isolationTime: String? = null) {
        val columns = extraColumns(step) ?: return
        assertTrue(row.cells.keys.containsAll(columns), "Bước $step: nhật ký có các cột $columns")
        if (isolationTime != null) assertTrue(isolationTime in row.text(columns.last()), "Bước $step: ${columns.last()} ghi $isolationTime")
        listOf(prewash, isolation).zip(columns).forEach { (outcome, column) ->
            val text = outcome?.let { textOf(it, step) } ?: return@forEach
            assertTrue(text in row.lines(column), "Bước $step: $column là $text")
        }
    }

    protected fun assertApiResults(entry: VehicleLogSpec.Entry, step: Int, decision: String, compliance: String, vararg outcomes: Outcome?) {
        assertAll(
            { assertApiDecision(entry, decision, step) },
            { assertEquals(compliance, entry.compliance, "Bước $step: compliance") },
        )
        assertApiOutcomes(entry, step, *outcomes)
    }

    protected fun assertApiDecision(entry: VehicleLogSpec.Entry, decision: String, step: Int) =
        assertTrue(entry.decision.equals(decision, ignoreCase = true), "Bước $step: decision trên API là ${entry.decision}, cần $decision")

    /** Kết quả rửa sơ bộ, khử trùng, cách ly trong response, theo tên trường và giá trị dev cung cấp; null là TC không nêu. */
    protected fun assertApiOutcomes(entry: VehicleLogSpec.Entry, step: Int, vararg outcomes: Outcome?) {
        val fields = devTexts("SF_TCVEH_LOG_FIELDS", step, "tên trường kết quả rửa sơ bộ, khử trùng, cách ly", STEPS) ?: return
        outcomes.zip(fields).forEach { (outcome, field) ->
            val value = when (outcome) {
                null -> null
                Outcome.UNDETERMINED -> devTexts("SF_TCVEH_LOG_UNDETERMINED", step, "giá trị không xác định của các trường kết quả", 1)?.single()
                else -> devTexts("SF_TCVEH_LOG_VALUES", step, "giá trị đạt, không đạt, không áp dụng của các trường kết quả", STEPS)?.get(outcome.ordinal)
            }
            if (value != null) assertEquals(value, entry.value(field), "Bước $step: trường $field")
        }
    }

    // ── Khối giám sát, kết quả gần đây, box ───────────────────────────────────

    protected fun assertNoSchedule() = assertFalse(
        SCHEDULE_BADGES.any(gate::showsPlateBadge), "Bước 3: khối biển số không có nhãn lịch hẹn",
    )

    /** Khối kết quả và banner không ghi lượt đang hiện là Approved. */
    protected fun assertNotApproved(step: Int) = assertAll(
        { assertFalse(gate.hasBanner("Entry APPROVED"), "Bước $step: không có banner Entry APPROVED") },
        { assertTrue(gate.panelLines(Panel.PLATE).none { it.equals("Approved", ignoreCase = true) }, "Bước $step: kết quả của lượt không phải Approved") },
    )

    /** Nhãn đã chốt trên Testcases, riêng chữ không áp dụng do dev cung cấp. */
    private fun textOf(outcome: Outcome, step: Int): String? = when (outcome) {
        Outcome.PASSED -> "Passed"
        Outcome.FAILED -> "Failed"
        Outcome.UNDETERMINED -> "Unknown"
        Outcome.NOT_APPLICABLE -> devTexts("SF_TCVEH_EN_OUTCOMES", step, "chữ trạng thái không áp dụng", STEPS)?.last()
    }

    /** Thẻ [kind] có đủ [times]; trạng thái theo chữ dev cung cấp, không đạt thì có chữ đỏ. */
    protected fun assertStep(kind: Step, outcome: Outcome, step: Int, vararg times: String, checkColor: Boolean = true) {
        val text = textOf(outcome, step)
        vehicle.waitUntil { gate.stepLines(kind).let { lines -> lines.isNotEmpty() && (text == null || text in lines) && times.all { time -> lines.any { time in it } } } }
        val state = gate.step(kind)
        assertNotNull(state, "Bước $step: có thẻ ${kind.name}")
        assertAll(
            { times.forEach { time -> assertTrue(state.lines.any { time in it }, "Bước $step: ${kind.name} ghi $time, đang là ${state.lines}") } },
            { if (checkColor) assertEquals(outcome == Outcome.FAILED, state.colors.values.any(CssColor.Rgba::isRed), "Bước $step: chữ đỏ ở ${kind.name}") },
            { if (outcome != Outcome.FAILED) assertTrue(state.lines.none { it.contains("Failed", ignoreCase = true) }, "Bước $step: ${kind.name} không ghi Failed, đang là ${state.lines}") },
            { if (text != null) assertTrue(text in state.lines, "Bước $step: trạng thái ${kind.name} là $text, đang là ${state.lines}") },
        )
    }

    /** Thẻ [kind] có đúng 1 dòng kết quả cho cả xe. */
    protected fun assertSingleOutcome(kind: Step, step: Int) {
        val texts = Outcome.entries.mapNotNull { textOf(it, step) }
        val results = gate.stepLines(kind).filter { it in texts }
        assertEquals(1, results.size, "Bước $step: ${kind.name} có 1 kết quả chung, không tách theo mặt xe, đang là $results")
    }

    /** Thẻ chưa có kết quả: không ghi đạt hay không đạt. */
    protected fun assertPending(kind: Step, step: Int) {
        val state = gate.step(kind)
        assertNotNull(state, "Bước $step: có thẻ ${kind.name}")
        val completed = listOf(textOf(Outcome.PASSED, step), textOf(Outcome.FAILED, step))
        assertTrue(completed.none { it in state.lines }, "Bước $step: ${kind.name} chưa có kết quả")
    }

    protected fun assertCompliance(expected: String, step: Int) {
        val label = devTexts("SF_TCVEH_EN_COMPLIANCE_LABEL", step, "nhãn Trạng thái tuân thủ")?.first() ?: return
        assertTrue(vehicle.waitUntil { gate.compliance(label) == expected }, "Bước $step: $label là $expected")
    }

    /** Mỗi box trong [boxes] tăng đúng 1 so với [before], không F5. */
    protected fun boxesUp(before: BoxCounts, step: Int, vararg boxes: Box): Live {
        val expected = boxes.associateWith { box -> before[box]?.plus(1) }
        return Live("Bước $step: các box thành $expected", before.day) { vehicle.boxValues().filterKeys { it in expected } == expected }
    }

    /** [boxes] giữ nguyên so với [before], gọi sau khi box của lượt đã cập nhật. */
    protected fun assertBoxesKept(before: BoxCounts, step: Int, vararg boxes: Box) {
        val now = vehicle.boxValues()
        if (before.day != today) return blockNewDay(step)
        assertEquals(boxes.associateWith(before::get), boxes.associateWith(now::get), "Bước $step: các box không đổi vì lượt này")
    }

    protected fun blockNewDay(step: Int) = block("Bước $step qua 00:00 trong lúc chạy nên các số đếm theo ngày đã về 0, cần chạy lại trong một ngày")

    /** Khối biển số hiện [plate]. */
    protected fun plateShows(plate: String, step: Int) =
        Live("Bước $step: License Plate Result hiện biển số của lượt") { plate in gate.plateLines() }

    /** Thẻ [kind] ghi [time]. */
    protected fun stepShows(kind: Step, time: String, step: Int) =
        Live("Bước $step: thẻ ${kind.name} ghi $time") { gate.stepLines(kind).any { time in it } }

    /** Kiểm dòng đầu Recent results, sau khi [pass] đã xác nhận dòng đó là lượt vừa phát. */
    protected fun assertRecent(step: Int, colors: List<String>, vararg description: String) {
        val row = gate.recentRows().first()
        assertPaint(colors, row.badgePaint, "Bước $step: nhãn kết quả")
        description.forEach { text -> assertTrue(row.lines.any { text in it }, "Bước $step: mô tả ghi $text") }
    }

    // ── AI Events ─────────────────────────────────────────────────────────────

    protected fun apiEvents(step: Int): List<JsonObject> =
        EventResponseSpec.items(assertOk(EventApiClient(tokenOf()).use { it.list(EVENT_LIMIT) }, step, "API events"))

    /** Event mức [severities] có giờ từ [since] mà [own] không nhận là của lượt đang kiểm. */
    protected fun foreignEvents(since: Instant, step: Int, severities: Set<String>, own: (JsonObject) -> Boolean): List<JsonObject> =
        apiEvents(step).filter { EventResponseSpec.severity(it) in severities && EventResponseSpec.time(it)?.isBefore(since) == false && !own(it) }

    /** Event của lượt, tìm theo mốc giờ và biển số (giả định nội dung event có biển); lượt không đọc được biển thì tìm theo khu vực. */
    protected fun eventsOf(pass: Pass, step: Int): List<JsonObject> {
        val scope = scopeOf(pass.area, pass)
        return apiEvents(step).filter { event ->
            (if (pass.unread) scope.owns(event) else scope.names(event.toString())) &&
                EventResponseSpec.time(event)?.isBefore(pass.since) == false && EventResponseSpec.id(event) !in pass.known
        }
    }

    protected fun openEvents(step: Int) {
        navBar.clickMenu(NavBarPage.EVENTS_MENU_EN)
        assertTrue(events.waitForRows(), "Bước $step: danh sách AI Events hiện")
    }

    protected fun assertEvent(pass: Pass, step: Int, severity: String): JsonObject {
        assertTrue(vehicle.waitUntil(OPEN_LIMIT) { eventsOf(pass, step).isNotEmpty() }, "Bước $step: có event của lượt vừa phát")
        val event = eventsOf(pass, step).first()
        assertEquals(severity, EventResponseSpec.severity(event), "Bước $step: mức event trên API")
        val id = EventResponseSpec.id(event) ?: blocked(step, "event trên API không có mã để tìm trong bảng")
        openEvents(step)
        val labels = eventLabels(events, id, step)
        assertEquals(listOf(severity, "New"), listOf(labels.severity, labels.status), "Bước $step: mức và Status event")
        return event
    }

    /** Lượt không có event Critical; chờ thêm [EVENT_WINDOW] ms vì event có thể đến sau. */
    protected fun assertNoCritical(pass: Pass, step: Int) {
        fun found() = eventsOf(pass, step).any { EventResponseSpec.severity(it) == "Critical" }
        assertFalse(vehicle.waitUntil(EVENT_WINDOW) { found() }, "Bước $step: lượt không có event Critical")
    }

    protected fun scopeOf(area: Gate, pass: Pass) =
        PassScope(pass.plate.takeUnless { pass.unread }, pass.since, area.codes.toSet() + area.cameras.mapNotNull { it.name }, area.zone)

    /** Event mức Critical, High, Medium đến sau [before] và là của lượt. */
    protected fun ownEvents(before: EventBoard, scope: PassScope, step: Int): List<JsonObject> =
        before.arrivals(apiEvents(step)).filter(scope::owns)

    /** Mở AI Events rồi đọc tới khi event và 4 box đứng yên 5 giây, vì box có thể đổi sau danh sách. */
    protected fun eventBoard(step: Int): EventBoard {
        openEvents(step)
        var last: EventBoard? = null
        var changedAt = System.nanoTime()
        var nextRead = changedAt
        val settled = events.waitUntil(BOARD_LIMIT) {
            if (System.nanoTime() < nextRead) return@waitUntil false
            val board = readBoard(step)
            nextRead = System.nanoTime() + TimeUnit.SECONDS.toNanos(1)
            if (board != last) {
                last = board
                changedAt = System.nanoTime()
            }
            board != null && System.nanoTime() - changedAt >= TimeUnit.MILLISECONDS.toNanos(LIVE_LIMIT)
        }
        val board = last ?: blocked(step, "không đọc đủ 4 box ở AI Events")
        return if (settled) board else blocked(step, "event khác đến liên tục, 4 box ở AI Events không đứng yên")
    }

    private fun readBoard(step: Int): EventBoard? {
        val values = events.summaryValues()
        val counts = values.take(3).mapNotNull { it.replace(",", "").toIntOrNull() }
        val rate = events.falsePositiveRate(vietnamese = false) ?: return null
        val percent = rate.removeSuffix("%").toDoubleOrNull()
        if (values.size != 4 || counts.size != 3 || (percent == null && rate != DASH)) return null
        val listed = apiEvents(step)
        if (listed.any { EventResponseSpec.id(it) == null }) blocked(step, "API events có event không đọc được mã")
        val closed = EventApiClient(tokenOf()).use { api ->
            listOf(EventsPage.RESOLVED, EventsPage.FALSE_POSITIVE).map { status ->
                EventResponseSpec.list(assertOk(api.list(mapOf("status" to status, "limit" to 1)), step, "API events theo $status"))?.total
            }
        }
        return EventBoard(today, listed, events.rows().associate { it.id to it.values.joinToString(" ") }, counts, percent, closed)
    }

    /** Chỉ gọi khi lượt đã có trong nhật ký: lượt không có event trong danh sách, 4 box không tăng vì lượt này so với [before]. */
    protected fun assertNoEvent(before: EventBoard, scope: PassScope, step: Int) {
        vehicle.waitUntil(EVENT_WINDOW) { ownEvents(before, scope, step).isNotEmpty() }
        assertEquals(emptyList<String>(), ownEvents(before, scope, step).map(EventResponseSpec::id), "Bước $step: lượt đạt không có event")
        val change = before.changeTo(eventBoard(step), scope)
        assertEquals(emptyList<String>(), change.failures, "Bước $step: lượt đạt không hiện trong AI Events và không làm tăng 4 box")
        change.unclear.forEach { block("Bước $step $it") }
    }

    /** Event đến sau [before] mà không phải của lượt, cũng không ghi biển số [nextPlate] của lượt sau. */
    protected fun otherEvents(before: EventBoard, scope: PassScope, step: Int, nextPlate: String? = null): List<JsonObject> =
        before.arrivals(apiEvents(step))
            .filterNot { scope.owns(it) || (nextPlate != null && VehicleWhitelistSpec.mentions(it.toString(), nextPlate)) }

    /** Số chuông là của cả tài khoản, nên có event ngoài lượt thì không đo tiếp được. */
    protected fun requireNoOtherEvent(before: EventBoard, scope: PassScope, step: Int, nextPlate: String? = null) {
        val others = otherEvents(before, scope, step, nextPlate)
        if (others.isNotEmpty()) blocked(step, EventBoard.otherEventNote(others))
    }

    protected fun unreadBadge(step: Int): Int {
        val text = layout.bellBadgeText() ?: return 0
        return text.toIntOrNull() ?: blocked(step, "số chuông đang là $text, không đo được mức tăng 1")
    }

    /** Để trôi tới [end], trang vẫn nhận sự kiện trong lúc chờ. */
    protected fun pauseUntil(end: Instant) {
        val left = Elapsed.between(Instant.now(), end).toMillis()
        if (left > 0) vehicle.waitUntil(left + OPEN_LIMIT) { Instant.now() >= end }
    }

    protected fun returnToGate(area: Gate, step: Int) {
        navBar.clickMenu(VehicleAccessPage.TITLE_EN)
        vehicle.openTab(Tab.VERIFICATION)
        chooseZone(area, step)
        boxes(step)
    }

    protected companion object {
        /** Mỗi lượt có 1 kết quả rửa sơ bộ chung cho cả xe. */
        const val WASHED = "Rửa sơ bộ đạt (tuân thủ rửa xung quanh xe)"
        const val NOT_WASHED = "Rửa sơ bộ không đạt (không tuân thủ rửa xung quanh xe)"
        const val WASH_UNSEEN = "Camera đọc được biển số nhưng hình bị tối, mờ, mưa hoặc camera bị che trong lúc rửa, không thấy được việc rửa xe"
        const val SPRAYED = "Phun khử trùng 65 giây"
        const val ISOLATED = "Ở khu cách ly 130 giây"
        const val OTHERS_STOPPED = "Trong lúc chạy TC, tạm dừng pipeline AI của các camera khác"
        const val FULL_PASS = "$WASHED; $SPRAYED; $ISOLATED. Xác nhận lúc xe rời khu cách ly"
        const val EVENT_WINDOW = 10_000L
        const val LIVE_LIMIT = 5_000L

        /** Số dòng của request nhật ký ở TCVEH_053, 055–057. */
        const val API_ROWS = 20

        /** Số dòng của request nhật ký ở các TC chỉ xem lượt vừa phát. */
        const val LATEST_ROWS = 5
        private val SCHEDULE_BADGES = listOf("Scheduled", "Not Scheduled")
        private const val STEPS = 3
        private const val BOARD_LIMIT = 30_000L
        private const val LATE_WINDOW = 1_000L
        private const val DISINFECTION_CAMERA = 2
        private const val EVENT_LIMIT = 50
        private val CLOCK_SKEW: Elapsed = Elapsed.ofSeconds(10)
    }
}
