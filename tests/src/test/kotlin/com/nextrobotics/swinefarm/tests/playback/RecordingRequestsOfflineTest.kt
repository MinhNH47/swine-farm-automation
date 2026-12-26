package com.nextrobotics.swinefarm.tests.playback

import com.nextrobotics.swinefarm.api.client.ApiCall
import com.nextrobotics.swinefarm.core.config.Role
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertDoesNotThrow
import org.junit.jupiter.api.function.Executable

/** Request bật, tắt ghi hình của TCCPB_012 với API giả. Điều phải giữ: lệnh tắt không chắc bị từ chối thì ghi hình được bật lại ngay. */
class RecordingRequestsOfflineTest {
    private val sent = mutableListOf<Pair<Role, Boolean>>()
    private val logged = mutableListOf<String>()

    @Test
    fun sendsOnBeforeOffForEveryRoleWhenAllAreRefused() {
        val requests = requests { _, _ -> 403 }
        requests.assertRefused(3, List(ROLES) { 403 })
        requests.turnBackOn()
        assertEquals(Role.entries.flatMap { listOf(it to true, it to false) }, sent)
    }

    /** 408, 409 và 5xx có thể trả về sau khi máy chủ đã nhận lệnh. */
    @Test
    fun turnsRecordingBackOnUnlessTheOffRequestWasRefused() {
        assertAll(listOf(200, 204, 302, 400, 408, 409, 500, 503).map { status ->
            Executable {
                sent.clear()
                val requests = requests { role, on -> if (!on) status else if (role == ADMIN && sent.size > 2) 200 else 403 }
                assertThrows(AssertionError::class.java) { requests.assertRefused(3, List(ROLES) { 403 }) }
                assertEquals(listOf(ADMIN to true, ADMIN to false, ADMIN to true), sent, "lệnh tắt trả $status")
                requests.turnBackOn()
                assertEquals(3, sent.size, "đã bật lại thì cuối ca không gửi thêm")
            }
        })
    }

    @Test
    fun wrongRefusalCodeNeedsNoExtraRequest() {
        val requests = requests { _, on -> if (on) 403 else 404 }
        assertThrows(AssertionError::class.java) { requests.assertRefused(3, List(ROLES) { 403 }) }
        requests.turnBackOn()
        assertEquals(2, sent.size)
    }

    @Test
    fun lostConnectionDuringOffIsTreatedAsAccepted() {
        val requests = requests { _, on -> if (!on) error("mất kết nối") else if (sent.size > 2) 200 else 403 }
        assertThrows(IllegalStateException::class.java) { requests.assertRefused(3, List(ROLES) { 403 }) }
        assertEquals(ADMIN to true, sent.last())
    }

    /** Lần bật lại đầu tiên hỏng thì giữ lỗi gốc, cuối ca thử lại và báo nếu vẫn không được. */
    @Test
    fun failedRestoreIsRetriedAtTheEnd() {
        var recovers = false
        val requests = requests { _, on -> if (!on) 200 else if (sent.size <= 2) 403 else if (recovers) 200 else 503 }
        val failure = assertThrows(AssertionError::class.java) { requests.assertRefused(3, List(ROLES) { 403 }) }
        assertEquals(true, failure.message?.startsWith("Bước 3: API từ chối ${ADMIN.name} tắt ghi hình"))
        assertThrows(AssertionError::class.java, requests::turnBackOn)
        recovers = true
        assertDoesNotThrow(requests::turnBackOn)
        requests.turnBackOn()
        assertEquals(5, sent.size)
    }

    @Test
    fun acceptedOnRequestStopsBeforeAnyOffRequest() {
        assertThrows(AssertionError::class.java) { requests { _, _ -> 200 }.assertRefused(3, List(ROLES) { 403 }) }
        assertEquals(listOf(ADMIN to true), sent)
    }

    @Test
    fun sameOrReadingRequestsAreNotUsable() {
        fun call(text: String): ApiCall = checkNotNull(ApiCall.parse(text))
        val on = call("""PUT /api/cameras/1/recording {"enabled":true}""")
        assertAll(
            { assertNull(RecordingRequests.problemWith(on, call("""PUT /api/cameras/1/recording {"enabled":false}"""))) },
            { assertNotNull(RecordingRequests.problemWith(on, call("""PUT /api/cameras/1/recording {"enabled":true}"""))) },
            { assertNotNull(RecordingRequests.problemWith(on, call("GET /api/cameras/1/recording"))) },
        )
    }

    /** Request nào được nhận cũng có thể đã tắt ghi hình, kể cả request bật vì hai request có thể bị điền ngược. */
    @Test
    fun acceptedRequestAsksForACameraCheckAndARefusedOneDoesNot() {
        fun failure(answer: (Role, Boolean) -> Int): String =
            assertThrows(AssertionError::class.java) { requests(answer).assertRefused(3, List(ROLES) { 403 }) }.message.orEmpty()
        assertAll(
            { assertTrue(CHECK in failure { _, _ -> 200 }, "request bật được nhận") },
            { assertTrue(CHECK in failure { _, on -> if (on && sent.size == 1) 403 else 200 }, "request tắt được nhận") },
            { assertTrue(CHECK !in failure { _, _ -> 404 }, "đã từ chối, chỉ sai mã") },
        )
    }

    /** Tiến trình dừng giữa lệnh tắt và lệnh bật lại thì log là nơi duy nhất cho biết camera có thể đang ngừng ghi. */
    @Test
    fun logsBeforeTheOffRequestAndAfterTurningBackOn() {
        var before = ""
        val requests = requests { _, on ->
            if (!on) before = logged.last()
            if (!on || sent.size > 2) 200 else 403
        }
        assertThrows(AssertionError::class.java) { requests.assertRefused(3, List(ROLES) { 403 }) }
        assertAll(
            { assertTrue("gửi lệnh tắt ghi hình camera CAM-01" in before && CHECK in before, before) },
            { assertTrue("bật lại ghi hình camera CAM-01, API trả 200" in logged.last() && CHECK in logged.last(), logged.last()) },
        )
    }

    private fun requests(answer: (Role, Boolean) -> Int): RecordingRequests {
        sent.clear()
        return RecordingRequests("CAM-01", capturedLog(logged, "info", "warn")) { role, on ->
            sent += role to on
            answer(role, on)
        }
    }

    private companion object {
        val ADMIN = Role.SYSTEM_ADMIN
        val ROLES = Role.entries.size
        const val CHECK = "cần dev kiểm camera CAM-01 còn ghi hình"
    }
}
