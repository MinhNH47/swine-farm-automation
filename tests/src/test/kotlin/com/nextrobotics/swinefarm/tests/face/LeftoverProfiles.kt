package com.nextrobotics.swinefarm.tests.face

import com.google.gson.JsonObject
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.pages.face.FaceProfilesPage
import com.nextrobotics.swinefarm.pages.face.FaceProfilesPage.Column
import com.nextrobotics.swinefarm.pages.face.FaceProfilesPage.Profile

/** Gõ [text] vào ô tìm rồi trả các dòng khi bảng còn đúng các tên [names], không xét thứ tự; null khi hết giờ mà bảng còn dòng khác hoặc trống. */
internal fun FaceProfilesPage.searchExactly(text: String, names: List<String>, timeoutMs: Number = EnvConfig.defaultTimeoutMs): List<Profile>? {
    searchFor(text)
    var shown = emptyList<Profile>()
    val exact = waitUntil(timeoutMs) {
        shown = rows().sortedBy { it.text(Column.FULL_NAME) }
        shown.map { it.text(Column.FULL_NAME) } == names.sorted()
    }
    return shown.takeIf { exact }
}

/**
 * Khóa các hồ sơ do một ca tạo, để ca qua cổng sau không nhận người test theo hồ sơ thừa. Tên cần khóa lấy từ API và phải mang mã chạy [code].
 * Tên không mang mã chạy thì chỉ báo để khóa tay. Không lấy từ bảng: lượt tìm lỗi hoặc chậm thì bảng còn dòng của người thật, khóa nhầm là người đó bị chặn ở cổng.
 *
 * [read] đọc hồ sơ trên API. [lock] tìm rồi khóa đúng một tên, phải báo lỗi khi bảng không còn đúng một dòng tên đó.
 */
internal class LeftoverProfiles(private val code: String, private val read: () -> List<JsonObject>, private val lock: (String) -> Unit) {

    /** Khóa hồ sơ của [created] rồi đọc lại API. Một tên lỗi không chặn tên sau; còn tên chưa khóa thì báo lỗi nêu các tên cần khóa tay. */
    fun lockAll(created: Collection<String>) {
        val failures = mutableListOf<Throwable>()
        fun <T> attempt(action: () -> T): T? = runCatching(action).onFailure(failures::add).getOrNull()
        val (mine, nameless) = created.partition { code in it }
        val saved = attempt(read)?.let { rows -> mine.filter { name -> rows.any { it.holds(name) } } }
        saved?.forEach { name -> attempt { lock(name) } }
        val open = nameless + (attempt(read)?.let(::unlocked) ?: mine)
        if (failures.isEmpty() && open.isEmpty()) return
        val left = if (open.isEmpty()) "API báo đã khóa hết nhưng web có bước lỗi" else "cần khóa tay ${open.joinToString()}"
        throw AssertionError("Trả lại: khóa hồ sơ test của ca, $left", failures.firstOrNull()).apply { failures.drop(1).forEach(::addSuppressed) }
    }

    /** Hồ sơ mang mã chạy còn dùng được ở cổng, kể cả hồ sơ bị lưu sai tên nên không khóa theo tên được. */
    private fun unlocked(rows: List<JsonObject>): List<String> = rows.filterNot { it.holds(FaceProfilesPage.DISABLED, ignoreCase = true) }
        .mapNotNull { row -> row.texts().firstOrNull { code in it } }
}
