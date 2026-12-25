package com.nextrobotics.swinefarm.tests.lang

import com.microsoft.playwright.Page
import com.microsoft.playwright.Playwright
import com.nextrobotics.swinefarm.core.utils.CssColor.PairWatch
import com.nextrobotics.swinefarm.core.utils.NetworkRecorder
import com.nextrobotics.swinefarm.pages.common.EdgeDevicesPage
import com.nextrobotics.swinefarm.pages.common.LayoutPage
import com.nextrobotics.swinefarm.pages.common.NavBarPage
import com.sun.net.httpserver.HttpServer
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.URI
import java.util.concurrent.Executors
import java.util.concurrent.locks.LockSupport

/** Trang tự dựng, không gọi web test. Kiểm phần theo dõi màu, dò lỗi dịch và chờ dữ liệu mà các ca TCLANG dựa vào. */
class LanguageMarkupTest {

    @Test
    fun fadingButtonsAreNotBothSelected() = withPage { page ->
        page.setContent(switcher("fade(k)"))
        val watch = toggle(page)
        assertEquals(PairWatch(complete = true, firstSelected = true, secondSelected = true, bothSelected = false), watch)
    }

    @Test
    fun bothSolidIsReported() = withPage { page ->
        page.setContent(switcher("overlap(k)"))
        assertTrue(toggle(page).bothSelected)
    }

    @Test
    fun rebuiltButtonsStayWatched() = withPage { page ->
        page.setContent(switcher("rebuild(k); overlap(k)"))
        val overlapped = toggle(page)
        assertTrue(overlapped.complete && overlapped.bothSelected, "Lỗi xuất hiện sau khi nút bị dựng lại vẫn được thấy")
        page.setContent(switcher("rebuild(k); instant(k)"))
        assertEquals(PairWatch(complete = true, firstSelected = true, secondSelected = true, bothSelected = false), toggle(page))
    }

    @Test
    fun lostButtonOrReloadIsIncomplete() = withPage { page ->
        val navBar = NavBarPage(page)
        page.setContent(switcher("instant(k)"))
        navBar.observeSimultaneousLanguageSelection()
        page.evaluate("() => new Promise(done => { const box = document.getElementById('box'); const old = box.innerHTML; " +
            "box.innerHTML = ''; setTimeout(() => { box.innerHTML = old; done(); }, 200); })")
        assertFalse(navBar.languageSelectionWatch().complete, "Có lúc không thấy nút")

        page.setContent(switcher("instant(k)"))
        assertFalse(navBar.languageSelectionWatch().complete, "Trang mới chưa bật theo dõi")
    }

    @Test
    fun undefinedInsideTableIsFound() = withPage { page ->
        val layout = LayoutPage(page)
        page.setContent(content("<td>camera.gate01</td><td><span>Mới</span></td>"))
        assertFalse(layout.hasBrokenTranslation(), "Dữ liệu giống mã khóa trong ô bảng không tính là lỗi")
        page.setContent(content("<td>camera.gate01</td><td><span>undefined</span></td>"))
        assertTrue(layout.hasBrokenTranslation())
        page.setContent(content("<td>1</td>", "<p>status.new</p>"))
        assertTrue(layout.hasBrokenTranslation())
    }

    @Test
    fun lateDataIsWaitedFor() = withPage { page ->
        val recorder = NetworkRecorder().also { it.attach(page) }
        val layout = LayoutPage(page)
        withServer(LATE_PAGE) { server ->
            val opened = System.nanoTime()
            page.navigate(server.toString())
            assertFalse(layout.hasBrokenTranslation(), "Dữ liệu chưa về nên chưa thấy lỗi")
            assertFalse(recorder.isApiQuietSince(opened, 0), "Còn request chờ response")
            assertTrue(layout.waitUntil(10_000) { recorder.isApiQuietSince(opened, 500) })
            assertTrue(layout.hasBrokenTranslation() && layout.hasHorizontalScroll(), "Lỗi hiện sau khi API trả về được thấy")
        }
    }

