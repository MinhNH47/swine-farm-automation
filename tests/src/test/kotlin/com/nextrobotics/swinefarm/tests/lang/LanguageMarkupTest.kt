package com.nextrobotics.swinefarm.tests.lang

import com.microsoft.playwright.Page
import com.microsoft.playwright.Playwright
import com.nextrobotics.swinefarm.core.utils.CssColor.PairWatch
import com.nextrobotics.swinefarm.core.utils.NetworkRecorder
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
        withSlowApi { url ->
            val opened = System.nanoTime()
            page.navigate(url)
            assertFalse(layout.hasBrokenTranslation(), "Dữ liệu chưa về nên chưa thấy lỗi")
            assertFalse(recorder.isApiQuietSince(opened, 0), "Còn request chờ response")
            assertTrue(layout.waitUntil(10_000) { recorder.isApiQuietSince(opened, 500) })
            assertTrue(layout.hasBrokenTranslation() && layout.hasHorizontalScroll(), "Lỗi hiện sau khi API trả về được thấy")
        }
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

    private fun content(cells: String, extra: String = "") =
        "<div><h1>Sự kiện AI</h1>$extra<table><tbody><tr>$cells</tr></tbody></table></div>"

    private fun withPage(check: (Page) -> Unit) {
        Playwright.create().use { engine ->
            engine.chromium().launch().use { browser -> check(browser.newPage()) }
        }
    }

    /** Máy chủ trên loopback: trang hiện tiêu đề ngay, `/api/rows` trả sau 1,5 giây. */
    private fun withSlowApi(check: (String) -> Unit) {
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
        respond("/", "text/html; charset=utf-8", 0, content("<td>1</td>", """<p id="late"></p><script>
            fetch('/api/rows').then(r => r.text()).then(t => { const p = document.getElementById('late'); p.textContent = t; p.style.width = '5000px'; });
        </script>"""))
        respond("/api/rows", "text/plain", 1_500, "undefined")
        server.start()
        try {
            check(URI("http", null, server.address.address.hostAddress, server.address.port, "/", null, null).toString())
        } finally {
            server.stop(0)
            workers.shutdownNow()
        }
    }
}
