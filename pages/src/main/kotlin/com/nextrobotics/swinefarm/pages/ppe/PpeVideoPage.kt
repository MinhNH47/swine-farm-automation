package com.nextrobotics.swinefarm.pages.ppe

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.options.AriaRole
import com.nextrobotics.swinefarm.core.utils.CssColor
import com.nextrobotics.swinefarm.pages.common.CellStyle
import com.nextrobotics.swinefarm.pages.common.Paint
import com.nextrobotics.swinefarm.pages.common.visibleLines
import com.nextrobotics.swinefarm.pages.face.LivePanelPage
import com.nextrobotics.swinefarm.pages.face.Point

/** Khung camera trực tiếp và khối "Recent PPE results". Locator theo mô tả của TC, chưa đối chiếu với DOM thật. */
class PpeVideoPage(tab: Page? = null) : LivePanelPage(tab, RECENT) {

    /** Một lượt gần đây; [detail] là dòng nội dung: món thiếu hoặc tên bộ đồng phục. */
    class Recent(
        val clock: String, val status: String, val detail: String, val photo: Boolean,
        val badge: Paint, val clockStyle: CellStyle?, val detailColor: CssColor.Rgba?,
    )

    // ── Khung camera ──────────────────────────────────────────────────────────

    fun isLive(): Boolean = liveTag().isVisible

    fun shieldColor(): CssColor.Rgba? =
        card().locator("svg[class*='lucide-shield']").first().takeIf { it.isVisible }?.let { colorOf(it, "color") }

    fun cardShows(text: String): Boolean = card().getByText(exactly(text)).filter(visible()).first().isVisible

    /** Màu nét của vùng theo dõi; null khi không có vùng hoặc nét liền. */
    fun dashedRegion(): CssColor.Rgba? {
        val shape = region().takeIf { it.isVisible } ?: return null
        return colorOf(shape, "stroke").takeIf { shape.evaluate("e => getComputedStyle(e).strokeDasharray !== 'none'") == true }
    }

    /** Mã camera nằm ở góc dưới bên trái khung hình. */
    fun codeAtBottomLeft(code: String): Boolean {
        val frame = shownBox(screen()) ?: return false
        return screen().getByText(word(code)).filter(visible()).all().mapNotNull(::shownBox).any {
            it.x + it.width / 2 < frame.x + frame.width / 2 && it.y > frame.y + frame.height / 2
        }
    }

    // ── Recent PPE results ────────────────────────────────────────────────────

    fun recentShown(): Boolean = recentTitle().isVisible

    fun refreshHasIcon(): Boolean = refreshButton().locator("svg").first().isVisible

    fun refreshOnRight(): Boolean {
        val title = shownBox(recentTitle()) ?: return false
        return (shownBox(refreshButton())?.x ?: 0.0) >= title.x + title.width
    }

    /** Khối nằm trọn trong màn hình sau khi cuộn tới. */
    fun recentFits(): Boolean = recentPanel().evaluate(
        """e => { e.scrollIntoView({ block: 'center' }); const b = e.getBoundingClientRect();
            return b.left >= 0 && b.right <= innerWidth && b.top >= 0 && b.bottom <= innerHeight; }""",
    ) == true

    /** Các lượt theo thứ tự trên trang; nhãn trạng thái là một trong [statuses]. */
    fun recent(statuses: List<String>): List<Recent> = recentPanel().getByText(CLOCK).filter(visible()).all().map { time ->
        val row = time.locator(ROW)
        val badge = row.getByText(exactly(*statuses.toTypedArray())).first()
        val clock = time.innerText().trim()
        val status = badge.takeIf { it.isVisible }?.innerText()?.trim().orEmpty()
        val detail = row.visibleLines().firstOrNull { it != clock && it != status }.orEmpty()
        Recent(
            clock, status, detail, row.locator("img").first().isVisible, paintOf(if (status.isEmpty()) row else badge), cellStyle(time),
            detail.takeIf(String::isNotEmpty)?.let { colorOf(row.getByText(exactly(it)).first(), "color") },
        )
    }

    override fun refreshButton(): Locator =
        recentTitle().locator("xpath=ancestor::*[.//button][1]").getByRole(AriaRole.BUTTON).filter(visible()).first()

    /** Tính trên cả thẻ vì khung hình có thể tự bo góc và nằm ngay ngoài video. */
    override fun area(): Locator = card()

    /** Tọa độ các đỉnh của vùng theo tỉ lệ khung hình, từ 0 đến 1; null khi vùng không phải đa giác. */
    fun regionPoints(): List<Point>? {
        val shape = region().takeIf { it.isVisible } ?: return null
        return (shape.evaluate(POLYGON_POINTS) as? List<*>)?.map { point ->
            val (x, y) = (point as List<*>).map { (it as Number).toDouble() }
            Point(x, y)
        }
    }

    /** Thẻ chứa cả đầu khung (icon, tên, LIVE) và video. */
    private fun card(): Locator = liveTag().locator("xpath=ancestor::*[.//video][1]")

    companion object {
        const val RECENT = "Recent PPE results"
        const val MONITORING_ZONE = "PPE monitoring zone"
        const val RECENT_LIMIT = 5

        private const val POLYGON_POINTS = """e => {
            if (!e.points) return null;
            const box = e.ownerSVGElement.getBoundingClientRect(), matrix = e.getScreenCTM();
            return [...e.points].map(p => p.matrixTransform(matrix)).map(p => [(p.x - box.x) / box.width, (p.y - box.y) / box.height]);
        }"""

        /** Khối ngoài cùng của dòng: chỉ chứa một giờ và không chứa tiêu đề khối. */
        private const val ROW = "xpath=ancestor::*[count(.//text()[string-length(normalize-space(.))=8 and " +
            "translate(normalize-space(.),'0123456789','0000000000')='00:00:00'])=1 and not(.//text()[normalize-space(.)='$RECENT'])][last()]"
    }
}
