package com.nextrobotics.swinefarm.tests.playback

import com.nextrobotics.swinefarm.api.client.ApiCall
import com.nextrobotics.swinefarm.core.config.Role
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertDoesNotThrow
import org.junit.jupiter.api.function.Executable

/** Request bật, tắt ghi hình của TCCPB_012 với API giả. Điều phải giữ: lệnh tắt không chắc bị từ chối thì ghi hình được bật lại ngay. */
class RecordingRequestsOfflineTest {
    private val sent = mutableListOf<Pair<Role, Boolean>>()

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

    private fun requests(answer: (Role, Boolean) -> Int) = RecordingRequests { role, on ->
        sent += role to on
        answer(role, on)
    }

    private companion object {
        val ADMIN = Role.SYSTEM_ADMIN
        val ROLES = Role.entries.size
    }
}
