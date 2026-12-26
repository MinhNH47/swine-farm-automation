package com.nextrobotics.swinefarm.tests.face

import com.google.gson.JsonObject
import com.nextrobotics.swinefarm.api.client.EventApiClient
import com.nextrobotics.swinefarm.api.client.FaceApiClient
import com.nextrobotics.swinefarm.api.spec.EventResponseSpec
import com.nextrobotics.swinefarm.core.utils.TimeText
import com.nextrobotics.swinefarm.pages.common.AccessLogPage.Row
import com.nextrobotics.swinefarm.pages.common.NavBarPage
import com.nextrobotics.swinefarm.pages.events.EventDetailPage
import com.nextrobotics.swinefarm.pages.events.EventsPage
import com.nextrobotics.swinefarm.pages.face.FaceAccessPage
import com.nextrobotics.swinefarm.pages.face.FaceAccessPage.Tab
import com.nextrobotics.swinefarm.pages.face.FaceLogPage
import com.nextrobotics.swinefarm.pages.face.FaceVerificationPage
import com.nextrobotics.swinefarm.pages.face.FaceVerificationPage.Button
import com.nextrobotics.swinefarm.pages.face.GateDecisionPage
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.assertNotNull
import org.junit.jupiter.api.function.Executable
import java.time.Duration
import java.time.Instant

/**
 * Lượt nhận dạng do người thật đứng trước camera. Test ghi tệp `ready` kèm hướng dẫn, vừa chờ tệp `confirmed` vừa đọc trang.
 * Tệp `confirmed` ghi mốc người bước vào hình bầu dục, tạo sau khi người đó rời đi. Không gửi MQTT để giả lượt.
 */
abstract class FacePassSupport : FaceTestSupport() {
    protected val events = EventsPage()

    /** Một điều phải hiện trong 5 giây từ lúc người bước vào; [shown] phải còn sai trước khi người thao tác bắt đầu. */
    protected class Live(val what: String, val shown: () -> Boolean) {
        var seenAt: Instant? = null
            private set

        fun observe() {
            if (seenAt == null && shown()) seenAt = Instant.now()
        }
    }

    /** Danh sách lượt đang hiện ở một màn hình; mỗi lượt là tên, giờ, kết quả. */
    protected class Screen(val name: String, val keys: () -> List<List<String>>)

    /** [entered] là lúc người bước vào, [key] là lượt mới duy nhất, giống nhau ở mọi màn hình. */
    protected class Arrival(val entered: Instant, val key: List<String>)

    /** Camera QA có pipeline đang chạy; test tự bật nếu cần và trả về trạng thái đầu. */
    protected fun runningCamera(): FaceCamera {
        val camera = faceCamera(running = null)
        openModule()
        chooseCamera(camera)
        val running = isRunning(camera, 1)
        keepPipeline(camera, running)
        if (!running) startPipeline(camera, 1)
        return camera
    }

    /** Bật pipeline của camera đang chọn; test đã đăng ký trả lại bằng [keepPipeline] trước đó. */
    protected fun startPipeline(camera: FaceCamera, step: Int) {
        assertTrue(face.waitUntil { verification.button(Button.START)?.enabled == true }, "Bước $step: Start Pipeline bấm được")
        issueStart { verification.press(Button.START) }
        assertTrue(face.waitUntil(startLimit()) { isRunning(camera, step) }, "Bước $step: pipeline chạy")
    }

    protected fun stopPipeline(camera: FaceCamera, step: Int) {
        verification.press(Button.STOP)
        val stopped = face.waitUntil(startLimit()) { verification.runningFrame() == null && verification.button(Button.START)?.enabled == true }
        assertTrue(stopped, "Bước $step: khung xanh không còn, Start Pipeline bấm được")
        assertEquals(false, isRunning(camera, step), "Bước $step: API báo pipeline đã tắt")
    }

    /** Danh sách của tab Face Verification đang mở. Chờ tải xong trước, để lượt cũ hiện muộn không bị tính là lượt mới. */
    protected fun recentScreen(step: Int = 1): Screen {
        waitForQuietNetwork(face)
        if (!face.waitUntil { allAnswered(FaceApiClient.ACCESS_LOG) }) blocked(step, "danh sách nhận dạng gần đây chưa tải xong")
        return Screen("Danh sách nhận dạng gần đây") { verification.recentRows().map { passKey(it.name, it.time, it.badge) } }
    }

