package com.nextrobotics.swinefarm.tests.user

import com.nextrobotics.swinefarm.api.spec.UserListSpec.Account
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.pages.common.LoginPage
import com.nextrobotics.swinefarm.pages.common.NavBarPage
import com.nextrobotics.swinefarm.tests.support.RefusedDeletes
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue

internal const val INVALID_LOGIN = "Invalid username or password."

/**
 * Các lần bấm lưu với dữ liệu sai. Web lỡ nhận một lần ([accepted]) thì mọi lần sau bị chặn trước khi bấm,
 * để không sinh thêm tài khoản mà web không xóa được.
 */
internal class WrongDataAttempts(private val accepted: () -> Boolean) {
    var stopped = false
        private set

    fun press(step: Int, attempt: () -> Unit) {
        assertFalse(stopped, "Bước $step: web đã nhận dữ liệu sai ở lần thử trước nên không bấm lưu tiếp")
        // Không đọc được trạng thái sau khi bấm thì coi như web đã nhận.
        stopped = true
        try {
            attempt()
        } finally {
            stopped = accepted()
        }
        assertFalse(stopped, "Bước $step: web không được nhận dữ liệu sai")
    }
}

/**
 * Chờ kết quả sau khi bấm đăng nhập: true khi web mở trang có sidebar, false khi web ra màn khác (đổi mật khẩu, trang trắng, trang lỗi).
 * Bị báo sai tài khoản hoặc còn ở form đăng nhập là Fail.
 */
internal fun enteredAfterLogin(window: LoginPage, step: Int, limitMs: Long): Boolean {
    val sidebar = window.onSameTab(::NavBarPage)
    // Chờ hết giờ để sidebar tải chậm không bị tính là web đang đòi đổi mật khẩu.
    window.waitUntil(limitMs) { sidebar.isSidebarShown() || window.feedbackVisible(INVALID_LOGIN) }
    assertFalse(window.feedbackVisible(INVALID_LOGIN), "Bước $step: web phải nhận email và mật khẩu của tài khoản test")
    val entered = sidebar.isSidebarShown()
    assertTrue(entered || !window.isSubmitVisible(), "Bước $step: web còn ở form đăng nhập")
    return entered
}

/** Request tạo bản ghi trả [status] có thể đã tạo xong hay không: chỉ mã 4xx mới chắc là chưa; null là chưa nhận được phản hồi. */
internal fun mayHaveCreated(status: Int?): Boolean = status !in 400..499

/** Khóa `SF_*_USER` khác [own] đang khai đúng [account]; null khi không có. Đọc mọi khóa đã khai nên tài khoản thêm sau cũng được tính. */
internal fun loginKeyOf(account: Account, own: String): String? =
    EnvConfig.declaredKeys("_USER").filter { it.startsWith("SF_") && it != own }.sorted().firstOrNull { account.matches(EnvConfig.required(it)) }

/**
 * Gửi lệnh mà API phải từ chối. Mã nhận được không thỏa [refused], hoặc mất kết nối trước khi có mã, thì [report] chạy trước khi ca dừng:
 * máy chủ có thể đã thực hiện lệnh.
 */
internal fun sendRefused(refused: (Int) -> Boolean, report: () -> Unit, send: () -> Int): Int {
    var status: Int? = null
    try {
        return send().also { status = it }
    } finally {
        if (status?.let(refused) != true) report()
    }
}

/** Gửi lần lượt [calls] (tên nhóm → lệnh), dừng ở mã đầu tiên không phải mã từ chối để không tác động thêm vào bản ghi. */
internal fun refusedInTurn(step: Int, what: String, calls: List<Pair<String, () -> Int>>, report: () -> Unit): List<Int> =
    calls.map { (who, send) ->
        val status = sendRefused(RefusedDeletes::isRefusal, report, send)
        assertTrue(RefusedDeletes.isRefusal(status), "Bước $step: API phải từ chối $what của $who, đang trả $status")
        status
    }
