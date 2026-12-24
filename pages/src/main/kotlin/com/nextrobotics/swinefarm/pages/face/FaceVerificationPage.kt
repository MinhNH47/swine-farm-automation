package com.nextrobotics.swinefarm.pages.face

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.options.BoundingBox
import com.microsoft.playwright.options.SelectOption
import com.nextrobotics.swinefarm.core.utils.CssColor
import com.nextrobotics.swinefarm.pages.common.ControlState
import com.nextrobotics.swinefarm.pages.common.Frame
import com.nextrobotics.swinefarm.pages.common.PanelPage
import com.nextrobotics.swinefarm.pages.common.Paint
import com.nextrobotics.swinefarm.pages.common.SentRequest
import com.nextrobotics.swinefarm.pages.common.visibleLines
import java.util.regex.Pattern

/** Tab Face Verification: chọn camera, pipeline, khung trực tiếp và nhận dạng gần đây. */
class FaceVerificationPage(tab: Page? = null) : PanelPage(tab) {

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

    /** Vị trí hình bầu dục theo tỉ lệ khung video, từ 0 đến 1. */
    data class Guide(val stroke: CssColor.Rgba, val x: Double, val y: Double, val width: Double, val height: Double)

    /** Trạng thái 2 nút pipeline ghi theo từng khung hình của trình duyệt. */
    data class Moment(val startEnabled: Boolean, val stopEnabled: Boolean, val loading: Boolean)

    data class PipelineWatch(val moments: List<Moment>, val lines: Set<String>)

    // ── Khối thiết lập ────────────────────────────────────────────────────────

    fun waitForSetup(timeoutMs: Number): Boolean = appears(title(Panel.SETUP), timeoutMs)

    fun titleText(panel: Panel): String? = title(panel).takeIf { it.isVisible }?.innerText()?.trim()

    fun panelBox(panel: Panel): BoundingBox? = boxOf(panel(panel))

    /** Số dấu "›" hoặc icon mũi tên nối các chip. */
    fun chipSeparators(): Int = setup().getByText(exactly("›")).filter(visible()).count()
        .let { if (it > 0) it else setup().locator("svg.lucide-chevron-right:visible").count() }

    fun chipBoxes(texts: List<String>): List<BoundingBox?> = texts.map { boxOf(chip(it)) }

    fun pressChip(text: String) = press(chip(text))

    fun setupLines(): List<String> = setup().visibleLines()

    fun clippedSetupTexts(): List<String> = clippedTexts(setup())

    /** Nhãn của các ô nhập trong khối thiết lập. */
    fun setupFieldLabels(): List<String> = setup().locator("label:visible").allInnerTexts().map(String::trim)

    fun selectBox(select: Select): BoundingBox? = boxOf(control(select))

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

    fun runningTextColor(text: String): CssColor.Rgba? =
        running().getByText(text).first().takeIf { it.isVisible }?.let { colorOf(it, "color") }

    /** Khung xanh nằm dưới nút Face placement zone. */
    fun runningFrameBox(): BoundingBox? = boxOf(running())

    fun buttonBox(button: Button): BoundingBox? = boxOf(buttonLocator(button).first())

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

    /** Video đã giải mã khung hình và thời gian phát tăng; chỉ có thẻ video hoặc ảnh tĩnh là chưa đủ. */
    fun waitForLiveVideo(timeoutMs: Number): Boolean {
        var first: Double? = null
        return waitUntil(timeoutMs) {
            val video = results().locator("video").first()
            val position = if (video.isVisible) (video.evaluate(PLAYBACK_POSITION) as? Number)?.toDouble() else null
            val start = first
            when {
                position == null -> false
                start == null || position < start -> { first = position; false }
                else -> position - start >= PLAYED_SECONDS
            }
        }
    }

    fun liveShowsCamera(code: String): Boolean = results().getByText(word(code)).filter(visible()).first().isVisible

    fun live(code: String): Live? {
        val area = boxOf(screen()) ?: return null
        val label = results().getByText(exactly(LIVE_LABEL)).first()
        val labelBox = boxOf(label)
        val codeBox = boxOf(screen().getByText(word(code)).last())
        return Live(
            effectiveBackground(screen()), if (label.isVisible) paintOf(label) else null,
            labelBox != null && labelBox.x < area.x + area.width / 3 && labelBox.y < area.y + area.height / 3,
            codeBox != null && codeBox.x < area.x + area.width / 3 && codeBox.y > area.y + area.height * 2 / 3,
        )
    }

    fun guide(): Guide? {
        val shape = screen().locator("ellipse:visible, [class*='rounded-[50%]']:visible, [class*='rounded-full'][class*='border']:visible").first()
        val box = boxOf(shape) ?: return null
        val area = boxOf(screen()) ?: return null
        val isEllipse = shape.evaluate("e => e.tagName.toLowerCase() === 'ellipse'") == true
        return Guide(
            colorOf(shape, if (isEllipse) "stroke" else "border-top-color"),
            (box.x - area.x) / area.width, (box.y - area.y) / area.height, box.width / area.width, box.height / area.height,
        )
    }

    /** Số khung chữ nhật vẽ trên video, không tính hình bầu dục và các nhãn. */
    fun faceBoxes(): Int = screen().locator("svg rect:visible, svg polygon:visible, [class*='bounding']:visible, [class*='bbox']:visible").count()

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
    fun refreshBox(): BoundingBox? = boxOf(refreshButton())

    fun titleBox(panel: Panel): BoundingBox? = boxOf(title(panel))

    /** null khi web không gửi request nhật ký sau lần bấm. */
    fun refresh(logPath: String): SentRequest? = sentRequest(logPath) { refreshButton().click() }

    // ── Locator ───────────────────────────────────────────────────────────────

    private fun title(panel: Panel): Locator = content().getByText(exactly(panel.en)).filter(visible()).first()

    private fun panel(panel: Panel): Locator = panel(exactly(panel.en))

    private fun setup(): Locator = panel(Panel.SETUP)

    private fun results(): Locator = panel(Panel.RESULTS)

    private fun recent(): Locator = panel(Panel.RECENT)

    private fun control(select: Select): Locator = fieldControl(setup(), select.label)

    private fun buttonLocator(button: Button): Locator = setup().button(button.text)

    private fun running(): Locator = setup().locator("div[class*='bg-green-50']:visible").first()

    /** Khung nền tối chứa video, nhãn và hình bầu dục. */
    private fun screen(): Locator = results().locator("[class*='bg-gray-900']:visible").first()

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
        private const val PLAYED_SECONDS = 0.3
        private val CLOCK = Pattern.compile("^\\s*\\d{2}:\\d{2}:\\d{2}\\s*$")
        private const val PLAYBACK_POSITION = """video =>
            video.readyState >= HTMLMediaElement.HAVE_CURRENT_DATA && video.videoWidth > 0 && !video.paused && !video.error &&
                video.getVideoPlaybackQuality().totalVideoFrames > 0 ? video.currentTime : null"""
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