    @Test
    fun edgeTabsAreInspectedInBothLanguages() {
        assertEquals(CLEAN to EDGE_VI, edgeReport(vi = true, edgePage(EDGE_VI, "Dịch vụ không chạy", "Ổ đĩa")))
        assertEquals(CLEAN to EDGE_EN, edgeReport(vi = false, edgePage(EDGE_EN, "Services not running", "Disks")))
    }

    @Test
    fun englishEdgeTabInVietnameseIsAFinding() {
        val labels = listOf("Tổng quan", "Services", "Tài nguyên")
        val (report, inspected) = edgeReport(vi = true, edgePage(labels, "Dịch vụ không chạy", "Ổ đĩa"))
        assertEquals(EdgeTabReport(listOf("hiện các tab $labels, sheet ghi $EDGE_VI"), emptyList()), report)
        assertEquals(labels, inspected, "Tab sai ngôn ngữ vẫn được mở và rà nội dung")
    }

    @Test
    fun titleInOtherLanguageIsAFindingAfterTheTabOpens() {
        val (vietnamese, inspected) = edgeReport(vi = true, edgePage(EDGE_VI, "Services not running", "Disks"))
        assertEquals(EDGE_VI, inspected)
        assertEquals(emptyList<String>(), vietnamese.unchecked)
        assertEquals(listOf("/ Tổng quan còn tiêu đề \"Services not running\" sai ngôn ngữ",
            "/ Tài nguyên còn tiêu đề \"Disks\" sai ngôn ngữ"), vietnamese.findings)
        val (english, _) = edgeReport(vi = false, edgePage(EDGE_EN, "Services not running", "Ổ đĩa"))
        assertEquals(listOf("/ Resources còn tiêu đề \"Ổ đĩa\" sai ngôn ngữ"), english.findings)
    }

    @Test
    fun missingOrStuckEdgeTabsAreUnchecked() {
        assertEquals(EdgeTabReport(emptyList(), listOf("không thấy dải tab")) to emptyList<String>(),
            edgeReport(vi = true, edgePage(emptyList(), "Dịch vụ không chạy", "Ổ đĩa"), timeoutMs = 500))
        val (stuck, inspected) = edgeReport(vi = true, edgePage(EDGE_VI, "Dịch vụ không chạy", disks = null), timeoutMs = 500)
        assertEquals(EdgeTabReport(emptyList(), listOf("không mở được tab Tài nguyên")), stuck)
        assertEquals(EDGE_VI.dropLast(1), inspected)
    }

    private fun edgeReport(vi: Boolean, html: String, timeoutMs: Number = 5_000): Pair<EdgeTabReport, List<String>> {
        val inspected = mutableListOf<String>()
        lateinit var report: EdgeTabReport
        withPage { page ->
            withServer(html) { server ->
                page.navigate(server.resolve(EdgeDevicesPage.PATH).toString())
                report = inspectEdgeTabs(EdgeDevicesPage(page), vi, timeoutMs) { inspected += it }
            }
        }
        return report to inspected
    }

    /** Ba tab như trang Thiết bị Edge: bấm tab thì đổi ?tab= và nội dung. [disks] = null khi thẻ ổ đĩa không hiện. */
    private fun edgePage(labels: List<String>, stopped: String, disks: String?): String {
        val queries = EdgeDevicesPage.Tab.entries.map { it.query.orEmpty() }
        val buttons = labels.mapIndexed { index, label -> "<button onclick=\"show('${queries[index]}')\">$label</button>" }
        return """
            <div><div><div><h1>Thiết bị Edge</h1></div></div>
              ${if (labels.isEmpty()) "" else "<nav>${buttons.joinToString("")}</nav>"}
              <div data-tab=""><section><dl><dt>GPU</dt><dd>1</dd></dl></section>
                <div class="grid"><button><p class="text-2xl">1</p></button></div><section><h2>$stopped 0</h2></section></div>
              <div data-tab="services" hidden><table><tbody><tr><td>Redis</td></tr></tbody></table></div>
              <div data-tab="resources" hidden>${disks?.let { "<section><h2>$it</h2></section>" }.orEmpty()}</div>
            </div>
            <script>
              function show(tab) {
                history.pushState({}, '', location.pathname + (tab ? '?tab=' + tab : ''));
                document.querySelectorAll('[data-tab]').forEach(e => { e.hidden = e.dataset.tab !== tab; });
              }
            </script>
        """
    }

