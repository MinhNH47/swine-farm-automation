package com.nextrobotics.swinefarm.tests.events

import com.nextrobotics.swinefarm.api.client.CameraApiClient
import com.nextrobotics.swinefarm.api.client.EventApiClient
import com.nextrobotics.swinefarm.api.spec.CameraListSpec
import com.nextrobotics.swinefarm.api.spec.EventResponseSpec
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.pages.common.BellPanel
import com.nextrobotics.swinefarm.pages.common.EventBellPage
import com.nextrobotics.swinefarm.pages.events.EventsPage
import com.nextrobotics.swinefarm.tests.support.AlarmLog
import com.nextrobotics.swinefarm.tests.support.AlarmLog.Companion.LIGHT_OFF_LIMIT
import com.nextrobotics.swinefarm.tests.support.EventFixtures.CameraFixture
import com.nextrobotics.swinefarm.tests.support.EventFixtures.Seed
import com.nextrobotics.swinefarm.tests.support.InstallationCheckpoints
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import java.time.Duration
import java.time.Instant
import java.util.concurrent.TimeUnit

/** Loa và đèn tại phòng bảo vệ: người quan sát ghi giờ bật, tắt qua tệp confirmed, phần web và API do test kiểm. */
class EventAlarmTest : EventsTestSupport() {

    private class CameraLoss(val cutAt: Instant, val openedAt: Instant, val offline: Boolean, val report: InstallationCheckpoints.Request)

    /** Đã có lượt không nhận được kết quả quan sát thì các lượt sau không chờ thêm. */
    private var observerMissing = false

    @Test
    @Tag("TCEVT_032")
    @Tag("manual")
    @Tag("EdgeCase")
    @Tag("Windows")
    @DisplayName("TCEVT_032 Xác minh event \"Camera Offline\" mức Critical không bật loa tại phòng bảo vệ, chỉ bật đèn.")
    fun TCEVT_032() {
        val camera = config(1, "SF_TEST_CAMERA_ID", "Cần camera test riêng, rút được dây mạng")
        isolatedFeed(1)
        openList(1)
        needs(1, cameraOnline(1, camera), "Cần camera test đang Online")
        val known = offlineEvents(1, camera)
        observerReady(1)
        var pluggedAt: Instant? = null
        val loss = try {
            loseCamera(camera, known)
        } finally {
            pluggedAt = awaitOperator(6, "cam-lai-day-mang", "Cắm lại dây mạng của camera $camera, ghi giờ cắm vào tệp confirmed, ví dụ 2026-12-16T21:14:32+07:00.")
        }
        independently(
            { assertTrue(loss.offline, "Bước 1: API báo camera test mất kết nối sau khi rút dây") },
            // Kiểm trước khi chờ tệp quan sát, vì hạn 60 giây tính từ lúc cắm lại
            { assertRecovery(6, camera, pluggedAt ?: blocked(6, "chưa có xác nhận đã cắm lại dây mạng")) },
            {
                val log = readLog(2, loss.report)
                assertAll(
                    { assertEquals(emptyList<AlarmLog.Period>(), log.siren, "Bước 2: loa không phát lần nào") },
                    { assertNull(log.lightStart(loss.cutAt, LOSS_WATCH), "Bước 2: đèn sáng trong 70 giây sau khi rút dây") },
                    { assertNull(log.lightUntil(loss.openedAt), "Bước 4: đèn sáng tới khi mở event rồi tắt") },
                )
                requireFresh(2, log, loss.cutAt)
            },
        )
    }

    private fun assertRecovery(step: Int, camera: String, pluggedAt: Instant) {
        val left = Duration.between(Instant.now(), pluggedAt.plus(RECOVERY)).toMillis()
        var checkedAt = 0L
        val online = left > 0 && events.waitUntil(left) {
            val due = System.nanoTime() - checkedAt >= API_INTERVAL
            if (due) checkedAt = System.nanoTime()
            due && cameraOnline(step, camera)
        }
        assertTrue(online || cameraOnline(step, camera), "Bước $step: camera test tự về Online trong 60 giây sau khi cắm lại")
        // Quá hạn mới nhận được tệp thì chỉ biết camera đã Online, không biết có kịp 60 giây không
        needs(step, left > 0, "nhận tệp cam-lai-day-mang.confirmed sau 60 giây kể từ lúc cắm nên chưa đo được camera về Online trong bao lâu")
    }

