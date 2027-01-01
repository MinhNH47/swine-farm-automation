package com.nextrobotics.swinefarm.api.client

import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.base.BaseApiClient

/** API sản phẩm và dọn dữ liệu fixture cho TCSEC_008 trên triển khai QA. */
class AuditWorkflowApiClient(token: String, origin: String) : BaseApiClient(token, origin) {
    fun execute(call: ApiCall): ApiResult = when (call.method) {
        "GET" -> get(call.path)
        "POST" -> post(call.path, call.body)
        "PUT" -> put(call.path, requireNotNull(call.body))
        "PATCH" -> patch(call.path, requireNotNull(call.body))
        "DELETE" -> delete(call.path)
        else -> error("Method không có trong hợp đồng thao tác nhật ký")
    }
}
