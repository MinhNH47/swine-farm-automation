package com.nextrobotics.swinefarm.pages.common

import com.google.gson.JsonObject
import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.options.AriaRole
import com.nextrobotics.swinefarm.core.base.BasePage
import com.nextrobotics.swinefarm.core.utils.CssColor
import java.util.regex.Pattern

data class TextStyle(val family: String, val sizePx: Double, val weight: Double, val color: CssColor.Rgba)

/** Đọc tại phần tử chứa chữ, tránh lấy style của link bao ngoài hoặc badge. */
internal fun Locator.textStyle(): TextStyle {
    val leaf = checkNotNull(DomProbe.mark(this, """root => {
        const walker = document.createTreeWalker(root, NodeFilter.SHOW_TEXT);
        for (let node = walker.nextNode(); node; node = walker.nextNode()) {
            if (!node.textContent.trim() || !vis(node.parentElement) || node.parentElement.closest('svg')) continue;
            const range = document.createRange();
            range.selectNodeContents(node);
            if (range.getBoundingClientRect().width > 0) return node.parentElement;
        }
    }""")) { "Không tìm thấy chữ hiển thị trong $this" }
    val css = leaf.evaluate("""async e => {
        await document.fonts.ready;
        const s = getComputedStyle(e);
        return [s.fontFamily, parseFloat(s.fontSize), Number(s.fontWeight)];
    }""") as List<*>
    return TextStyle(css[0].toString(), (css[1] as Number).toDouble(), (css[2] as Number).toDouble(),
        CssColor.of(leaf, "color"))
}

class TypographyPage(tab: Page? = null) : BasePage(tab) {
    private fun title() = page.getByRole(AriaRole.HEADING, Page.GetByRoleOptions().setLevel(1))

    fun titleText(): String? = title().takeIf { it.isVisible }?.innerText()?.trim()

    fun titleStyle() = title().textStyle()

    fun subtitleStyle() = page.getByText(DashboardPage.SUBTITLE, Page.GetByTextOptions().setExact(true)).textStyle()

    private fun cameraLabel() = page.getByText(ACTIVE_CAMERAS, Page.GetByTextOptions().setExact(true))

    fun cameraLabelStyle() = cameraLabel().textStyle()

    private fun cameraCount() = cameraLabel().locator("xpath=../div//h2").first()

    fun cameraCountStyle() = cameraCount().textStyle()

    fun hasCameraCount() = cameraCount().isVisible && cameraCount().innerText().any(Char::isDigit)

    private fun eventId() = page.locator("th, [role=columnheader]")
        .filter(Locator.FilterOptions().setHasText(EVENT_ID_PATTERN).setVisible(true))

    fun eventIdStyle() = eventId().textStyle()

    fun eventIdText() = eventId().innerText().trim()

    /** Chrome DevTools trả font thực vẽ glyph, kể cả khi CSS khai báo cùng một danh sách font. */
    fun titleFonts(): Set<String> {
        val marker = checkNotNull(DomProbe.mark(title(), "e => e")).getAttribute("data-sf-probe")
        val session = page.context().newCDPSession(page)
        try {
            session.send("DOM.enable")
            session.send("CSS.enable")
            val root = session.send("DOM.getDocument").getAsJsonObject("root")
            val node = session.send("DOM.querySelector", JsonObject().apply {
                add("nodeId", root["nodeId"])
                addProperty("selector", "[data-sf-probe='$marker']")
            })
            return session.send("CSS.getPlatformFontsForNode", node).getAsJsonArray("fonts")
                .map { it.asJsonObject }.filter { it["glyphCount"].asInt > 0 }
                .map { it["familyName"].asString }.toSet()
        } finally {
            session.detach()
        }
    }

    companion object {
        private const val ACTIVE_CAMERAS = "Active Cameras"
        const val EVENT_ID = "Event ID"
        private val EVENT_ID_PATTERN = Pattern.compile("""^\s*$EVENT_ID\s*$""", Pattern.CASE_INSENSITIVE)
    }
}
