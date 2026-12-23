package com.nextrobotics.swinefarm.tests.support

import com.google.gson.JsonObject
import com.nextrobotics.swinefarm.api.client.CameraApiClient
import com.nextrobotics.swinefarm.api.client.EventApiClient
import com.nextrobotics.swinefarm.api.client.MqttEventPublisher
import com.nextrobotics.swinefarm.api.spec.CameraListSpec
import com.nextrobotics.swinefarm.api.spec.EventResponseSpec
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.driver.DriverManager
import com.nextrobotics.swinefarm.core.utils.TimeText
import com.nextrobotics.swinefarm.data.model.EventPayload
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.assertNotNull
import org.opentest4j.TestAbortedException
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.UUID

/** Một phiên fixture MQTT cho một ca test. Chỉ ghi trên event của chính phiên. */
class EventFixtures(private val prefix: String, runId: String, private val token: () -> String) : AutoCloseable {
    @ConsistentCopyVisibility
    data class Camera internal constructor(val id: String, val zone: String)
    @ConsistentCopyVisibility
    data class Seed internal constructor(
        val marker: String, val camera: Camera, val time: Instant, val severity: String, val type: String,
    )
    enum class Status(val label: String) { NEW("New"), RESOLVED("Resolved"), FALSE_POSITIVE("False Positive") }

    private val runMarker = UUID.randomUUID().toString().take(8) + "-" + runId
    private val seeds = linkedSetOf<Seed>()
    private val cameras = mutableSetOf<Camera>()
    private var publisher: MqttEventPublisher? = null

    fun verifyCamera(step: Int, id: String): Camera {
        val response = CameraApiClient(token()).use { it.list() }
        assertEquals(200, response.status, "Bước $step: GET danh sách camera fixture")
        val camera = CameraListSpec.cameras(response).singleOrNull { it.identity == id }
        val zone = camera?.zone?.takeIf(String::isNotBlank)
            ?: blocked(step, "Camera fixture phải tồn tại duy nhất và có khu vực")
        return Camera(id, zone).also { cameras.add(it) }
    }

    fun connect(step: Int) {
        if (publisher != null) return
        if (EnvConfig.optional("SF_MQTT_HOST") == null) blocked(step, "Thiếu SF_MQTT_HOST")
        val mqtt = MqttEventPublisher.fromEnv()
        if (!mqtt.probeConnection()) {
            mqtt.close()
            blocked(step, "MQTT CONNECT không thành công")
        }
        publisher = mqtt
    }

    /** MQTT tạo event New. Chờ ingest hoặc đổi trạng thái ở bước riêng để giữ mốc đo của ca. */
    fun publish(
        step: Int, description: String, camera: Camera, severity: String, type: String,
        time: Instant = Instant.now().truncatedTo(ChronoUnit.SECONDS), note: String? = null,
    ): Seed {
        require(camera in cameras && severity in SEVERITIES && type.isNotBlank() && description.isNotBlank())
        connect(step)
        val seed = Seed("$prefix $description $runMarker", camera, time.truncatedTo(ChronoUnit.SECONDS), severity, type)
        check(seeds.none { it.marker == seed.marker }) { "Marker fixture bị trùng trong lượt" }
        seeds.add(seed)
        val payload = EventPayload(type, severity, camera.id, camera.zone, seed.marker,
            seed.time.atZone(TimeText.VN_ZONE).toOffsetDateTime().toString(), note)
        val mqtt = publisher
        assertNotNull(mqtt, "Bước $step: phiên MQTT đã kết nối")
        assertTrue(mqtt.publish(payload), "Bước $step: broker xác nhận MQTT publish")
        return seed
    }

    fun awaitId(step: Int, seed: Seed, expected: Status? = null): String {
        check(seed in seeds) { "Event không thuộc lượt tạo fixture" }
        return EventApiClient(token()).use { api ->
            val event = find(api, seed, step)
            assertNotNull(event, "Bước $step: API nhận diện event của lượt")
            val id = EventResponseSpec.id(event)
            assertNotNull(id, "Bước $step: ID event fixture")
            if (expected != null) {
                assertEquals(expected.label, EventResponseSpec.status(event), "Bước $step: trạng thái fixture")
            }
            id
        }
    }