    /** Bước 1 tới 5: rút dây, tìm event trên web, mở chi tiết, đối chiếu API. */
    private fun loseCamera(camera: String, known: Set<String>): CameraLoss {
        val cutAt = operatorDone(1, "rut-day-mang", "Rút dây mạng của camera $camera, ghi giờ rút vào tệp confirmed, ví dụ 2026-12-16T21:14:32+07:00.")
        pauseUntil(cutAt.plus(LOSS_WATCH))
        events.open()
        assertTrue(events.waitForRows(), "Bước 3: mở danh sách AI Events")
        val rows = events.rows().filter { it.id !in known && it.values[3] == CAMERA_OFFLINE && it.values[5] == camera }
        assertEquals(1, rows.size, "Bước 3: có đúng 1 event Camera Offline mới của camera test")
        val row = rows.single()
        assertEquals(listOf(CRITICAL, NEW), listOf(row.values[2], row.values[8]), "Bước 3: mức và Status")
        val bell = EventBellPage()
        assertTrue(bell.open() && bell.waitUntil { "${EventsPage.PATH}/${row.id}" in bell.snapshot().rows }, "Bước 3: chuông có dòng của event")
        assertTrue(BellPanel().eventDotColor(row.id)?.isRed == true, "Bước 3: dòng trên chuông có chấm đỏ")
        val openedAt = openAlarmEvent(4, row.id)
        assertFalse(detail.technicalErrorVisible(), "Bước 4: trang không lỗi khi event không có ảnh, video")
        assertEquals(setOf(row.id), offlineEvents(5, camera) - known, "Bước 5: API chỉ có 1 event cho lần mất kết nối này")
        return CameraLoss(cutAt, openedAt, !cameraOnline(1, camera), handOver(2, "quan-sat-camera-offline", AlarmLog.NOTE))
    }

    @Test
    @Tag("TCEVT_033")
    @Tag("manual")
    @Tag("SecurityPermissionCase")
    @Tag("Windows")
    @DisplayName("TCEVT_033 Xác minh web không có nút tắt loa và đèn; đèn tại phòng bảo vệ tắt khi có người mở xem hoặc xử lý 1 event của lượt báo; tài khoản Operator mở xem thì đèn tắt và Status của event không đổi.")
    fun TCEVT_033() {
        checkRole(1, Role.FARM_MANAGER)
        isolatedFeed(1)
        val camera = officeCamera(1)
        openList(1, Role.OPERATOR)
        val manager = EventsPage(newSecondSession(Role.FARM_MANAGER)).open()
        assertTrue(manager.heading(), "Bước 1: cửa sổ Farm Manager mở AI Events")
        broker(1)
        observerReady(1)
        val usual = controlsWithLightOff(1)
        val seeds = mutableListOf<Seed>()
        independently(
            {
                val seed = publish(1, "den 1", camera, CRITICAL).also(seeds::add)
                val id = seededId(seed, 1)
                pauseUntil(seed.time.plus(ALARM_WATCH))
                var noticeClosedAt: Instant? = null
                // Bước 2 lỗi thì vẫn mở event, để đèn tắt trước lượt sau
                independently(
                    { assertNoAlarmControl(2, usual, seed.marker) { noticeClosedAt = Instant.now() } },
                    {
                        // Nút đóng thông báo có tắt luôn đèn thì đèn phải tắt xong trước lúc mở event, giờ ghi tới giây nên chờ thêm 1 giây
                        noticeClosedAt?.let { pauseUntil(it.plus(LIGHT_OFF_LIMIT).plusSeconds(1)) }
                        val openedAt = openAlarmEvent(3, id)
                        assertTurn("den-1", seed, openedAt, watched = 1, handled = 3)
                    },
                )
            },
            {
                val seed = publish(4, "den 2", camera, CRITICAL).also(seeds::add)
                assertTrue(manager.waitForEvent(seed.marker), "Bước 5: bảng của Farm Manager có event thứ hai")
                pauseUntil(seed.time.plus(ALARM_WATCH))
                val handledAt = Instant.now()
                manager.changeStatus(seed.marker, RESOLVED)
                assertTrue(manager.waitForStatus(seed.marker, RESOLVED), "Bước 5: Status của dòng đổi sang Resolved")
                pauseUntil(handledAt.plus(LIGHT_OFF_LIMIT))
                assertTurn("den-2", seed, handledAt, watched = 4, handled = 5)
            },
            {
                needs(6, seeds.size == 2, "chưa publish đủ 2 event")
                assertEquals(listOf(NEW, RESOLVED), statuses(6, seeds, Role.OPERATOR), "Bước 6: Status của 2 event trong API")
            },
        )
        finishWithBlockers()
    }

