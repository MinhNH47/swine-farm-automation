package com.nextrobotics.swinefarm.tests.support

import com.nextrobotics.swinefarm.api.client.CameraApiClient
import com.nextrobotics.swinefarm.api.spec.CameraListSpec
import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.config.EnvConfig

/**
 * Camera các ca đang khai làm dữ liệu. Ca có thể làm mất camera (thử lệnh xóa, rút dây mạng) phải dùng camera ngoài danh sách này.
 * Module thêm khóa camera mới thì thêm khóa vào đây.
 */
internal object SharedCameras {
    /** Một lượt trên trại đang cấu hình. Hai cặp phải độc lập để chạy nghiệm thu lần 2. */
    fun acceptanceKeys(prefix: String): Pair<String, String> {
        val round = EnvConfig.optional("SF_ACCEPTANCE_PAIR")
        if (round !in listOf("1", "2")) blockedAt(1, "cần SF_ACCEPTANCE_PAIR=1 hoặc 2")
        val keys = listOf("IP", "ANALOG", "SECOND_IP", "SECOND_ANALOG").map { "${prefix}_${it}_CAMERA_ID" }
        val ids = keys.map { key -> EnvConfig.optional(key) ?: blockedAt(1, "thiếu $key") }
        if (ids.distinct().size != 4) blockedAt(1, "cần bốn camera khác nhau trong $prefix")
        val index = if (round == "1") 0 else 2
        return keys[index] to keys[index + 1]
    }

    /** Khóa chứa một mã camera. */
    private val ID_KEYS = listOf(
        "SF_CAMERA_ID", "SF_TEST_CAMERA_ID",
        "SF_CAM_ONLINE_ID", "SF_CAM_OFFLINE_ID", "SF_CAM_NO_AUTH_ID", "SF_CAM_UNASSIGNED_ID", "SF_CAM_NO_AI_ID", "SF_CAM_NVR_ID",
        "SF_CAM_EDIT_ID", "SF_CAM_STOPPED_ID", "SF_CAM_CONFIGURED_ID", "SF_CAM_PIPELINE_STOPPED_ID", "SF_CAM_PIPELINE_RUNNING_ID",
        "SF_CAM_ALL_AI_35_ID", "SF_CAM_ALL_AI_36_ID",
        "SF_CAM_TWO_SERVICES_ID", "SF_CAM_PPE_A_ID", "SF_CAM_PPE_B_ID", "SF_CAM_PERMISSION_ID", "SF_CAM_DELETE_CAMERA_ID",
        "SF_TCNAV_DELETE_CAMERA_ID",
        "SF_TCWALL_ONLINE_CAMERA_ID", "SF_TCWALL_OFFLINE_CAMERA_ID", "SF_TCWALL_RECOVERY_CAMERA_ID", "SF_TCWALL_PPE_CAMERA_ID",
        "SF_TCWALL_FACE_CAMERA_ID", "SF_TCWALL_VEHICLE_CAMERA_ID", "SF_TCWALL_PIG_CAMERA_ID",
        "SF_CPB_CONTINUOUS_CAMERA_ID", "SF_CPB_SPARSE_CAMERA_ID", "SF_CPB_PARTIAL_CAMERA_ID", "SF_CPB_SECOND_CAMERA_ID",
        "SF_CPB_RETENTION_CAMERA_ID", "SF_CPB_RECOVERY_CAMERA_ID", "SF_CPB_FAULT_CAMERA_ID", "SF_CPB_IP_CAMERA_ID", "SF_CPB_ANALOG_CAMERA_ID",
        "SF_TCEVT_CAMERA_2_ID", "SF_TCINS_TC1_EVENT_CAMERA_ID", "SF_TCINS_TC2_EVENT_CAMERA_ID",
        "SF_TCFACE_CAMERA_ID", "SF_TCFACE_NO_ZONE_CAMERA_ID", "SF_TCFACE_CAPTURE_CAMERA_ID", "SF_TCFPZ_CAMERA_B", "SF_TCFMON_CAMERA_ID",
        "SF_TCROLE_CAMERA_ID", "SF_TCROLE_DELETE_CAMERA_ID", "SF_TCROLE_FACE_CAMERA_ID", "SF_TCPIG_CAMERA", "SF_TCPIG_CAMERA2", "SF_TCPIG_FILTER_CAMERA",
        "SF_TCCOMPAT_CAMERA_ID", "SF_TCPPE_CAMERA_ID", "SF_TCPPE_SECOND_CAMERA_ID",
        "SF_TCPPE_NO_ZONE_CAMERA_ID", "SF_TCPPE_SHARED_PIG_CAMERA_ID",
        "SF_CPB_SECOND_IP_CAMERA_ID", "SF_CPB_SECOND_ANALOG_CAMERA_ID",
        "SF_DASH_OUTAGE_SECOND_IP_CAMERA_ID", "SF_DASH_OUTAGE_SECOND_ANALOG_CAMERA_ID",
        "SF_DASH_OUTAGE_IP_CAMERA_ID", "SF_DASH_OUTAGE_ANALOG_CAMERA_ID",
        "SF_EDGE_PPE_CAMERA_ID",
        "SF_WAVE1_MEDIA_FACE_CAMERA", "SF_WAVE1_MEDIA_PPE_CAMERA",
    )

