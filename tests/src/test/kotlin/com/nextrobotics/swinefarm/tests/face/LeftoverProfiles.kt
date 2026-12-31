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
 * [read] đọc hồ sơ trên API. [poll] gọi điều kiện tới khi đúng hoặc hết giờ, để chờ hồ sơ được ghi chậm.
 * [lock] tìm rồi khóa đúng một tên, phải báo lỗi khi bảng không còn đúng một dòng tên đó.
 */
internal class LeftoverProfiles(
    private val code: String, private val read: () -> ProfileListing, private val poll: (() -> Boolean) -> Unit = { it() }, private val lock: (String) -> Unit,
) {
    /**
     * Khóa hồ sơ của [created] rồi đọc lại API. Một tên lỗi không chặn tên sau; còn tên chưa khóa thì báo lỗi nêu các tên cần khóa tay.
     * [renamed] là tên ca đã đổi sang tên khác, không còn trên API là đúng.
     * Tên khác không thấy trên API: API chứng minh được đã trả đủ thì trả về để ghi log, không thì báo lỗi vì hồ sơ có thể còn Active.
     */
    fun lockAll(created: Collection<String>, renamed: Collection<String> = emptySet()): List<String> {
        val failures = mutableListOf<Throwable>()
        fun <T> attempt(action: () -> T): T? = runCatching(action).onFailure(failures::add).getOrNull()
        val (mine, nameless) = created.partition { code in it }
        fun missing(listing: ProfileListing) = mine.filter { name -> name !in renamed && listing.rows.none { it.holds(name) } }
        var before: ProfileListing? = null
        attempt { poll { missing(read().also { before = it }).isEmpty() } }
        mine.filter { name -> before?.rows.orEmpty().any { it.holds(name) } }.forEach { name -> attempt { lock(name) } }
        val after = attempt(read)
        val open = nameless + (after?.let { unlocked(it.rows) } ?: mine)
        val absent = after?.let(::missing).orEmpty()
        val unproven = if (after?.complete == true) emptyList() else absent
        if (failures.isEmpty() && open.isEmpty() && unproven.isEmpty()) return absent
        val left = listOfNotNull(
            "cần khóa tay ${open.joinToString()}".takeIf { open.isNotEmpty() },
            "API không cho biết đã trả đủ hồ sơ, cần kiểm tay ${unproven.joinToString()}".takeIf { unproven.isNotEmpty() },
        ).joinToString("; ").ifEmpty { "API báo đã khóa hết nhưng web có bước lỗi" }
        throw AssertionError("Trả lại: khóa hồ sơ test của ca, $left", failures.firstOrNull()).apply { failures.drop(1).forEach(::addSuppressed) }
    }

    /** Hồ sơ mang mã chạy còn dùng được ở cổng, kể cả hồ sơ bị lưu sai tên nên không khóa theo tên được. */
    private fun unlocked(rows: List<JsonObject>): List<String> = rows.filterNot { it.holds(FaceProfilesPage.DISABLED, ignoreCase = true) }
        .mapNotNull { row -> row.texts().firstOrNull { code in it } }
}

/** Hồ sơ đọc từ API; [complete] khi API chứng minh được đã trả hết: đủ trường tổng, hoặc trang kế tiếp trống. */
internal class ProfileListing(val rows: List<JsonObject>, val complete: Boolean)

/**
 * Đọc mọi trang hồ sơ. [page] nhận vị trí bắt đầu, trả các dòng và trường tổng (null khi API không có).
 * Không có trường tổng thì đọc tới khi gặp trang trống: trang ngắn hơn giới hạn có thể là API trả thiếu.
 */
internal fun readProfiles(page: (Int) -> Pair<List<JsonObject>, Int?>): ProfileListing {
    val all = mutableListOf<JsonObject>()
    while (true) {
        val (rows, total) = if (all.isEmpty()) page(0) else runCatching { page(all.size) }.getOrElse { return ProfileListing(all, complete = false) }
        val added = rows.filterNot { it in all }
        all += added
        when {
            total != null && all.size >= total -> return ProfileListing(all, complete = all.size == total)
            rows.isEmpty() -> return ProfileListing(all, complete = total == null)
            added.isEmpty() -> return ProfileListing(all, complete = false)
        }
    }
}
