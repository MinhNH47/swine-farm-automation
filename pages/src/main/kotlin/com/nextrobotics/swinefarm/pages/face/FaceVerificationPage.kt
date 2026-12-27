package com.nextrobotics.swinefarm.pages.face

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.options.BoundingBox
import com.microsoft.playwright.options.SelectOption
import com.nextrobotics.swinefarm.core.utils.CssColor
import com.nextrobotics.swinefarm.pages.common.ControlState
import com.nextrobotics.swinefarm.pages.common.Frame
import com.nextrobotics.swinefarm.pages.common.Paint
import com.nextrobotics.swinefarm.pages.common.SentRequest
import com.nextrobotics.swinefarm.pages.common.visibleLines
import java.util.regex.Pattern

/** Tab Face Verification: chọn camera, pipeline, khung trực tiếp và nhận dạng gần đây. */
class FaceVerificationPage(tab: Page? = null) : FaceScreenPage(tab) {

    enum class Panel(val en: String) {
        SETUP("VERIFICATION SETUP"),
        RESULTS("VERIFICATION RESULTS"),
        RECENT("Recent recognitions on this camera"),
    }

    enum class Select(internal val label: Pattern) { ZONE(label("Zone")), CAMERA(label("Camera")) }

    enum class Button(internal val text: Pattern, internal val icon: String) {
        START(exactly("Start Pipeline"), "svg[class*='lucide-play']"),
        STOP(exactly("Stop Pipeline"), "svg[class*='lucide-square']"),
        PLACEMENT_ZONE(exactly("Face placement zone"), "svg"),
    }

    /** Một lượt trong danh sách gần đây; [name] là dòng chữ không phải giờ hay nhãn. */
    data class Recent(
        val name: String, val time: String, val badge: String, val hasImage: Boolean,
        val badgePaint: Paint, val timeColor: CssColor.Rgba, val timeMonospace: Boolean,
    ) {
        /** Đủ để ghép cùng một lượt giữa các màn hình. */
        val key: List<String> get() = listOf(name, time, badge)
    }

    data class Live(val background: CssColor.Rgba, val label: Paint?, val labelAtTopLeft: Boolean, val codeAtBottomLeft: Boolean)

    /** Trạng thái 2 nút pipeline ghi theo từng khung hình của trình duyệt. */
    data class Moment(val startEnabled: Boolean, val stopEnabled: Boolean, val loading: Boolean)

    data class PipelineWatch(val moments: List<Moment>, val lines: Set<String>)

    // ── Khối thiết lập ────────────────────────────────────────────────────────

    fun waitForSetup(timeoutMs: Number): Boolean = appears(title(Panel.SETUP), timeoutMs)

    fun titleText(panel: Panel): String? = title(panel).takeIf { it.isVisible }?.innerText()?.trim()

    fun panelBox(panel: Panel): BoundingBox? = shownBox(panel(panel))

    fun setupLines(): List<String> = setup().visibleLines()

    fun clippedSetupTexts(): List<String> = clippedTexts(setup())

    /** Nhãn của các ô nhập trong khối thiết lập. */
    fun setupFieldLabels(): List<String> = setup().locator("label:visible").allInnerTexts().map(String::trim)

    fun selectBox(select: Select): BoundingBox? = shownBox(control(select))

    fun selected(select: Select): String = shownValue(control(select))

    /** Các lựa chọn, bỏ dòng gợi ý có giá trị rỗng. */
    fun options(select: Select): List<String> = (control(select).locator("option").evaluateAll(
        "options => options.filter(o => o.value !== '').map(o => o.textContent.trim())",
    ) as List<*>).map(Any?::toString)

    fun choose(select: Select, label: String) {
        control(select).selectOption(SelectOption().setLabel(label))
    }

    fun clearCamera() {
        control(Select.CAMERA).selectOption("")
    }

    fun canChange(select: Select): Boolean = control(select).isEnabled

    // ── Pipeline ──────────────────────────────────────────────────────────────

    fun button(button: Button): ControlState? = stateOf(buttonLocator(button))

    fun hasIcon(button: Button): Boolean = buttonLocator(button).first().locator(button.icon).first().isVisible

    fun press(button: Button) = press(buttonLocator(button))

    /** Khung xanh báo pipeline đang chạy; null khi không có. */
    fun runningFrame(): Frame? = running().takeIf { it.isVisible }?.let(::frame)

    /** Khung xanh có đang hiện không. Hỏi bằng một lệnh nên dùng được lúc chờ khung mất, khi [runningFrame] có thể đọc dở. */
    fun showsRunning(): Boolean = running().isVisible

