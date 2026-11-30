package com.nextrobotics.swinefarm.core.utils

import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/** Mã chạy `yyyyMMddHHmmss`, sinh 1 lần cho mỗi lần chạy, gắn vào dữ liệu test để phân biệt. */
object RunId {
    val value: String = LocalDateTime.now(TimeText.VN_ZONE).format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))

    override fun toString(): String = value
}
