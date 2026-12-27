package com.nextrobotics.swinefarm.tests.support

import com.nextrobotics.swinefarm.api.client.RecordDeleteClient
import com.nextrobotics.swinefarm.api.spec.RecordIdentity
import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.config.EnvConfig
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue

/**
 * Bản ghi thử cho lệnh xóa. [pathKey] là khóa cấu hình chứa đường dẫn `/api/.../{id}`.
 * [known] là response của API đã biết chắc đúng loại và đang có bản ghi [id], [marks] là giá trị riêng của bản ghi ngoài mã
 * (email, biển số, tên và IP camera), [listQuery] là tham số để danh sách trả đủ bản ghi.
 */
internal class DeleteTarget(
    val pathKey: String, val id: String, val known: ApiResult, val marks: List<String>, val listQuery: Map<String, Any> = emptyMap(),
)

/** Một lệnh DELETE vào [target] bằng [token]; [who] là tên nhóm quyền hoặc loại bản ghi, dùng trong thông báo. */
internal class DeleteRequest(val who: String, val token: String, val target: DeleteTarget)

/**
 * Các lệnh DELETE mà API phải từ chối. Lệnh không hoàn tác được nên chỉ tạo được qua [prepare],
 * nơi mọi điều kiện, kể cả máy đích, được kiểm xong bằng cấu hình và GET trước khi có lệnh đầu tiên.
 * Nơi gọi vẫn tự chọn bản ghi thử không ca nào dùng ([SharedCameras.deleteTarget] với camera).
 */
internal class RefusedDeletes private constructor(
    private val step: Int, private val origin: String, private val requests: List<DeleteRequest>, private val paths: Map<DeleteTarget, String>,
    private val expected: List<Int>,
) {
    /** Gửi lần lượt, dừng ở mã đầu tiên không phải mã từ chối để không đụng thêm bản ghi, rồi so với mã dev cung cấp. */
    fun sendAll() {
        val answers = requests.map { request ->
            val status = RecordDeleteClient(request.token, origin).use { it.send(paths.getValue(request.target), request.target.id) }.status
            assertTrue(status in REFUSED, "Bước $step: API phải từ chối lệnh xóa (${request.who}), đang trả $status")
            status
        }
        assertEquals(expected, answers, "Bước $step: mã từ chối theo thứ tự ${requests.joinToString { it.who }}")
    }

    companion object {
        private const val QA_ORIGIN = "SF_CAM_QA_ORIGIN"
        private const val WEB_URL = "SF_URL"
        private val REFUSED = setOf(403, 404, 405)

        fun isRefusal(status: Int): Boolean = status in REFUSED

        /** [count] mã từ chối trong [key], cách nhau bằng `|`; thiếu, sai số lượng hoặc có mã khác 403, 404, 405 thì Blocked. */
        fun expectedCodes(step: Int, key: String, count: Int): List<Int> {
            val codes = EnvConfig.optional(key)?.split('|')?.map { it.trim().toIntOrNull() }.orEmpty()
            if (codes.size != count || codes.any { it !in REFUSED }) {
                blockedAt(step, "$key cần đúng $count mã trong ${REFUSED.joinToString()}, cách nhau bằng dấu |")
            }
            return codes.filterNotNull()
        }

        /**
         * Blocked tại [step] khi [origin] không phải máy QA đã xác nhận, [disposableKey] chưa là true, đường dẫn thiếu, sai dạng hoặc dùng chung
         * cho hai loại, hay không chứng minh được đường dẫn đúng loại bản ghi.
         * [expected] là mã phải nhận của từng lệnh trong [requests]; [readToken] chỉ dùng cho GET.
         */
        fun prepare(
            step: Int, origin: String, disposableKey: String, readToken: String, requests: List<DeleteRequest>, expected: List<Int>,
        ): RefusedDeletes {
            require(requests.isNotEmpty() && requests.size == expected.size && expected.all(REFUSED::contains)) { "Mỗi lệnh cần một mã từ chối" }
            if (listOf(QA_ORIGIN, WEB_URL).any { EnvConfig.optional(it)?.trimEnd('/') != origin.trimEnd('/') }) {
                blockedAt(step, "máy nhận lệnh xóa phải trùng cả $QA_ORIGIN và $WEB_URL")
            }
            if (!EnvConfig.boolean(disposableKey, false)) blockedAt(step, "cần $disposableKey=true: bản ghi chỉ dùng để thử lệnh xóa")
            val targets = requests.map { it.target }.distinct()
            blockOn(step, targets.filter { EnvConfig.optional(it.pathKey) == null }, "cần dev cung cấp")
            val paths = targets.associateWith { EnvConfig.required(it.pathKey) }
            blockOn(step, targets.filterNot { RecordDeleteClient.isRecordPath(paths.getValue(it)) }, "cần có dạng /api/.../{id}")
            val shared = targets.groupBy { paths.getValue(it) }.values.filter { same -> same.distinctBy { it.pathKey }.size > 1 }
            blockOn(step, shared.flatten(), "hai loại bản ghi không thể có cùng đường dẫn")
            val records = targets.associateWith { RecordIdentity.of(it.known, it.id, it.marks) }
            blockOn(step, targets.filter { records[it] == null }, "API của đúng loại không có đúng một bản ghi thử với mã và giá trị riêng đã cho")
            val unproven = RecordDeleteClient(readToken, origin).use { api ->
                targets.filterNot { target -> records[target]?.let { leadsTo(api, paths.getValue(target), target, it) } == true }
            }
            blockOn(step, unproven, "chưa chứng minh được là đường dẫn của đúng loại bản ghi: GET danh sách hoặc GET bản ghi phải trả 200 và có bản ghi thử")
            return RefusedDeletes(step, origin, requests, paths, expected)
        }

        /** 404 cũng là mã từ chối, nên đường dẫn gõ sai hoặc đảo loại sẽ làm test đạt sai nếu không kiểm ở đây. */
        private fun leadsTo(api: RecordDeleteClient, path: String, target: DeleteTarget, record: RecordIdentity): Boolean {
            val list = api.list(path, target.listQuery)
            if (list.status == 200 && record.isListedIn(list)) return true
            val detail = api.record(path, target.id)
            return detail.status == 200 && record.isDetailIn(detail)
        }

        private fun blockOn(step: Int, wrong: List<DeleteTarget>, reason: String) {
            if (wrong.isNotEmpty()) blockedAt(step, "${wrong.joinToString { it.pathKey }}: $reason")
        }
    }
}
