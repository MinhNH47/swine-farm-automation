package com.nextrobotics.swinefarm.tests.vehicle

import com.google.gson.JsonObject
import com.nextrobotics.swinefarm.api.spec.EventResponseSpec
import com.nextrobotics.swinefarm.api.spec.VehicleWhitelistSpec
import com.nextrobotics.swinefarm.api.spec.VehicleGateSpec.PipelineState
import com.nextrobotics.swinefarm.core.utils.TimeText
import com.nextrobotics.swinefarm.pages.events.EventDetailPage
import com.nextrobotics.swinefarm.pages.vehicle.VehicleEventPage
import com.nextrobotics.swinefarm.pages.vehicle.VehicleAccessPage
import com.nextrobotics.swinefarm.pages.vehicle.VehicleGatePage
import com.nextrobotics.swinefarm.tests.support.AlarmLog
import com.nextrobotics.swinefarm.tests.support.AlarmLog.Companion.LIGHT_OFF_LIMIT
import com.nextrobotics.swinefarm.tests.support.EventFixtures
import com.nextrobotics.swinefarm.tests.support.EventFixtures.CameraFixture
import com.nextrobotics.swinefarm.tests.support.InstallationCheckpoints
import com.nextrobotics.swinefarm.tests.support.answer
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import java.time.Instant
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.time.Duration as Elapsed

/**
 * Loa và đèn báo xe cách ly xong ở Tiền sát trùng, Cổng bảo vệ. Dev phát lượt xe, 3 người quan sát ghi giờ bật, tắt
 * qua tệp confirmed; phần web và API do test kiểm.
 */
@Tag("TCVEH") @Tag("partial") @Tag("manual")
class VehicleAlarmTest : VehiclePassSupport() {

    /** Khu vực xe ở [spot] và 2 thời gian (phút) đang áp dụng trước khi chạy. */
    private class Lane(
        val spot: AlarmSpot, val area: Gate, val view: VehicleGatePage, val disinfection: Int, val isolation: Int, val wasRunning: Boolean,
    )
    private var restored = false

    private val detail = EventDetailPage()
    private val eventText = VehicleEventPage()
    private val fixtures = EventFixtures("TCVEH", events) { tokenOf() }

    /** Nơi đã không gửi được ghi chép ở một lượt; các lượt sau không chờ nơi đó nữa. */
    private val absent = mutableSetOf<AlarmSpot>()

    /** Nơi loa hoặc đèn có thể còn bật: cả 3 nơi khi đã nhờ phát lượt, sau đó theo ghi chép của lượt. */
    private val leftOn = mutableSetOf<AlarmSpot>()

    /** Từ lúc 3 nơi xác nhận loa, đèn đang tắt. Sau đó lượt xe hoặc event đều có thể làm thiết bị bật, kể cả khi ca dừng giữa chừng. */
    private var alarmsInUse = false

    @AfterEach
    fun disconnectBroker() = fixtures.close()

    @Test
    @Tag("TCVEH_059") @Tag("E2ECase")
    @DisplayName("TCVEH_059 Xe cách ly đủ thời gian: loa và đèn đúng vị trí xe bật trong 5 giây, vị trí khác không bật; loa tự tắt sau 3 đến 5 giây, đèn tắt khi mở lượt xe")
    fun TCVEH_059() {
        val plate = flowPlate()
        val lanes = prepareLanes()
        val passes = mutableListOf<Pass>()
        independently(
            { isolateFully(lanes.first(), plate, passes, waiting = 1, due = 2, lit = 3, opened = 4) },
            { switchOff(4, "luot-1") },
            { isolateFully(lanes.last(), plate, passes, waiting = 5, due = 5, lit = null, opened = 6) },
            { assertIsolation(passes, Outcome.PASSED) },
            { restoreTimes(lanes) },
        )
        finishWithBlockers()
    }

