package com.nextrobotics.swinefarm.pages.camera

import com.microsoft.playwright.Page
import com.nextrobotics.swinefarm.core.base.BasePage
import com.nextrobotics.swinefarm.pages.common.DomProbe

/**
 * Điều khiển bật, tắt hoặc lưu bản ghi đang hiện trên cả trang, gồm hộp đang mở: công tắc, ô nhập, nút, liên kết.
 * Chỉ trả loại điều khiển, không trả chữ trên trang.
 */
class RecordingControlsPage(tab: Page? = null) : BasePage(tab) {

    fun onPage(): List<String> = (page.evaluate(FIND) as List<*>).map(Any?::toString)

    /** Điều khiển ghi hình hiện ra ở bất kỳ lúc nào trong [windowMs]; rỗng khi hết khoảng này vẫn không có. */
    fun appearingOnPage(windowMs: Long): List<String> {
        var found = emptyList<String>()
        waitUntil(windowMs) { onPage().also { found = it }.isNotEmpty() }
        return found
    }

    companion object {
        const val SWITCH = "công tắc ghi hình"
        const val FIELD = "ô chọn ghi hình"
        const val BUTTON = "nút ghi hình"

        // Ô nửa giờ của Dòng thời gian có nhãn "hh:mm–hh:mm · Recorded" nên không tính là nút ghi hình.
        private const val FIND = """() => {
            ${DomProbe.VISIBLE_FN}
            const noun = '(?:record|recording|recordings|rec|ghi hình|bản ghi|lưu video)';
            const word = new RegExp('(^|[^\\p{L}])' + noun + '([^\\p{L}]|$)', 'iu');
            const only = new RegExp('^[^\\p{L}]*(?:record|recording|rec|ghi hình)[^\\p{L}]*$', 'iu');
            const act = /(^|[^\p{L}])(start|stop|pause|resume|enable|disable|toggle|turn|save|on|off|settings?|bật|tắt|bắt đầu|dừng|ngừng|lưu|cài đặt)([^\p{L}]|$)/iu;
            const clean = text => (text || '').normalize('NFC').replace(/\s+/g, ' ').trim();
            const linked = e => (e.getAttribute('aria-labelledby') || '').split(/\s+/).filter(Boolean)
                .map(id => document.getElementById(id)?.textContent || '').join(' ');
            const names = e => [e.innerText, e.value, e.title, e.getAttribute('aria-label'), linked(e)].map(clean).filter(Boolean);
            // Chữ trong select là các lựa chọn (tên khu vực, tên camera), không phải tên của ô.
            const plain = e => {
                const walker = document.createTreeWalker(e, NodeFilter.SHOW_TEXT), parts = [];
                for (let n = walker.nextNode(); n; n = walker.nextNode()) if (!n.parentElement.closest('select, script, style')) parts.push(n.textContent);
                return clean(parts.join(' '));
            };
            const label = e => {
                const own = clean([...[...(e.labels || [])].map(plain), e.title, e.getAttribute('aria-label'), linked(e), e.placeholder].join(' '));
                if (own) return own;
                for (let p = e.parentElement, i = 0; p && i < 4; p = p.parentElement, i++) {
                    const text = plain(p);
                    if (text) return text.length <= 200 ? text : '';
                }
                return '';
            };
            const shown = e => vis(e) || [...(e.labels || [])].some(vis);
            const all = selector => [...document.querySelectorAll(selector)];
            const toggles = all('[role=switch], [role=checkbox], [role=radio], input[type=checkbox], input[type=radio]');
            const fields = all('select, textarea, [role=combobox], input:not([type=checkbox], [type=radio], [type=button], [type=submit], [type=hidden], [type=range])');
            const buttons = all('button, a, [role=button], [role=menuitem], input[type=button], input[type=submit]')
                .filter(e => !toggles.includes(e) && !fields.includes(e));
            const records = e => {
                const parts = names(e), joined = parts.join(' ');
                return !parts.some(part => /^\d{2}:\d{2}[–-]\d{2}:\d{2}/.test(part)) &&
                    (parts.some(part => only.test(part)) || (word.test(joined) && act.test(joined)));
            };
            return [
                ...toggles.filter(e => shown(e) && word.test(label(e))).map(() => '$SWITCH'),
                ...fields.filter(e => shown(e) && word.test(label(e))).map(() => '$FIELD'),
                ...buttons.filter(e => vis(e) && records(e)).map(() => '$BUTTON'),
            ];
        }"""
    }
}
