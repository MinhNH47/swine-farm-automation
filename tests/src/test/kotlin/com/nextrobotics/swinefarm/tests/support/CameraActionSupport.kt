package com.nextrobotics.swinefarm.tests.support

import com.nextrobotics.swinefarm.api.spec.CameraListSpec.ManagementCamera
import com.nextrobotics.swinefarm.pages.camera.CameraManagementPage
import com.nextrobotics.swinefarm.pages.camera.CameraManagementPage.PipelineAction
import com.nextrobotics.swinefarm.pages.camera.CameraManagementPage.PipelineTarget
import com.nextrobotics.swinefarm.pages.camera.CameraWizardPage
import com.nextrobotics.swinefarm.pages.camera.CameraWizardPage.Step
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.assertNotNull

/** Thao tác trên Camera Management dùng chung: mở bảng, sửa tên, dừng và bật service. */
abstract class CameraActionSupport : BlockerTest() {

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
        val started = System.nanoTime()
        view.actOnService(target, before, action)
        val expected = if (action == PipelineAction.STOP) setOf(PipelineAction.START) else RUNNING_ACTIONS
        assertTrue(observeWithin(view, started, timeout) {
            view.serviceHasStatus(target, after) && view.serviceActions(target, after) == expected
        }, "Bước $step: trạng thái và nút pipeline cập nhật trong thời hạn")
    }

    protected fun List<ManagementCamera>.state(id: String, service: String): String? =
        singleOrNull { it.identity == id }?.pipelines?.singleOrNull { it.service == service }?.state

    protected companion object {
        const val ONLINE = "Online"
        const val RUNNING = "running"
        const val STOPPED = "stopped"
        const val RUNNING_LABEL = "Running"
        val RUNNING_ACTIONS = setOf(PipelineAction.STOP, PipelineAction.RESTART)
    }
}