    fun runningTextColor(text: String): CssColor.Rgba? =
        running().getByText(text).first().takeIf { it.isVisible }?.let { colorOf(it, "color") }

    /** Khung xanh nằm dưới nút Face placement zone. */
    fun runningFrameBox(): BoundingBox? = shownBox(running())

    fun buttonBox(button: Button): BoundingBox? = shownBox(buttonLocator(button).first())

    /** Ghi trạng thái 2 nút và chữ trong khối thiết lập ở mỗi khung hình, để thấy cả trạng thái chỉ thoáng qua. */
    fun startWatching() {
        setup().evaluate(WATCH_PIPELINE, listOf("Start Pipeline", "Stop Pipeline"))
    }

    fun stopWatching(): PipelineWatch {
        val raw = page.evaluate("() => { const w = window.__sfFacePipeline; w.active = false; return [w.moments, [...w.lines]]; }") as List<*>
        val moments = (raw[0] as List<*>).map { item -> (item as List<*>).let { Moment(it[0] == true, it[1] == true, it[2] == true) } }
        return PipelineWatch(moments, (raw[1] as List<*>).map(Any?::toString).toSet())
    }

    // ── Khung trực tiếp ───────────────────────────────────────────────────────

    fun live(code: String): Live? {
        val frame = shownBox(screen()) ?: return null
        val label = area().getByText(exactly(LIVE_LABEL)).first()
        val labelBox = shownBox(label)
        val codeBox = shownBox(screen().getByText(word(code)).last())
        return Live(
            effectiveBackground(screen()), if (label.isVisible) paintOf(label) else null,
            labelBox != null && labelBox.x < frame.x + frame.width / 3 && labelBox.y < frame.y + frame.height / 3,
            codeBox != null && codeBox.x < frame.x + frame.width / 3 && codeBox.y > frame.y + frame.height * 2 / 3,
        )
    }

    /**
     * Số khung vẽ đè lên video bằng phần tử HTML hoặc SVG có nét, không tính hình bầu dục, nhãn chữ, nút và khung bao cả ô video.
     * Khung vẽ bằng canvas, ghép từ thanh mảnh hoặc có sẵn trong luồng hình thì không đếm được.
     */
    fun faceBoxes(): Int = (area().evaluate(COUNT_DRAWN_BOXES, listOf(LIVE_LABEL)) as Number).toInt()

    // ── Nhận dạng gần đây ─────────────────────────────────────────────────────

    fun waitForRecent(timeoutMs: Number): Boolean = appears(title(Panel.RECENT), timeoutMs)

