package com.nextrobotics.swinefarm.data.model

/**
 * Event AI gửi qua MQTT (topic `sfcc/farm/<farmId>/ai/events`).
 *
 * @param severity một trong [SEVERITIES], đúng hoa thường
 * @param detectedObject gắn mã chạy để tìm lại đúng event của lần chạy
 * @param ts thời điểm ISO-8601 có offset, ví dụ `2026-11-30T14:30:05+07:00`
 */
data class EventPayload(
    val eventType: String,
    val severity: String,
    val cameraId: String,
    val zone: String,
    val detectedObject: String,
    val ts: String,
    val note: String? = null,
) {
    init {
        require(severity in SEVERITIES) { "Mức event phải là ${SEVERITIES.joinToString()}, đang là $severity" }
    }

    companion object {
        val SEVERITIES = listOf("Critical", "High", "Medium", "Low")
    }
}
