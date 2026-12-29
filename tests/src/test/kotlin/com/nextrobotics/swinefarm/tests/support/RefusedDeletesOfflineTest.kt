package com.nextrobotics.swinefarm.tests.support

import com.nextrobotics.swinefarm.core.base.ApiResult
import com.sun.net.httpserver.HttpServer
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.function.Executable
import org.opentest4j.TestAbortedException
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.URI
import java.util.concurrent.CopyOnWriteArrayList

/** Máy chủ giả trên loopback và khóa cấu hình riêng, không gọi web. Điều phải giữ: thiếu một điều kiện thì chưa có lệnh DELETE nào được gửi. */
class RefusedDeletesOfflineTest {
    private class Call(val method: String, val path: String, val token: String?)

    private val calls = CopyOnWriteArrayList<Call>()
    private val lists = mutableMapOf(CAMERAS to CAMERA_LIST, USERS to USER_LIST, EVENTS to EVENT_LIST)
    private val details = mutableMapOf<String, String>()
    private val deleteStatus = mutableMapOf<String, Int>()
    private val config = OfflineConfig()
    private var listStatus = 200
    private lateinit var server: HttpServer

    @BeforeEach
    fun start() {
        server = HttpServer.create(InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0)
        server.createContext("/") { exchange ->
            val path = exchange.requestURI.path
            calls += Call(exchange.requestMethod, path, exchange.requestHeaders.getFirst("Authorization")?.removePrefix("Bearer "))
            val body = lists[path] ?: details[path]
            val status = when {
                exchange.requestMethod == "DELETE" -> deleteStatus[path] ?: 404
                body == null -> 404
                path in lists -> listStatus
                else -> 200
            }
            val bytes = body.orEmpty().toByteArray()
            val hasBody = exchange.requestMethod == "GET" && bytes.isNotEmpty()
            exchange.sendResponseHeaders(status, if (hasBody) bytes.size.toLong() else -1)
            if (hasBody) exchange.responseBody.write(bytes)
            exchange.close()
        }
        server.start()
        config.set(
            QA_ORIGIN to origin(), WEB_URL to origin(),
            DISPOSABLE to "true", CAMERA_PATH to "$CAMERAS/{id}", USER_PATH to "$USERS/{id}", CODES to "404|404",
        )
    }

    @AfterEach
    fun stop() {
        server.stop(0)
        config.restore()
    }

    @Test
    fun everyRefusedRequestIsSentOnceInOrder() {
        run(camera(), user())
        assertEquals(listOf("$CAMERAS/CAM-01", "$USERS/7"), deletes())
    }

    @Test
    fun oneRecordCanBeTriedWithSeveralTokens() {
        config.set(CODES to "403|403|403")
        deleteStatus["$CAMERAS/CAM-01"] = 403
        val target = camera().target
        run(*listOf("admin", "manager", "operator").map { DeleteRequest(it, "$it-token", target) }.toTypedArray())
        assertEquals(listOf("admin-token", "manager-token", "operator-token"), calls.filter { it.method == "DELETE" }.map { it.token })
    }

    @Test
    fun mistypedPathSendsNothing() {
        deleteStatus["$CAMERAS/CAM-01"] = 204
        config.set(CAMERA_PATH to "/api/camera/{id}")
        assertBlocked(CAMERA_PATH, camera(), user())
    }

    @Test
    fun swappedPathsSendNothing() {
        config.set(CAMERA_PATH to "$USERS/{id}", USER_PATH to "$CAMERAS/{id}")
        assertBlocked("$CAMERA_PATH, $USER_PATH", camera(), user())
    }

    @Test
    fun swappedPathsSendNothingWhenBothRecordsHaveTheSameId() {
        lists[CAMERAS] = CAMERA_LIST.replace("CAM-01", "7")
        details["$CAMERAS/7"] = """{"id":"7","name":"Gate 1","serial":"SN-1","owner":{"id":7,"email":"a@farm.test"}}"""
        details["$USERS/7"] = """{"id":7,"email":"a@farm.test"}"""
        config.set(CAMERA_PATH to "$USERS/{id}", USER_PATH to "$CAMERAS/{id}")
        assertBlocked("$CAMERA_PATH, $USER_PATH", camera(id = "7"), user())
    }

    @Test
    fun recordsThatOnlyMentionTheIdDoNotProveThePath() {
        config.set(CAMERA_PATH to "$EVENTS/{id}")
        assertBlocked(CAMERA_PATH, camera(), user())
    }

