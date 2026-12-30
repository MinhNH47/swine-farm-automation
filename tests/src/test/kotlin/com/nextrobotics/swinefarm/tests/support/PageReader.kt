package com.nextrobotics.swinefarm.tests.support

import com.nextrobotics.swinefarm.api.spec.ResponseSpec
import com.nextrobotics.swinefarm.core.base.ApiResult

/**
 * Đọc đủ mọi trang của một API danh sách rồi mới trả kết quả. [fetch] nhận số dòng đã đọc.
 * [stop] kết thúc TC khi response thiếu tổng, tổng đổi giữa chừng hoặc các trang trùng ID.
 */
internal fun <T> readAllPages(
    parse: (ApiResult) -> List<T>, id: (T) -> String, stop: (String) -> Nothing, fetch: (Int) -> ApiResult,
): List<T> {
    val all = linkedMapOf<String, T>()
    var total: Int? = null
    while (true) {
        val response = fetch(all.size)
        val rows = parse(response)
        val count = ResponseSpec.total(response.json) ?: stop("thiếu total")
        if (total != null && count != total) stop("tổng thay đổi trong khi đọc")
        total = count
        rows.forEach { if (all.put(id(it), it) != null) stop("các trang chồng ID") }
        if (all.size == count) return all.values.toList()
        if (rows.isEmpty() || all.size > count) stop("tổng không khớp dữ liệu")
    }
}
