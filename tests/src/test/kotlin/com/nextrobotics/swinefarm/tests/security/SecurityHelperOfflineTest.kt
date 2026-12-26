package com.nextrobotics.swinefarm.tests.security

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.microsoft.playwright.Page
import com.microsoft.playwright.Request
import com.microsoft.playwright.Response
import com.nextrobotics.swinefarm.api.client.UserApiClient
import com.nextrobotics.swinefarm.api.spec.LoginResponseSpec
import com.nextrobotics.swinefarm.api.spec.PigCountingSpec
import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.utils.NetworkRecorder
import com.nextrobotics.swinefarm.tests.security.TokenVariants.Method
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.lang.reflect.Proxy
import java.util.Base64
import java.util.function.Consumer

/** Kiểm hàm hỗ trợ của TCSEC bằng giá trị giả, không mở web, không gọi API. */
class SecurityHelperOfflineTest {

    @Test
    fun elevatedTokenChangesOnlyTheRoleAndKeepsTheSignature() {
        val operator = jwt("""{"sub":"u1","role":"operator","user":{"groupId":4,"name":"A"},"exp":99}""")
        val variants = TokenVariants.of(operator, jwt("""{"sub":"u2","role":"admin","user":{"groupId":1,"name":"B"},"exp":77}"""))
        val (header, payload, signature) = operator.split('.')
        val changed = variants.elevated.split('.')
        assertAll(
            { assertEquals(Method.ROLE_REPLACED, variants.method) },
            { assertEquals(listOf(header, signature), listOf(changed[0], changed[2])) },
            {
                assertEquals(
                    JsonParser.parseString("""{"sub":"u1","role":"admin","user":{"groupId":1,"name":"A"},"exp":99}"""), claims(changed[1]),
                )
            },
            { assertEquals("$header.$payload.", variants.unsigned) },
            { assertFalse(variants.toString().contains(signature)) },
        )
    }

    @Test
    fun tokenWithoutRoleGetsOneAndOpaqueTokenChangesOneCharacter() {
        val plain = TokenVariants.of(jwt("""{"sub":"u1"}"""), jwt("""{"sub":"u2"}"""))
        val opaque = "abcdefghij"
        val changed = TokenVariants.of(opaque, "zyxwvutsrq")
        assertAll(
            { assertEquals(Method.ROLE_ADDED, plain.method) },
            { assertEquals("System Admin", claims(plain.elevated.split('.')[1]).get("role").asString) },
            { assertEquals(Method.CHARACTER_CHANGED, changed.method) },
            { assertEquals(1, opaque.zip(changed.elevated).count { (a, b) -> a != b }) },
            { assertEquals(1, opaque.zip(changed.unsigned).count { (a, b) -> a != b }) },
            { assertNotEquals(changed.elevated, changed.unsigned) },
        )
    }

    @Test
    fun passwordFieldsAreFoundInNestedJson() {
        val digest = "a".repeat(32)
        fun exposed(body: String) = LoginResponseSpec.exposesPassword(ApiResult(200, body))
        assertAll(
            { assertTrue(exposed("""{"items":[{"profile":{"hash":"x"}}]}""")) },
            { assertTrue(exposed("""{"items":[{"passwordHash":"x"}]}""")) },
            { assertTrue(exposed("""{"items":[{"password":"x"}]}""")) },
            { assertTrue(exposed("""{"items":[{"note":"${'$'}2b${'$'}12${'$'}abc"}]}""")) },
            { assertFalse(exposed("""{"items":[{"id":"$digest","email":"a@test.local"}]}""")) },
            { assertTrue(LoginResponseSpec.hasPasswordOrHash(ApiResult(200, """{"data":"$digest"}"""))) },
        )
    }

    @Test
    fun onlySessionsOfTheRunBatchAreFound() {
        val list = ApiResult(200, """{"items":[
            {"sessionId":"s1","batchId":"TCSEC1A","stopTime":null},
            {"sessionId":"s2","batchId":"TCSEC1A","stopTime":"2026-12-24T01:00:00Z"},
            {"batchId":"TCSEC1A"},
            {"sessionId":"TCSEC1","batchId":"that","stopTime":null},
            {"sessionId":"s5","batchId":"TCSEC1AB","stopTime":null}]}""")
        fun found(batch: String) = PigCountingSpec.batchSessions(list, batch)?.map { it.id to it.stopped }
        assertAll(
            { assertEquals(listOf("s1" to false, "s2" to true, null to null), found("TCSEC1A")) },
            { assertEquals(emptyList<Pair<String?, Boolean?>>(), found("TCSEC9Z")) },
            { assertNull(PigCountingSpec.batchSessions(ApiResult(200, """{"message":"x"}"""), "TCSEC1A")) },
            { assertNull(PigCountingSpec.batchSessions(ApiResult(200, ""), "TCSEC1A")) },
        )
    }