    @Test
    @Tag("TCEVT_036")
    @Tag("manual")
    @Tag("E2ECase")
    @Tag("Windows")
    @DisplayName("TCEVT_036 Xác minh event mức Critical và High bật cả loa và đèn tại phòng bảo vệ, event Medium và Low không bật; loa tự tắt sau 3 đến 5 giây, đèn sáng tới khi có người mở event.")
    fun TCEVT_036() {
        isolatedFeed(1)
        val camera = officeCamera(1)
        openList(1)
        broker(1)
        observerReady(1)
        fun loudTurn(name: String, severity: String, published: Int, watched: Int, opened: Int, extra: Duration = Duration.ZERO) {
            val seed = publish(published, "loa den $name", camera, severity)
            val id = seededId(seed, published)
            pauseUntil(seed.time.plus(ALARM_WATCH).plus(extra))
            val openedAt = openAlarmEvent(opened, id)
            assertTurn("loa-den-$name", seed, openedAt, watched, opened)
        }

        fun silentTurn(step: Int, name: String, severity: String) {
            val seed = publish(step, "loa den $name", camera, severity)
            if (severity != LOW) seededId(seed, step)
            pauseUntil(seed.time.plus(ALARM_WATCH))
            val log = readLog(step, handOver(step, "loa-den-$name", AlarmLog.NOTE))
            assertEquals(0 to 0, log.siren.size to log.light.size, "Bước $step: số lần loa phát, đèn sáng sau event mức $severity")
        }
        independently(
            { loudTurn("C", CRITICAL, published = 1, watched = 2, opened = 4, extra = Duration.ofSeconds(60)) },
            { loudTurn("H", HIGH, published = 5, watched = 5, opened = 6) },
            { silentTurn(7, "M", MEDIUM) },
            { silentTurn(8, "L", LOW) },
        )
    }

    @Test
    @Tag("TCEVT_037")
    @Tag("manual")
    @Tag("EdgeCase")
    @Tag("Windows")
    @DisplayName("TCEVT_037 Xác minh event Critical, High đến khi loa và đèn đang báo được gộp vào cùng một lượt báo.")
    fun TCEVT_037() {
        isolatedFeed(1)
        val camera = officeCamera(1)
        val delay = sirenDelay(1)
        openList(1)
        broker(1)
        observerReady(1)
        val first = publish(1, "gop 1", camera, CRITICAL)
        // Chưa biết độ trễ của loa thì coi lúc event 1 vào API là lúc loa bắt đầu phát
        seededId(first, 1)
        delay?.let { pauseUntil(AlarmLog.whileSirenSounds(first.time, it)) }
        val second = publish(1, "gop 2", camera, HIGH)
        val secondId = seededId(second, 1)
        pauseUntil(first.time.plusSeconds(30))
        val bell = EventBellPage()
        assertTrue(bell.open() && bell.waitUntil { listOf(first, second).all { bell.hasDetection(it.marker) } }, "Bước 3: hộp chuông có đủ 2 event")
        bell.toggle()
        val openedAt = openAlarmEvent(4, secondId)
        assertEquals(listOf(NEW, NEW), statuses(5, listOf(first, second)), "Bước 4, 5: API có đủ 2 event, Status vẫn là New")
        val log = readLog(2, handOver(2, "gop-luot-bao", AlarmLog.NOTE))
        val merged = log.siren.firstOrNull()?.covers(second.time) != false
        assertAll(
            { assertNull(log.sirenStart(first.time), "Bước 2: loa phát trong 5 giây") },
            { assertNull(log.lightStart(first.time), "Bước 2: đèn sáng trong 5 giây") },
            { if (merged) assertNull(log.sirenOnce(), "Bước 2: loa phát 1 lần rồi tự tắt, không phát lại vì event thứ hai") },
            { assertNull(log.lightUntil(openedAt), "Bước 2, 4: đèn sáng liên tục tới khi mở event thứ hai rồi tắt") },
        )
        requireFresh(2, log, first.time)
        needs(1, merged, "Event thứ hai không đến đúng lúc loa đang phát. Loa phát sau ${log.sirenDelay(first.time)} giây kể từ giờ publish, " +
            "khai số này ở $SIREN_DELAY rồi chạy lại")
    }