    /** Event nhắc mã và tên camera ở cùng trường với API camera, nhưng trường `id` là mã của event. */
    @Test
    fun recordsWithAnotherIdDoNotProveThePath() {
        lists[EVENTS] = """{"items":[{"id":"E9","cameraId":"C9","cameraName":"Cam 9"}],"total":1}"""
        config.set(CAMERA_PATH to "$EVENTS/{id}")
        fun request(known: String) = DeleteRequest("camera", "admin-token", DeleteTarget(CAMERA_PATH, "C9", ApiResult(200, known), listOf("Cam 9")))
        assertBlocked(CAMERA_PATH, request("""[{"cameraId":"C9","name":"Cam 9"}]"""), user())
        assertBlocked(CAMERA_PATH, request("""[{"id":31,"cameraId":"C9","name":"Cam 9"}]"""), user())
    }

    @Test
    fun recordWithSeparateInternalIdIsStillRecognised() {
        lists[CAMERAS] = """{"items":[{"id":31,"cameraId":"C9","name":"Cam 9"}],"total":1}"""
        val known = ApiResult(200, lists.getValue(CAMERAS))
        run(DeleteRequest("camera", "admin-token", DeleteTarget(CAMERA_PATH, "C9", known, listOf("Cam 9"))), user())
        assertEquals(2, deletes().size)
    }

    @Test
    fun twoKindsCannotShareOnePath() {
        lists["/api/records"] = """[{"id":"CAM-01","name":"Gate 1","serial":"SN-1"},{"id":7,"email":"a@farm.test"}]"""
        config.set(CAMERA_PATH to "/api/records/{id}", USER_PATH to "/api/records/{id}")
        assertBlocked("$CAMERA_PATH, $USER_PATH", camera(), user())
    }

    @Test
    fun errorAnswerWithTheRecordDoesNotProveThePath() {
        listStatus = 500
        assertBlocked(CAMERA_PATH, camera(), user())
    }

    @Test
    fun onlyTheConfirmedServerReceivesDeletes() {
        val other = origin(port = server.address.port + 1)
        listOf(QA_ORIGIN, WEB_URL).forEach { key ->
            config.set(key to other)
            assertBlocked(key, camera(), user())
            assertEquals(0, calls.size, "$key: chưa gọi API")
            config.set(key to origin())
        }
    }

    @Test
    fun recordMissingFromTheListIsProvenByItsOwnPath() {
        lists[CAMERAS] = """{"items":[{"id":"CAM-99","name":"Other"}],"total":60}"""
        details["$CAMERAS/CAM-01"] = """{"data":{"id":"CAM-01","name":"Gate 1","serial":"SN-1","zone":"A"}}"""
        run(camera(), user())
        assertEquals(2, deletes().size)
    }

    @Test
    fun webPageInsteadOfDataDoesNotProveThePath() {
        lists[CAMERAS] = "<!doctype html><title>Farm</title>"
        assertBlocked(CAMERA_PATH, camera(), user())
    }

    @Test
    fun recordWithoutItsOwnValueSendsNothing() {
        assertBlocked(CAMERA_PATH, camera(marks = listOf("", "CAM-01")), user())
        assertBlocked(CAMERA_PATH, camera(marks = listOf("Gate 2")), user())
    }

    @Test
    fun missingConfigurationSendsNothing() {
        fun blocked(key: String, value: String?) {
            config.set(key to value)
            assertBlocked(key, camera(), user())
            assertEquals(0, calls.size, "$key: chưa gọi API")
        }
        blocked(CODES, null)
        listOf("404", "404|404|404", "404|200", "404|500", "404|", "404,404").forEach { blocked(CODES, it) }
        config.set(CODES to "404|405")
        blocked(DISPOSABLE, "false")
        blocked(DISPOSABLE, null)
        config.set(DISPOSABLE to "true")
        blocked(USER_PATH, null)
        listOf(USERS, "/api/{id}", "$USERS/{id}?all=1").forEach { blocked(USER_PATH, it) }
    }

    @Test
    fun anyOtherAnswerStopsTheRemainingRequests() {
        assertAll(listOf(204, 302, 401, 500).map { status ->
            Executable {
                calls.clear()
                deleteStatus["$CAMERAS/CAM-01"] = status
                val failure = assertThrows(AssertionError::class.java) { run(camera(), user()) }
                assertAll(
                    { assertEquals(listOf("$CAMERAS/CAM-01"), deletes(), "lệnh đầu trả $status") },
                    { assertTrue("đang trả $status" in failure.message.orEmpty(), failure.message) },
                )
            }
        })
    }