    /** Xe ở lại đủ [STAY]; bước [lit] là bước kiểm đèn vẫn sáng khi chưa mở lượt xe, null khi TC không nêu. */
    private fun isolateFully(lane: Lane, plate: String, passes: MutableList<Pass>, waiting: Int, due: Int, lit: Int?, opened: Int) {
        val pass = send(lane, plate, passes, waiting, "Ở khu cách ly ${STAY.seconds} giây. Xác nhận NGAY KHI xe vào khu cách ly, xe vẫn ở lại đủ thời gian")
        val enough = pass.done.plus(REQUIRED)
        val firstOpen = enough.plusMillis(LIVE_LIMIT)
        val readyToOpen = if (lit == null) firstOpen else firstOpen + KEPT_LIT
        var opening: IsolationOpening? = null
        independently(
            { opening = recordIsolationOpening(pass, opened, readyToOpen, passes.size) },
            {
                pauseUntil(pass.done.plus(STAY))
                val others = loudEvents(pass, due)
                atEachSpot(due, "luot-${passes.size}", pass.since) { spot, log ->
                    if (spot != lane.spot) return@atEachSpot assertSilent(spot, log, pass.since, due, others)
                    requireFresh(spot, log, pass.since, due)
                    assertAll(
                        { assertEquals(emptyList<String>(), log.switchedOn(pass.since, pass.done.plus(QUIET)), "Bước $waiting: loa, đèn ở ${spot.title} bật trước giây thứ ${QUIET.seconds}") },
                        { assertNull(log.sirenStart(enough), "Bước $due: loa ở ${spot.title} phát trong 5 giây sau khi xe đủ 1 phút cách ly") },
                        { assertNull(log.lightStart(enough), "Bước $due: đèn ở ${spot.title} sáng trong 5 giây sau khi xe đủ 1 phút cách ly") },
                        { assertNull(log.sirenOnce(), "Bước $due: loa ở ${spot.title} phát 1 lần rồi tự tắt sau 3 đến 5 giây") },
                        { if (lit != null) assertTrue(log.litThrough(readyToOpen), "Bước $lit: đèn ở ${spot.title} vẫn sáng khi chưa mở lượt xe") },
                        { opening?.let { assertNull(log.lightUntil(it.openedAt), "Bước $opened: đèn ở ${spot.title} tắt khi mở lượt") } },
                    )
                }
            },
            { opening?.let { assertOpenedTurn(it, pass, opened) } },
        )
    }

    private data class IsolationOpening(val openedAt: Instant, val area: String, val plate: String, val arrival: Instant)

    /** Người tại chỗ mở đúng lượt trên màn dev chỉ định rồi ghi lại thông tin thật của lượt đang hiện. */
    private fun recordIsolationOpening(pass: Pass, step: Int, earliest: Instant, ordinal: Int): IsolationOpening? {
        pauseUntil(earliest)
        val request = requestAction("mo-luot-$ordinal", listOf(
            "Mở đúng lượt $ordinal trên màn xem lượt cách ly do dev xác nhận. Chỉ thao tác sau khi nhận tệp ready.",
            "Khu vực cần mở: ${pass.area.zone}. Biển cần mở: ${pass.plate}. Mốc xe vào khu cách ly: ${pass.done}.",
            "Ghi 4 trường cách nhau bằng |: giờ bấm mở theo ISO | khu vực đang hiện | biển đang hiện | giờ xe tới đang hiện (ISO, giờ Việt Nam).",
            "Nếu màn đã được dev xác nhận nhưng không mở được lượt, ghi khong-mo. Nếu chưa được xác nhận màn nào, không ghi kết quả.",
        ))
        fun report(): String? = request.answer({}) { body -> body.trim().takeIf { it.isNotEmpty() } }
        val remaining = Elapsed.between(Instant.now(), pass.done + STAY).toMillis()
        if (remaining > 0) vehicle.waitUntil(remaining) { report() != null }
        val content = report()
        if (content == null) {
            block("Bước $step thiếu xác nhận màn mở lượt hoặc dữ liệu đúng của lượt đang cách ly")
            return null
        }
        assertTrue(AlarmLog.plain(content) != "khong-mo", "Bước $step: màn đã xác nhận mở được lượt cách ly")
        val fields = content.split('|').map(String::trim)
        val at = fields.firstOrNull()?.let(TimeText::parseInstant)
        val arrival = fields.getOrNull(3)?.let(TimeText::parseInstant)
        if (fields.size != 4 || at == null || arrival == null || at < request.issued.truncatedTo(ChronoUnit.SECONDS) ||
            at > Instant.now() || at > pass.done + STAY) {
            block("Bước $step cần giờ bấm mở và giờ xe tới đúng định dạng, mở trong lúc lượt còn cách ly")
            return null
        }
        return IsolationOpening(at, fields[1], fields[2], arrival)
    }

