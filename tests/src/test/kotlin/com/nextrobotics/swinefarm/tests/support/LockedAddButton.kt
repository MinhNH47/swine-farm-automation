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
 * nên gọi sau khi request tải trang đã xong và hàm này còn theo dõi thêm trước khi bấm.
 */
internal fun assertAddCameraLocked(view: CameraManagementPage, step: Int) {
    val wizard = view.onSameTab(::CameraWizardPage)
    assertTrue(view.waitUntil { view.addVisible() }, "Bước $step: nút thêm camera vẫn hiện")
    assertFalse(view.waitUntil(LOCK_WATCH) { !view.addLocked() }, "Bước $step: nút thêm camera phải bị khóa khi trang đã tải xong")
    view.forceAdd()
    assertFalse(view.waitUntil(DIALOG_WATCH) { wizard.isOpen() }, "Bước $step: bấm nút thêm camera không được mở hộp")
}
