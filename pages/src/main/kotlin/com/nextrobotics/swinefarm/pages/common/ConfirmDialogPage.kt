package com.nextrobotics.swinefarm.pages.common

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.options.AriaRole
import com.microsoft.playwright.options.BoundingBox
import com.nextrobotics.swinefarm.core.base.BasePage
import com.nextrobotics.swinefarm.core.utils.CssColor
import java.util.regex.Pattern

class ConfirmDialogPage(private val title: String? = null) : BasePage() {
    data class OutlineStyle(val background: CssColor.Rgba, val text: CssColor.Rgba, val border: CssColor.Rgba)

    fun isOpen(): Boolean = panel().isVisible

    fun waitForOpen(): Boolean = appears(panel())

    fun content(): List<String> = panel().visibleLines()

    fun actionBox(action: String): BoundingBox? = boxOf(actionButton(action))

    fun cancelBox(): BoundingBox? = boxOf(cancelButton())

    fun actionBackground(action: String): CssColor.Rgba = colorOf(actionButton(action), "background-color")

    fun actionColor(action: String): CssColor.Rgba = colorOf(actionButton(action), "color")

    fun cancelStyle(): OutlineStyle = cancelButton().let {
        OutlineStyle(colorOf(it, "background-color"), colorOf(it, "color"), colorOf(it, "border-top-color"))
    }

    fun cancelHasBorder(): Boolean = cancelButton().evaluate(
        """e => { const s=getComputedStyle(e); return parseFloat(s.borderTopWidth)>0
            && s.borderTopStyle!=="none" && s.borderTopColor!=="rgba(0, 0, 0, 0)"; }""",
    ) == true

    fun isCentered(): Boolean = panel().evaluate(
        """el => {
            const b=el.getBoundingClientRect();
            return Math.abs(b.left+b.width/2-innerWidth/2)<=2 && Math.abs(b.top+b.height/2-innerHeight/2)<=2;
        }""",
    ) == true

    fun layoutFitsHorizontally(): Boolean = panel().evaluate(HORIZONTAL_LAYOUT) == true

    fun controlsCanBePressed(action: String): Boolean =
        actionButton(action).isEnabled && cancelButton().isEnabled && controlsAreReachable(action)

    fun coversPage(): Boolean {
        val layer = backdrop()
        if (!layer.isVisible || !colorOf(layer, "background-color").let { it.a > 0 && it.isDark }) return false
        return layer.evaluate(
            """e => {
                const b=e.getBoundingClientRect();
                return getComputedStyle(e).position==="fixed" && b.left<=1 && b.top<=1
                  && b.right>=innerWidth-1 && b.bottom>=innerHeight-1
                  && [[1,1],[innerWidth-2,1],[1,innerHeight-2],[innerWidth-2,innerHeight-2]]
                      .every(([x,y])=>document.elementFromPoint(x,y)===e);
            }""",
        ) == true
    }

    fun clickBackdrop() {
        val layer = boxOf(backdrop()) ?: error("Không tìm thấy lớp phủ của hộp xác nhận")
        page.mouse().click(layer.x + 2, layer.y + 2)
    }

    fun cancel(touch: Boolean = false) {
        if (touch) cancelButton().tap() else cancelButton().click()
    }

    fun inputValue(): String = input().inputValue()

    fun fillConfirmation(value: String) {
        input().fill(value)
    }

    fun appendConfirmation(value: String) {
        input().press("End")
        input().pressSequentially(value)
    }

    fun confirmAction(action: String) = actionButton(action).click()
    fun actionEnabled(action: String): Boolean = actionButton(action).isEnabled

    fun actionOpacity(action: String): Double =
        (actionButton(action).evaluate("e => Number(getComputedStyle(e).opacity)") as Number).toDouble()

    fun actionLooksDisabled(action: String): Boolean = actionOpacity(action) < 1

    fun tryCloseButton(): Boolean {
        val close = panel().getByRole(AriaRole.BUTTON, Locator.GetByRoleOptions().setName(CLOSE_NAME))
        if (!close.isVisible) return false
        close.click()
        return true
    }

    fun observeConfirmation(action: () -> Unit): Boolean {
        page.evaluate(
            """() => {
                const state = { seen: false, observer: null };
                const check = () => {
                    state.seen ||= [...document.querySelectorAll("[role=alertdialog], [role=dialog], div.fixed.inset-0")]
                        .some(e => e.getClientRects().length > 0 && getComputedStyle(e).visibility === "visible");
                };
                state.observer = new MutationObserver(check);
                state.observer.observe(document.body, {childList:true,subtree:true,attributes:true});
                check();
                window.__sfConfirmationObserver = state;
            }""",
        )
        var shown: Boolean
        try {
            action()
        } finally {
            shown = page.evaluate(
                """() => {
                    const state=window.__sfConfirmationObserver;
                    state.observer.disconnect();
                    delete window.__sfConfirmationObserver;
                    return state.seen;
                }""",
            ) == true
        }
        return shown
    }

    private fun controlsAreReachable(action: String): Boolean =
        listOf(cancelButton(), actionButton(action)).all { button ->
            button.scrollIntoViewIfNeeded()
            button.evaluate(
                """e => {
                    const b=e.getBoundingClientRect(), x=b.left+b.width/2, y=b.top+b.height/2, hit=document.elementFromPoint(x,y);
                    return b.width>0 && b.height>0 && x>=0 && x<innerWidth && y>=0 && y<innerHeight && (e===hit || e.contains(hit));
                }""",
            ) == true
        }

    private fun panel(): Locator {
        val name = Page.GetByRoleOptions().apply { title?.let { setName(it).setExact(true) } }
        return page.getByRole(AriaRole.ALERTDIALOG, name).or(page.getByRole(AriaRole.DIALOG, name))
            .filter(Locator.FilterOptions().setVisible(true)).first()
    }

    private fun backdrop(): Locator = page.locator("div.fixed.inset-0")
        .filter(Locator.FilterOptions().setVisible(true)).last()

    private fun input(): Locator = panel().getByRole(AriaRole.TEXTBOX)

    private fun cancelButton(): Locator = panel().getByRole(AriaRole.BUTTON, Locator.GetByRoleOptions().setName(CANCEL_NAME))

    private fun actionButton(action: String): Locator =
        panel().getByRole(AriaRole.BUTTON, Locator.GetByRoleOptions().setName(action).setExact(true))

    companion object {
        const val DELETE = "Xóa"
        private val CANCEL_NAME = Pattern.compile("^(Hủy|Huỷ|Cancel)$", Pattern.CASE_INSENSITIVE)
        private val CLOSE_NAME = Pattern.compile("^(Đóng|Close|X)$", Pattern.CASE_INSENSITIVE)
        private const val HORIZONTAL_LAYOUT = """panel => {
            const box=panel.getBoundingClientRect();
            if (box.left < -1 || box.right > innerWidth+1 || panel.scrollWidth > panel.clientWidth+1) return false;
            const elements=[...panel.querySelectorAll("h1,h2,h3,p,button")].map(e=>e.getBoundingClientRect())
                .filter(r=>r.width>0 && r.height>0);
            return elements.every((a,i)=>a.left>=box.left-1 && a.right<=box.right+1 && elements.slice(i+1).every(b=>
                Math.min(a.right,b.right)-Math.max(a.left,b.left)<=1 || Math.min(a.bottom,b.bottom)-Math.max(a.top,b.top)<=1));
        }"""
    }
}
