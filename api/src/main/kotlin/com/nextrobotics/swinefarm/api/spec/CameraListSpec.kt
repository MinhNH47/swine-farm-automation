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
