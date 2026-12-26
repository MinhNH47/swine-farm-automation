package com.nextrobotics.swinefarm.tests.support

/** Khóa cấu hình riêng của một bài offline; [restore] trả lại giá trị có trước khi bài chạy. */
internal class OfflineConfig {
    private val previous = mutableMapOf<String, String?>()

    fun set(vararg values: Pair<String, String?>) = values.forEach { (key, value) ->
        if (key !in previous) previous[key] = System.getProperty(key)
        write(key, value)
    }

    fun restore() {
        previous.forEach(::write)
        previous.clear()
    }

    private fun write(key: String, value: String?) {
        if (value == null) System.clearProperty(key) else System.setProperty(key, value)
    }
}
