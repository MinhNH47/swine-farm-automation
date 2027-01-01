package com.nextrobotics.swinefarm.api.client

import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.base.BaseApiClient

/** Các request quyền ghi trên bản ghi nhật ký fixture của triển khai QA. */
class AuditRecordApiClient(token: String, origin: String) : BaseApiClient(token, origin) {
    fun edit(call: ApiCall): ApiResult = when (call.method) {
        "PATCH" -> patch(call.path, requireNotNull(call.body))
        "PUT" -> put(call.path, requireNotNull(call.body))
        else -> error("Sai method sửa bản ghi nhật ký")
    }

    fun remove(path: String): ApiResult = delete(path)
}