    /** Về tab Face Verification của [camera] đang chạy sau khi xem tab khác. */
    protected fun returnToCamera(camera: FaceCamera, step: Int): Screen {
        face.openTab(Tab.VERIFICATION)
        chooseCamera(camera, step)
        return recentScreen(step)
    }

    /** Dòng Access Log của lượt [pass]. */
    protected fun rowOf(pass: Arrival, camera: FaceCamera, step: Int): Row {
        openLog(step)
        fun row() = logRows(camera).firstOrNull { passKey(it) == pass.key }
        face.waitUntil { row() != null }
        val row = row()
        assertNotNull(row, "Bước $step: Access Log có lượt vừa phát sinh")
        return row
    }

    /** Access Log mở ở tab thứ hai trước khi có lượt, để thấy lượt của [camera] ở cả 2 màn hình cùng lúc. */
    protected fun secondTabLog(camera: FaceCamera): Screen {
        val tab = openNewTab()
        switchToTab(0)
        val access = FaceAccessPage(tab)
        val log = FaceLogPage(tab)
        access.navigate(FaceAccessPage.PATH)
        assertTrue(access.waitForTitle(FaceAccessPage.TITLE_EN, OPEN_LIMIT), "Bước 1: trang mở ở tab thứ hai")
        openLog(1, log, access)
        return logScreen(camera, log)
    }

    protected fun logScreen(camera: FaceCamera, log: FaceLogPage = accessLog) = Screen("Access Log") { logRows(camera, page = log).map(::passKey) }

    /** Người A đeo khẩu trang, người chưa đăng ký: nhãn [result], không ghi tên hồ sơ nào. */
    protected fun assertNobodyPass(pass: Arrival, result: String, step: Int) {
        assertEquals(result, pass.key.last(), "Bước $step: nhãn của lượt")
        assertNobody(pass.key.first(), step, "lượt $result")
    }

    protected fun assertPersonPass(pass: Arrival, name: String, result: String, step: Int) =
        assertSame(listOf(name, result), listOf(pass.key.first(), pass.key.last()), "Bước $step: tên hồ sơ, nhãn $result")

    /** Các event mới nhất của [camera] trên API. */
    protected fun eventsOf(camera: FaceCamera, step: Int): List<JsonObject> =
        rowsOf(EventApiClient(tokenOf()).use { it.list(EVENT_LIMIT) }, step, "API events").filter { EventResponseSpec.camera(it) == camera.code }

    protected fun eventIds(camera: FaceCamera, step: Int): Set<String> = eventsOf(camera, step).mapNotNull(EventResponseSpec::id).toSet()

    /** Event duy nhất của [camera] cùng giờ với [pass] và chưa có trong [old]. */
    protected fun eventOf(pass: Arrival, camera: FaceCamera, old: Set<String>, step: Int): JsonObject {
        fun added() = eventsOf(camera, step).filter { EventResponseSpec.id(it) !in old && eventClock(it) == pass.key[1] }
        face.waitUntil(OPEN_LIMIT) { added().isNotEmpty() }
        val event = added().singleOrNull()
        assertNotNull(event, "Bước $step: có đúng một event mới cùng giờ với lượt ${pass.key.last()}")
        return event
    }

    /**
     * Chủ hồ sơ test vào cổng khi tab Face Verification đang mở: thêm 1 lượt Denied, event Critical có trên API trong 5 giây.
     * API events chỉ được hỏi sau khi thấy lượt mới, vì event có trước lượt thì không phải của lượt này. Trả về lượt và id event.
     */
    protected fun deniedPass(camera: FaceCamera, label: String, step: Int): Pair<Arrival, String> {
        val old = eventIds(camera, step)
        val recent = returnToCamera(camera, step)
        val known = recent.keys().toSet()
        fun critical() = eventsOf(camera, step).any { EventResponseSpec.id(it) !in old && EventResponseSpec.severity(it) == CRITICAL }
        val pass = arrival(
            step, label, "Chủ hồ sơ test đứng trong hình bầu dục rồi rời đi", listOf(recent),
            Live("event $CRITICAL trên API") { recent.keys().any { it !in known } && critical() },
        )
        assertEquals(FaceVerificationPage.DENIED, pass.key.last(), "Bước $step: nhãn của lượt")
        val event = eventOf(pass, camera, old, step)
        assertEquals(CRITICAL, EventResponseSpec.severity(event), "Bước $step: mức event của lượt Denied")
        return pass to (EventResponseSpec.id(event) ?: blocked(step, "API events không trả id"))
    }

