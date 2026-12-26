package com.nextrobotics.swinefarm.tests.support

import com.nextrobotics.swinefarm.api.spec.PermissionGroupSpec
import com.nextrobotics.swinefarm.core.base.ApiResult
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertDoesNotThrow
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.opentest4j.TestAbortedException

/** Điều kiện quyền mặc định của nhóm Operator, đọc từ response tự viết. */
class PermissionMatrixOfflineTest {
    private val config = OfflineConfig()
    private var reads = 0

    @BeforeEach
    fun declareKeys() = config.set(PermissionMatrix.API_KEYS to Permission.entries.joinToString("|") { it.name })

    @AfterEach
    fun restoreKeys() = config.restore()

    /** Mức thêm, sửa tài khoản không ảnh hưởng tới các ca dùng điều kiện này nên giá trị nào cũng qua. */
    @Test
    fun defaultOperatorPassesWhateverItsAccountLevelIs() = assertAll(
        { assertDoesNotThrow { check(groups()) } },
        { assertDoesNotThrow { check(groups(mapOf("ACCOUNTS" to "\"lower\""))) } },
    )

    @Test
    fun onePermissionOffDefaultBlocksAndIsNamed() {
        val error = assertThrows(TestAbortedException::class.java) { check(groups(mapOf("HANDLE_EVENTS" to "true"))) }
        assertEquals("Blocked: Bước 1 quyền nhóm Operator khác mặc định: Operator / HANDLE_EVENTS: đang true, cần false", error.message?.substringAfter("aborted: "))
    }

    @Test
    fun incompleteConfigurationBlocksBeforeTheApiIsRead() {
        config.set(PermissionMatrix.API_KEYS to "VIEW_SCREENS|HANDLE_EVENTS")
        val short = assertThrows(TestAbortedException::class.java) { check(groups()) }
        val missing = assertThrows(TestAbortedException::class.java) { devValues("SF_OFFLINE_NOT_DECLARED", 1, 11) }
        assertAll(
            { assertTrue(PermissionMatrix.API_KEYS in short.message.orEmpty()) },
            { assertTrue("SF_OFFLINE_NOT_DECLARED" in missing.message.orEmpty()) },
            { assertEquals(0, reads) },
        )
    }

    @Test
    fun unreadableResponseBlocks() = assertAll(
        { assertThrows(TestAbortedException::class.java) { check("{}") } },
        { assertThrows(TestAbortedException::class.java) { check(groups(), status = 500) } },
        { assertThrows(TestAbortedException::class.java) { check("""{"items":[{"name":"Pigpro","matrix":{"VIEW_SCREENS":true}}]}""") } },
    )

    /** Hai nhóm cùng tên thì không biết nhóm nào đang áp quyền. */
    @Test
    fun duplicateGroupNamesAreNotRead() {
        val group = """{"name":"Operator","matrix":{"VIEW_SCREENS":true}}"""
        assertAll(
            { assertNull(PermissionGroupSpec.matrices(ApiResult(200, """{"items":[$group,$group]}"""))) },
            { assertEquals(mapOf("Operator" to mapOf("VIEW_SCREENS" to "true")), PermissionGroupSpec.matrices(ApiResult(200, """{"items":[$group]}"""))) },
        )
    }

    private fun check(body: String, status: Int = 200) = PermissionMatrix.requireOperatorDefaults(1) {
        reads++
        ApiResult(status, body)
    }

    private fun groups(changes: Map<String, String> = emptyMap()): String {
        val cells = Permission.entries.associate { it.name to it.allowed.last().toString() } + changes
        return """{"items":[{"name":"Operator","matrix":{${cells.entries.joinToString { (key, value) -> "\"$key\":$value" }}}}]}"""
    }
}
