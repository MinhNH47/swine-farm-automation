package com.nextrobotics.swinefarm.pages.fmon

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.nextrobotics.swinefarm.core.utils.CssColor
import com.nextrobotics.swinefarm.pages.common.AccessModulePage
import com.nextrobotics.swinefarm.pages.common.CellStyle
import com.nextrobotics.swinefarm.pages.common.Paint
import com.nextrobotics.swinefarm.pages.common.visibleLines
import com.nextrobotics.swinefarm.pages.face.FaceScreenPage
import com.nextrobotics.swinefarm.pages.face.Zone

class MonitoringPage(tab: Page? = null) : AccessModulePage(tab) {
    /** Khung xanh báo pipeline đang chạy; [textColor] là màu của câu [WATCHING]. */
    data class RunningFrame(val lines: List<String>, val paint: Paint, val textColor: CssColor.Rgba)

    fun openLog() = openTab(exactly(LOG))
    fun openLive() = openTab(exactly(LIVE))
    fun boxes() = LABELS.mapNotNull(::boxState)
    fun values() = LABELS.mapNotNull(::boxValue)
    fun boxLabels(): List<String> = content().getByText(exactly(LABELS.first())).first().evaluate(
        """e => Array.from(e.closest('[class*=rounded]').parentElement.children).filter(c=>c.offsetWidth).map(c=>c.innerText.trim())"""
    ).let { raw -> (raw as List<*>).map { it.toString().lineSequence().firstOrNull { line -> line in LABELS }.orEmpty() } }
    fun subtitleColor() = colorOf(heading().locator("xpath=following-sibling::p[1]"), "color")
    fun iconColor() = heading().locator("xpath=..").locator("svg.lucide-scan-face").first()
        .takeIf { it.isVisible && it.evaluate("e=>e.getBoundingClientRect().right<=e.parentElement.querySelector('h1').getBoundingClientRect().left") == true }
        ?.let { colorOf(it, "color") }

    private fun setup() = panel(exactly(SETUP))
    private fun field(name: String) = fieldControl(setup(), label(name))
    private fun button(text: String) = setup().button(exactly(text))
    fun options(name: String) = field(name).locator("option:not([disabled]):not([value=''])").allTextContents().map(String::trim)
    fun selected(name: String) = shownValue(field(name))
    fun canChoose(name: String) = field(name).isEnabled
    fun choose(name: String, value: String) {
        if (selected(name) != value) field(name).selectOption(com.microsoft.playwright.options.SelectOption().setLabel(value))
    }
    fun buttonState(text: String) = stateOf(button(text))
    fun press(text: String) = button(text).click()

    /** Bấm bằng chuột vào nút đang khóa. */
    fun pressLocked(text: String) = press(button(text))
    fun draw() = press(DRAW)
    fun setupLayout() = setup().locator("select:visible").count() == 2 &&
        setup().locator("svg.lucide-pentagon").isVisible && isOutlined(button(DRAW)) &&
        !setup().innerText().contains(Regex("""(?im)^\s*(step\s*)?\d+\b"""))

    /** Chữ đang hiện trong khối thiết lập, không tính nhãn, lựa chọn và nút; để thấy khung thông báo chỉ hiện thoáng qua. */
    fun setupNotices(): List<String> = (setup().evaluate(
        """root => {
            const found = [], walk = document.createTreeWalker(root, NodeFilter.SHOW_TEXT);
            while (walk.nextNode()) {
                const owner = walk.currentNode.parentElement, text = walk.currentNode.textContent.trim();
                if (text && owner.getClientRects().length && !owner.closest('button, label, select')) found.push(text);
            }
            return found;
        }""",
    ) as List<*>).map(Any?::toString)

    private fun watchingText() = content().getByText(exactly(WATCHING)).filter(visible()).first()
    private fun runningBlock() = watchingText().locator("xpath=ancestor-or-self::*[contains(@class,'border')][1]")

    /** Khung xanh đang hiện, hỏi bằng một lệnh. Chờ khung hiện hay mất thì dùng hàm này: [runningFrame] đọc nhiều lệnh, khung mất giữa chừng là lỗi hết giờ. */
    fun isWatching(): Boolean = watchingText().isVisible

