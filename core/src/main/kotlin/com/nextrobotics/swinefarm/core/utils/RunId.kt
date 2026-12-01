package com.nextrobotics.swinefarm.core.utils

import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** Mã chạy `yyyyMMddHHmmss` theo giờ Việt Nam, sinh 1 lần cho mỗi lần chạy, gắn vào dữ liệu test để phân biệt. */
object RunId {
    val value: String = LocalDateTime.now(ZoneId.of("Asia/Ho_Chi_Minh")).format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))

    override fun toString(): String = value
}