    /** Chuyển trạng thái nếu fixture đã xuất hiện và vẫn khớp danh tính lúc tạo. */
    fun setStatus(step: Int, seed: Seed, status: Status): String {
        require(status != Status.NEW) { "MQTT tạo New, API chỉ dùng chuyển sang trạng thái đã xử lý" }
        val id = awaitId(step, seed)
        EventApiClient(token()).use { api -> change(api, step, seed, id, status) }
        return id
    }

    override fun close() {
        try {
            if (seeds.none { it.severity != "Low" }) return
            EventApiClient(token()).use { api ->
                var failure: Throwable? = null
                for (seed in seeds.filter { it.severity != "Low" }) {
                    try {
                        val event = find(api, seed, CLEANUP_STEP)
                        assertNotNull(event, "Cleanup: chưa thấy fixture ${seed.marker}. Cần dọn theo marker trên QA.")
                        val id = EventResponseSpec.id(event)
                        assertNotNull(id, "Cleanup: thiếu ID fixture ${seed.marker}")
                        if (EventResponseSpec.status(event) == Status.NEW.label) {
                            change(api, CLEANUP_STEP, seed, id, Status.RESOLVED)
                        } else {
                            assertTrue(EventResponseSpec.status(event) in CLOSED,
                                "Cleanup: trạng thái fixture chưa xác định")
                        }
                    } catch (cause: AssertionError) {
                        if (failure == null) failure = cause else failure.addSuppressed(cause)
                    } catch (cause: IllegalStateException) {
                        if (failure == null) failure = cause else failure.addSuppressed(cause)
                    }
                }
                failure?.let { throw it }
            }
        } finally {
            publisher?.close()
            publisher = null
            seeds.clear()
            cameras.clear()
        }
    }

    private fun find(api: EventApiClient, seed: Seed, step: Int): JsonObject? {
        var found: JsonObject? = null
        DriverManager.waitUntil(8_000) {
            val response = api.list(mapOf("camera" to seed.camera.id, "eventType" to seed.type,
                "severity" to seed.severity, "limit" to 500, "offset" to 0))
            assertEquals(200, response.status, "Bước $step: GET event fixture")
            val items = EventResponseSpec.list(response)
            assertNotNull(items, "Bước $step: schema danh sách event fixture")
            val hits = items.items.filter { owns(it, seed) }
            assertTrue(hits.size <= 1, "Bước $step: marker fixture xuất hiện nhiều lần")
            found = hits.singleOrNull()
            found != null
        }
        return found
    }

    private fun change(api: EventApiClient, step: Int, seed: Seed, id: String, status: Status) {
        val before = api.byId(id)
        assertEquals(200, before.status, "Bước $step: GET đúng ID fixture trước khi PATCH")
        val current = EventResponseSpec.event(before)
        assertTrue(current != null && EventResponseSpec.id(current) == id && owns(current, seed),
            "Bước $step: camera, loại, mức, marker và thời điểm phải thuộc lượt")
        assertEquals(200, api.updateStatus(id, status.label).status, "Bước $step: PATCH fixture")
        val after = api.byId(id)
        assertEquals(200, after.status, "Bước $step: GET fixture sau PATCH")
        assertEquals(status.label, EventResponseSpec.status(EventResponseSpec.event(after)), "Bước $step: trạng thái đã lưu")
    }

    private fun owns(event: JsonObject, seed: Seed): Boolean =
        EventResponseSpec.title(event) == seed.marker && EventResponseSpec.camera(event) == seed.camera.id &&
            EventResponseSpec.severity(event) == seed.severity && EventResponseSpec.type(event) == seed.type &&
            EventResponseSpec.time(event)?.truncatedTo(ChronoUnit.SECONDS) == seed.time

    private fun blocked(step: Int, reason: String): Nothing = throw TestAbortedException("Blocked | Bước $step: $reason")

    private companion object {
        const val CLEANUP_STEP = 0
        val SEVERITIES = setOf("Critical", "High", "Medium", "Low")
        val CLOSED = setOf(Status.RESOLVED.label, Status.FALSE_POSITIVE.label)
    }
}
