package com.nextrobotics.swinefarm.pages.face

import com.google.gson.JsonObject
import com.microsoft.playwright.Locator
import com.microsoft.playwright.Mouse
import com.microsoft.playwright.Page
import com.microsoft.playwright.Request
import com.microsoft.playwright.Response
import com.nextrobotics.swinefarm.core.utils.CssColor
import com.nextrobotics.swinefarm.pages.common.PanelPage
import java.net.URI
import java.net.URLDecoder
import java.util.function.Consumer

/** [heading] là tiêu đề hộp, để hộp vẽ vùng khác dùng lại phép đo ảnh và thao tác chuột. */
class FacePlacementZonePage(tab: Page? = null, private val heading: String = TITLE) : PanelPage(tab) {
    enum class Action(val label: String, val icon: String? = null) {
        NEW("New frame", ".lucide-refresh-cw, .lucide-refresh-ccw, .lucide-rotate-ccw"),
        RESET("Reset to default", ".lucide-rotate-ccw, .lucide-undo-2"),
        CLOSE("Close"), SAVE("Save zone", ".lucide-save"),
    }

    data class Drawing(val image: Zone, val frames: List<Zone>, val ovals: List<Zone>, val handles: List<Point>, val label: String)
    data class Colors(
        val base: CssColor.Rgba, val line: CssColor.Rgba, val fill: CssColor.Rgba, val opacity: Double,
        val dots: List<CssColor.Rgba>, val oval: CssColor.Rgba,
    )

    private fun dialog() = page.locator("div.fixed.inset-0:visible, [role=dialog]:visible")
        .filter(Locator.FilterOptions().setHasText(heading)).last()
    private fun title() = dialog().getByText(heading, Locator.GetByTextOptions().setExact(true)).first()
    private fun panelBox() = title().locator("xpath=ancestor::*[.//button and .//img][1]")
    private fun cross() = dialog().locator("button:has(svg.lucide-x):visible").first()
    private fun action(a: Action) = dialog().button(exactly(a.label)).first()
    private fun photo() = dialog().locator("img:visible").first()
    private fun drawingArea() = photo().locator("xpath=..")
    private fun frames() = drawingArea().locator("svg rect:visible, div[class*='cursor-move']:visible, div[style*='cursor: move']:visible, div[style*='cursor: grabbing']:visible")
    private fun ovals() = drawingArea().locator("ellipse:visible, div[class*='border-dashed']:visible, div[style*='dashed']:visible")
    private fun grips() = drawingArea().locator("circle:visible, [style*='-resize']:visible, [class*='-resize']:visible")
    private fun Locator.bounds() = boundingBox()?.let { Zone(it.x, it.y, it.width, it.height) }
    private fun Locator.svg() = evaluate("e => e instanceof SVGElement") == true
    private fun Locator.css(prop: String) = evaluate("(e,p) => getComputedStyle(e)[p]", prop).toString()

    fun visibleDialog() = dialog().isVisible
    fun loaded() = photo().isVisible && photo().evaluate("e => e.complete && e.naturalWidth > 0") == true
    fun hasCanvas() = dialog().locator("canvas:visible").first().isVisible
    fun click(a: Action, touch: Boolean = false) = if (touch) action(a).tap() else action(a).click()
    fun dismissX() = cross().click()
    fun tapLauncher() = page.getByText(exactly(heading)).first().tap()
    fun scrollFits() = page.evaluate("() => document.documentElement.scrollWidth <= window.innerWidth") == true

    fun layoutFits(): Boolean = (listOf(panelBox(), photo()) + Action.entries.map(::action)).all {
        it.isVisible && it.evaluate(INSIDE) == true
    }

    fun center() = panelBox().bounds()?.center
    fun titleWeight() = title().css("fontWeight").toIntOrNull()
    fun subtitle(code: String) = dialog().getByText(code, Locator.GetByTextOptions().setExact(true)).first().bounds()
    fun header() = title().bounds()
    fun rightCorner(): Boolean {
        val panel = panelBox().bounds() ?: return false
        val x = cross().bounds() ?: return false
        return x.center.x in (panel.corner.x - 64)..panel.corner.x && x.center.y in panel.y..(panel.y + 64)
    }

