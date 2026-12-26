package com.nextrobotics.swinefarm.pages.common

import com.microsoft.playwright.Page
import com.nextrobotics.swinefarm.core.base.BasePage

/** Các điều khiển xóa đang hiện: icon thùng rác, nút, liên kết và lựa chọn xóa. Chỉ trả loại điều khiển, không trả chữ trên trang. */
class DeleteControlsPage(tab: Page? = null) : BasePage(tab) {

    fun onPage(): List<String> = read("body")

    fun inDialog(): List<String> = read("[role=dialog], [role=alertdialog]")

    /** Điều khiển xóa hiện ra ở bất kỳ lúc nào trong [windowMs]; rỗng khi hết khoảng này vẫn không có. */
    fun appearingOnPage(windowMs: Long): List<String> {
        var found = emptyList<String>()
        waitUntil(windowMs) { onPage().also { found = it }.isNotEmpty() }
        return found
    }

    private fun read(scope: String): List<String> =
        (page.locator(scope).evaluateAll(FIND) as List<*>).map(Any?::toString)

    companion object {
        const val TRASH_ICON = "icon thùng rác"
        const val BUTTON = "nút xóa"
        const val OPTION = "lựa chọn xóa"

        private const val FIND = """roots => {
            ${DomProbe.VISIBLE_FN}
            const word = /(^|[^\p{L}])(delete|xóa|xoá)([^\p{L}]|$)/iu;
            const named = e => [e.innerText || e.textContent, e.value, e.title, e.getAttribute('aria-label')]
                .some(text => typeof text === 'string' && word.test(text.normalize('NFC')));
            const find = (root, selector) => [...root.querySelectorAll(selector)];
            return roots.filter(vis).flatMap(root => [
                ...find(root, "svg[class*='trash'], i[class*='trash'], img[src*='trash']").filter(vis).map(() => '$TRASH_ICON'),
                ...find(root, 'button, a, [role=button], input[type=button], input[type=submit]')
                    .filter(e => vis(e) && named(e)).map(() => '$BUTTON'),
                ...find(root, 'option').filter(e => vis(e.closest('select')) && named(e)).map(() => '$OPTION'),
                ...find(root, '[role=menuitem], [role=option]').filter(e => vis(e) && named(e)).map(() => '$OPTION'),
            ]);
        }"""
    }
}
