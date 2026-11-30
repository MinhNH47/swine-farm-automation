package com.nextrobotics.swinefarm.pages.common

import com.microsoft.playwright.Locator
import java.util.concurrent.atomic.AtomicInteger

/**
 * Tìm phần tử bằng 1 hàm JS (khi chữ, role không đủ để chỉ ra phần tử) rồi gắn thuộc tính
 * `data-sf-probe` để đọc tiếp bằng Locator (màu, kích thước). Chỉ dùng trong page object.
 */
internal object DomProbe {

    private val seq = AtomicInteger()

    /** Hàm JS dùng chung: phần tử có hiển thị hay không. */
    const val VISIBLE_FN = """
        const vis = el => { if (!el) return false; const r = el.getBoundingClientRect(); const s = getComputedStyle(el);
          return r.width > 0 && r.height > 0 && s.visibility !== 'hidden' && s.display !== 'none'; };
    """

    /**
     * Chạy [findJs] (biểu thức hàm JS nhận phần tử gốc, trả 1 phần tử hoặc null) trong [scope].
     * Trả Locator tới phần tử tìm được; null khi không có.
     */
    fun mark(scope: Locator, findJs: String): Locator? {
        val id = "p${seq.incrementAndGet()}"
        val ok = scope.evaluate(
            "(root, id) => { $VISIBLE_FN const f = $findJs; const e = f(root); if (!e) return false; e.setAttribute('data-sf-probe', id); return true; }",
            id,
        ) as Boolean
        return if (ok) scope.page().locator("[data-sf-probe='$id']").first() else null
    }

    /** Số đầu tiên hiện gần nhãn [label] (ô số liệu dạng nhãn + số); null khi không thấy. */
    fun numberNear(label: Locator): Int? {
        val text = label.evaluate(
            """e => {
                 const num = s => { const m = (s || '').replace(/[.,\s](?=\d{3}\b)/g, '').match(/(^|\n)\s*(\d+)\s*($|\n)/); return m ? m[2] : null; };
                 for (let c = e.parentElement, i = 0; c && i < 5; c = c.parentElement, i++) {
                   const n = num(c.innerText); if (n !== null) return n;
                 }
                 return null;
               }""",
        ) as String?
        return text?.toIntOrNull()
    }
}
