package com.nextrobotics.swinefarm.pages.fmon

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.Request
import com.microsoft.playwright.options.KeyboardModifier
import com.microsoft.playwright.options.MouseButton
import com.nextrobotics.swinefarm.core.utils.NetworkRecorder
import com.nextrobotics.swinefarm.pages.common.PanelPage
import com.nextrobotics.swinefarm.pages.face.DrawnZone
import com.nextrobotics.swinefarm.pages.face.FacePlacementZonePage
import com.nextrobotics.swinefarm.pages.face.Point
import com.nextrobotics.swinefarm.pages.face.drawnZone
import java.util.function.Consumer

/** Hộp vẽ vùng nhiều cạnh có tiêu đề [name]: "Active zone" của Face Monitoring, "Work zone" của PPE. */
class ActiveZonePage(private val name: String = "Active zone", tab: Page? = null) : PanelPage(tab) {
    // Chỉ dùng phép đo ảnh và thao tác chuột độc lập với hình dạng vùng.
    val photo = FacePlacementZonePage(tab, name)
    private fun modal() = page.locator("[role=dialog]:visible, div.fixed.inset-0:visible").last()
    private fun action(text: String) = modal().button(exactly(text))
    private fun vertices() = modal().locator("svg:not(.lucide) circle:visible")
    private fun polygon() = modal().locator("polygon:visible").first()
    fun count() = vertices().count()
    fun shape() = polygon().takeIf { it.isVisible }?.getAttribute("points")
    fun drawnZone(): DrawnZone? = polygon().takeIf { it.isVisible }?.drawnZone()
    fun reload(path: String) = sentRequest(path) { click(NEW) }

    /**
     * Mở hộp bằng [open] rồi chờ các request đọc vùng [path] gửi từ lúc đó trả xong; false khi hết [timeoutMs] còn request chưa trả.
     * Vùng đang lưu về sau ảnh sẽ ghi đè các đỉnh vừa vẽ. Hộp không gửi request nào thì vùng đã có sẵn trên trang.
     */
    fun openedBy(path: String, timeoutMs: Number, open: () -> Unit): Boolean {
        val waiting = mutableSetOf<Request>()
        var sent = false
        val started = Consumer<Request> {
            if (it.method() == "GET" && NetworkRecorder.pathOf(it.url()) == path) {
                sent = true
                waiting += it
            }
        }
        val ended = Consumer<Request> { waiting -= it }
        page.onRequest(started)
        page.onRequestFinished(ended)
        page.onRequestFailed(ended)
        try {
            open()
            waitUntil(READ_WINDOW) { sent }
            return waitUntil(timeoutMs) { waiting.isEmpty() }
        } finally {
            page.offRequest(started)
            page.offRequestFinished(ended)
            page.offRequestFailed(ended)
        }
    }

    fun centered() = modal().locator("img:visible").first().locator("xpath=ancestor::*[.//button][1]").evaluate(
        """e=>{let b=e.getBoundingClientRect();return Math.abs(b.x+b.width/2-innerWidth/2)<8 &&
        Math.abs(b.y+b.height/2-innerHeight/2)<8}"""
    ) == true
    fun darkOverlay() = modal().evaluate(
        """e=>{for(let p=e;p;p=p.parentElement){let s=getComputedStyle(p);
            if(s.position=='fixed' && /^rgba?\(0, 0, 0[,)]/.test(s.backgroundColor) && s.backgroundColor!='rgba(0, 0, 0, 0)')return true}
            return false}"""
    ) == true
    fun edgesFollowVertices() = polygon().evaluate(
        """e=>{
            const dots = [...e.ownerSVGElement.querySelectorAll('circle')];
            if (dots.length !== 4 || e.points.length !== 4) return false;
            return dots.every((dot,i)=>{
                const box=dot.getBoundingClientRect(), p=e.points.getItem(i).matrixTransform(e.getScreenCTM());
                return Math.abs(box.x+box.width/2-p.x)<=2 && Math.abs(box.y+box.height/2-p.y)<=2;
            });
        }"""
    ) == true