    @Test
    fun refusalCodeMustMatchTheConfirmedOne() {
        config.set(CODES to "404|403")
        assertThrows(AssertionError::class.java) { run(camera(), user()) }
        assertEquals(2, deletes().size)
    }

    @Test
    fun adminDeletionRequiresFreshMatchingUserDetailForEachId() {
        val email = "a@farm.test"
        details["$CAMERAS/7"] = """{"id":7,"name":"Gate"}"""
        details["$USERS/7"] = """{"id":7,"email":"$email","role":"Pigpro"}"""
        details["$USERS/8"] = """{"id":8,"email":"$email","role":"Pigpro"}"""
        deleteStatus["$USERS/7"] = 204
        com.nextrobotics.swinefarm.api.client.RecordDeleteClient("offline", origin()).use { api ->
            fun remove(path: String, id: String, address: String, role: String) =
                com.nextrobotics.swinefarm.tests.role.removeVerifiedUser(api, "$path/{id}", id, address, role)
            assertThrows(TestAbortedException::class.java) { remove(CAMERAS, "7", email, "Pigpro") }
            assertThrows(TestAbortedException::class.java) { remove(USERS, "7", email, "Farm Manager") }
            assertEquals(emptyList<String>(), deletes())
            remove(USERS, "7", email, "Pigpro")
            assertThrows(TestAbortedException::class.java) { remove(USERS, "8", "b@farm.test", "Pigpro") }
            assertThrows(TestAbortedException::class.java) { remove(USERS, "9", email, "Pigpro") }
            assertEquals(listOf("$USERS/7"), deletes())
        }
    }

    private fun run(vararg requests: DeleteRequest) {
        val expected = RefusedDeletes.expectedCodes(3, CODES, requests.size)
        RefusedDeletes.prepare(3, origin(), DISPOSABLE, "read-token", requests.toList(), expected).sendAll()
    }

    private fun origin(port: Int = server.address.port): String =
        URI("http", null, server.address.address.hostAddress, port, null, null, null).toString()

    private fun assertBlocked(key: String, vararg requests: DeleteRequest) {
        val stopped = assertThrows(TestAbortedException::class.java) { run(*requests) }
        assertAll(
            { assertTrue("Bước 3" in stopped.message.orEmpty() && key in stopped.message.orEmpty(), stopped.message) },
            { assertEquals(emptyList<String>(), deletes(), "$key: chưa gửi lệnh xóa") },
        )
    }

    private fun deletes(): List<String> = calls.filter { it.method == "DELETE" }.map { it.path }

    private fun camera(id: String = "CAM-01", marks: List<String> = listOf("Gate 1", "SN-1")) =
        DeleteRequest("camera", "admin-token", DeleteTarget(CAMERA_PATH, id, ApiResult(200, CAMERA_LIST.replace("CAM-01", id)), marks))

    private fun user() = DeleteRequest("tài khoản", "admin-token", DeleteTarget(USER_PATH, "7", ApiResult(200, USER_LIST), listOf("a@farm.test")))

    private companion object {
        const val QA_ORIGIN = "SF_CAM_QA_ORIGIN"
        const val WEB_URL = "SF_URL"
        const val DISPOSABLE = "OFFLINE_DELETE_DISPOSABLE"
        const val CAMERA_PATH = "OFFLINE_DELETE_CAMERA_PATH"
        const val USER_PATH = "OFFLINE_DELETE_USER_PATH"
        const val CODES = "OFFLINE_DELETE_CODES"
        const val CAMERAS = "/api/cameras"
        const val USERS = "/api/users"
        const val EVENTS = "/api/events"
        const val CAMERA_LIST = """{"items":[{"id":"CAM-01","name":"Gate 1","serial":"SN-1"},{"id":"CAM-02","name":"Gate 2","serial":"SN-2"}],"total":2}"""
        const val USER_LIST = """[{"id":7,"email":"a@farm.test"},{"id":8,"email":"b@farm.test"}]"""
        const val EVENT_LIST = """{"items":[{"id":"ev-1","cameraId":"CAM-01","cameraName":"Gate 1","cameraSerial":"SN-1"}],"total":1}"""
    }
}