    /** null khi không có khung xanh. Chỉ gọi khi khung đang đứng yên. */
    fun runningFrame(): RunningFrame? =
        if (!isWatching()) null
        else RunningFrame(runningBlock().visibleLines(), paintOf(runningBlock()), colorOf(watchingText(), "color"))

    fun runningBox() = shownBox(runningBlock())
    fun drawBox() = shownBox(button(DRAW).first())

    /** Đóng tab đang mở trang này. */
    fun closeTab() = page.close()

    companion object {
        const val TITLE = "Face Monitoring"
        const val PATH = "/applications/face-monitoring"
        const val LIVE = "Live Monitoring"
        const val LOG = "Access Log"
        const val SETUP = "MONITORING CAMERA"
        const val CAMERA = "Camera"
        const val ZONE = "Zone"
        const val START = "Start Pipeline"
        const val STOP = "Stop Pipeline"
        const val DRAW = "Draw active zone"
        const val WATCHING = "The pipeline is watching this camera. Every face that walks past is logged below."
        val LABELS = listOf("Sightings Today", "Registered", "Strangers", "Cameras Watching")
    }
}

class MonitoringVideoPage(tab: Page? = null) : FaceScreenPage(tab) {
    override fun area(): Locator = content().locator("video:visible").first().locator("xpath=ancestor::*[contains(@class,'rounded')][1]")
    private fun recentTitle() = content().getByText(exactly(RECENT)).first()
    private fun refreshButton() = content().button(exactly("Refresh"))
    fun refresh(path: String) = sentRequest(path) { refreshButton().click() }
    fun pulse() = colorOf(recentTitle().locator("xpath=..").locator("svg.lucide-activity"), "color")
    fun refreshColor() = colorOf(refreshButton().locator("svg"), "color")
    fun recentTitleBox() = shownBox(recentTitle())
    fun refreshBox() = shownBox(refreshButton().first())
    private fun liveBadge() = content().getByText(Regex("^(● )?LIVE$").toPattern()).first()
    private fun cardIcon() = content().locator("svg.lucide-scan-face").last()
    fun livePaint() = paintOf(liveBadge())
    fun liveIcon() = colorOf(cardIcon(), "color")
    fun liveBox() = shownBox(liveBadge())
    fun iconBox() = shownBox(cardIcon())
    fun cameraBox(name: String) = shownBox(content().getByText(exactly(name)).filter(visible()).first())
    fun videoBox() = shownBox(area().locator("video").first())

    /** Nhãn vẽ đè lên góc trên trái của video; null khi không có. Tìm theo vị trí vì chữ còn chờ dev. */
    fun cornerLabel(): CornerLabel? {
        val (text, background, color) = (area().evaluate(CORNER_LABEL) as? List<*>)?.map(Any?::toString) ?: return null
        val (back, front) = CssColor.resolve(area(), listOf(background, color))
        return CornerLabel(text, back, front)
    }

    data class CornerLabel(val text: String, val background: CssColor.Rgba, val color: CssColor.Rgba)

    /** Vùng hoạt động vẽ trên video: [box] là khung bao theo tỉ lệ 0–1 của ô video, [dashed] là nét đứt đúng màu, độ mờ của TC. */
    data class Outline(val box: Zone, val dashed: Boolean)

    /** null khi không có vùng. Đọc trong một lệnh, vì vùng được vẽ lại hoặc mất đi ngay sau khi lưu. */
    fun outline(): Outline? {
        val found = area().locator("svg:not(.lucide) polygon, svg:not(.lucide) path[stroke-dasharray]").evaluateAll(OUTLINE) as? List<*> ?: return null
        return Outline(Zone.from(found.take(4).map { (it as Number).toDouble() }), found.last() == true)
    }

    /** [key] là tên, giờ, nhãn Loại; nhãn rỗng và [style] null khi dòng không có nhãn nào trong các Loại đã khai. */
    class Recent(val key: List<String>, val photo: Boolean, val style: Paint?, val clock: CellStyle?)

    private fun recentPanel() = panel(exactly(RECENT))

