package com.nextrobotics.swinefarm.tests.support

import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.pages.common.AccessModulePage
import com.nextrobotics.swinefarm.pages.common.LayoutPage
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue

/** Phần trả lại chung của các trang có nút bật, tắt pipeline. */
abstract class PipelineTestSupport : AccessTestSupport() {
    protected val layout = LayoutPage()

    /** Số chưa đọc trên chuông; không có badge là 0. */
    protected fun unreadBadge(step: Int): Int {
        val text = layout.bellBadgeText() ?: return 0
        return text.toIntOrNull() ?: blocked(step, "số chuông đang là $text, không đo được mức tăng 1")
    }

    /** Mở lại trang bằng System Admin để thao tác trả lại không phụ thuộc bước test dừng hay tài khoản đang đăng nhập. */
    protected fun reopenAsAdmin(view: AccessModulePage, path: String, title: String) {
        view.setViewport(1440, 900)
        view.navigate(path)
        val signedOut = !view.waitForTitle(title, OPEN_LIMIT)
        if (signedOut || sessionRole != Role.SYSTEM_ADMIN) {
            if (!signedOut) navBar.logout()
            loginAs()
            sessionRole = Role.SYSTEM_ADMIN
            view.navigate(path)
        }
    }

    /**
     * Tắt pipeline do test bật. Chỉ gọi sau khi đã xác nhận pipeline chưa chạy.
     * Pipeline đang khởi động vẫn trả "chưa chạy", nên theo dõi tới hết thời gian khởi động của lệnh bật cuối.
     * [active] trả true cả khi trạng thái lạ: vẫn phải bấm tắt, rồi mới báo lỗi nếu API vẫn chưa ghi đã dừng.
     */
    protected fun stopOnTeardown(name: String, active: () -> Boolean, reopen: () -> Unit, stopReady: () -> Boolean, pressStop: () -> Unit) =
        onTeardown(name) {
            if (active() || navBar.waitUntil(startRemaining()) { active() }) {
                reopen()
                assertTrue(navBar.waitUntil(startLimit()) { !active() || stopReady() }, "Trả lại: nút tắt pipeline bấm được")
                if (active()) pressStop()
                assertTrue(navBar.waitUntil(startLimit()) { !active() }, "Trả lại: pipeline dừng")
                assertFalse(navBar.waitUntil(startRemaining().coerceAtLeast(STOP_STABLE)) { active() }, "Trả lại: pipeline tự chạy lại sau khi tắt")
            }
        }

    private companion object {
        const val STOP_STABLE = 3_000L
    }
}
