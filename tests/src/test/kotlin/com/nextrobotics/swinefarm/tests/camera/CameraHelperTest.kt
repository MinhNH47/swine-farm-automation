package com.nextrobotics.swinefarm.tests.camera

import com.nextrobotics.swinefarm.api.spec.CameraActivitySpec
import com.nextrobotics.swinefarm.api.spec.CameraListSpec
import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.pages.camera.CameraManagementPage
import com.nextrobotics.swinefarm.pages.camera.CameraManagementPage.PipelineAction
import com.nextrobotics.swinefarm.pages.camera.CameraManagementPage.PipelineTarget
import com.nextrobotics.swinefarm.pages.common.DeleteControlsPage
import com.nextrobotics.swinefarm.tests.support.CameraActionSupport
import com.nextrobotics.swinefarm.tests.support.SentCommand
import com.nextrobotics.swinefarm.tests.support.restoreState
import com.nextrobotics.swinefarm.tests.support.retryRestore
import com.nextrobotics.swinefarm.tests.support.throwFailureFirst
import com.nextrobotics.swinefarm.tests.support.withMarkup
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertDoesNotThrow
import org.junit.jupiter.api.assertThrows
import org.opentest4j.TestAbortedException
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import java.time.Instant

/** Kiểm hàm hỗ trợ của Camera Management trên dữ liệu tự viết, không mở web, không gọi API. */
class CameraHelperTest {

    @Test
    fun badStreamChangesOnlyPrimaryInputAndAddMustBeDisabled() {
        com.nextrobotics.swinefarm.tests.support.withMarkup("""<div role="dialog"><h2>Add New Camera</h2>
            <div><label>Main Stream URL</label><input value="main"></div>
            <div><label>Sub Stream URL</label><input value="sub"></div>
            <button disabled>Add Camera &amp; Deploy to Edge</button></div>""") {
            val editor = com.nextrobotics.swinefarm.pages.camera.CameraWizardPage(it)
            editor.replaceMainStream("main-sai")
            assertEquals("main-sai", editor.fieldValue("Main Stream URL"))
            assertEquals("sub", editor.fieldValue("Sub Stream URL"))
            assertTrue(editor.submitDisabled())
        }
    }

    @Test
    fun comparesOnlyTheDeclaredSettingsOfACamera() {
        fun settings(json: String) = CameraListSpec.managementCameras(ApiResult(200, """{"items":[$json]}""")).single().settings
        val before = settings("""{"cameraId":"C1","name":"Cong","vendor":"Hikvision","cameraStatus":"offline","pipelines":[{"service":"PPE","state":"running"}]}""")
        assertAll(
            { assertEquals(before, settings("""{"cameraId":"C1","name":"Cong","vendor":"Hikvision","cameraStatus":"online","pipelines":[]}""")) },
            { assertNotEquals(before, settings("""{"cameraId":"C1","name":"Cong 2","vendor":"Hikvision"}""")) },
            { assertNotEquals(before, settings("""{"cameraId":"C1","name":"Cong"}""")) },
        )
    }

    @Test
    fun readsTimesOnlyWhenEveryRowHasOne() {
        fun times(json: String) = CameraActivitySpec.times(ApiResult(200, json), "at")
        assertAll(
            { assertEquals(listOf(Instant.parse("2026-12-26T01:00:00Z")), times("""{"items":[{"at":"2026-12-26T08:00:00+07:00"}]}""")) },
            { assertEquals(emptyList<Instant>(), times("""{"items":[]}""")) },
            { assertNull(times("""{"items":[{"at":"2026-12-26T08:00:00+07:00"},{"time":"x"}]}""")) },
            { assertNull(times("""{"message":"x"}""")) },
        )
    }

    @Test
    fun followsThePathToTheFrameTime() {
        val result = ApiResult(200, """{"data":{"lastFrameAt":"2026-12-26T01:00:00Z","fps":12}}""")
        assertAll(
            { assertEquals(Instant.parse("2026-12-26T01:00:00Z"), CameraActivitySpec.instantAt(result, "data.lastFrameAt")) },
            { listOf("lastFrameAt", "data", "data.fps", "data.lastFrameAt.value").forEach { assertNull(CameraActivitySpec.instantAt(result, it), it) } },
        )
    }

