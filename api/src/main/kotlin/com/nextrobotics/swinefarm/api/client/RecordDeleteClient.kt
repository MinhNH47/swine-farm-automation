package com.nextrobotics.swinefarm.api.client

import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.base.BaseApiClient

/** Gửi DELETE vào một bản ghi test để kiểm API từ chối. Đường dẫn do dev xác nhận, `{id}` là đoạn cuối. */
class RecordDeleteClient(token: String, targetOrigin: String) : BaseApiClient(token, targetOrigin) {

    fun send(pathTemplate: String, id: String): ApiResult {
        require(isRecordPath(pathTemplate) && id.isNotBlank()) { "Chưa có đường dẫn một bản ghi đã xác nhận" }
        return delete(pathTemplate.replace("{id}", pathSegment(id)))
    }

    companion object {
        private val RECORD_PATH = Regex("""/api/(?:[A-Za-z0-9_-]+/)+\{id}""")

        /** true khi [pathTemplate] đúng dạng `/api/.../{id}`, chỉ trỏ tới một bản ghi. */
        fun isRecordPath(pathTemplate: String): Boolean = RECORD_PATH.matches(pathTemplate)
    }
}
