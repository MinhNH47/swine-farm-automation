package com.nextrobotics.swinefarm.pages.events

import com.nextrobotics.swinefarm.pages.common.AccessLogPage

/** Bảng nhật ký của ứng dụng sinh ra event: FaceID, PPE và phiên đếm heo. Đọc dòng theo tên cột. */
class EventSourceLogPage : AccessLogPage(null) {
    override val evidenceColumn = "EVIDENCE"

    companion object {
        const val ACCESS_LOG = "Access Log"
        const val COUNTING_HISTORY = "Counting History"
    }
}