    fun click(text: String) = action(text).click()
    /** Bấm bằng chuột kể cả khi nút đang khóa. */
    fun force(text: String) = press(action(text))
    fun state(text: String) = stateOf(action(text))
    fun tools() = listOf(NEW, UNDO, CLEAR, CLOSE).all { isOutlined(action(it)) } &&
        action(SAVE).locator("svg.lucide-save").isVisible
    fun title(code: String) = modal().getByText(exactly(name)).isVisible &&
        modal().getByText(exactly(code)).isVisible && modal().locator("svg.lucide-x").first().isVisible
    fun frames() = modal().locator("input[type=number]").inputValue()
    fun anchor() = shownValue(modal().locator("select"))
    fun anchors(): List<String> = optionTexts(modal().locator("select"))
    /** Màu dòng [text] trong hộp; null khi không hiện. */
    fun lineColor(text: String) = modal().getByText(exactly(text)).filter(visible()).first().takeIf { it.isVisible }?.let { colorOf(it, "color") }

    /** Ô nhập, ô chọn đang hiện trong hộp. */
    fun fieldCount() = modal().locator("input:visible, select:visible, textarea:visible, [role=combobox]:visible, [role=spinbutton]:visible").count()

    /** Chữ [text] nằm dưới các nút của hộp. */
    fun isBelowButtons(text: String): Boolean {
        val note = shownBox(modal().getByText(exactly(text)).first()) ?: return false
        return listOf(NEW, UNDO, CLEAR).all { name -> shownBox(action(name).first())?.let { it.y + it.height <= note.y + 1 } == true }
    }

    fun stroke() = colorOf(polygon(), "stroke")
    fun fill() = colorOf(polygon(), "fill")
    fun opacity() = polygon().evaluate("e=>+getComputedStyle(e).fillOpacity") as Number
    fun vertexColors() = vertices().all().map { colorOf(it, "fill") }
    fun background() = effectiveBackground(modal().locator("img:visible").first())

    /** Chỗ bấm để thêm đỉnh ở ([x], [y]) theo tỉ lệ ảnh. Đỉnh ở mép thì lùi vào trong ảnh [EDGE] px: bấm đúng mép phải, mép dưới là ra ngoài ảnh. */
    fun point(x: Double, y: Double) = photo.imageBox()?.let {
        Point((it.x + it.w * x).coerceIn(it.x + EDGE, it.corner.x - EDGE), (it.y + it.h * y).coerceIn(it.y + EDGE, it.corner.y - EDGE))
    }

    /** Các đỉnh theo tỉ lệ 0–1 của phần ảnh thực, cùng hệ với [point], đọc trong một lệnh; null khi ảnh chưa đo được. */
    fun corners(): List<Point>? {
        val image = photo.imageBox() ?: return null
        val centers = vertices().evaluateAll(
            "dots => dots.map(dot => { const b = dot.getBoundingClientRect(); return [b.x + b.width / 2, b.y + b.height / 2]; })",
        ) as List<*>
        return centers.map { center ->
            val (x, y) = (center as List<*>).map { (it as Number).toDouble() }
            Point((x - image.x) / image.w, (y - image.y) / image.h)
        }
    }

    fun add(point: Point) = page.mouse().click(point.x, point.y)
    fun center(i: Int) = vertices().nth(i).boundingBox().let { Point(it.x + it.width / 2, it.y + it.height / 2) }
    fun remove(i: Int, alt: Boolean) {
        val options = Locator.ClickOptions()
        if (alt) options.setModifiers(listOf(KeyboardModifier.ALT)) else options.setButton(MouseButton.RIGHT)
        vertices().nth(i).click(options)
    }

    companion object {
        const val CLEAR = "Clear zone"
        const val SAVE = "Save zone"
        const val UNDO = "Undo point"
        const val NEW = "New frame"
        const val CLOSE = "Close"

        /** Thời gian hộp gửi request đọc vùng sau khi mở. */
        private const val READ_WINDOW = 1_500L
        private const val EDGE = 1.0
    }
}
