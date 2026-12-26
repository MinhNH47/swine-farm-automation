package com.nextrobotics.swinefarm.api.client

import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.base.BaseApiClient

/** Gửi DELETE vào một bản ghi test để kiểm API từ chối, và GET trên cùng đường dẫn để biết đường dẫn trỏ vào đâu. `{id}` là đoạn cuối. */
class RecordDeleteClient(token: String, targetOrigin: String) : BaseApiClient(token, targetOrigin) {

    fun send(pathTemplate: String, id: String): ApiResult = delete(recordPath(pathTemplate, id))

    /** GET chính đường dẫn của bản ghi. */
    fun record(pathTemplate: String, id: String): ApiResult = get(recordPath(pathTemplate, id))

    /** GET danh sách, là phần đường dẫn trước `/{id}`. */
    fun list(pathTemplate: String, query: Map<String, Any> = emptyMap()): ApiResult = get(PATH.parent(pathTemplate), query)

    private fun recordPath(pathTemplate: String, id: String): String {
        require(id.isNotBlank()) { NOT_CONFIRMED }
        return PATH.fill(pathTemplate, pathSegment(id))
    }

    companion object {
        private const val NOT_CONFIRMED = "Chưa có đường dẫn một bản ghi đã xác nhận"
        private val PATH = RecordPath("id", NOT_CONFIRMED)

        /** true khi [pathTemplate] đúng dạng `/api/.../{id}`, chỉ trỏ tới một bản ghi. */
        fun isRecordPath(pathTemplate: String): Boolean = PATH.matches(pathTemplate)
    }
}