    private fun toggle(page: Page): PairWatch {
        val navBar = NavBarPage(page)
        navBar.observeSimultaneousLanguageSelection()
        repeat(20) { navBar.clickLanguage(if (it % 2 == 0) "VI" else "EN") }
        navBar.clickLanguage("VI")
        assertTrue(navBar.waitUntil(2_000) { navBar.languageButtonBackground("VI").a == 255 })
        return navBar.languageSelectionWatch()
    }

    private fun switcher(onSelect: String) = """
        <style>button { transition: none } .fade button { transition: background-color 150ms }</style>
        <div><nav><a href="/dashboard">Dashboard</a></nav><div id="box"></div><button aria-label="Collapse sidebar">x</button></div>
        <script>{
          const box = document.getElementById('box'), on = 'rgb(21, 93, 252)', off = 'rgba(0, 0, 0, 0)';
          const button = k => box.querySelector('[data-k=' + k + ']'), other = k => k === 'EN' ? 'VI' : 'EN';
          const paint = (k, color) => { button(k).style.backgroundColor = color; };
          const instant = k => { paint(other(k), off); paint(k, on); };
          const build = k => {
            box.innerHTML = ['EN', 'VI'].map(c => '<button data-k="' + c + '" onclick="pick(\'' + c + '\')">' + c + '</button>').join('');
            instant(k);
          };
          const rebuild = k => build(other(k));
          const fade = k => { box.className = 'fade'; instant(k); };
          const overlap = k => { paint(k, on); setTimeout(() => paint(other(k), off), 100); };
          window.pick = k => { $onSelect };
          build('EN');
        }</script>
    """

    private fun withPage(check: (Page) -> Unit) {
        Playwright.create().use { engine ->
            engine.chromium().launch().use { browser -> check(browser.newPage()) }
        }
    }

    /** Máy chủ trên loopback: mọi đường dẫn trả [html] ngay, `/api/rows` trả sau 1,5 giây. */
    private fun withServer(html: String, check: (URI) -> Unit) {
        val workers = Executors.newCachedThreadPool()
        val server = HttpServer.create(InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0)
        server.executor = workers
        fun respond(path: String, type: String, delayMs: Long, body: String) = server.createContext(path) { exchange ->
            workers.submit {
                if (delayMs > 0) LockSupport.parkNanos(delayMs * 1_000_000)
                val bytes = body.toByteArray()
                exchange.responseHeaders.add("Content-Type", type)
                exchange.sendResponseHeaders(200, bytes.size.toLong())
                exchange.responseBody.use { it.write(bytes) }
            }.get()
        }
        respond("/", "text/html; charset=utf-8", 0, html)
        respond("/api/rows", "text/plain", 1_500, "undefined")
        server.start()
        try {
            check(URI("http", null, server.address.address.hostAddress, server.address.port, "/", null, null))
        } finally {
            server.stop(0)
            workers.shutdownNow()
        }
    }

    private companion object {
        val EDGE_EN = EdgeDevicesPage.Tab.entries.map { it.en }
        val EDGE_VI = EdgeDevicesPage.Tab.entries.map { it.vi }
        val CLEAN = EdgeTabReport(emptyList(), emptyList())
        val LATE_PAGE = content("<td>1</td>", """<p id="late"></p><script>
            fetch('/api/rows').then(r => r.text()).then(t => { const p = document.getElementById('late'); p.textContent = t; p.style.width = '5000px'; });
        </script>""")

        fun content(cells: String, extra: String = "") =
            "<div><h1>Sự kiện AI</h1>$extra<table><tbody><tr>$cells</tr></tbody></table></div>"
    }
}
