package com.nextrobotics.swinefarm.tests.support

import com.nextrobotics.swinefarm.api.spec.CameraListSpec
import com.nextrobotics.swinefarm.api.spec.CameraListSpec.ManagementCamera
import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.base.BasePage
import com.nextrobotics.swinefarm.pages.camera.CameraManagementPage
import com.nextrobotics.swinefarm.pages.camera.CameraManagementPage.PipelineAction
import com.nextrobotics.swinefarm.pages.camera.CameraManagementPage.PipelineTarget
import com.nextrobotics.swinefarm.pages.camera.CameraWizardPage
import com.nextrobotics.swinefarm.pages.camera.CameraWizardPage.Step
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.assertNotNull
import java.util.concurrent.TimeUnit

/** Thao tác trên Camera Management dùng chung: mở bảng, sửa tên, dừng và bật service. */
abstract class CameraActionSupport : BlockerTest() {
    private val sentCommands = mutableMapOf<String, SentCommand>()

    protected fun openList(view: CameraManagementPage, step: Int = 1) {
        view.navigate(CameraManagementPage.PATH)
        assertTrue(view.waitUntil(10_000) { view.isCameraTableVisible() }, "Bước $step: bảng Quản lý camera đã mở")
    }

    protected fun assertStep(view: CameraWizardPage, step: Step, number: Int) {
        assertTrue(view.waitUntil { view.at(step) }, "Bước $number: mở " + step.title)
    }

    protected fun next(view: CameraWizardPage, step: Step, number: Int) {
        view.next()
        assertStep(view, step, number)
    }

    protected fun toConfirm(view: CameraWizardPage, current: Step, number: Int) {
        Step.entries.drop(current.ordinal + 1).forEach { next(view, it, number) }
    }

    protected fun openEdit(id: String, step: Int, view: CameraManagementPage, editor: CameraWizardPage) {
        view.openEditById(id)
        assertStep(editor, Step.INFO, step)
    }

    protected fun saveEdit(editor: CameraWizardPage, step: Int, timeoutMs: Long = 5_000): Long {
        assertTrue(editor.submitEnabled(), "Bước $step: nút Lưu thay đổi khả dụng")
        val started = System.nanoTime()
        editor.confirm()
        assertTrue(observeWithin(editor, started, timeoutMs) { !editor.isOpen() }, "Bước $step: hộp sửa đóng sau khi lưu")
        return started
    }

    protected fun closeEditor(view: CameraWizardPage, step: Int) {
        view.close()
        assertFalse(view.isOpen(), "Bước $step: hộp camera đóng")
    }

    protected fun renameCamera(view: CameraManagementPage, editor: CameraWizardPage, id: String, name: String, step: Int) {
        openEdit(id, step, view, editor)
        editor.changeName(name)
        assertTrue(editor.basics().name == name, "Bước $step: ô tên nhận giá trị mới")
        toConfirm(editor, Step.INFO, step)
        sending(nameOf(id), name, SAVE_LIMIT)
        val saved = saveEdit(editor, step)
        assertTrue(observeWithin(view, saved, 5_000) { view.rowDetails(id)?.name == name }, "Bước $step: bảng hiện tên đã lưu")
    }

    protected fun pipelineTarget(record: ManagementCamera, service: String, step: Int): PipelineTarget {
        val names = record.pipelines?.map { it.service }
        assertNotNull(names, "Bước $step: API cần danh sách service của riêng camera")
        assertTrue(service in names && names.size == names.toSet().size, "Bước $step: service phải có và duy nhất trên camera")
        val id = record.identity
        assertNotNull(id, "Bước $step: mã camera mục tiêu")
        return PipelineTarget(id, service, names.toSet())
    }

    protected fun command(
        view: CameraManagementPage, target: PipelineTarget, action: PipelineAction,
        timeout: Long, before: String, after: String, step: Int,
    ) {
        sending(stateOf(target), if (action == PipelineAction.STOP) STOPPED else RUNNING, timeout)
        val started = System.nanoTime()
        view.actOnService(target, before, action)
        val expected = if (action == PipelineAction.STOP) setOf(PipelineAction.START) else RUNNING_ACTIONS
        assertTrue(observeWithin(view, started, timeout) {
            view.serviceHasStatus(target, after) && view.serviceActions(target, after) == expected
        }, "Bước $step: trạng thái và nút pipeline cập nhật trong thời hạn")
    }