    fun recentRows(): List<Recent> = recent().getByText(CLOCK).filter(visible()).all().mapNotNull { clock ->
        val row = clock.locator("xpath=ancestor::*[${RESULTS.joinToString(" or ") { ".//*[normalize-space(text())='$it']" }}][1]")
        val badge = row.getByText(exactly(*RESULTS.toTypedArray())).first()
        if (!badge.isVisible) return@mapNotNull null
        val time = clock.innerText().trim()
        val result = badge.innerText().trim()
        Recent(
            row.visibleLines().firstOrNull { it != time && it != result }.orEmpty(), time, result, row.locator("img").first().isVisible,
            paintOf(badge), colorOf(clock, "color"), clock.evaluate("e => /mono/i.test(getComputedStyle(e).fontFamily)") == true,
        )
    }

    fun recentIconColor(): CssColor.Rgba? = title(Panel.RECENT).locator("xpath=..").locator("svg.lucide-activity").first()
        .takeIf { it.isVisible }?.let { colorOf(it, "color") }

    fun refreshIconColor(): CssColor.Rgba? =
        refreshButton().locator("svg").first().takeIf { it.isVisible }?.let { colorOf(it, "color") }

    /** Nút làm mới nằm bên phải tiêu đề khối. */
    fun refreshBox(): BoundingBox? = shownBox(refreshButton())

    fun titleBox(panel: Panel): BoundingBox? = shownBox(title(panel))

    /** null khi web không gửi request nhật ký sau lần bấm. */
    fun refresh(logPath: String): SentRequest? = sentRequest(logPath) { refreshButton().click() }

    // ── Locator ───────────────────────────────────────────────────────────────

    private fun title(panel: Panel): Locator = content().getByText(exactly(panel.en)).filter(visible()).first()

    private fun panel(panel: Panel): Locator = panel(exactly(panel.en))

    private fun setup(): Locator = panel(Panel.SETUP)

    override fun area(): Locator = panel(Panel.RESULTS)

    private fun recent(): Locator = panel(Panel.RECENT)

    private fun control(select: Select): Locator = fieldControl(setup(), select.label)

    private fun buttonLocator(button: Button): Locator = setup().button(button.text)

    private fun running(): Locator = setup().locator("div[class*='bg-green-50']:visible").first()

    private fun refreshButton(): Locator = title(Panel.RECENT).locator("xpath=ancestor::*[.//button][1]")
        .locator("button:has(svg[class*='lucide-refresh'], svg[class*='lucide-rotate'])").first()

    companion object {
        const val NO_CAMERA = "Select a camera…"
        const val LIVE_LABEL = "Live + AI overlay"
        const val APPROVED = "Approved"
        const val DENIED = "Denied"
        const val UNKNOWN = "Unknown"
        const val AI_ERROR = "AI Error"
        val RESULTS = listOf(APPROVED, DENIED, UNKNOWN, AI_ERROR)
        val CHIPS = listOf(
            "Pick a camera, start the pipeline", "Place the face in the guide",
            "The pipeline recognises by itself", "See the result under Recent recognitions",
        )
        private val CLOCK = Pattern.compile("^\\s*\\d{2}:\\d{2}:\\d{2}\\s*$")
        private const val COUNT_DRAWN_BOXES = """(area, labels) => {
            const video = area.querySelector('video');
            if (!video) return 0;
            const frame = video.getBoundingClientRect();
            const drawn = color => color !== 'none' && color !== 'transparent' && !/^rgba\(.*, 0\)$/.test(color);
            // Viền vẽ bằng box-shadow: không lệch, không nhòe, chỉ có độ nở.
            const ringed = shadow => shadow.split(/,(?![^(]*\))/).some(part => {
                const ring = part.match(/^(.*\)) 0px 0px 0px ([\d.]+)px/) || part.match(/^\s*(\S+) 0px 0px 0px ([\d.]+)px/);
                return !!ring && drawn(ring[1].trim()) && parseFloat(ring[2]) > 0;
            });
            return [...area.querySelectorAll('*')].filter(e => {
                if (e === video || e.contains(video) || e.closest('button, svg.lucide')) return false;
                const box = e.getBoundingClientRect(), css = getComputedStyle(e);
                if (box.width < 8 || box.height < 8 || css.visibility === 'hidden' || css.display === 'none') return false;
                const inside = box.left < frame.right && box.right > frame.left && box.top < frame.bottom && box.bottom > frame.top;
                if (!inside || box.width >= frame.width * 0.95 && box.height >= frame.height * 0.95) return false;
                const text = (e.innerText || '').trim();
                if (text && (box.height < 32 || labels.includes(text))) return false;
                if (e.ownerSVGElement) return /^(rect|polygon|polyline|path|line)$/.test(e.tagName) && drawn(css.stroke) && parseFloat(css.strokeWidth) > 0;
                const radius = css.borderTopLeftRadius;
                if (radius.endsWith('%') ? parseFloat(radius) >= 50 : parseFloat(radius) >= Math.min(box.width, box.height) / 2) return false;
                const sides = ['Top', 'Right', 'Bottom', 'Left'].filter(side => parseFloat(css['border' + side + 'Width']) > 0 && drawn(css['border' + side + 'Color']));
                return sides.length >= 2 || ringed(css.boxShadow) || css.outlineStyle !== 'none' && parseFloat(css.outlineWidth) > 0 && drawn(css.outlineColor);
            }).length;
        }"""
        private const val WATCH_PIPELINE = """(root, names) => {
            const watch = window.__sfFacePipeline = { active: true, moments: [], lines: new Set() };
            const find = name => [...root.querySelectorAll('button')].find(b => b.innerText.trim().toLowerCase() === name.toLowerCase());
            const usable = b => !!b && !b.disabled && b.getAttribute('aria-disabled') !== 'true';
            const sample = () => {
                if (!watch.active || !root.isConnected) return;
                const now = [usable(find(names[0])), usable(find(names[1])), !!root.querySelector("button .animate-spin, button[aria-busy='true']")];
                if (String(watch.moments.at(-1)) !== String(now)) watch.moments.push(now);
                root.innerText.split('\n').map(line => line.trim()).filter(Boolean).forEach(line => watch.lines.add(line));
                requestAnimationFrame(sample);
            };
            sample();
        }"""
    }
}