    fun helpColor(text: String): CssColor.Rgba? {
        val help = dialog().getByText(text, Locator.GetByTextOptions().setExact(true)).first()
        val instruction = help.bounds() ?: return null
        val image = imageBox() ?: return null
        val numbers = dialog().getByText(Regex("^Position ").toPattern()).first().bounds() ?: return null
        if (instruction.y < image.corner.y - 1 || numbers.y < instruction.corner.y - 1) return null
        return colorOf(help, "color")
    }
    fun saveColor() = colorOf(action(Action.SAVE), "background-color")
    fun outlined(a: Action) = action(a).css("borderTopWidth").removeSuffix("px").toDouble() > 0
    fun hasAction(a: Action) = action(a).isVisible && (a.icon == null || action(a).locator(a.icon).first().isVisible)
    fun polygonTools() = dialog().locator("polygon:visible, [data-vertex]:visible, [data-anchor]:visible, svg text:visible").count() > 0 ||
        dialog().visibleText().contains(POLYGON)

    private fun Locator.visibleText() = innerText().trim()
    fun imageBox(): Zone? {
        val img = photo()
        val bounds = img.bounds() ?: return null
        val pad = listOf("Left", "Top", "Right", "Bottom").map {
            img.css("padding$it").removeSuffix("px").toDouble() + img.css("border${it}Width").removeSuffix("px").toDouble()
        }
        val box = Zone(bounds.x + pad[0], bounds.y + pad[1], bounds.w - pad[0] - pad[2], bounds.h - pad[1] - pad[3])
        val (w, h) = (img.evaluate("e => [e.naturalWidth,e.naturalHeight]") as List<*>).map { (it as Number).toDouble() }
        if (w <= 0 || h <= 0 || box.w <= 0 || box.h <= 0) return null
        return when (val fit = img.css("objectFit")) {
            "contain", "cover" -> if (img.css("objectPosition") == "50% 50%") box.fitted(w, h, fit == "cover") else null
            "fill" -> box
            else -> null
        }
    }

    fun drawing(): Drawing? {
        val image = imageBox() ?: return null
        val label = dialog().visibleText().lines().firstOrNull { it.startsWith("Position ") }.orEmpty()
        return Drawing(image, frames().all().mapNotNull { it.bounds() }, ovals().all().mapNotNull { it.bounds() },
            grips().all().mapNotNull { it.bounds()?.center }, label)
    }

    fun ovalOutline(): Boolean {
        val oval = ovals().first()
        if (oval.evaluate(OVAL) != true) return false
        return if (oval.svg()) colorOf(oval, "stroke").a > 0
        else SIDES.all { colorOf(oval, "border-$it-color").a > 0 }
    }

    fun colors(): Colors {
        val rect = frames().first()
        val oval = ovals().first()
        val fill = colorOf(rect, if (rect.svg()) "fill" else "background-color")
        fun line(item: Locator) = colorOf(item, if (item.svg()) "stroke" else "border-top-color")
        val alpha = fill.a / 255.0 * rect.css("opacity").toDouble() * (if (rect.svg()) rect.css("fillOpacity").toDouble() else 1.0)
        return Colors(effectiveBackground(photo()), line(rect), fill, alpha,
            grips().all().map { colorOf(it, if (it.svg()) "fill" else "background-color") },
            line(oval))
    }

    /** Chỉ nhận response của request phát sau thao tác, không lấy response cũ còn trên mạng. */
    fun preview(code: String, perform: () -> Unit): Pair<Int, Boolean>? {
        val requests = mutableSetOf<Request>()
        var response: Response? = null
        val started = Consumer<Request> {
            if (it.method() == "GET" && matchesCamera(it.url(), code)) requests.add(it)
        }
        val arrived = Consumer<Response> { if (it.request() in requests && response == null) response = it }
        page.onRequest(started)
        page.onResponse(arrived)
        try {
            perform()
            waitUntil { response != null }
            val found = response ?: return null
            return found.status() to (found.status() == 200 && waitUntil {
                loaded() && photo().evaluate("e => e.currentSrc") == found.url()
            })
        } finally {
            page.offRequest(started)
            page.offResponse(arrived)
        }
    }

    private fun matchesCamera(url: String, code: String): Boolean {
        val uri = URI(url)
        return uri.path == PREVIEW && uri.rawQuery.orEmpty().split('&').filter { it.startsWith("camera=") }
            .map { URLDecoder.decode(it.substringAfter('='), Charsets.UTF_8) } == listOf(code)
    }

    /** Chỉ trả dấu vân tay trong bộ nhớ, không lưu ảnh camera. */
    fun frameSignature(): String? = photo().evaluate(SIGNATURE) as? String

