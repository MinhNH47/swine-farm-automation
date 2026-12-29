package com.nextrobotics.swinefarm.pages.user

import com.microsoft.playwright.Locator
import com.nextrobotics.swinefarm.pages.common.DomProbe

/** Điều khiển xóa hoặc khóa tài khoản đang hiện trong một vùng. Chỉ trả loại điều khiển, không trả chữ trên trang. */
internal object RemovalControls {

    fun within(scope: Locator): List<String> = (scope.evaluateAll("""rows => ($FIND)(rows).map(item => item.kind)""") as List<*>).map(Any?::toString)

    /** Không nhầm thiếu hoặc trùng dòng với dòng quản trị không có quyền Xóa. */
    fun protectedRow(rows: Locator, email: String, readRows: String): Boolean =
        rows.evaluateAll("""(rows, email) => {
            const values = ($readRows)(rows);
            const matching = rows.filter((_, i) => values[i].email === email);
            if (matching.length !== 1) return false;
            return ($FIND)(matching).filter(item => item.kind === 'xóa').every(item => item.disabled && item.dimmed);
        }""", email) == true

    /** Chữ của công tắc nằm ở khối bao ngoài. Tên class so từng đoạn để `lucide-clock` không bị nhận là icon khóa. */
    private const val FIND = """roots => {
        ${DomProbe.VISIBLE_FN}
        const kinds = [
            ['xóa', /[\s-](trash|user-(round-)?(x|minus))/, /(^|[^\p{L}])(delete|remove|xóa|xoá)([^\p{L}]|$)/iu],
            ['khóa', /[\s-](lock|ban)([\s-]|$)/, /(^|[^\p{L}])(lock|unlock|suspend|suspended|deactivate|khóa|khoá)([^\p{L}]|$)/iu],
        ];
        const controls = 'button, a, [role=button], [role=switch], [role=menuitem], input[type=checkbox], option';
        const labelledBy = e => (e.getAttribute('aria-labelledby') || '').split(/\s+/).map(id => document.getElementById(id)?.textContent);
        const names = e => [e.innerText || e.textContent, e.title, e.getAttribute('aria-label'), ...labelledBy(e),
            ...(e.matches('[role=switch], input[type=checkbox]') ? [e.closest('label')?.textContent, e.parentElement?.textContent] : [])]
            .filter(text => typeof text === 'string').map(text => text.normalize('NFC'));
        const classes = e => [e, ...e.querySelectorAll('svg, i')].map(icon => ' ' + (icon.getAttribute('class') || '')).join(' ');
        const found = (e, texts) => kinds.filter(([, icon, word]) => icon.test(classes(e)) || texts.some(text => word.test(text))).map(([kind]) => ({
            kind,
            disabled: e.matches(':disabled') || (e.getAttribute('aria-disabled') === 'true' && getComputedStyle(e).pointerEvents === 'none'),
            dimmed: [e, ...e.querySelectorAll('svg, i')].some(icon => parseFloat(getComputedStyle(icon).opacity) < 1)
        }));
        return roots.flatMap(root => [
            ...[...root.querySelectorAll(controls)].filter(e => vis(e.closest('select') || e)).flatMap(e => found(e, names(e))),
            ...[...root.querySelectorAll('svg, i')].filter(e => vis(e) && !e.closest(controls)).flatMap(e => found(e, [])),
        ]);
    }"""
}