    /** Độ trễ của loa đo ở lượt trước, null khi chưa khai. */
    private fun sirenDelay(step: Int): Duration? = EnvConfig.optional(SIREN_DELAY)?.let { text ->
        val seconds = text.toDoubleOrNull()?.takeIf { it in 0.0..5.0 } ?: blocked(step, "$SIREN_DELAY cần là số giây từ 0 đến 5, ví dụ 1.4")
        Duration.ofMillis((seconds * 1_000).toLong())
    }

    // ── Người quan sát ────────────────────────────────────────────────────────

    private fun observerReady(step: Int) {
        operatorDone(step, "san-sang-quan-sat",
            "Đứng tại phòng bảo vệ, kiểm loa và đèn đang tắt. Đồng hồ chỉnh khớp máy chạy test.",
            "Từ lúc xác nhận, ghi mọi lần loa phát, đèn sáng kèm giờ, loa ghi tới 0,1 giây. Sau mỗi lượt có tệp ready mới hướng dẫn cách ghi kết quả.",
            "Ghi giờ hiện tại vào tệp confirmed, ví dụ 2026-12-16T21:14:32+07:00.")
    }

    private fun readLog(step: Int, request: InstallationCheckpoints.Request): AlarmLog {
        needs(step, !observerMissing, "Lượt trước chưa có kết quả quan sát loa, đèn")
        var rejected = ""
        fun read(): AlarmLog? = AlarmLog.read(request, today) { text ->
            if (text != rejected) log.warn("{}.confirmed sai dạng, giờ loa thiếu phần mười giây hoặc giờ ở tương lai, ghi lại theo hướng dẫn trong tệp ready", request.label)
            rejected = text
        }
        events.waitUntil(REPORT_LIMIT) { read() != null }
        val result = read()
        observerMissing = result == null
        return result ?: blocked(step, "thiếu kết quả quan sát loa, đèn đúng dạng trong ${request.label}.confirmed")
    }

    /** Một lượt báo của [seed]: bật trong 5 giây, loa tự tắt sau 3 đến 5 giây, đèn sáng tới [handledAt] rồi tắt. */
    private fun assertTurn(name: String, seed: Seed, handledAt: Instant, watched: Int, handled: Int) {
        val log = readLog(watched, handOver(watched, "quan-sat-$name", AlarmLog.NOTE))
        this.log.info("Loa phát sau {} giây kể từ giờ publish", log.sirenDelay(seed.time))
        assertAll(
            { assertNull(log.sirenStart(seed.time), "Bước $watched: loa phát trong 5 giây kể từ lúc publish") },
            { assertNull(log.lightStart(seed.time), "Bước $watched: đèn sáng trong 5 giây kể từ lúc publish") },
            { assertNull(log.sirenOnce(), "Bước $watched: loa tự tắt sau 3 đến 5 giây, không phát lại") },
            { assertNull(log.lightUntil(handledAt), "Bước $handled: đèn sáng tới khi mở hoặc xử lý event rồi tắt") },
        )
        requireFresh(watched, log, seed.time)
    }

    private fun requireFresh(step: Int, log: AlarmLog, since: Instant) {
        val early = log.early(since)
        needs(step, early.isEmpty(), "$early đã bật từ trước lượt này, cần quan sát lại")
    }

    // ── Web và API ────────────────────────────────────────────────────────────

    /** Mở chi tiết event đang báo, giữ trang hết hạn đèn phải tắt để người quan sát ghi giờ. Trả thời điểm bắt đầu mở. */
    private fun openAlarmEvent(step: Int, id: String): Instant {
        val openedAt = Instant.now()
        openDetail(step, id)
        pauseUntil(openedAt.plus(LIGHT_OFF_LIMIT))
        assertTrue(detail.statusIs(NEW), "Bước $step: Status vẫn là New sau khi mở xem")
        return openedAt
    }

