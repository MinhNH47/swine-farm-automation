package com.nextrobotics.swinefarm.core.utils

import com.microsoft.playwright.Locator
import kotlin.math.abs

/**
 * Đọc màu đã tính (`getComputedStyle`) và đổi về RGB.
 *
 * Web dùng Tailwind nên Chrome có thể trả `oklch(...)`; màu được vẽ lên canvas 1×1
 * rồi đọc lại pixel để có RGB thống nhất.
 */
object CssColor {

    data class Rgba(val r: Int, val g: Int, val b: Int, val a: Int, val raw: String) {
        val hex: String get() = "#%02X%02X%02X".format(r, g, b)
        val isTransparent: Boolean get() = a == 0

        /** So với mã hex của TC (`#155DFC`), sai số [tolerance] mỗi kênh. */
        fun matches(expectedHex: String, tolerance: Int = 2): Boolean {
            val e = parseHex(expectedHex)
            return abs(r - e[0]) <= tolerance && abs(g - e[1]) <= tolerance && abs(b - e[2]) <= tolerance
        }

        override fun toString(): String = "$hex (a=$a, css=$raw)"
    }

    private const val TO_RGBA_FN = """
        function toRgba(v) {
          const c = document.createElement('canvas'); c.width = 1; c.height = 1;
          const x = c.getContext('2d', { willReadFrequently: true });
          x.clearRect(0, 0, 1, 1); x.fillStyle = 'rgba(0,0,0,0)'; x.fillStyle = v; x.fillRect(0, 0, 1, 1);
          const d = x.getImageData(0, 0, 1, 1).data;
          return { r: d[0], g: d[1], b: d[2], a: d[3], raw: String(v) };
        }
    """

    /** Locator.evaluate truyền (phần tử, tham số): tham số là tên thuộc tính CSS. */
    private const val OF_JS = """
        (e, prop) => { $TO_RGBA_FN return toRgba(getComputedStyle(e).getPropertyValue(prop)); }
    """

    private const val EFFECTIVE_BG_JS = """
        (e) => { $TO_RGBA_FN
          for (let n = e; n; n = n.parentElement) {
            const c = toRgba(getComputedStyle(n).backgroundColor);
            if (c.a > 0) return c;
          }
          return toRgba('#ffffff');
        }
    """

    /** Màu của thuộc tính CSS [prop] (dạng gạch nối: `background-color`, `color`, `border-color`). */
    fun of(locator: Locator, prop: String): Rgba = toRgba(locator.evaluate(OF_JS, prop))

    /** Màu nền nhìn thấy: nền gần nhất không trong suốt khi đi từ phần tử lên các phần tử cha. */
    fun effectiveBackground(locator: Locator): Rgba = toRgba(locator.evaluate(EFFECTIVE_BG_JS))

    fun parseHex(hex: String): IntArray {
        val h = hex.trim().removePrefix("#")
        val full = if (h.length == 3) h.map { "$it$it" }.joinToString("") else h
        require(full.length == 6) { "Mã màu không hợp lệ: $hex" }
        return intArrayOf(full.substring(0, 2).toInt(16), full.substring(2, 4).toInt(16), full.substring(4, 6).toInt(16))
    }

    private fun toRgba(result: Any?): Rgba {
        val m = result as Map<*, *>
        fun n(k: String) = (m[k] as Number).toInt()
        return Rgba(n("r"), n("g"), n("b"), n("a"), m["raw"]?.toString().orEmpty())
    }
}
