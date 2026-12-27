package com.nextrobotics.swinefarm.tests.playback

import com.nextrobotics.swinefarm.api.client.ApiCall
import com.nextrobotics.swinefarm.core.config.Role
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.slf4j.Logger

/** Request bật, tắt ghi hình của [camera] mà API phải từ chối với mọi nhóm quyền. [send] gửi một request và trả mã HTTP, `true` là bật. */
internal class RecordingRequests(private val camera: String, private val log: Logger, private val send: (Role, Boolean) -> Int) {
    /** true khi lệnh tắt gần nhất có thể đã được nhận, kể cả khi mất kết nối trước lúc có mã trả về. */
    private var maybeOff = false
    private val checkCamera = "cần dev kiểm camera $camera còn ghi hình"

    /**
     * Gửi lần lượt theo nhóm quyền, bật trước tắt sau: web lỗi mà nhận lệnh bật thì ghi hình không đổi và test dừng trước lệnh tắt.
     * Lệnh tắt không chắc bị từ chối thì bật lại ngay, không đợi các bước sau chạy xong.
     */
    fun assertRefused(step: Int, codes: List<Int>) {
        try {
            Role.entries.zip(codes).forEach { (role, code) ->
                assertCode(code, request(role, true), "Bước $step: API từ chối ${role.name} bật ghi hình")
                // Tiến trình bị dừng giữa chừng thì hai dòng log này cho biết camera có thể đang ngừng ghi.
                log.info("Bước {}: gửi lệnh tắt ghi hình camera {} bằng {}. Không có dòng kết quả ngay sau đây thì {}", step, camera, role, checkCamera)
                maybeOff = true
                val status = request(role, false)
                maybeOff = status !in REFUSED
                log.info("Bước {}: lệnh tắt ghi hình camera {} bằng {} trả {}", step, camera, role, status)
                assertCode(code, status, "Bước $step: API từ chối ${role.name} tắt ghi hình")
            }
        } finally {
            // Chưa bật lại được thì lần gọi ở cuối ca thử lại và báo lỗi.
            runCatching(::turnBackOn)
        }
    }

    fun turnBackOn() {
        if (!maybeOff) return
        val status = request(Role.SYSTEM_ADMIN, true)
        log.warn("Đã gửi lệnh bật lại ghi hình camera {}, API trả {}, {}", camera, status, checkCamera)
        assertTrue(status in 200..299, "Trả lại: lệnh tắt ghi hình có thể đã được nhận và chưa bật lại được, cần dev bật ghi hình cho camera $camera")
        maybeOff = false
    }

    /** Không có mã trả về thì request vẫn có thể đã được nhận. */
    private fun request(role: Role, on: Boolean): Int = runCatching { send(role, on) }
        .onFailure { log.warn("Request {} ghi hình bằng {} không có trả lời, {}", if (on) "bật" else "tắt", role, checkCamera) }.getOrThrow()

    /** Request nào được nhận cũng cần kiểm camera, kể cả request bật: hai request có thể bị điền ngược trong cấu hình. */
    private fun assertCode(expected: Int, status: Int, what: String) =
        assertEquals(expected, status, if (status in REFUSED) what else "$what. Request có thể đã được nhận, $checkCamera")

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
