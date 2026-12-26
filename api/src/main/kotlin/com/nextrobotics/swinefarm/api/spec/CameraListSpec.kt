package com.nextrobotics.swinefarm.api.spec

import com.google.gson.JsonObject
import com.nextrobotics.swinefarm.core.base.ApiResult

object CameraListSpec {
    data class Camera(
        val cameraId: String?,
        val id: String?,
        val name: String?,
        val zone: String?,
        val status: String?,
    ) {
        val identity: String? get() = cameraId ?: id
    }

    data class WallCamera(val camera: Camera, val alert: Boolean?, val edgeAssigned: Boolean)

    data class Pipeline(val service: String, val state: String)

    data class NvrChannel(val value: String, val path: String)

    class ManagementCamera internal constructor(private val fields: JsonObject) {
        val cameraId: String? get() = fields.identifier("cameraId")
        val identity: String? get() = cameraId ?: fields.identifier("id")
        val name: String? get() = fields.text("name")
        val zone: String? get() = fields.text("zone")
        val location: String? get() = fields.text("physicalLocation")
        val ip: String? get() = fields.text("ip")
        val port: String? get() = fields.identifier("port")
        val vendor: String? get() = fields.text("vendor")
        val protocol: String? get() = fields.text("protocol")
        val reportedChannel: NvrChannel? get() = CHANNEL_KEYS.firstNotNullOfOrNull { key ->
            val value = fields.identifier(key)?.takeIf { it.toIntOrNull()?.let { number -> number >= 0 } == true }
            value?.let { NvrChannel(it, "$.items[].$key") }
        }
        val reportedIp: String? get() = ip ?: fields.text("ipAddress")
        val cameraStatus: String? get() = fields.text("cameraStatus")
        val reportedStatus: String? get() = cameraStatus ?: fields.text("status")
        val authStatus: String? get() = fields.text("authStatus")
        val authType: String? get() = fields.text("authType")
        val edgeDevice: String? get() = fields.text("edgeDevice")
        val reportedEdge: String? get() = edgeDevice ?: fields.objectAt("edgeDevice")?.text("name")
        val edgePath: String? get() = when {
            edgeDevice != null || hasNullEdge -> "$.items[].edgeDevice"
            reportedEdge != null -> "$.items[].edgeDevice.name"
            else -> null
        }
        val hasNullEdge: Boolean get() = fields.get("edgeDevice")?.isJsonNull == true
        val aiModels: List<String>? get() {
            val models = fields.get("aiModels")?.takeIf { it.isJsonArray }?.asJsonArray ?: return null
            return models.map { model ->
                when {
                    model.isJsonPrimitive && model.asJsonPrimitive.isString -> model.asString
                    model.isJsonObject -> model.asJsonObject.text("name") ?: return null
                    else -> return null
                }
            }
        }
        val model: String? get() = fields.text("model")
        val pipelineStates: List<String>? get() {
            val values = fields.get("pipelines")?.takeIf { it.isJsonArray }?.asJsonArray ?: return null
            return values.map { item ->
                if (!item.isJsonObject) return null
                item.asJsonObject.text("state") ?: return null
            }
        }
        val description: String? get() = fields.text("description")
        val mainStream: String? get() = fields.text("mainStreamUrl") ?: fields.text("streamUrl")
        val pipelines: List<Pipeline>? get() {
            val values = fields.get("pipelines")?.takeIf { it.isJsonArray }?.asJsonArray ?: return null
            return values.map { item ->
                if (!item.isJsonObject) return null
                Pipeline(item.asJsonObject.text("service") ?: return null, item.asJsonObject.text("state") ?: return null)
            }
        }
        val pipelineStatus: String? get() = fields.text("pipelineStatus")

        fun pipelineMarker(service: String, field: String): String? {
            val pipelines = fields.get("pipelines")?.takeIf { it.isJsonArray }?.asJsonArray ?: return null
            return pipelines.mapNotNull { value -> value.takeIf { it.isJsonObject }?.asJsonObject }
                .singleOrNull { it.text("service") == service }?.identifier(field)?.takeIf(String::isNotBlank)
        }

        fun hasField(name: String): Boolean = fields.has(name)

