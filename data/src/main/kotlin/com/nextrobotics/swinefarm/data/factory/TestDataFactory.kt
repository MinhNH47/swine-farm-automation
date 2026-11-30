package com.nextrobotics.swinefarm.data.factory

import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.data.model.EventPayload
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

object TestDataFactory {

    private val VN_OFFSET: ZoneOffset = ZoneOffset.ofHours(7)

    /** Luôn in đủ giây (OffsetDateTime.toString bỏ giây khi bằng 0). */
    private val ISO_SECONDS = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ssXXX")

    const val DEFAULT_EVENT_TYPE = "PPE"
    const val DEFAULT_SEVERITY = "Warning"
    const val DEFAULT_ZONE = "Văn phòng"

    /**
     * Event test. Mặc định: loại `PPE`, mức `Warning`, khu vực `Văn phòng`, camera `SF_CAMERA_ID`.
     *
     * @param detectedObject nên chứa mã chạy (`RunId`) để tìm lại event
     * @param severity `Critical`, `High`, `Warning`, `Info`
     * @param ts thời điểm event; mặc định là bây giờ (giờ Việt Nam)
     */
    fun eventPayload(
        detectedObject: String,
        severity: String = DEFAULT_SEVERITY,
        ts: String = nowVnIso(),
        eventType: String = DEFAULT_EVENT_TYPE,
        zone: String = DEFAULT_ZONE,
        cameraId: String = EnvConfig.optional("SF_CAMERA_ID").orEmpty(),
    ): EventPayload = EventPayload(eventType, severity, cameraId, zone, detectedObject, ts)

    /** Bây giờ theo múi +07:00, cắt tới giây. */
    fun nowVnIso(): String = vnIso(OffsetDateTime.now(VN_OFFSET))

    /** [time] đổi sang múi +07:00, cắt tới giây (dùng tạo event ở quá khứ: `now().minusDays(7)`). */
    fun vnIso(time: OffsetDateTime): String =
        ISO_SECONDS.format(time.withOffsetSameInstant(VN_OFFSET).truncatedTo(ChronoUnit.SECONDS))
}
