package com.nextrobotics.swinefarm.tests.support

import com.nextrobotics.swinefarm.pages.camera.CameraManagementPage
import com.nextrobotics.swinefarm.pages.camera.CameraWizardPage
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue

/** Đủ dài để thấy nút tự bật lại khi trang nhận xong quyền của tài khoản. */
private const val LOCK_WATCH = 2_500L
private const val DIALOG_WATCH = 1_500L

/**
 * Nút thêm camera phải hiện, giữ trạng thái khóa và bấm vào không mở hộp. Trang vừa tải cũng khóa nút trong lúc chờ quyền,
 * nên gọi sau khi mọi request tải trang đã có phản hồi và hàm này còn theo dõi thêm trước khi bấm.
 */
internal fun assertAddCameraLocked(view: CameraManagementPage, step: Int) {
    assertAddVisible(view, step)
    assertFalse(unlocksInTime(view), "Bước $step: nút thêm camera phải bị khóa khi trang đã tải xong")
    assertPressOpensNothing(view, step)
}

/**
 * Như [assertAddCameraLocked] cho TC chỉ yêu cầu nút hiện và bấm không mở hộp: không xét nút trông có bị khóa hay không.
 * Vẫn chờ hết thời gian theo dõi rồi mới bấm, để nút tự bật lại sau khi nhận quyền không bị bấm quá sớm.
 */
internal fun assertAddCameraOpensNothing(view: CameraManagementPage, step: Int) {
    assertAddVisible(view, step)
    unlocksInTime(view)
    assertPressOpensNothing(view, step)
}

private fun assertAddVisible(view: CameraManagementPage, step: Int) =
    assertTrue(view.waitUntil { view.addVisible() }, "Bước $step: nút thêm camera vẫn hiện")

private fun unlocksInTime(view: CameraManagementPage): Boolean = view.waitUntil(LOCK_WATCH) { !view.addLocked() }

/** Hộp nào mở ra cũng là lỗi, kể cả hộp có tiêu đề khác hộp thêm camera đã biết. */
private fun assertPressOpensNothing(view: CameraManagementPage, step: Int) {
    val wizard = view.onSameTab(::CameraWizardPage)
    view.forceAdd()
    assertFalse(view.waitUntil(DIALOG_WATCH) { wizard.isOpen() || view.dialogOpen() }, "Bước $step: bấm nút thêm camera không được mở hộp")
}