    /** AI Events có event [id] mức Critical, mở ra xem được ảnh bằng chứng. */
    protected fun assertCriticalEvent(id: String, step: Int) {
        navBar.clickMenu(NavBarPage.EVENTS_MENU_EN)
        assertTrue(events.waitForRows(), "Bước $step: danh sách AI Events hiện")
        assertTrue(events.waitUntil { events.hasEventId(id) }, "Bước $step: bảng có event của lượt")
        assertEquals(listOf(CRITICAL), events.rows().filter { it.id == id }.map { it.values.getOrNull(severityColumn()) }, "Bước $step: mức event trên bảng")
        assertTrue(events.clickViewById(id), "Bước $step: bấm được icon mắt của event")
        assertEquals(id, EventDetailPage().waitForDetail(OPEN_LIMIT), "Bước $step: mở đúng chi tiết event")
        assertTrue(GateDecisionPage().waitForPhoto(), "Bước $step: event có ảnh bằng chứng")
    }

    protected fun severityColumn(): Int = events.columns().indexOfFirst { it.equals("SEVERITY", ignoreCase = true) }

    /** Từ trang khác về lại FaceID Access Control bằng sidebar. */
    protected fun returnToModule(step: Int) {
        navBar.clickMenu(NavBarPage.FACEID_MENU_EN)
        assertTrue(face.waitForTitle(FaceAccessPage.TITLE_EN, OPEN_LIMIT), "Bước $step: mở lại trang FaceID Access Control")
    }

    protected fun eventClock(event: JsonObject): String = EventResponseSpec.time(event)?.let(TimeText::vietnamLines)?.last().orEmpty()

    /** Nhờ người thao tác theo [instruction], gọi [observe] liên tục tới khi có tệp xác nhận; trả về mốc người bước vào. */
    protected fun awaitPerson(step: Int, label: String, instruction: String, observe: () -> Unit): Instant {
        val request = requestAction(label, listOf(instruction, "Tệp confirmed ghi mốc giờ người bước vào hình bầu dục, tạo sau khi người đó rời đi."))
        val deadline = System.nanoTime() + WAIT_FOR_PERSON.toNanos()
        while (System.nanoTime() < deadline) {
            observe()
            checkpoints().await(request, OBSERVE_EVERY)?.let { return it }
        }
        blocked(step, "hết hạn chờ người thao tác $label")
    }

    /** Mỗi màn hình trong [screens] thêm đúng 1 lượt, cùng một lượt; mọi [live] hiện trong 5 giây. */
    protected fun arrival(step: Int, label: String, instruction: String, screens: List<Screen>, vararg live: Live): Arrival {
        val before = screens.associateWith { it.keys().toSet() }
        fun added(screen: Screen) = screen.keys().filterNot { it in before.getValue(screen) }
        live.firstOrNull { it.shown() }?.let { blocked(step, "trang đã đúng trước khi người vào, không phân biệt được lượt mới (${it.what})") }
        val checks = screens.map { screen -> Live("${screen.name} thêm lượt mới") { added(screen).isNotEmpty() } } + live
        val entered = awaitPerson(step, label, instruction) { checks.forEach(Live::observe) }
        val deadline = entered.plusMillis(LIVE_LIMIT)
        val left = Duration.between(Instant.now(), deadline).toMillis()
        if (left > 0) face.waitUntil(left) { checks.forEach(Live::observe); checks.all { it.seenAt != null } }
        assertAll(checks.map { check -> Executable {
            val seen = check.seenAt
            assertTrue(seen != null && !seen.isAfter(deadline), "Bước $step: ${check.what} trong 5 giây từ lúc người bước vào")
        } })
        // Người đã rời đi: chờ thêm để thấy lượt ghi lặp nếu có.
        face.waitUntil(REPEAT_WINDOW) { screens.any { added(it).size > 1 } }
        val rows = screens.map(::added)
        assertAll(screens.zip(rows).map { (screen, added) -> Executable { assertEquals(1, added.size, "Bước $step: ${screen.name} chỉ thêm 1 lượt") } })
        assertSame(1, rows.distinct().size, "Bước $step: các màn hình ghi cùng một lượt (tên, giờ, kết quả)")
        return Arrival(entered, rows.first().single())
    }

    protected companion object {
        const val LIVE_LIMIT = 5_000L
        const val MEDIUM = "Medium"
        const val CRITICAL = "Critical"
        private const val EVENT_LIMIT = 50
        private const val REPEAT_WINDOW = 5_000L
        private val OBSERVE_EVERY: Duration = Duration.ofMillis(200)
        private val WAIT_FOR_PERSON: Duration = Duration.ofMinutes(10)
    }
}