    private fun assertOpenedTurn(opening: IsolationOpening, pass: Pass, step: Int) {
        val entry = entryOf(pass.area, pass, step, LATEST_ROWS)
        assertAll(
            { assertTrue(opening.area == pass.area.zone, "Bước $step: màn chi tiết hiện đúng khu vực") },
            { assertTrue(VehicleWhitelistSpec.samePlate(opening.plate, pass.plate), "Bước $step: màn chi tiết hiện đúng biển của lượt") },
            { assertEquals(entry.time?.truncatedTo(ChronoUnit.SECONDS), opening.arrival.truncatedTo(ChronoUnit.SECONDS), "Bước $step: giờ xe tới khớp lượt nhật ký") },
        )
    }

    @Test
    @Tag("TCVEH_060") @Tag("NegativeCase")
    @DisplayName("TCVEH_060 Xe rời khu cách ly sớm hoặc có event High khác: loa và đèn ở Tiền sát trùng, Cổng bảo vệ không bật, chỉ phòng bảo vệ báo")
    fun TCVEH_060() {
        val plate = flowPlate()
        fixtures.broker(1)
        val camera = CameraFixture(fixtures.camera(1).id, OFFICE)
        val lanes = prepareLanes()
        val passes = mutableListOf<Pass>()
        independently(
            { leaveEarly(lanes.first(), plate, passes, watched = 1, opened = 2) },
            { switchOff(2, "luot-1") },
            { leaveEarly(lanes.last(), plate, passes, watched = 3, opened = 4) },
            { switchOff(4, "luot-2") },
            { reportOtherEvent(camera) },
            { assertIsolation(passes, Outcome.FAILED) },
            { restoreTimes(lanes) },
        )
        finishWithBlockers()
    }

    private fun leaveEarly(lane: Lane, plate: String, passes: MutableList<Pass>, watched: Int, opened: Int) {
        val pass = send(lane, plate, passes, watched, "Rời khu cách ly sau 30 giây. Xác nhận NGAY KHI xe rời khu cách ly")
        pauseUntil(pass.done.plus(WATCH))
        var openedAt: Instant? = null
        independently(
            {
                val id = EventResponseSpec.id(assertEvent(pass, opened, CRITICAL)) ?: blocked(opened, "event trên API không có mã để mở chi tiết")
                openedAt = openAlarm(id, opened)
                if (opened == LEFT_EARLY_STEP) assertLeftEarly()
            },
            {
                val others = loudEvents(pass, watched)
                atEachSpot(watched, "luot-${passes.size}", pass.since) { spot, log ->
                    if (spot == AlarmSpot.GUARD) assertGuard(log, pass.since, pass.done, openedAt, watched, opened, others)
                    else assertSilent(spot, log, pass.since, watched)
                }
            },
        )
    }

    private fun assertLeftEarly() {
        val (text) = devTexts("SF_TCVEH_EN_LEFT_EARLY", LEFT_EARLY_STEP, "nội dung event khi xe rời khu cách ly sớm", 1) ?: return
        assertTrue(text in eventText.shownText(), "Bước $LEFT_EARLY_STEP: chi tiết event ghi $text")
    }

    /** Bước 5, 6: event High không phải của lượt xe chỉ được báo ở phòng bảo vệ. */
    private fun reportOtherEvent(camera: CameraFixture) {
        val seed = fixtures.publish(5, "loa den", camera, HIGH)
        val id = fixtures.seededId(seed, 5)
        pauseUntil(seed.time.plus(WATCH))
        var openedAt: Instant? = null
        independently(
            {
                openEvents(6)
                eventLabels(events, id, 6)
                openedAt = openAlarm(id, 6)
            },
            {
                val others = foreignEvents(seed.time, 5, LOUD) { EventResponseSpec.id(it) == id }
                atEachSpot(5, "event-khac", seed.time) { spot, log ->
                    if (spot == AlarmSpot.GUARD) assertGuard(log, seed.time, seed.time, openedAt, 5, 6, others) else assertSilent(spot, log, seed.time, 5)
                }
            },
        )
    }

    // ── Chuẩn bị, lượt xe ─────────────────────────────────────────────────────

