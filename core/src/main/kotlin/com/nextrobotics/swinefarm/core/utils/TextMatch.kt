package com.nextrobotics.swinefarm.core.utils

import java.util.regex.Pattern

/** Dựng regex cho locator Playwright. Playwright chuyển regex sang JavaScript nên không dùng `Pattern.quote` (`\Q…\E`). */
object TextMatch {

    private val SPECIAL = Regex("""[\\^$.|?*+()\[\]{}/-]""")

    /** Escape ký tự đặc biệt theo cú pháp chung của Java và JavaScript. */
    fun escape(text: String): String = SPECIAL.replace(text) { "\\" + it.value }

    /** Regex khớp đúng [text], có thể kèm số ở cuối ("AI Events 1039"). */
    fun exactWithOptionalCount(text: String): Pattern = Pattern.compile("^${escape(text)}(\\s+\\d[\\d,]*\\+?)?$")

    /** Regex khớp chuỗi kết thúc bằng từ [word] ("🇬🇧 EN", "EN"), không phân biệt hoa thường. */
    fun endsWithWord(word: String): Pattern = Pattern.compile("(^|\\s)${escape(word)}$", Pattern.CASE_INSENSITIVE)
}