        /** Thông tin khai báo của camera, không gồm trạng thái và service vì hai phần này tự đổi theo thời gian. */
        val settings: List<Any?> get() = listOf(
            identity, name, zone, location, reportedIp, port, vendor, model, description, protocol, mainStream, authType, reportedEdge, aiModels,
        )
    }

    fun matchesRestoreFixture(body: String, id: String, name: String): Boolean {
        val fields = runCatching { com.google.gson.JsonParser.parseString(body).asJsonObject }.getOrNull() ?: return false
        return fields.text("cameraId") == id && fields.text("name") == name &&
            !ResponseSpec.hasKeyMatching(fields, PASSWORD_FIELD)
    }

    /** Dùng trước và sau thao tác ghi. Tránh coi response lỗi hoặc trang thiếu là danh sách rỗng. */
    fun completeManagementList(result: ApiResult): List<ManagementCamera>? {
        val rows = ResponseSpec.rootItems(result.json) ?: return null
        val total = ResponseSpec.integerField(result.json, "total") ?: return null
        if (total != rows.size) return null
        val records = rows.map(::ManagementCamera)
        val ids = records.map { it.identity }
        return records.takeIf { ids.all { id -> !id.isNullOrBlank() } && ids.toSet().size == ids.size }
    }

    fun managementCameras(result: ApiResult): List<ManagementCamera> = ResponseSpec.items(result.json).map(::ManagementCamera)

    fun managementItems(result: ApiResult): List<ManagementCamera>? =
        ResponseSpec.rootItems(result.json)?.map(::ManagementCamera)

    fun containsCredentialValue(result: ApiResult, value: String): Boolean =
        result.json?.let { ResponseSpec.hasValue(it, value) } == true || result.body.contains(value)

    fun exposesPassword(result: ApiResult): Boolean = ResponseSpec.hasKeyMatching(result.json, PASSWORD_FIELD)

    private val CHANNEL_KEYS = listOf("nvrChannel", "channel", "channelNumber", "nvrChannelNumber")
    private val PASSWORD_FIELD = Regex("^password$", RegexOption.IGNORE_CASE)

    fun cameras(result: ApiResult): List<Camera> = ResponseSpec.items(result.json).map {
        it.camera(STATUS_FIELD)
    }

    fun wallCameras(result: ApiResult, statusField: String = STATUS_FIELD): List<WallCamera> =
        ResponseSpec.items(result.json).map { item ->
            val edge = item.get("edgeDevice")
            WallCamera(
                item.camera(statusField),
                item.get("alert")?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isBoolean }?.asBoolean,
                edge != null && !edge.isJsonNull && (!edge.isJsonPrimitive || edge.asString.isNotBlank()),
            )
        }

    fun statusFields(result: ApiResult): Set<String> = ResponseSpec.items(result.json)
        .flatMap { camera ->
            camera.keySet().filter { key ->
                key.contains("status", ignoreCase = true) || key.contains("state", ignoreCase = true) ||
                    camera.text(key)?.lowercase() in setOf("online", "offline")
            }
        }.toSortedSet()

    private fun JsonObject.camera(statusField: String): Camera {
        return Camera(identifier("cameraId"), identifier("id"), text("name"), text("zone"), text(statusField))
    }

    /** Danh tính camera trong danh sách. Web test hiện trả mã này ở trường id. */
    fun containsCamera(result: ApiResult, cameraId: String): Boolean =
        ResponseSpec.items(result.json).any { (it.identifier("cameraId") ?: it.identifier("id")) == cameraId }

    fun containsFixture(result: ApiResult, id: String, name: String, ip: String): Boolean =
        ResponseSpec.items(result.json).any {
            (it.identifier("cameraId") ?: it.identifier("id")) == id &&
                (it.text("cameraName") ?: it.text("name")) == name &&
                (it.text("cameraIp") ?: it.text("ipAddress") ?: it.text("ip")) == ip
        }

    /** Kiểm riêng contract khi Expected yêu cầu tên trường literal cameraId. */
    fun containsCameraIdField(result: ApiResult, cameraId: String): Boolean =
        ResponseSpec.items(result.json).any { it.identifier("cameraId") == cameraId }

    private fun JsonObject.identifier(field: String): String? =
        get(field)?.takeIf { it.isJsonPrimitive }?.asString

    private const val STATUS_FIELD = "status"
}