    /** Chụp lại hai bộ cấu hình trước khi dừng pipeline và đặt cùng mốc một phút. */
    private fun prepareLanes(): List<Lane> {
        requireDevReady()
        startLimit()
        val areas = listOf(
            AlarmSpot.TST to gateOf(GateSet.ISOLATION_TST, running = null),
            AlarmSpot.GATE to gateOf(GateSet.ISOLATION_GATE, running = null),
        )
        if (areas.first().second.areaId == areas.last().second.areaId) blocked(1, "hai khu vực xe cần khác nhau")
        openModule()
        onTeardown("loa, đèn ở 3 nơi tắt") {
            val waiting = if (alarmsInUse) AlarmSwitchOff(checkpoints()).ask("cuoi-ca", AlarmSpot.entries) else emptyList()
            assertTrue(waiting.isEmpty(), "Trả lại: chưa có xác nhận loa, đèn đã tắt ở ${titles(waiting)}")
        }
        val lanes = areas.map { (spot, area) ->
            val statuses = area.codes.map { pipeline(it, 1) }.distinct()
            val state = statuses.singleOrNull() ?: blocked(1, "pipeline ở ${spot.title} chưa có trạng thái đồng nhất")
            if (state == PipelineState.CHANGING) blocked(1, "pipeline ở ${spot.title} đang chuyển trạng thái")
            val view = loginPage.newTab().onSameTab(::VehicleGatePage)
            view.navigate(VehicleAccessPage.PATH)
            if (!showZone(area, view)) blocked(1, "chưa chọn được khu vực ở ${spot.title} để đặt thời gian")
            if (!view.waitUntil { area.codes.all(view::isTicked) }) blocked(1, "mọi camera ở ${spot.title} cần được tick")
            Lane(spot, area, view, wholeMinutes(disinfectionSeconds(area, 1), 1), wholeMinutes(isolationSeconds(area, 1), 1),
                state == PipelineState.RUNNING)
        }
        onTeardown("khôi phục thời gian và pipeline của hai khu vực") {
            if (!restored) restoreTimes(lanes, emergency = true)
        }
        lanes.forEach { changePipeline(it, false, 1) }
        lanes.forEach { saveTimes(it.area, 1, SHORT_MINUTES, SHORT_MINUTES, it.view) }
        lanes.forEach { changePipeline(it, true, 1) }
        val ready = requestAtSpots(AlarmSpot.entries, "san-sang",
            listOf("Kiểm loa và đèn đang tắt. Đồng hồ chỉnh khớp máy chạy test.",
                "Từ lúc xác nhận, ghi mọi lần loa phát, đèn sáng kèm giờ, loa ghi tới 0,1 giây. Sau mỗi lượt có tệp ready mới hướng dẫn cách ghi kết quả.",
                "Ghi giờ hiện tại vào tệp confirmed, ví dụ 2026-12-16T21:14:32+07:00."))
        ready.forEach { (spot, request) -> checkpoints().await(request) ?: blocked(1, "hết hạn chờ người quan sát ở ${spot.title} xác nhận") }
        alarmsInUse = true
        return lanes
    }

    private fun changePipeline(lane: Lane, running: Boolean, step: Int) {
        val state = if (running) PipelineState.RUNNING else PipelineState.STOPPED
        fun reached() = lane.area.codes.all { pipeline(it, step) == state }
        if (reached()) return
        val view = lane.view
        fun ready() = if (running) view.canStart() else view.canStop()
        assertTrue(view.waitUntil(startLimit()) { reached() || ready() }, "Bước $step: có thể đổi pipeline ở ${lane.spot.title}")
        if (!reached()) {
            if (running) issueStart { view.pressStartZone() } else view.pressStopZone()
        }
        assertTrue(view.waitUntil(startLimit(), ::reached), "Bước $step: pipeline ở ${lane.spot.title} về $state")
    }

    private fun restoreTimes(lanes: List<Lane>, emergency: Boolean = false) {
        if (emergency) {
            independently(*lanes.map { lane ->
                {
                    changePipeline(lane, false, 8)
                    saveTimes(lane.area, 8, lane.disinfection, lane.isolation, lane.view)
                    if (lane.wasRunning) changePipeline(lane, true, 8)
                }
            }.toTypedArray())
            return
        }
        lanes.forEach { changePipeline(it, false, 8) }
        lanes.forEach { saveTimes(it.area, 8, it.disinfection, it.isolation, it.view) }
        lanes.forEach { changePipeline(it, true, 8) }
        restored = true
    }

