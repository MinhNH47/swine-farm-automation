package com.nextrobotics.swinefarm.api.spec

import com.google.gson.JsonObject
import com.nextrobotics.swinefarm.core.base.ApiResult

/**
 * Nhận ra một bản ghi trong response của API khác khi chưa có tài liệu tên trường.
 * Hai loại có thể trùng mã, hoặc bản ghi loại này nhắc mã của loại kia (event có mã camera),
 * nên so trường chứa mã và các giá trị riêng, đều ở cấp ngoài cùng của bản ghi.
 */
class RecordIdentity private constructor(
    private val idKeys: List<String>, private val id: String, private val marks: List<String>, private val ownId: String,
) {

    /** true khi danh sách trong [result] có bản ghi này. */
    fun isListedIn(result: ApiResult): Boolean = ResponseSpec.items(result.json).any(::matches)

    /** true khi [result] là chi tiết của bản ghi này. */
    fun isDetailIn(result: ApiResult): Boolean {
        val root = root(result) ?: return false
        return if (idKeys.any(root::has)) matches(root) else children(root).any(::matches)
    }

    private fun matches(row: JsonObject): Boolean {
        val ids = idKeys.filter(row::has)
        // Bản ghi loại khác có thể nhắc đủ mã và tên của bản ghi này, nhưng trường `id` là mã của chính nó.
        val sameRecord = row.primitive(ID)?.let { it == ownId } ?: true
        return ids.isNotEmpty() && sameRecord && row.keysOf(id).containsAll(ids) && marks.all { row.keysOf(it).isNotEmpty() }
    }

    companion object {
        private const val ID = "id"

        /**
         * [known] là response đã biết chắc đúng loại và đang có bản ghi [id]; [marks] là giá trị riêng của bản ghi ngoài mã.
         * null khi không có giá trị riêng nào, hoặc [known] không có đúng một bản ghi như vậy.
         */
        fun of(known: ApiResult, id: String, marks: List<String>): RecordIdentity? {
            val values = marks.filter { it.isNotBlank() && it != id }.distinct()
            if (values.isEmpty()) return null
            val rows = ResponseSpec.items(known.json) + root(known)?.let { listOf(it) + children(it) }.orEmpty()
            val record = rows.singleOrNull { row -> (values + id).all { row.keysOf(it).isNotEmpty() } } ?: return null
            return RecordIdentity(record.keysOf(id), id, values, record.primitive(ID) ?: id)
        }

        /**
         * Bản ghi mang mã [id] trong [rows] của mọi trang: trước hết là trường `id`, rồi tới trường [codeKey] là mã người dùng thấy.
         * API không có trường `id` thì nhận trường bất kỳ. Không có đúng một bản ghi thì trả null, vì mã có thể trùng giá trị của trường khác.
         */
        fun find(rows: List<JsonObject>, id: String, codeKey: String): JsonObject? {
            val own = rows.filter { it.primitive(ID) == id }
            val others = rows.filter { it.primitive(codeKey) == id || (!it.has(ID) && it.keysOf(id).isNotEmpty()) }
            return own.ifEmpty { others }.singleOrNull()
        }

        /** Các trường ở cấp ngoài cùng đang có giá trị [value]. */
        private fun JsonObject.keysOf(value: String): List<String> =
            keySet().filter { primitive(it) == value }

        private fun JsonObject.primitive(key: String): String? = get(key)?.takeIf { it.isJsonPrimitive }?.asString?.trim()

        private fun root(result: ApiResult): JsonObject? = result.json?.takeIf { it.isJsonObject }?.asJsonObject

        private fun children(root: JsonObject): List<JsonObject> = root.keySet().mapNotNull(root::objectAt)
    }
}