    // ── Trả lại ───────────────────────────────────────────────────────────────

    protected fun nameOf(id: String) = "tên của $id"

    protected fun stateOf(target: PipelineTarget) = "${target.service} của ${target.id}"

    /** Ghi lệnh sắp gửi lên [subject] để [putBack] biết phải chờ trạng thái nào. Gọi trước khi gửi: lệnh báo hết giờ vẫn có thể được web xử lý sau đó. */
    protected fun sending(subject: String, state: String, limitMs: Long) {
        sentCommands[subject] = SentCommand(state, limitMs)
    }

    /**
     * API phải trả 403 cho lệnh [send], lệnh này đổi [subject] sang [state] nếu web nhận nhầm. Ghi trước khi gửi để bước trả lại chờ được lệnh đó,
     * chỉ mã 403 mới chắc là không đổi gì.
     */
    protected fun assertForbidden(subject: String, state: String, limitMs: Long, what: String, send: () -> ApiResult) {
        val previous = sentCommands[subject]
        sending(subject, state, limitMs)
        val status = send().status
        if (status == 403) {
            if (previous == null) sentCommands.remove(subject) else sentCommands[subject] = previous
        }
        assertEquals(403, status, what)
    }

    /** Đưa [subject] về [state] rồi chờ API xác nhận, dùng trong bước trả lại. [read] trả null hoặc ném lỗi khi chưa đọc được, [send] gửi lệnh trả lại. */
    protected fun putBack(view: BasePage, subject: String, state: String, limitMs: Long, step: Int, read: () -> String?, send: () -> Unit) {
        val problem = restoreState(SentCommand(state, limitMs), sentCommands[subject], read, { limit, reached -> pollApi(view, limit, reached) }, send)
        assertTrue(problem == null, "Bước $step: trả lại $subject: $problem")
    }

    /** Đưa service của [target] về [RUNNING] hoặc [STOPPED]. [cameras] đọc danh sách camera từ API, [open] mở bảng có dòng của camera. */
    protected fun restorePipeline(
        view: CameraManagementPage, target: PipelineTarget, state: String, stoppedLabel: String, step: Int, cameras: () -> ApiResult, open: () -> Unit,
    ) {
        val limit = if (state == RUNNING) START_LIMIT else STOP_LIMIT
        fun read() = readForRestore(cameras)?.let(CameraListSpec::managementCameras)?.state(target.id, target.service)
        putBack(view, stateOf(target), state, limit, step, ::read) {
            open()
            if (state == RUNNING) command(view, target, PipelineAction.START, limit, stoppedLabel, RUNNING_LABEL, step)
            else command(view, target, PipelineAction.STOP, limit, RUNNING_LABEL, stoppedLabel, step)
        }
    }

    /** Hỏi API mỗi giây tới khi [reached] hoặc hết [limitMs]. */
    protected fun pollApi(view: BasePage, limitMs: Long, reached: () -> Boolean): Boolean {
        var next = System.nanoTime()
        return view.waitUntil(limitMs) {
            if (System.nanoTime() < next) return@waitUntil false
            reached().also { next = System.nanoTime() + TimeUnit.SECONDS.toNanos(1) }
        }
    }

    protected fun List<ManagementCamera>.state(id: String, service: String): String? =
        singleOrNull { it.identity == id }?.pipelines?.singleOrNull { it.service == service }?.state

    protected companion object {
        const val ONLINE = "Online"
        const val RUNNING = "running"
        const val STOPPED = "stopped"
        const val RUNNING_LABEL = "Running"
        const val SAVE_LIMIT = 5_000L
        private const val START_LIMIT = 30_000L
        private const val STOP_LIMIT = 10_000L
        val RUNNING_ACTIONS = setOf(PipelineAction.STOP, PipelineAction.RESTART)
    }
}
