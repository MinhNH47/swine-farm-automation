package com.nextrobotics.swinefarm.tests.support

import java.time.Duration
import java.time.Instant

/** Đồng hồ của người thao tác được nhanh hơn máy chạy test tối đa chừng này. */
internal val OPERATOR_CLOCK_LEAD: Duration = Duration.ofSeconds(30)

/** Lúc một thao tác thật sự xảy ra: không sớm hơn [earliest], không muộn hơn [latest]. Hai mốc bằng nhau khi giờ được ghi dùng được ngay. */
internal class ActionTime(val earliest: Instant, val latest: Instant) {
    /**
     * Kết quả xuất hiện sau [notYet], lần đọc cuối còn chưa thấy, và không muộn hơn [seen]; [seen] null khi chờ hết hạn vẫn chưa thấy.
     * true là chắc chắn trong [limit], false là chắc chắn quá hạn, null là chưa kết luận được vì sai số của giờ ghi hoặc của nhịp đọc.
     */
    fun within(limit: Duration, notYet: Instant?, seen: Instant?): Boolean? = when {
        seen == null || (notYet != null && notYet >= latest + limit) -> false
        seen <= earliest + limit -> true
        else -> null
    }

    companion object {
        /**
         * [written] là giờ người thao tác ghi, [changed] là lúc test thấy dấu hiệu của thao tác đó, như web ngừng trả lời.
         * Thao tác luôn xảy ra trước dấu hiệu, nên [written] muộn hơn [changed] không quá [lead] được coi là đồng hồ nhanh: thao tác nằm
         * trong khoảng từ [written] trừ [lead] tới [changed]. Muộn hơn nữa thì trả null, nơi gọi kết thúc Blocked.
         *
         * Không dùng khi [changed] chính là kết quả đang đo, như camera Online sau khi cắm dây: ghi muộn vài giây cũng ra thời gian gần 0.
         */
        fun of(written: Instant, changed: Instant, lead: Duration = OPERATOR_CLOCK_LEAD): ActionTime? = when {
            written <= changed -> ActionTime(written, written)
            written - lead <= changed -> ActionTime(written - lead, changed)
            else -> null
        }
    }
}
