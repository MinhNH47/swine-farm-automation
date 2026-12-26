package com.nextrobotics.swinefarm.api.client

/** Đường dẫn tới một bản ghi do dev xác nhận, dạng `/api/.../{name}`. [error] là thông báo khi sai dạng. */
internal class RecordPath(name: String, private val error: String) {
    private val slot = "{$name}"
    private val pattern = Regex("""/api/(?:[A-Za-z0-9_-]+/)+""" + Regex.escape(slot))

    fun matches(template: String): Boolean = pattern.matches(template)

    /** [segment] là mã bản ghi đã mã hóa cho URL. */
    fun fill(template: String, segment: String): String = checked(template).removeSuffix(slot) + segment

    /** Đường dẫn danh sách, là phần trước mã bản ghi. */
    fun parent(template: String): String = checked(template).removeSuffix("/$slot")

    private fun checked(template: String): String = template.also { require(matches(it)) { error } }
}
