package com.nextrobotics.swinefarm.tests.role

import com.nextrobotics.swinefarm.tests.support.OfflineConfig
import com.nextrobotics.swinefarm.tests.user.mayHaveCreated
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.opentest4j.TestAbortedException

/** Hàm hỗ trợ của TCROLE, không mở web, không gọi API. */
class RoleHelperOfflineTest {

    @Test
    fun separateCameraOrAiSwitchesAreFound() {
        val known = listOf("Cameras, pipelines and AI zones", "Handle AI events", "Restart Edge")
        fun extra(vararg names: String) = separateCameraSwitches(known + names, known)
        assertAll(
            { assertEquals(emptyList<String>(), extra()) },
            { assertEquals(listOf("Add cameras"), extra("Add cameras")) },
            { assertEquals(listOf("AI algorithm settings", "ROI"), extra("AI algorithm settings", "ROI")) },
            { assertEquals(emptyList<String>(), extra("Daily reports")) },
        )
    }

    /** Lỗi 5xx hoặc mất kết nối không chứng tỏ tài khoản chưa được tạo. */
    @Test
    fun onlyClientErrorsProveThatNothingWasCreated() = assertAll(
        { listOf(200, 201, 202, 302, 500, 504, null).forEach { assertTrue(mayHaveCreated(it), "mã $it") } },
        { listOf(400, 403, 404, 409).forEach { assertFalse(mayHaveCreated(it), "mã $it") } },
    )

    /** Máy QA khai sai để ca lỡ bỏ sót phép kiểm này thì vẫn dừng trước khi gọi API. */
    @Test
    fun faceCaseStopsBeforeAnyActionWithoutADedicatedPipeline() {
        val config = OfflineConfig()
        config.set("SF_TCFACE_PIPELINE_DEDICATED" to "false", "SF_TCFACE_START_SECONDS" to "1", "SF_CAM_QA_ORIGIN" to "offline")
        try {
            val blocked = assertThrows(TestAbortedException::class.java) { RoleFaceTest().TCROLE_008() }
            assertTrue("SF_TCFACE_PIPELINE_DEDICATED" in blocked.message.orEmpty(), blocked.message)
        } finally {
            config.restore()
        }
    }
}
