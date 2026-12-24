package com.nextrobotics.swinefarm.tests.security

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.nextrobotics.swinefarm.api.client.UserApiClient
import com.nextrobotics.swinefarm.api.spec.LoginResponseSpec
import com.nextrobotics.swinefarm.api.spec.PigCountingSpec
import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.tests.security.TokenVariants.Method
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.Base64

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
    fun markedSessionsMatchWholeValueAndKeepStopState() {
        val list = ApiResult(200, """{"items":[
            {"sessionId":"s1","batchId":"TCSEC1A","stopTime":null},
            {"sessionId":"s2","batchId":"TCSEC1A","stopTime":"2026-12-24T01:00:00Z"},
            {"batchId":"TCSEC1A"},
            {"sessionId":"s4","batchId":"khac","stopTime":null},
            {"sessionId":"s5","batchId":"TCSEC1AB","stopTime":null}]}""")
        fun found(vararg marks: String) = PigCountingSpec.markedSessions(list, marks.toList())?.map { it.id to it.stopped }
        assertAll(
            { assertEquals(listOf("s1" to false, "s2" to true, null to null), found("TCSEC1A")) },
            { assertEquals(listOf("s4" to false), found("TCSEC9Z", "s4")) },
            { assertEquals(emptyList<Pair<String?, Boolean?>>(), found("TCSEC9Z")) },
            { assertNull(PigCountingSpec.markedSessions(ApiResult(200, """{"message":"x"}"""), listOf("TCSEC1A"))) },
        )
    }

    @Test
    fun createdSessionIdIsReadFromRootOrData() {
        assertAll(
            { assertEquals("s1", PigCountingSpec.createdSessionId(ApiResult(201, """{"sessionId":"s1"}"""))) },
            { assertEquals("s2", PigCountingSpec.createdSessionId(ApiResult(201, """{"data":{"sessionId":"s2"}}"""))) },
            { assertNull(PigCountingSpec.createdSessionId(ApiResult(401, """{"detail":"x"}"""))) },
            { assertNull(PigCountingSpec.createdSessionId(ApiResult(200, "ok"))) },
        )
    }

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