    /** Khóa chứa nhiều mã camera cách nhau bằng `|`. */
    private val ID_LIST_KEYS = listOf(
        "SF_TCVEH_SETUP_CAMERAS", "SF_TCVEH_GATE_CAMERAS", "SF_TCVEH_MULTI_CAMERAS", "SF_TCVEH_FLOW_CAMERAS",
        "SF_TCVEH_TST_CAMERAS", "SF_TCVEH_EXIT_CAMERAS",
    )

    /** Khóa chứa tên camera. */
    private val NAME_KEYS = listOf(
        "SF_TEST_CAMERA_NAME", "SF_TCCOMPAT_CAMERA_NAME", "SF_TCINS_TEST_LIVE_CAMERA_NAME",
        "SF_TCINS_TC1_LIVE_CAMERA_NAME", "SF_TCINS_TC1_EVENT_CAMERA_NAME",
        "SF_TCINS_TC2_LIVE_CAMERA_NAME", "SF_TCINS_TC2_EVENT_CAMERA_NAME",
    )

    val keys: List<String> = ID_KEYS + ID_LIST_KEYS + NAME_KEYS

    /** Khóa đang khai camera có mã [id] hoặc tên [name], bỏ qua [ownKey] là khóa của ca đang chạy; null khi không ca nào khác dùng. */
    fun keyOf(id: String, name: String?, ownKey: String): String? {
        fun List<String>.holding(value: String?) = firstOrNull { key ->
            key != ownKey && value != null && EnvConfig.optional(key)?.split('|').orEmpty().any { it.trim().equals(value.trim(), ignoreCase = true) }
        }
        return (ID_KEYS + ID_LIST_KEYS).holding(id) ?: NAME_KEYS.holding(name)
    }

    /**
     * Camera khai ở [idKey] để thử lệnh xóa với đường dẫn [pathKey]; [cameras] là response của `GET /api/cameras?limit=500`.
     * Blocked tại [step] khi thiếu mã, API không có đúng một camera như vậy, camera thiếu tên hoặc IP, hay ca khác đang dùng camera đó.
     */
    fun deleteTarget(step: Int, idKey: String, pathKey: String, cameras: ApiResult): DeleteTarget {
        val id = EnvConfig.optional(idKey) ?: blockedAt(step, "cần dev cung cấp $idKey")
        val camera = CameraListSpec.managementCameras(cameras).singleOrNull { it.identity == id }
            ?: blockedAt(step, "API không có đúng một camera của $idKey")
        val name = camera.name
        val ip = camera.reportedIp
        if (name == null || ip == null) blockedAt(step, "camera của $idKey cần có cả tên và IP trong API để chứng minh đúng bản ghi")
        keyOf(id, name, idKey)?.let { blockedAt(step, "$idKey không được trùng camera của $it") }
        return DeleteTarget(pathKey, id, cameras, listOf(name, ip), mapOf("limit" to CameraApiClient.LIST_LIMIT))
    }
}
