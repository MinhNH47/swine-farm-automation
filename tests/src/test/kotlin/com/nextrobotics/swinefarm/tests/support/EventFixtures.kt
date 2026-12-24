package com.nextrobotics.swinefarm.tests.support

import com.nextrobotics.swinefarm.api.client.CameraApiClient
import com.nextrobotics.swinefarm.api.client.EventApiClient
import com.nextrobotics.swinefarm.api.client.MqttEventPublisher
import com.nextrobotics.swinefarm.api.spec.CameraListSpec
import com.nextrobotics.swinefarm.api.spec.EventResponseSpec
import com.nextrobotics.swinefarm.api.spec.NavEventSpec
import com.nextrobotics.swinefarm.core.base.BasePage
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.core.utils.RunId
import com.nextrobotics.swinefarm.core.utils.TimeText
import com.nextrobotics.swinefarm.data.model.EventPayload
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.assertNotNull
import org.opentest4j.TestAbortedException
import java.time.Instant
import java.time.temporal.ChronoUnit

internal fun eventBlocked(step: Int, reason: String): Nothing = throw TestAbortedException("Blocked | Bước $step: $reason")

internal fun eventConfig(step: Int, key: String, reason: String, default: String? = null): String =
    EnvConfig.optional(key) ?: default ?: eventBlocked(step, "$reason ($key)")

/**
 * Camera và event MQTT của một lượt chạy. [prefix] là mã module đứng đầu `detectedObject`,
 * [view] là trang dùng để chờ, [adminToken] trả token System Admin.
 */
class EventFixtures(private val prefix: String, private val view: BasePage, private val adminToken: () -> String) : AutoCloseable {

    data class CameraFixture(val id: String, val zone: String)
    data class Seed(val marker: String, val camera: CameraFixture, val time: Instant)

    private var publisher: MqttEventPublisher? = null

    /** Camera chính khai báo ở `SF_CAMERA_ID`. */
    fun camera(step: Int): CameraFixture {
        val id = eventConfig(step, "SF_CAMERA_ID", "Cần mã camera đã xác minh", "FaceID")
        return camera(step, id).also {
            if (id == "FaceID" && it.zone != "Office Area") eventBlocked(step, "Camera FaceID phải thuộc Office Area")
        }
    }

    fun camera(step: Int, id: String): CameraFixture {
        if (!EnvConfig.hasCredentials(Role.SYSTEM_ADMIN)) {
            eventBlocked(step, "Thiếu ${Role.SYSTEM_ADMIN.userKey} hoặc ${Role.SYSTEM_ADMIN.passKey}")
        }
        val list = CameraApiClient(adminToken()).use { it.list() }
        assertEquals(200, list.status, "Bước $step: GET danh sách camera")
        val camera = CameraListSpec.cameras(list).singleOrNull { it.identity == id }
            ?: eventBlocked(step, "Cần camera fixture tồn tại duy nhất trong GET /api/cameras")
        val zone = camera.zone?.takeIf(String::isNotBlank) ?: eventBlocked(step, "Camera fixture phải có khu vực")
        return CameraFixture(id, zone)
    }

    fun broker(step: Int): MqttEventPublisher {
        publisher?.let { return it }
        eventConfig(step, "SF_MQTT_HOST", "Cần địa chỉ broker của môi trường test")
        val mqtt = MqttEventPublisher.fromEnv()
        if (!mqtt.probeConnection()) {
            mqtt.close()
            eventBlocked(step, "MQTT CONNECT không thành công, cần broker đang nhận kết nối từ máy test")
        }
        publisher = mqtt
        return mqtt
    }

    fun publish(
        step: Int,
        description: String,
        camera: CameraFixture,
        severity: String = MEDIUM,
        type: String = PPE,
        time: Instant = Instant.now().truncatedTo(ChronoUnit.SECONDS),
        note: String? = null,
    ): Seed {
        val marker = "$prefix $description ${RunId.value}"
        val payload = EventPayload(type, severity, camera.id, camera.zone, marker, time.atZone(TimeText.VN_ZONE).toOffsetDateTime().toString(), note)
        assertTrue(broker(step).publish(payload), "Bước $step: broker xác nhận MQTT publish")
        return Seed(marker, camera, time)
    }

    /** Mã event của [seed], chờ tới 10 giây cho event vào API. */
    fun seededId(seed: Seed, step: Int, limit: Int = 50): String =
        EventApiClient(adminToken()).use { api ->
            var id: String? = null
            assertTrue(view.waitUntil(10_000) {
                val result = api.list(limit)
                id = NavEventSpec.find(result, seed.marker)?.id
                    ?: EventResponseSpec.find(result, seed.marker)?.let(EventResponseSpec::id)
                id != null
            }, "Bước $step: event của lượt chạy xuất hiện trong API")
            val found = id
            assertNotNull(found, "Bước $step: mã event fixture")
            found
        }

    override fun close() {
        publisher?.close()
    }

    private companion object {
        const val PPE = "PPE"
        const val MEDIUM = "Medium"
    }
}
