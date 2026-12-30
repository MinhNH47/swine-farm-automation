package com.nextrobotics.swinefarm.tests.support

import com.nextrobotics.swinefarm.api.client.ApiCall
import com.nextrobotics.swinefarm.api.client.CameraApiClient
import com.nextrobotics.swinefarm.api.spec.FaceRoiSpec
import com.nextrobotics.swinefarm.core.base.ApiResult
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
        return Zone.from(FaceRoiSpec.percentages(response(camera, token, step), names, unit)
            ?: blockedAt(step, "thiếu đường dẫn hoặc đơn vị vùng hợp lệ trong GET face-roi"))
    }

    /**
     * Như [read], trả null khi response không có cả bốn trường của vùng: camera chưa lưu vùng nào.
     * Khai sai tên trường cũng ra null, nên ca ghi vùng phải gọi [requireReadable] trước.
     */
    fun readIfSaved(camera: String, token: String, step: Int): Zone? = savedIn(response(camera, token, step), step)

    /** Đọc được vùng của [drawn], camera chắc chắn đã có vùng, thì tên trường đúng. Không đọc được thì Blocked, để không vẽ đè lên vùng có thật. */
    fun requireReadable(drawn: String, token: String, step: Int) = requireReadable(response(drawn, token, step), step)

    internal fun requireReadable(drawn: ApiResult, step: Int) {
        if (savedIn(drawn, step) == null) blockedAt(step, "$FIELDS_KEY không đọc được vùng của camera đã có vùng, chưa phân biệt được \"chưa có vùng\" với \"khai sai tên trường\"")
    }

    /**
     * Vùng đang lưu của [camera]; camera chưa lưu vùng thì Blocked, không tạo thay.
     * Khai sai tên trường cũng ra trống, nên thử đọc vùng của [others] để nêu đúng lý do.
     */
    fun requireSaved(camera: String, others: List<String>, token: String, step: Int): Zone =
        requireSaved(response(camera, token, step), step) {
            CameraApiClient(token).use { client -> others.map(client::faceRoi) }.filter { it.status == 200 }
        }

    internal fun requireSaved(result: ApiResult, step: Int, others: () -> List<ApiResult>): Zone = savedIn(result, step) ?: blockedAt(
        step, if (others().any { savedIn(it, step) != null }) "camera chưa lưu vùng đặt mặt"
        else "không đọc được vùng nào bằng $FIELDS_KEY, chưa phân biệt được \"chưa lưu vùng\" với \"khai sai tên trường\"",
    )

    private fun response(camera: String, token: String, step: Int): ApiResult =
        CameraApiClient(token).use { it.faceRoi(camera) }.also { assertEquals(200, it.status, "Bước $step: GET face-roi trả 200") }

    internal fun savedIn(result: ApiResult, step: Int): Zone? {
        val paths = fields(step).map { "." + it.removePrefix(".") }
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