    /**
     * Mở lần lượt các nơi TC nêu. [check] nhận tên nơi đang mở và kết quả chờ dữ liệu của nơi đó tải xong.
     * [leave] chạy sau khi đọc AI Events và sau khi đọc Dashboard, lúc hộp chuông đang đóng.
     */
    private fun eachAlarmPlace(step: Int, leave: () -> Unit = {}, check: (place: String, loaded: Boolean) -> Unit) {
        navBar.clickMenu(EVENTS_MENU)
        assertTrue(events.waitForPath(EventsPage.PATH, OPEN_LIMIT) && events.heading(), "Bước $step: mở AI Events")
        check("header và $EVENTS_MENU", waitForApiQuiet(OPEN_LIMIT))
        leave()
        val bell = EventBellPage()
        assertTrue(bell.open(), "Bước $step: mở hộp chuông")
        check("hộp chuông", waitForApiQuiet(OPEN_LIMIT))
        bell.toggle()
        navBar.clickMenu(DASHBOARD)
        assertTrue(layout.waitForTitle(), "Bước $step: mở Dashboard")
        check(DASHBOARD, waitForApiQuiet(OPEN_LIMIT))
        leave()
    }

    /** Tên các nút ở từng nơi lúc đèn đang tắt, để so với lúc đèn sáng. */
    private fun controlsWithLightOff(step: Int): Map<String, Set<String>> = buildMap {
        eachAlarmPlace(step) { place, loaded ->
            needs(step, loaded, "$place chưa tải xong dữ liệu nên chưa có đủ danh sách nút lúc đèn tắt")
            put(place, events.controls().map { it.name }.toSet())
        }
    }

    /** Đọc đủ mọi nơi rồi mới so. Thông báo nổi thì bấm đóng và gọi [onNoticeClosed], giờ đèn tắt sẽ cho biết nút đóng có tắt đèn không. */
    private fun assertNoAlarmControl(step: Int, usual: Map<String, Set<String>>, marker: String, onNoticeClosed: () -> Unit) {
        val found = mutableMapOf<String, List<String>>()
        eachAlarmPlace(step, leave = { if (events.closeNotices()) onNoticeClosed() }) { place, loaded ->
            found[place] = events.alarmControls(usual.getValue(place), marker)
            if (!loaded) block("Bước $step chưa kiểm được hết nút ở $place vì dữ liệu chưa tải xong sau 10 giây")
        }
        assertEquals(emptyMap<String, List<String>>(), found.filterValues { it.isNotEmpty() },
            "Bước $step: nút mới hiện khi đèn sáng, nút về loa hoặc đèn")
    }

    /** Payload của các TC loa, đèn dùng khu vực "Văn phòng" cho camera đang có trên web. */
    private fun officeCamera(step: Int) = CameraFixture(camera(step).id, OFFICE)

    private fun statuses(step: Int, seeds: List<Seed>, role: Role = Role.SYSTEM_ADMIN): List<String?> {
        val result = EventApiClient(tokenOf(role)).use { it.list(50) }
        assertEquals(200, result.status, "Bước $step: GET /api/events")
        return seeds.map { EventResponseSpec.status(EventResponseSpec.find(result, it.marker)) }
    }

    private fun offlineEvents(step: Int, camera: String): Set<String> = firstPage(step).items
        .filter { EventResponseSpec.type(it) == CAMERA_OFFLINE && EventResponseSpec.camera(it) == camera }
        .map { requiredValue(EventResponseSpec.id(it), "Bước $step: event có mã") }.toSet()

    private fun cameraOnline(step: Int, id: String): Boolean {
        val result = CameraApiClient(tokenOf()).use { it.list() }
        assertEquals(200, result.status, "Bước $step: GET danh sách camera")
        return CameraListSpec.managementCameras(result).singleOrNull { it.identity == id }?.reportedStatus.equals(ONLINE, true)
    }

    private companion object {
        const val DASHBOARD = "Dashboard"
        const val OFFICE = "Văn phòng"
        const val ONLINE = "Online"
        const val REPORT_LIMIT = 600_000L
        const val SIREN_DELAY = "SF_TCEVT_SIREN_DELAY_SECONDS"
        val API_INTERVAL = TimeUnit.SECONDS.toNanos(5)

        /** Đủ cho loa bật trong 5 giây rồi tự tắt trong 5 giây. */
        val ALARM_WATCH: Duration = Duration.ofSeconds(10)
        val LOSS_WATCH: Duration = Duration.ofSeconds(70)
        val RECOVERY: Duration = Duration.ofSeconds(60)
    }
}