    @Test
    fun reportsTheFailureBeforeTheMissingConfirmation() {
        val missing = TestAbortedException("chưa có xác nhận")
        val failure = AssertionError("quá hạn")
        assertAll(
            { assertDoesNotThrow { throwFailureFirst(emptyList()) } },
            { assertSame(missing, assertThrows<TestAbortedException> { throwFailureFirst(listOf(missing)) }) },
            {
                assertSame(failure, assertThrows<AssertionError> { throwFailureFirst(listOf(missing, failure)) })
                assertSame(missing, failure.suppressed.single())
            },
        )
    }

    /** Bảng hiện trước, quyền tải xong mới thêm icon thùng rác. */
    @Test
    fun seesTheDeleteIconAddedAfterTheTable() {
        withMarkup(
            """<table><tr><td>Cam 1</td><td id="actions"></td></tr></table>
            <script>setTimeout(() => {
                document.getElementById('actions').innerHTML = '<svg class="lucide lucide-trash-2" width="16" height="16"></svg>'
            }, 500)</script>""",
        ) {
            val controls = DeleteControlsPage(it)
            assertEquals(emptyList<String>(), controls.onPage(), "đọc một lần ngay khi bảng hiện thì chưa thấy")
            assertEquals(listOf(DeleteControlsPage.TRASH_ICON), controls.appearingOnPage(3_000))
        }
        withMarkup("<table><tr><td>Cam 1</td></tr></table>") { assertEquals(emptyList<String>(), DeleteControlsPage(it).appearingOnPage(300)) }
    }

    /** Lệnh bật báo hết giờ, API còn trả "stopped" thêm vài nhịp rồi mới chạy: vẫn phải dừng lại. */
    @Test
    fun waitsForTheLastCommandBeforeRestoring() {
        val api = FakeState("stopped", "stopped", "stopped", "running")
        assertNull(api.restore(wanted = "stopped", last = "running"))
        assertEquals(listOf("stopped"), api.sent)
    }

    /** Lệnh bật quá hạn của bước kiểm rồi service mới chạy: phần dọn của TCCAM_010 phải chờ và dừng lại. */
    @Test
    fun aServiceStartingAfterTheLimitIsStoppedAgain() {
        withMarkup(
            """<table><tbody><tr><td><div><div><div>Cam 1</div><div>C1</div></div></div></td><td></td><td></td><td></td><td></td><td></td><td></td><td></td>
              <td><div id="service"></div></td></tr></tbody></table>
            <script>
              window.sent = []
              const button = (icon, action) => '<button onclick="press(this.id)" id="' + action + '"><svg class="lucide ' + icon + '" width="16" height="16"></svg></button>'
              const show = running => {
                document.body.dataset.state = running ? 'running' : 'stopped'
                document.getElementById('service').innerHTML = '<span>PPE</span><span>' + (running ? 'Running' : 'Stopped') + '</span>' +
                  (running ? button('lucide-refresh-cw', 'restart') + button('lucide-square', 'stop') : button('lucide-play', 'start'))
              }
              const press = action => { sent.push(action); setTimeout(() => show(action === 'start'), action === 'start' ? 2700 : 100) }
              show(false)
            </script>""",
        ) { page ->
            PipelineFlow().startTooSlowlyThenRestore(CameraManagementPage(page)) {
                ApiResult(200, """{"items":[{"cameraId":"C1","pipelines":[{"service":"PPE","state":"${page.evaluate("document.body.dataset.state")}"}]}]}""")
            }
            assertEquals("start,stop stopped", page.evaluate("sent.join() + ' ' + document.body.dataset.state"))
        }
    }

