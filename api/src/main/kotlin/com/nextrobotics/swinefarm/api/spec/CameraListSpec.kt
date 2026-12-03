package com.nextrobotics.swinefarm.api.spec

import com.google.gson.JsonObject
import com.nextrobotics.swinefarm.core.base.ApiResult

object CameraListSpec {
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

    data class Camera(val id: String, val zone: String?)

    fun cameras(result: ApiResult): List<Camera> = ResponseSpec.items(result.json).mapNotNull { item ->
        val id = item.identifier("cameraId") ?: item.identifier("id") ?: return@mapNotNull null
        Camera(id, item.text("zone"))
    }

    private fun JsonObject.identifier(field: String): String? =
        get(field)?.takeIf { it.isJsonPrimitive }?.asString
}
