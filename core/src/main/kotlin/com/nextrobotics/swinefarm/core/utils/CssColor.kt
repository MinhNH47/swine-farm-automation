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

        /** So với mã hex của TC (`#155DFC`), sai số [tolerance] mỗi kênh. */
        fun matches(expectedHex: String, tolerance: Int = 2): Boolean {
            val e = parseHex(expectedHex)
            return abs(r - e[0]) <= tolerance && abs(g - e[1]) <= tolerance && abs(b - e[2]) <= tolerance
        }

        // Nhóm màu cho TC chỉ nêu tên màu ("đỏ", "xám", "tối"), không nêu mã.

        /** Độ sáng tương đối 0–255 (hệ số Rec. 709). */
        val luminance: Double get() = 0.2126 * r + 0.7152 * g + 0.0722 * b

        val isDark: Boolean get() = luminance < 128

        /** Xám, gồm xám slate của Tailwind (#62748E, #90A1B9): bão hòa HSL ≤ 25%, độ sáng 30–90% (PB-010). */
        val isGray: Boolean get() = saturation <= 0.25 && lightness in 0.30..0.90

        /** Đỏ: sắc độ trong ±25° quanh 0°, bão hòa từ 40%, không trong suốt. */
        val isRed: Boolean get() = a > 0 && saturation >= 0.4 && (hue <= 25 || hue >= 335)

        /** Xanh dương: sắc độ 190°–255°, bão hòa từ 40%, không trong suốt. */
        val isBlue: Boolean get() = a > 0 && saturation >= 0.4 && hue in 190.0..255.0

        /** Xanh lá của chữ và chấm trạng thái; xanh phải trội hơn đỏ và lam. */
        val isGreen: Boolean get() = a > 0 && g >= 80 && maxOf(r, b) <= g * 0.75

        val isOrange: Boolean get() = a > 0 && saturation >= 0.4 && hue in 20.0..<45.0

        val isYellow: Boolean get() = a > 0 && saturation >= 0.4 && hue in 45.0..70.0

        private val max: Double get() = maxOf(r, g, b) / 255.0
        private val min: Double get() = minOf(r, g, b) / 255.0
        private val lightness: Double get() = (max + min) / 2
        private val saturation: Double get() = if (max == min) 0.0 else (max - min) / (1 - abs(2 * lightness - 1))

        /** Sắc độ HSL 0–360°. */
        private val hue: Double
            get() {
                val d = max - min
                if (d == 0.0) return 0.0
                val (rf, gf, bf) = Triple(r / 255.0, g / 255.0, b / 255.0)
                val h = when (max) {
                    rf -> ((gf - bf) / d).mod(6.0)
                    gf -> (bf - rf) / d + 2
                    else -> (rf - gf) / d + 4
                }
                return 60 * h
            }

        override fun toString(): String = "$hex (a=$a, css=$raw)"
    }

    /** Alpha tối thiểu (0–255) để nền được xem là đậm, không còn đang chuyển màu. */
    private const val SOLID_ALPHA = 200
    private const val PAIR_WATCH_MS = 120_000

    const val TO_RGBA_FN = """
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


    /** Màu [prop] của mọi phần tử đang khớp [locators], đọc bằng một lệnh; rỗng khi không có phần tử, không chờ phần tử hiện. */
    fun all(locators: Locator, prop: String): List<Rgba> = (locators.evaluateAll(
        "(es, prop) => { $TO_RGBA_FN return es.map(e => toRgba(getComputedStyle(e).getPropertyValue(prop))); }", prop,
    ) as List<*>).map(::toRgba)

    /** Chữ và màu chữ của mọi phần tử đang khớp [locators], đọc như [all]. */
    fun texts(locators: Locator): List<Pair<String, Rgba>> = (locators.evaluateAll(
        "es => { $TO_RGBA_FN return es.map(e => [(e.innerText || '').trim(), toRgba(getComputedStyle(e).color)]); }",
    ) as List<*>).map { pair -> (pair as List<*>).let { (text, color) -> text.toString() to toRgba(color) } }

    /** Đổi các giá trị màu đã đọc trước đó sang RGB trong một lệnh; [locator] là phần tử bất kỳ của trang. */
    fun resolve(locator: Locator, values: List<String>): List<Rgba> =
        (locator.evaluate("(e, values) => { $TO_RGBA_FN return values.map(toRgba); }", values) as List<*>).map(::toRgba)


    /** Màu nền nhìn thấy: nền gần nhất không trong suốt khi đi từ phần tử lên các phần tử cha. */
    fun effectiveBackground(locator: Locator): Rgba = toRgba(locator.evaluate(EFFECTIVE_BG_JS))

    /**
     * Kết quả theo dõi nền của hai nút chọn một.
     * [complete] = false khi có lúc không thấy nút, hết giờ theo dõi hoặc trang đã tải lại: khi đó không được kết luận gì.
     */
    data class PairWatch(
        val complete: Boolean,
        val firstSelected: Boolean,
        val secondSelected: Boolean,
        val bothSelected: Boolean,
    )

    /** Ghi các cặp màu theo frame tới khi gọi [recordedBluePair]. Nút bị dựng lại thì theo nút mới cùng chữ. */
    fun watchBackgroundPair(first: Locator, second: Locator) {
        first.evaluate(
            """(a,b) => {
                $TO_RGBA_FN
                const nodes = [a, b], names = nodes.map(e => e.innerText.trim());
                const seen = new Map(), until = performance.now() + $PAIR_WATCH_MS;
                let active = true, complete = true;
                function current(i) {
                    if (!nodes[i].isConnected) {
                        const again = [...document.querySelectorAll(nodes[i].tagName)]
                            .find(e => e.innerText.trim() === names[i] && e.getClientRects().length > 0);
                        if (!again) return null;
                        nodes[i] = again;
                    }
                    return nodes[i];
                }
                function record() {
                    const pair = [current(0), current(1)];
                    if (pair.includes(null) || performance.now() >= until) { complete = false; return; }
                    const colors = pair.map(e => getComputedStyle(e).backgroundColor);
                    const key = colors.join('|');
                    if (!seen.has(key)) seen.set(key, colors.map(toRgba));
                }
                function sample() {
                    if (!active) return;
                    record();
                    if (complete) requestAnimationFrame(sample);
                }
                window.__swineFarmStopPairWatch = () => {
                    if (active && complete) record();
                    active = false;
                    return { complete, colors: [...seen.values()] };
                };
                sample();
            }""",
            second.elementHandle(),
        )
    }

    /** Dừng theo dõi. Nút chỉ tính là đang chọn khi nền xanh đậm, màu còn trong suốt lúc đang chuyển thì bỏ qua. */
    fun recordedBluePair(first: Locator): PairWatch {
        val result = first.evaluate("() => window.__swineFarmStopPairWatch?.() ?? null") as Map<*, *>?
            ?: return PairWatch(complete = false, firstSelected = false, secondSelected = false, bothSelected = false)
        val pairs = (result["colors"] as List<*>).map { pair ->
            (pair as List<*>).map { value -> toRgba(value).let { it.isBlue && it.a >= SOLID_ALPHA } }
        }
        return PairWatch(
            complete = result["complete"] == true,
            firstSelected = listOf(true, false) in pairs,
            secondSelected = listOf(false, true) in pairs,
            bothSelected = listOf(true, true) in pairs,
        )
    }

    fun parseHex(hex: String): IntArray {
        val h = hex.trim().removePrefix("#")
        val full = if (h.length == 3) h.map { "$it$it" }.joinToString("") else h
        require(full.length == 6) { "Mã màu không hợp lệ: $hex" }
        return intArrayOf(full.substring(0, 2).toInt(16), full.substring(2, 4).toInt(16), full.substring(4, 6).toInt(16))
    }

    fun toRgba(result: Any?): Rgba {
        val m = result as Map<*, *>
        fun n(k: String) = (m[k] as Number).toInt()
        return Rgba(n("r"), n("g"), n("b"), n("a"), m["raw"]?.toString().orEmpty())
    }
}
