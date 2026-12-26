package com.nextrobotics.swinefarm.tests.playback

import com.nextrobotics.swinefarm.api.client.ApiCall
import com.nextrobotics.swinefarm.core.config.Role
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue

/** Request bật, tắt ghi hình mà API phải từ chối với mọi nhóm quyền. [send] gửi một request và trả mã HTTP, `true` là bật. */
internal class RecordingRequests(private val send: (Role, Boolean) -> Int) {
    /** true khi lệnh tắt gần nhất có thể đã được nhận, kể cả khi mất kết nối trước lúc có mã trả về. */
    private var maybeOff = false

    /**
     * Gửi lần lượt theo nhóm quyền, bật trước tắt sau: web lỗi mà nhận lệnh bật thì ghi hình không đổi và test dừng trước lệnh tắt.
     * Lệnh tắt không chắc bị từ chối thì bật lại ngay, không đợi các bước sau chạy xong.
     */
    fun assertRefused(step: Int, codes: List<Int>) {
        try {
            Role.entries.zip(codes).forEach { (role, code) ->
                assertEquals(code, send(role, true), "Bước $step: API từ chối ${role.name} bật ghi hình")
                maybeOff = true
                val status = send(role, false)
                maybeOff = status !in REFUSED
                assertEquals(code, status, "Bước $step: API từ chối ${role.name} tắt ghi hình")
            }
        } finally {
            // Chưa bật lại được thì lần gọi ở cuối ca thử lại và báo lỗi.
            runCatching(::turnBackOn)
        }
    }

    fun turnBackOn() {
        if (!maybeOff) return
        assertTrue(send(Role.SYSTEM_ADMIN, true) in 200..299,
            "Trả lại: lệnh tắt ghi hình có thể đã được nhận và chưa bật lại được, cần dev bật ghi hình cho camera")
        maybeOff = false
    }

    companion object {
        /** Các mã khác, kể cả 408 và 409, có thể trả về sau khi máy chủ đã nhận lệnh. */
        private val REFUSED = setOf(403, 404, 405)

        /** Lý do không được gửi cặp request [on], [off]; null khi dùng được. */
        fun problemWith(on: ApiCall, off: ApiCall): String? = when {
            on.method == "GET" || off.method == "GET" -> "request bật, tắt ghi hình không dùng method GET"
            on == off -> "request bật và tắt ghi hình đang giống nhau"
            else -> null
        }
    }
}