    fun drag(from: Point, to: Point, touch: Boolean, held: () -> Unit) {
        if (touch) {
            touchDrag(from, to)
            return
        }
        val mouse = page.mouse()
        mouse.move(from.x, from.y)
        mouse.down()
        try {
            mouse.move(to.x, to.y, Mouse.MoveOptions().setSteps(12))
            held()
        } finally {
            mouse.up()
        }
    }

    private fun touchDrag(from: Point, to: Point) {
        if (page.context().browser()?.browserType()?.name() == "chromium") {
            val session = page.context().newCDPSession(page)
            fun dispatch(type: String, point: Point? = null) {
                val args = JsonObject()
                args.addProperty("type", type)
                val points = com.google.gson.JsonArray()
                if (point != null) points.add(JsonObject().apply { addProperty("x", point.x); addProperty("y", point.y) })
                args.add("touchPoints", points)
                session.send("Input.dispatchTouchEvent", args)
            }
            try {
                dispatch("touchStart", from)
                try {
                    for (i in 1..12) dispatch("touchMove", Point(from.x + (to.x - from.x) * i / 12, from.y + (to.y - from.y) * i / 12))
                } finally {
                    dispatch("touchEnd")
                }
            } finally {
                session.detach()
            }
        } else {
            page.evaluate(WEBKIT_TOUCH, listOf(from.x, from.y, to.x, to.y))
        }
    }

    private companion object {
        const val TITLE = "Face placement zone"
        const val PREVIEW = "/api/ai-services/faceid/preview"
        val POLYGON = Regex("""(?im)anchor point|consecutive frames|undo|remove last|delete zone|clear zone|close shape|polygon|^\s*#?\d+\s*$""")
        val SIDES = listOf("top", "right", "bottom", "left")
        const val OVAL = """e => {
            const c=getComputedStyle(e);
            for (let node=e; node; node=node.parentElement) {
                if (+getComputedStyle(node).opacity === 0) return false;
            }
            if (e instanceof SVGEllipseElement) {
                const dash=c.strokeDasharray.split(/[, ]+/).map(parseFloat);
                return parseFloat(c.strokeWidth)>0 && +c.strokeOpacity>0 && c.stroke!=='none' &&
                    dash[0]>0 && (dash.length===1 || dash[1]>0);
            }
            const corners=['TopLeft','TopRight','BottomLeft','BottomRight'];
            const edges=['Top','Right','Bottom','Left'];
            return corners.every(k=>c['border'+k+'Radius'].split(' ').every(v=>v==='50%')) &&
                edges.every(k=>c['border'+k+'Style']==='dashed' && parseFloat(c['border'+k+'Width'])>0);
        }"""
        const val INSIDE = """e => {
            const b=e.getBoundingClientRect();
            return b.width>0 && b.height>0 && b.left>=0 && b.top>=0 && b.right<=innerWidth && b.bottom<=innerHeight &&
                [[b.left+2,b.top+2],[b.right-2,b.bottom-2]].every(([x,y])=> {
                    const top=document.elementFromPoint(x,y);
                    return e.contains(top) || (e.tagName==='IMG' && e.parentElement.contains(top));
                });
        }"""
        const val SIGNATURE = """e => {
            const c=document.createElement('canvas');
            c.width=e.naturalWidth; c.height=e.naturalHeight;
            const g=c.getContext('2d');
            g.drawImage(e,0,0);
            try {
                const bytes=g.getImageData(0,0,c.width,c.height).data;
                let hash=0;
                for (const b of bytes) hash=(Math.imul(hash,31)+b)|0;
                return String(hash);
            } catch { return null; }
        }"""
        const val WEBKIT_TOUCH = """async ([x,y,u,v]) => {
            const target=document.elementFromPoint(x,y);
            function send(type,t) {
                const p=new Touch({identifier:1,target,clientX:x+(u-x)*t,clientY:y+(v-y)*t});
                const touches=type==='touchend'?[]:[p];
                target.dispatchEvent(new TouchEvent(type,{bubbles:true,cancelable:true,touches,targetTouches:touches,changedTouches:[p]}));
            }
            send('touchstart',0);
            try {
                for(let i=1;i<=12;i++) {
                    await new Promise(requestAnimationFrame);
                    send('touchmove',i/12);
                }
            } finally { send('touchend',1); }
        }"""
    }
}