    /** Tên, giờ, nhãn Loại của các dòng, đọc trong một lần để dòng mới chen vào giữa chừng không làm lệch dòng. */
    fun recentKeys(types: List<String>): List<List<String>> = (recentPanel().evaluate(ROW_TEXTS) as List<*>).map { row ->
        val texts = (row as List<*>).map(Any?::toString)
        val type = types.firstOrNull { label -> texts.any { it.equals(label, ignoreCase = true) } }.orEmpty()
        val clock = texts.firstOrNull(CLOCK_TEXT::matches).orEmpty()
        listOf(texts.firstOrNull { !it.equals(type, ignoreCase = true) && it != clock }.orEmpty(), clock, type)
    }

    fun recent(types: List<String>): List<Recent> {
        val clocks = recentPanel().getByText(CLOCK_TEXT.toPattern()).filter(visible()).all()
        return clocks.zip(recentKeys(types)).map { (time, key) ->
            val row = time.locator(if (clocks.size > 1) OWN_ROW else ONLY_ROW)
            val badge = row.getByText(exactly(*types.toTypedArray())).first().takeIf { it.isVisible }
            Recent(key, row.locator("img").first().isVisible, badge?.let(::paintOf), cellStyle(time))
        }
    }

    companion object {
        const val RECENT = "Recent recognitions"
        private val CLOCK_TEXT = Regex("""^\s*\d{2}:\d{2}:\d{2}\s*$""")
        private const val CORNER_LABEL = """card => {
            const video = card.querySelector('video').getBoundingClientRect();
            const label = [...card.querySelectorAll('*')].find(e => {
                if (![...e.childNodes].some(n => n.nodeType === 3 && n.textContent.trim()) || !e.getClientRects().length) return false;
                const box = e.getBoundingClientRect();
                return box.x >= video.x && box.y >= video.y && box.right <= video.x + video.width / 2 && box.bottom <= video.y + video.height / 4;
            });
            if (!label) return null;
            let back = label;
            while (back !== card && getComputedStyle(back).backgroundColor === 'rgba(0, 0, 0, 0)') back = back.parentElement;
            return [label.innerText.trim(), getComputedStyle(back).backgroundColor, getComputedStyle(label).color];
        }"""
        private const val OUTLINE = """shapes => {
            const shape = shapes.find(e => e.getClientRects().length > 0);
            let holder = shape;
            while (holder && !holder.querySelector('video')) holder = holder.parentElement;
            if (!holder) return null;
            const frame = holder.querySelector('video').getBoundingClientRect(), zone = shape.getBoundingClientRect(), style = getComputedStyle(shape);
            if (!frame.width || !frame.height) return null;
            return [(zone.x - frame.x) / frame.width, (zone.y - frame.y) / frame.height, zone.width / frame.width, zone.height / frame.height,
                style.strokeDasharray !== 'none' && style.stroke === 'rgb(34, 211, 238)' &&
                    (style.fill === 'rgb(34, 211, 238)' && +style.fillOpacity === 0.12 || style.fill === 'rgba(34, 211, 238, 0.12)')];
        }"""

        /** Dòng là khối lớn nhất chỉ chứa một giờ, để dòng thiếu ảnh không mượn ảnh của dòng khác. Danh sách một dòng thì lấy khối gần nhất có ảnh. */
        private const val OWN_ROW = "xpath=ancestor::*[count(.//*[text()[translate(normalize-space(.),'123456789','000000000')='00:00:00']])=1][last()]"
        private const val ONLY_ROW = "xpath=ancestor::*[.//img or .//span[following-sibling::span]][1]"
        private const val ROW_TEXTS = """panel => {
            const shown = e => e.getClientRects().length > 0;
            const isClock = node => node.nodeType === 3 && /^\s*\d{2}:\d{2}:\d{2}\s*$/.test(node.textContent);
            const clocks = root => [...root.querySelectorAll('*')].filter(e => [...e.childNodes].some(isClock) && shown(e));
            const texts = root => {
                const found = [], walk = document.createTreeWalker(root, NodeFilter.SHOW_TEXT);
                while (walk.nextNode()) {
                    const text = walk.currentNode.textContent.trim();
                    if (text && shown(walk.currentNode.parentElement)) found.push(text);
                }
                return found;
            };
            const all = clocks(panel);
            return all.map(clock => {
                let row = clock.parentElement;
                if (all.length > 1) while (row !== panel && clocks(row.parentElement).length === 1) row = row.parentElement;
                else while (row !== panel && !row.querySelector('img') && !row.querySelector('span ~ span')) row = row.parentElement;
                return texts(row);
            });
        }"""
    }
}
