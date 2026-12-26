package com.nextrobotics.swinefarm.tests.edge

import com.nextrobotics.swinefarm.api.spec.EventResponseSpec
import com.nextrobotics.swinefarm.core.base.ApiResult
import java.time.Duration
import java.time.Instant

/** Event trong `GET /api/events`, phần dùng để nhận ra cảnh báo của máy Edge. */
internal data class EdgeAlert(val id: String, val names: Set<String>, val severity: String?, val status: String?, val time: Instant?) {
    /**
     * Giờ của event khớp thao tác bắt đầu lúc [start], cùng theo đồng hồ máy Edge: sớm nhất trước đó 1 phút (giờ có thể chỉ ghi tới phút),
     * muộn nhất là hết [limit].
     */
    fun matchesTime(start: Instant, limit: Duration): Boolean = time != null && time >= start - Duration.ofMinutes(1) && time <= start + limit

    companion object {
        const val HIGH = "High"
        const val NEW = "New"

        fun listOf(result: ApiResult): List<EdgeAlert> = EventResponseSpec.items(result).mapNotNull { event ->
            EdgeAlert(
                EventResponseSpec.id(event) ?: return@mapNotNull null,
                setOfNotNull(EventResponseSpec.type(event), EventResponseSpec.title(event)),
                EventResponseSpec.severity(event), EventResponseSpec.status(event), EventResponseSpec.time(event),
            )
        }
    }
}

/**
 * Cảnh báo tên thuộc [names] sinh ra sau khi ghi lại [known] mã event có sẵn. Event do máy Edge tự sinh nên không gắn được mã của lượt chạy.
 * [recent] là danh sách event mới nhất, tối đa [size] event.
 */
internal class AlertsSince(recent: List<EdgeAlert>, known: Set<String>, names: Set<String>, size: Int) {
    val alerts: List<EdgeAlert> = recent.filter { it.id !in known && it.names.any(names::contains) }

    /** Sai khi danh sách không lùi tới event có trước lúc chạy, nên có thể đã thiếu cảnh báo. */
    val complete: Boolean = recent.size < size || recent.any { it.id in known }

    /** Đã có cảnh báo High; null khi chưa thấy mà danh sách lại không đủ để kết luận. */
    val hasHigh: Boolean? = alerts.any { it.severity == EdgeAlert.HIGH }.takeIf { it || complete }
}
