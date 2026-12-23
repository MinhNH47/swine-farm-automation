package com.nextrobotics.swinefarm.api.client

import com.google.gson.Gson
import com.hivemq.client.mqtt.datatypes.MqttQos
import com.hivemq.client.mqtt.mqtt5.Mqtt5BlockingClient
import com.hivemq.client.mqtt.mqtt5.Mqtt5Client
import com.hivemq.client.mqtt.mqtt5.message.publish.Mqtt5PublishResult
import com.hivemq.client.mqtt.mqtt5.message.publish.puback.Mqtt5PubAckReasonCode
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.utils.RunId
import com.nextrobotics.swinefarm.data.model.EventPayload
import org.slf4j.LoggerFactory
import java.util.UUID

/**
 * Gửi event AI test qua MQTT: topic `sfcc/farm/<farmId>/ai/events`, QoS 1, không Retain.
 *
 * @param username, password tài khoản broker; null khi broker không yêu cầu xác thực
 * @param tls bật TLS (thường cổng 8883)
 */
class MqttEventPublisher(
    private val host: String,
    private val port: Int,
    private val farmId: String,
    private val username: String? = null,
    private val password: String? = null,
    private val tls: Boolean = false,
) : AutoCloseable {

    init {
        require(FARM_ID.matches(farmId)) { "SF_FARM_ID chỉ gồm chữ, số, '-' hoặc '_'" }
    }

    private val log = LoggerFactory.getLogger(MqttEventPublisher::class.java)
    private val gson = Gson()

    val topic: String get() = "sfcc/farm/$farmId/ai/events"

    private var client: Mqtt5BlockingClient? = null

    /** Gửi [payload]; true khi broker nhận (PUBACK), false khi lỗi kết nối hoặc gửi. */
    fun publish(payload: EventPayload): Boolean =
        runCatching {
            val result = connected().publishWith()
                .topic(topic)
                .qos(MqttQos.AT_LEAST_ONCE)
                .retain(false)
                .payload(gson.toJson(payload).toByteArray(Charsets.UTF_8))
                .send()
            check(result.error.isEmpty &&
                (result as? Mqtt5PublishResult.Mqtt5Qos1Result)?.pubAck?.reasonCode == Mqtt5PubAckReasonCode.SUCCESS) {
                "Broker không xác nhận delivery QoS 1"
            }
            log.debug("MQTT {} ← {}", topic, payload.detectedObject)
        }.onFailure { log.warn("Không gửi được event MQTT: {}", it.javaClass.simpleName) }.isSuccess

    /** Kiểm MQTT CONNECT trước khi publish, không gửi event. */
    fun probeConnection(): Boolean = runCatching { connected() }.isSuccess

    override fun close() {
        client?.let { runCatching { it.disconnect() } }
        client = null
    }

    /** Kết nối ở lần gửi đầu; chỉ giữ client khi kết nối thành công. */
    private fun connected(): Mqtt5BlockingClient {
        client?.let { return it }
        var builder = Mqtt5Client.builder()
            .identifier("sf-automation-$RunId-${UUID.randomUUID().toString().take(8)}")
            .serverHost(host)
            .serverPort(port)
        if (tls) builder = builder.sslWithDefaultConfig()
        if (username != null) {
            builder = builder.simpleAuth()
                .username(username)
                .apply { password?.let { password(it.toByteArray(Charsets.UTF_8)) } }
                .applySimpleAuth()
        }
        val c = builder.buildBlocking()
        c.connect()
        client = c
        return c
    }

    companion object {
        private val FARM_ID = Regex("^[A-Za-z0-9_-]+$")

        /**
         * Tạo từ `SF_MQTT_HOST`, `SF_MQTT_PORT` (mặc định 1883), `SF_FARM_ID` (mặc định farm-01),
         * `SF_MQTT_USER`, `SF_MQTT_PASS`, `SF_MQTT_TLS` (mặc định false).
         */
        fun fromEnv(): MqttEventPublisher = MqttEventPublisher(
            host = EnvConfig.required("SF_MQTT_HOST"),
            port = EnvConfig.int("SF_MQTT_PORT", 1883),
            farmId = EnvConfig.optional("SF_FARM_ID", "farm-01"),
            username = EnvConfig.optional("SF_MQTT_USER"),
            password = EnvConfig.optional("SF_MQTT_PASS"),
            tls = EnvConfig.boolean("SF_MQTT_TLS", false),
        )
    }
}