    /** Gọi đúng hàm bấm lệnh và trả lại mà các ca điều khiển pipeline dùng. */
    private class PipelineFlow : CameraActionSupport() {
        fun startTooSlowlyThenRestore(view: CameraManagementPage, cameras: () -> ApiResult) {
            val target = PipelineTarget("C1", "PPE", setOf("PPE"))
            val late = assertThrows<AssertionError> { command(view, target, PipelineAction.START, 2_000, "Stopped", RUNNING_LABEL, 2) }
            assertTrue(late.message.orEmpty().startsWith("Bước 2"), late.message)
            restorePipeline(view, target, STOPPED, "Stopped", 7, cameras) {}
        }
    }

    @Test
    fun restoresOnlyWhenTheStateDiffers() {
        val same = FakeState("running")
        val changed = FakeState("stopped")
        assertAll(
            { assertNull(same.restore(wanted = "running", last = null)) },
            { assertEquals(emptyList<String>(), same.sent) },
            { assertNull(changed.restore(wanted = "running", last = "stopped")) },
            { assertEquals(listOf("running"), changed.sent) },
        )
    }

    @Test
    fun reportsWhatCouldNotBeRestored() {
        val stuck = FakeState("stopped")
        val ignored = FakeState("stopped", obeys = false)
        val silent = FakeState(null)
        assertAll(
            { assertTrue("chưa có kết quả" in stuck.restore(wanted = "stopped", last = "running").orEmpty(), "lệnh cuối còn treo") },
            { assertTrue("chưa về running" in ignored.restore(wanted = "running", last = null).orEmpty(), "lệnh trả lại không có tác dụng") },
            { assertTrue("chưa đọc được" in silent.restore(wanted = "running", last = null).orEmpty(), "không gửi lệnh khi chưa biết trạng thái") },
            { assertEquals(emptyList<String>(), stuck.sent + silent.sent) },
        )
    }

    /** Ảnh của lần mở hộp vẽ đầu tiên không tải kịp: vẫn phải đọc lại và kéo vùng về. */
    @Test
    fun aFailedReadDoesNotStopTheRestore() {
        val slowPhoto = FakeState(UNREADABLE, "moved")
        val broken = FakeState(UNREADABLE)
        assertAll(
            { assertNull(slowPhoto.restore(wanted = "original", last = "moved")) },
            { assertEquals(listOf("original"), slowPhoto.sent) },
            { assertEquals("chưa đọc được trạng thái: ảnh chưa tải xong", broken.restore(wanted = "original", last = "moved")) },
            { assertEquals(emptyList<String>(), broken.sent) },
        )
    }

    @Test
    fun repeatsARestoreUntilItSucceeds() {
        var runs = 0
        retryRestore(3, LOG) { if (++runs < 3) throw AssertionError("lần $runs") }
        assertEquals(3, runs)
        retryRestore(3, LOG) { runs++ }
        assertEquals(4, runs, "xong từ lần đầu thì không làm lại")
        assertEquals("lần 3", assertThrows<AssertionError> { runs = 0; retryRestore(3, LOG) { throw AssertionError("lần ${++runs}") } }.message)
    }

    /** API giả: mỗi lần đọc trả giá trị kế tiếp của [states], hết thì giữ giá trị cuối. Mỗi giây chờ tương ứng một lần đọc. */
    private class FakeState(vararg states: String?, private val obeys: Boolean = true) {
        private val pending = ArrayDeque(states.asList())
        val sent = mutableListOf<String>()

        fun restore(wanted: String, last: String?): String? = restoreState(
            SentCommand(wanted, 5_000), last?.let { SentCommand(it, 5_000) },
            read = {
                val state = if (pending.size > 1) pending.removeFirst() else pending.first()
                if (state == UNREADABLE) throw AssertionError("ảnh chưa tải xong") else state
            },
            poll = { limit, reached -> (0 until limit / 1000).any { reached() } },
        ) {
            sent += wanted
            if (obeys) { pending.clear(); pending += wanted }
        }
    }

    private companion object {
        const val UNREADABLE = "đọc lỗi"
        val LOG: Logger = LoggerFactory.getLogger(CameraHelperTest::class.java)
    }
}