    /** Nhờ dev phát lượt của [lane] rồi thêm vào [passes]. Lượt đầu chưa phát được thì không chờ lượt sau. */
    private fun send(lane: Lane, plate: String, passes: MutableList<Pass>, step: Int, isolation: String): Pass {
        if (lane.spot == AlarmSpot.GATE && passes.isEmpty()) blocked(step, "chưa có lượt 1 nên không phát lượt 2")
        leftOn += AlarmSpot.entries - absent
        val start = if (passes.isEmpty()) "Lượt 1" else "Lượt 2, phát sau khi xe đã rời hẳn khu vực ở ${AlarmSpot.TST.title}"
        val scenario = "$start, ở khu vực ${lane.area.zone} (${lane.spot.title}), không dùng xe đang cách ly thật. $OTHERS_STOPPED ngoài 2 khu vực xe. $WASHED; $SPRAYED. $isolation"
        return pass(lane.area, plate, step, "luot-${passes.size + 1}", scenario, sameVehicle = true, distinctTurn = true).also(passes::add)
    }

    /** Bước 7: kết quả cách ly của 2 lượt trên API. */
    private fun assertIsolation(passes: List<Pass>, outcome: Outcome) {
        independently(*passes.map { pass -> { assertApiOutcomes(entryOf(pass.area, pass, 7, LATEST_ROWS), 7, null, null, outcome) } }.toTypedArray())
        if (passes.size != 2) blocked(7, "chưa phát đủ 2 lượt xe")
    }

    /** Mở chi tiết event từ bảng AI Events, giữ trang hết hạn đèn phải tắt để người quan sát ghi giờ. Trả thời điểm bắt đầu mở. */
    private fun openAlarm(id: String, step: Int): Instant {
        val openedAt = Instant.now()
        assertTrue(events.viewById(id), "Bước $step: mở được event trong bảng")
        assertEquals(id, detail.waitForDetail(), "Bước $step: trang chi tiết đúng event")
        assertTrue(detail.waitForContent(OPEN_LIMIT), "Bước $step: chi tiết event hiện")
        pauseUntil(openedAt.plus(LIGHT_OFF_LIMIT))
        return openedAt
    }

    // ── Người quan sát ────────────────────────────────────────────────────────

    private fun requestAtSpots(spots: List<AlarmSpot>, label: String, details: List<String>): Map<AlarmSpot, InstallationCheckpoints.Request> =
        spots.associateWith { requestAction("$label-${it.slug}", listOf("Vị trí quan sát: ${it.title}") + details) }

    /** Kiểm ghi chép của lượt [name] ở từng vị trí; thiếu ghi chép ở một nơi không che lỗi ở nơi khác. */
    private fun atEachSpot(step: Int, name: String, since: Instant, check: (AlarmSpot, AlarmLog) -> Unit) {
        val requests = requestAtSpots(AlarmSpot.entries - absent, "quan-sat-$name", AlarmLog.NOTE)
        val day = LocalDate.ofInstant(since, TimeText.VN_ZONE)
        val warned = mutableSetOf<Pair<AlarmSpot, String>>()
        fun read(spot: AlarmSpot): AlarmLog? = requests[spot]?.let { request ->
            AlarmLog.read(request, day) { text ->
                if (warned.add(spot to text)) log.warn("{}.confirmed sai dạng, giờ loa thiếu phần mười giây hoặc giờ ở tương lai, ghi lại theo hướng dẫn trong tệp ready", request.label)
            }
        }
        vehicle.waitUntil(REPORT_LIMIT) { requests.keys.all { read(it) != null } }
        val logs = AlarmSpot.entries.associateWith(::read)
        absent += logs.filterValues { it == null }.keys
        leftOn.clear()
        leftOn += logs.filterValues { it?.leftOn == true }.keys
        independently(*logs.map { (spot, log) ->
            { check(spot, log ?: blocked(step, "thiếu kết quả quan sát loa, đèn đúng dạng ở ${spot.title}")) }
        }.toTypedArray())
    }

