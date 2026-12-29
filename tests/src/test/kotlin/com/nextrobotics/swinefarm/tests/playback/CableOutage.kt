package com.nextrobotics.swinefarm.tests.playback

import com.nextrobotics.swinefarm.tests.support.ActionTime
import com.nextrobotics.swinefarm.tests.support.CAMERA_OFFLINE_LIMIT
import com.nextrobotics.swinefarm.tests.support.OPERATOR_CLOCK_LEAD
import com.nextrobotics.swinefarm.tests.support.blockedAt
import com.nextrobotics.swinefarm.tests.support.throwFailureFirst
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.assertNotNull
import java.time.Duration
import java.time.Instant

/**
 * Người thao tác rút rồi cắm lại dây mạng của camera, ở [STEP] của TCCPB_014.
 * API được đọc ngay từ lúc yêu cầu rút dây. Giờ người thao tác ghi chỉ làm mốc đo khi API còn ở trạng thái cũ tới giờ đó.
 */
internal class CableOutage(
    private val operator: OperatorWatch, private val watch: CameraStatusWatch, private val reconnect: Duration,
    private val unplugLimit: Duration = Duration.ofMinutes(15), private val replugLimit: Duration = Duration.ofMinutes(30),
    private val offlineLimit: Duration = CAMERA_OFFLINE_LIMIT, private val clockLead: Duration = OPERATOR_CLOCK_LEAD,
) {
    class Times(val unplugged: Instant, val plugTime: ActionTime, val back: Instant) {
        val plugged: Instant get() = plugTime.latest
    }

    fun measure(cameraId: String, observeWall: () -> Unit = {}): Times {
        var unplugged: Instant? = null
        var plugged: Instant? = null
        val unplugProblem = runCatching {
            val request = operator.ask("camera-unplugged", STEP, "Rút dây mạng của camera $cameraId, ghi giờ rút.")
            unplugged = operator.follow(request, unplugLimit, watch = watch::observe)
        }.exceptionOrNull()
        // Đã yêu cầu rút dây thì luôn yêu cầu cắm lại, kể cả khi chưa có xác nhận hoặc phần chờ bị lỗi.
        val replugProblem = runCatching {
            val request = operator.ask("camera-replugged", STEP,
                "Cắm lại dây mạng của camera $cameraId sau khi rút khoảng 10 phút, ghi giờ cắm. Không thao tác gì trên web.")
            // Chưa ai xác nhận và API chưa báo mất kết nối thì dây chưa được rút, không có gì để chờ.
            if (unplugged != null || watch.lostAt != null) {
                plugged = operator.follow(request, replugLimit, reconnect, { watch.backAt != null }) {
                    watch.observe()
                    if (watch.lostAt != null) observeWall()
                }
            }
        }.exceptionOrNull()
        throwFailureFirst(listOfNotNull(unplugProblem, replugProblem))
        return times(unplugged, plugged)
    }

    private fun times(unplugged: Instant?, plugged: Instant?): Times {
        if (unplugged == null) blockedAt(STEP, "chưa có xác nhận đã rút dây mạng; nếu đã rút thì cần cắm lại")
        if (plugged == null) blockedAt(STEP, "chưa có xác nhận đã cắm lại dây mạng, camera có thể còn mất kết nối")
        val lost = watch.lostAt
        if (lost == null && Duration.between(unplugged, plugged) < offlineLimit) {
            blockedAt(STEP, "dây chỉ rút dưới ${offlineLimit.toSeconds()} giây nên API chưa kịp báo mất kết nối")
        }
        assertNotNull(lost, "Bước $STEP: API không báo camera mất kết nối trong lúc rút dây")
        val start = ActionTime.of(unplugged, lost, clockLead)
            ?: blockedAt(STEP, "API đã báo camera mất kết nối trước giờ rút dây được ghi nên không biết khoảng mất ghi bắt đầu lúc nào")
        // Camera Online là kết quả đang đo nên không cho giờ cắm dây muộn hơn: ghi muộn vài giây là thời gian kết nối lại ra gần 0.
        // R22: lấy thêm mẫu API khi chưa có bằng chứng quá hạn. Giữ nguyên mốc tính reconnect.
        if (watch.backAt == null && watch.lostUntil?.let { it >= plugged + reconnect } != true) {
            for (attempt in 1..3) {
                watch.observe()
                if (watch.backAt != null || watch.lostUntil?.let { it >= plugged + reconnect } == true) break
            }
            assertTrue(watch.backAt != null || watch.lostUntil?.let { it >= plugged + reconnect } == true,
                "Bước $STEP: lỗi API, không xác định được trạng thái camera ở hạn kết nối lại")
        }
        val back = watch.backAt
        if (watch.firstBackAt?.let { it < plugged } == true || (back != null && watch.lostUntil?.let { it < plugged } == true)) {
            blockedAt(STEP, "giờ cắm dây được ghi muộn hơn lúc API đã trả Online nên không đo được thời gian kết nối lại")
        }
        // Giờ rút dây đã lộ đồng hồ nhanh thì giờ cắm dây cũng có thể muộn như vậy.
        val plug = ActionTime(if (unplugged > lost) plugged - clockLead else plugged, plugged)
        val inTime = plug.within(reconnect, watch.lostUntil, back)
            ?: blockedAt(STEP, "API trả Online gần lúc hết hạn ${reconnect.toSeconds()} giây, sai số của giờ ghi và nhịp đọc không đủ để kết luận")
        assertTrue(inTime, "Bước $STEP: camera chưa về Online trong ${reconnect.toSeconds()} giây từ lúc cắm dây")
        assertNotNull(back)
        return Times(start.latest, plug, back)
    }

    private companion object {
        const val STEP = 1
    }
}
