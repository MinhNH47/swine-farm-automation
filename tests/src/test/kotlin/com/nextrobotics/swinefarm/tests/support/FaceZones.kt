package com.nextrobotics.swinefarm.tests.support

import com.nextrobotics.swinefarm.api.client.ApiCall
import com.nextrobotics.swinefarm.api.client.CameraApiClient
import com.nextrobotics.swinefarm.api.spec.FaceRoiSpec
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.pages.face.Zone
import org.junit.jupiter.api.Assertions.assertEquals
import kotlin.math.abs

/** Vùng đặt mặt của camera qua API, theo đường dẫn trường, đơn vị và mẫu request lưu do dev xác nhận. */
internal object FaceZones {
    private const val FIELDS_KEY = "SF_TCFACE_ROI_FIELDS"
    private const val SCALE_KEY = "SF_TCFPZ_SCALE"
    private const val SAVE_KEY = "SF_TCFPZ_API_SAVE"
    private val SAFE_PATH = Regex("""/api/[a-zA-Z0-9_./-]*\{cameraId}[a-zA-Z0-9_./-]*""")
    private val SAFE_ID = Regex("""[a-zA-Z0-9_-]+""")
    private val COORDINATES = listOf("x", "y", "w", "h")

    /** Vùng đã lưu, tính theo % của ảnh. */
    fun read(camera: String, token: String, step: Int): Zone {
        val names = fields(step)
        val unit = scale(step)
        val result = CameraApiClient(token).use { it.faceRoi(camera) }
        assertEquals(200, result.status, "Bước $step: GET face-roi trả 200")
        return Zone.from(FaceRoiSpec.percentages(result, names, unit)
            ?: blockedAt(step, "thiếu đường dẫn hoặc đơn vị vùng hợp lệ trong GET face-roi"))
    }

    /** Như [read], trả null khi response không có cả bốn trường của vùng: camera chưa lưu vùng nào. */
    fun readIfSaved(camera: String, token: String, step: Int): Zone? {
        val paths = fields(step).map { "." + it.removePrefix(".") }
        val result = CameraApiClient(token).use { it.faceRoi(camera) }
        assertEquals(200, result.status, "Bước $step: GET face-roi trả 200")
        if (paths.none(FaceRoiSpec.numbers(result)::containsKey)) return null
        return Zone.from(FaceRoiSpec.percentages(result, fields(step), scale(step)) ?: blockedAt(step, "GET face-roi trả vùng thiếu trường hoặc sai đơn vị"))
    }

    /** Request lưu [target] cho đúng [camera]; mẫu không khớp vùng đích thì Blocked, không gửi. */
    fun saveCall(camera: String, target: Zone, step: Int): ApiCall {
        val unit = scale(step)
        val format = ApiCall.parse(EnvConfig.optional(SAVE_KEY) ?: blockedAt(step, "thiếu request lưu đã xác nhận $SAVE_KEY"))
        if (format == null || format.method == "GET" || !format.path.contains("{cameraId}") ||
            !camera.matches(SAFE_ID) || !format.path.matches(SAFE_PATH) || ".." in format.path ||
            !COORDINATES.all { format.body?.contains("{$it}") == true }) blockedAt(step, "request lưu chưa đủ camera và bốn trường")
        val values = COORDINATES.zip(target.values.map { (it * unit / 100).toString() }).toMap()
        val call = format.with(values + ("cameraId" to camera))
        val sent = FaceRoiSpec.payload(call.body.orEmpty(), fields(step), unit)
            ?: blockedAt(step, "cần mẫu JSON lưu cùng đường dẫn và đơn vị với GET")
        if (sent.zip(target.values).any { (a, b) -> abs(a - b) > 0.000001 }) {
            blockedAt(step, "các trường của mẫu ghi không khớp vùng đích")
        }
        return call
    }

    private fun fields(step: Int): List<String> =
        EnvConfig.optional(FIELDS_KEY)?.split('|')?.map(String::trim) ?: blockedAt(step, "thiếu $FIELDS_KEY")

    private fun scale(step: Int): Double =
        EnvConfig.optional(SCALE_KEY)?.toDoubleOrNull() ?: blockedAt(step, "thiếu $SCALE_KEY")
}