    /** Nơi còn loa phát, đèn sáng sau lượt [name] thì nhờ tắt và chờ xác nhận, để lượt sau không đo nhầm thiết bị đang bật sẵn. */
    private fun switchOff(step: Int, name: String) {
        val spots = leftOn.toList()
        if (spots.isEmpty()) return
        leftOn.clear()
        log.info("Bước {}: nhờ tắt loa, đèn ở {}", step, titles(spots))
        val waiting = AlarmSwitchOff(checkpoints()).ask(name, spots)
        if (waiting.isNotEmpty()) blocked(step, "chưa có xác nhận loa, đèn đã tắt ở ${titles(waiting)}")
    }

    private fun titles(spots: Collection<AlarmSpot>): String = spots.joinToString { it.title }

    /** Vị trí không được báo. [others] là event khác có thể làm phòng bảo vệ báo. */
    private fun assertSilent(spot: AlarmSpot, log: AlarmLog, since: Instant, step: Int, others: List<JsonObject> = emptyList()) {
        val on = log.switchedOn(since)
        if (spot == AlarmSpot.GUARD && on.isNotEmpty() && others.isNotEmpty()) blocked(step, EventBoard.otherEventNote(others))
        assertEquals(emptyList<String>(), on, "Bước $step: loa, đèn ở ${spot.title} không bật")
        requireFresh(spot, log, since, step)
    }

    /** Phòng bảo vệ báo event Critical, High trong 5 giây kể từ [start], đèn sáng tới lúc mở event. */
    private fun assertGuard(log: AlarmLog, since: Instant, start: Instant, openedAt: Instant?, watched: Int, opened: Int, others: List<JsonObject>) {
        requireFresh(AlarmSpot.GUARD, log, since, watched)
        assertAll(
            { assertNull(log.sirenStart(start), "Bước $watched: loa ở ${AlarmSpot.GUARD.title} phát trong 5 giây") },
            { assertNull(log.lightStart(start), "Bước $watched: đèn ở ${AlarmSpot.GUARD.title} sáng trong 5 giây") },
        )
        if (others.isNotEmpty()) blocked(watched, EventBoard.otherEventNote(others))
        assertAll(
            { assertEquals(emptyList<String>(), log.switchedOn(since, start.minus(CLOCK_GAP)), "Bước $watched: loa, đèn ở ${AlarmSpot.GUARD.title} bật trước khi có event") },
            { if (openedAt != null) assertNull(log.lightUntil(openedAt), "Bước $opened: đèn ở ${AlarmSpot.GUARD.title} sáng tới khi mở event rồi tắt") },
        )
    }

    /** Thiết bị đã bật từ trước lượt này thì ghi chép không cho biết lượt này có làm bật hay không. */
    private fun requireFresh(spot: AlarmSpot, log: AlarmLog, since: Instant, step: Int) {
        val early = log.early(since)
        if (early.isNotEmpty()) blocked(step, "$early ở ${spot.title} đã bật từ trước lượt này, cần tắt rồi quan sát lại")
    }

    private fun loudEvents(pass: Pass, step: Int): List<JsonObject> = foreignEvents(pass.since, step, LOUD, scopeOf(pass.area, pass)::owns)

    private companion object {
        const val CRITICAL = "Critical"
        const val HIGH = "High"
        const val OFFICE = "Văn phòng"
        const val SHORT_MINUTES = 1
        const val LEFT_EARLY_STEP = 2
        const val REPORT_LIMIT = 600_000L

        /** Mức event làm loa, đèn ở phòng bảo vệ bật. */
        val LOUD = setOf(CRITICAL, HIGH)
        val REQUIRED: Elapsed = Elapsed.ofMinutes(SHORT_MINUTES.toLong())

        /** TC quan sát loa, đèn còn tắt tới giây thứ 55, nên bật ở giây 55–60 được coi là lệch đồng hồ. */
        val QUIET: Elapsed = Elapsed.ofSeconds(55)
        val KEPT_LIT: Elapsed = Elapsed.ofSeconds(30)
        val STAY: Elapsed = Elapsed.ofSeconds(180)
        val WATCH: Elapsed = Elapsed.ofSeconds(60)

        /** Độ lệch giữa đồng hồ của dev và của người quan sát. */
        val CLOCK_GAP: Elapsed = REQUIRED - QUIET
    }
}