    @Test
    fun attemptSeparatesRefusedAcceptedAndUncertain() {
        fun state(status: Int?) = WriteAttempt().apply { if (status != null) send { ApiResult(status, "") } }.let { it.accepted to it.uncertain }
        assertAll(
            { assertEquals(false to true, state(null)) },
            { assertEquals(true to false, state(201)) },
            { listOf(401, 403, 409).forEach { assertEquals(false to false, state(it)) } },
            { assertEquals(false to true, state(504)) },
        )
    }

    @Test
    fun cleanupKeepsWatchingLateWritesAndStopsAtTheLimit() {
        /** Đồng hồ giả: mỗi lượt nghỉ trôi 10 ms. */
        fun run(watch: Long, states: (Int) -> Boolean): Pair<Boolean, Int> {
            var now = 0L
            var reads = 0
            return cleanWithin(watch, 50, { now }, { now += 10 }) { states(reads++) } to reads
        }
        assertAll(
            { assertEquals(true to 1, run(0) { true }) },
            { assertEquals(true to 4, run(30) { true }) },
            // Đang sạch, web ghi muộn ở lượt 2, dọn xong ở lượt 5.
            { assertEquals(true to 6, run(30) { it !in 2..4 }) },
            { assertEquals(false to 9, run(30) { false }) },
        )
    }

    @Test
    fun responseOfAnOlderRequestDoesNotAnswerTheNewOne() {
        val handlers = mutableMapOf<String, Consumer<Any>>()
        val page = fake<Page> { name, arguments -> null.also { @Suppress("UNCHECKED_CAST") (arguments?.firstOrNull() as? Consumer<Any>)?.let { handlers[name] = it } } }
        fun request() = fake<Request> { name, _ -> mapOf("method" to "GET", "url" to "/api/users", "resourceType" to "fetch")[name] }
        fun answer(request: Request) = handlers.getValue("onResponse").accept(fake<Response> { name, _ -> mapOf("status" to 200, "url" to "/api/users", "request" to request)[name] })
        val recorder = NetworkRecorder().also { it.attach(page) }
        val (old, search) = request() to request()
        handlers.getValue("onRequest").accept(old)
        recorder.clear()
        handlers.getValue("onRequest").accept(search)
        assertEquals(1, recorder.pendingRequests().size, "clear() phải bỏ request cũ còn chờ")
        answer(old)
        assertEquals(1, recorder.pendingRequests().size)
        answer(search)
        assertEquals(0, recorder.pendingRequests().size)
    }

    /** Đối tượng giả của interface Playwright, so sánh theo chính nó. */
    private inline fun <reified T : Any> fake(crossinline answer: (String, Array<Any?>?) -> Any?): T =
        Proxy.newProxyInstance(T::class.java.classLoader, arrayOf(T::class.java)) { self, method, arguments ->
            when (method.name) {
                "hashCode" -> System.identityHashCode(self)
                "equals" -> self === arguments[0]
                else -> answer(method.name, arguments)
            }
        } as T

    @Test
    fun removePathMustNameExactlyOneAccount() {
        assertAll(
            { assertTrue(UserApiClient.isRemovePath("/api/users/{userId}")) },
            { assertFalse(UserApiClient.isRemovePath("DELETE /api/users/{userId}")) },
            { assertFalse(UserApiClient.isRemovePath("/api/users")) },
            { assertFalse(UserApiClient.isRemovePath("/api/{userId}")) },
            { assertFalse(UserApiClient.isRemovePath("/api/users/{userId}?all=true")) },
        )
    }

    @Test
    fun recordsOutsideTheCleanListAreCountedById() {
        fun rows(vararg bodies: String) = bodies.map { JsonParser.parseString(it).asJsonObject }
        val clean = rows("""{"sessionId":"s1","aiCount":3}""", """{"sessionId":"s2","aiCount":0}""")
        assertAll(
            { assertEquals(0, RecordSets.countOutside(clean, rows("""{"sessionId":"s1","aiCount":9}"""))) },
            { assertEquals(1, RecordSets.countOutside(clean, rows("""{"sessionId":"s1"}""", """{"sessionId":"s9"}"""))) },
            { assertEquals(0, RecordSets.countOutside(clean, emptyList())) },
            { assertEquals(1, RecordSets.countOutside(emptyList(), rows("""{"sessionId":"s1"}"""))) },
            { assertEquals(1, RecordSets.countOutside(rows("""{"name":"a"}"""), rows("""{"name":"a"}""", """{"name":"b"}"""))) },
        )
    }

    private fun jwt(claims: String): String = listOf("""{"alg":"none"}""", claims, "chu-ky-gia").joinToString(".") {
        Base64.getUrlEncoder().withoutPadding().encodeToString(it.toByteArray())
    }

    private fun claims(part: String): JsonObject = JsonParser.parseString(String(Base64.getUrlDecoder().decode(part))).asJsonObject
}
