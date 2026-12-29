package com.nextrobotics.swinefarm.tests.support

import com.nextrobotics.swinefarm.api.spec.RecordIdentity
import com.nextrobotics.swinefarm.api.spec.ResponseSpec
import com.nextrobotics.swinefarm.core.base.ApiResult
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.opentest4j.TestAbortedException
import java.nio.file.Files
import java.nio.file.Path

/** Chặn camera của ca khác trước khi thử lệnh xóa hoặc rút dây, không gọi web. */
class SharedCamerasOfflineTest {
    private val config = OfflineConfig()

    @Test
    fun twoAcceptancePairsCannotReuseTheSameCamera() {
        val keys = listOf("IP", "ANALOG", "SECOND_IP", "SECOND_ANALOG").map { "SF_CPB_${it}_CAMERA_ID" }
        config.set("SF_ACCEPTANCE_PAIR" to "2", *keys.mapIndexed { i, key -> key to "id$i" }.toTypedArray())
        assertEquals(keys[2] to keys[3], SharedCameras.acceptanceKeys("SF_CPB"))
        config.set("SF_ACCEPTANCE_PAIR" to "1")
        assertEquals(keys[0] to keys[1], SharedCameras.acceptanceKeys("SF_CPB"))
        config.set(keys[2] to "id0")
        assertThrows(TestAbortedException::class.java) { SharedCameras.acceptanceKeys("SF_CPB") }
    }

    @AfterEach
    fun restore() = config.restore()

    @Test
    fun findsACameraDeclaredByIdInAListOrByName() {
        config.set(PIG to "$CAMERA ", GATE to "OFFLINE-CAM-7| $CAMERA |OFFLINE-CAM-9", LIVE_NAME to "Offline gate 8")
        assertAll(
            { assertEquals(PIG, SharedCameras.keyOf(CAMERA, null, OWN)) },
            { assertEquals(GATE, SharedCameras.keyOf(CAMERA, null, PIG), "bỏ qua khóa của ca đang chạy") },
            { assertEquals(GATE, SharedCameras.keyOf("OFFLINE-CAM-9", "Tên khác", OWN)) },
            { assertEquals(LIVE_NAME, SharedCameras.keyOf("OFFLINE-CAM-10", "Offline gate 8", OWN)) },
            { assertNull(SharedCameras.keyOf("OFFLINE-CAM", "Offline gate", OWN), "chỉ so trọn từng phần tử") },
        )
    }

    /** Module thêm khóa camera vào `.env.example` mà quên danh sách chung thì bài này báo. */
    @Test
    fun coversEveryCameraKeyOfTheExampleConfiguration() {
        val example = generateSequence(Path.of("").toAbsolutePath()) { it.parent }.map { it.resolve(".env.example") }.first(Files::isRegularFile)
        val declared = Files.readAllLines(example).map { it.substringBefore('=').trim() }.filter { CAMERA_KEY.matches(it) && "_API_" !in it && "_EN_" !in it }
        assertAll(
            { assertTrue(declared.size > 40, "đọc được khóa camera trong .env.example") },
            { assertEquals(emptyList<String>(), declared - SharedCameras.keys.toSet()) },
        )
    }

    @Test
    fun cameraForDeletingNeedsItsOwnNameAndAddress() {
        config.set(OWN to CAMERA)
        val target = target("""{"cameraId":"$CAMERA","name":"Offline gate 1","ip":"gate-1.test"}""")
        assertAll(
            { assertEquals(CAMERA to listOf("Offline gate 1", "gate-1.test"), target.id to target.marks) },
            { assertEquals(mapOf<String, Any>("limit" to 500), target.listQuery) },
            { assertBlocked("""{"cameraId":"$CAMERA","name":"Offline gate 1"}""", OWN) },
            { assertBlocked("""{"cameraId":"$CAMERA","ip":"gate-1.test"}""", OWN) },
            { assertBlocked("""{"cameraId":"OFFLINE-CAM-2","name":"Offline gate 1","ip":"gate-1.test"}""", OWN) },
        )
    }

    @Test
    fun cameraOfAnotherTestIsNeverUsedForDeleting() {
        val camera = """{"cameraId":"$CAMERA","name":"Offline gate 1","ip":"gate-1.test"}"""
        config.set(OWN to CAMERA, GATE to "OFFLINE-CAM-7|$CAMERA")
        assertBlocked(camera, GATE)
        config.set(GATE to "OFFLINE-CAM-7", LIVE_NAME to "Offline gate 1")
        assertBlocked(camera, LIVE_NAME)
    }

    /** Mã 7 nằm ở trang sau, trang đầu có hồ sơ mang cổng 7. */
    @Test
    fun recordIsFoundByItsOwnIdOnAnyPage() {
        val first = """{"id":"3","code":"NV-3","gate":"7"}"""
        assertAll(
            { assertEquals("NV-7", code("7", first, """{"id":"7","code":"NV-7","gate":"1"}""")) },
            { assertEquals("NV-7", code("NV-7", first, """{"id":"8","code":"NV-7"}"""), "mã người dùng thấy khi đường dẫn không dùng trường id") },
            { assertNull(code("7", first), "trường khác mang giá trị 7 không phải mã") },
            { assertNull(code("7", """{"code":"NV-3","gate":"7"}""", """{"profile":"7","code":"NV-7"}"""), "không có trường id thì phải duy nhất") },
        )
    }

    private fun code(id: String, vararg rows: String): String? =
        RecordIdentity.find(ResponseSpec.items(ApiResult(200, rows.joinToString(",", "[", "]")).json), id, "code")?.get("code")?.asString

    private fun target(camera: String): DeleteTarget = SharedCameras.deleteTarget(3, OWN, "OFFLINE_PATH", ApiResult(200, """{"items":[$camera]}"""))

    private fun assertBlocked(camera: String, key: String) {
        val stopped = assertThrows(TestAbortedException::class.java) { target(camera) }
        assertTrue("Bước 3" in stopped.message.orEmpty() && key in stopped.message.orEmpty(), stopped.message)
    }

    private companion object {
        const val OWN = "SF_CAM_DELETE_CAMERA_ID"
        const val PIG = "SF_TCPIG_CAMERA"
        const val GATE = "SF_TCVEH_GATE_CAMERAS"
        const val LIVE_NAME = "SF_TCINS_TC1_LIVE_CAMERA_NAME"
        const val CAMERA = "OFFLINE-CAM-1"
        val CAMERA_KEY = Regex("""SF_\w*CAMERA(S|\d|_[A-Z]|_ID|_NAME|_\d_ID)?|SF_CAM_\w+_ID""")
    }
}
