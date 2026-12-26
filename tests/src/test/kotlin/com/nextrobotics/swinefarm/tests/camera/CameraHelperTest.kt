package com.nextrobotics.swinefarm.tests.camera

import com.nextrobotics.swinefarm.api.spec.CameraActivitySpec
import com.nextrobotics.swinefarm.api.spec.CameraListSpec
import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.tests.support.throwFailureFirst
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertDoesNotThrow
import org.junit.jupiter.api.assertThrows
import org.opentest4j.TestAbortedException
import java.time.Instant

/** Kiểm hàm hỗ trợ của Camera Management trên dữ liệu tự viết, không mở web, không gọi API. */
class CameraHelperTest {

    @Test
    fun comparesOnlyTheDeclaredSettingsOfACamera() {
        fun settings(json: String) = CameraListSpec.managementCameras(ApiResult(200, """{"items":[$json]}""")).single().settings
        val before = settings("""{"cameraId":"C1","name":"Cong","vendor":"Hikvision","cameraStatus":"offline","pipelines":[{"service":"PPE","state":"running"}]}""")
        assertAll(
            { assertEquals(before, settings("""{"cameraId":"C1","name":"Cong","vendor":"Hikvision","cameraStatus":"online","pipelines":[]}""")) },
            { assertNotEquals(before, settings("""{"cameraId":"C1","name":"Cong 2","vendor":"Hikvision"}""")) },
            { assertNotEquals(before, settings("""{"cameraId":"C1","name":"Cong"}""")) },
        )
    }

    @Test
    fun readsTimesOnlyWhenEveryRowHasOne() {
        fun times(json: String) = CameraActivitySpec.times(ApiResult(200, json), "at")
        assertAll(
            { assertEquals(listOf(Instant.parse("2026-12-26T01:00:00Z")), times("""{"items":[{"at":"2026-12-26T08:00:00+07:00"}]}""")) },
            { assertEquals(emptyList<Instant>(), times("""{"items":[]}""")) },
            { assertNull(times("""{"items":[{"at":"2026-12-26T08:00:00+07:00"},{"time":"x"}]}""")) },
            { assertNull(times("""{"message":"x"}""")) },
        )
    }

    @Test
    fun followsThePathToTheFrameTime() {
        val result = ApiResult(200, """{"data":{"lastFrameAt":"2026-12-26T01:00:00Z","fps":12}}""")
        assertAll(
            { assertEquals(Instant.parse("2026-12-26T01:00:00Z"), CameraActivitySpec.instantAt(result, "data.lastFrameAt")) },
            { listOf("lastFrameAt", "data", "data.fps", "data.lastFrameAt.value").forEach { assertNull(CameraActivitySpec.instantAt(result, it), it) } },
        )
    }

    @Test
    fun reportsTheFailureBeforeTheMissingConfirmation() {
        val missing = TestAbortedException("chưa có xác nhận")
        val failure = AssertionError("quá hạn")
        assertAll(
            { assertDoesNotThrow { throwFailureFirst(emptyList()) } },
            { assertSame(missing, assertThrows<TestAbortedException> { throwFailureFirst(listOf(missing)) }) },
            {
                assertSame(failure, assertThrows<AssertionError> { throwFailureFirst(listOf(missing, failure)) })
                assertSame(missing, failure.suppressed.single())
            },
        )
    }
}
