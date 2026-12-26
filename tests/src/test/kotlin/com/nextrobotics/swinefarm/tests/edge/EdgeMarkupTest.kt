package com.nextrobotics.swinefarm.tests.edge

import com.nextrobotics.swinefarm.pages.common.EdgeDevicesPage
import com.nextrobotics.swinefarm.pages.common.EdgeDevicesPage.Metric
import com.nextrobotics.swinefarm.pages.common.EdgeServicesPage
import com.nextrobotics.swinefarm.tests.support.leftOf
import com.nextrobotics.swinefarm.tests.support.withMarkup
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

/** Kiểm page object Edge Devices trên HTML tự viết, không mở web, không dùng tài khoản. */
class EdgeMarkupTest {
    @Test
    @DisplayName("Tìm được nút xuất số liệu dù là nút chữ, liên kết hay chỉ có icon")
    fun findsExportControls() {
        fun found(control: String): List<String> {
            var controls = emptyList<String>()
            withMarkup(edgePage(control)) { controls = EdgeDevicesPage(it).exportControls() }
            return controls
        }
        assertAll(
            { assertEquals(emptyList<String>(), found("<button>View all services</button>"), "không có nút xuất") },
            { assertEquals(emptyList<String>(), found("""<button style="display:none">Export</button>"""), "nút ẩn không tính") },
            { assertEquals(1, found("<button>Export CSV</button>").size, "nút chữ") },
            { assertEquals(1, found("""<a href="/x" title="Xuất số liệu">x</a>""").size, "liên kết có tên VI") },
            { assertEquals(1, found("""<a href="/x" download>Số liệu</a>""").size, "liên kết tải tệp") },
            { assertEquals(1, found("""<button><svg class="lucide lucide-download" width="16" height="16"></svg></button>""").size, "nút chỉ có icon") },
        )
    }

    @Test
    @DisplayName("Phần trăm ổ đĩa ở bên phải tên và có thanh")
    fun readsDiskGauge() {
        fun disk(row: String, bar: String) = edgePage("""<section><h2>Disks</h2><div style="width:400px">
            <div style="display:flex;$row"><p class="text-sm font-medium">Deployment disk <span class="font-mono">nvme0n1</span></p><span>41%</span></div>
            $bar</div></section>""")
        val bar = """<div class="rounded-full" style="height:8px"><div class="rounded-full" style="height:8px;width:41%"></div></div>"""
        withMarkup(disk("justify-content:space-between", bar)) {
            val gauge = EdgeDevicesPage(it).diskGauge(Metric.DEPLOYMENT)
            assertTrue(leftOf(gauge.label, gauge.percent) && gauge.hasBar, "bố cục đúng")
        }
        withMarkup(disk("flex-direction:column", "")) {
            val gauge = EdgeDevicesPage(it).diskGauge(Metric.DEPLOYMENT)
            assertAll(
                { assertFalse(leftOf(gauge.label, gauge.percent), "phần trăm nằm dưới tên") },
                { assertFalse(gauge.hasBar, "thiếu thanh") },
            )
        }
    }

    @Test
    @DisplayName("Đọc màu chấm trong nhãn trạng thái dịch vụ")
    fun readsStatusDot() {
        fun green(color: String): Boolean {
            var green = false
            withMarkup(servicesTable("""<span><span style="display:inline-block;width:6px;height:6px;background:$color"></span>Running</span>""")) { page ->
                green = EdgeServicesPage(page).dotColors(PPE).any { it.isGreen }
            }
            return green
        }
        assertTrue(green("#00C950"), "chấm xanh")
        assertFalse(green("#9CA3AF"), "chấm xám")
    }

    @Test
    @DisplayName("Icon Restart của tài khoản chỉ xem: ẩn, khóa thật hay chỉ mờ đi")
    fun findsClickableRestart() {
        fun opens(action: String, above: Int = 0): Boolean {
            var opened = false
            withMarkup("""<div style="height:${above}px"></div>""" + servicesTable("Running", action) + DIALOG) { opened = EdgeServicesPage(it).rowActionOpensConfirmation(PPE) }
            return opened
        }
        assertAll(
            { assertFalse(opens(""), "không có icon") },
            { assertFalse(opens("""<button title="Restart" disabled onclick="$OPEN"><svg width="16" height="16"></svg></button>"""), "icon bị khóa") },
            { assertFalse(opens("""<svg width="16" height="16"></svg>"""), "chỉ còn hình") },
            { assertTrue(opens("""<button title="Restart" onclick="$OPEN"><svg width="16" height="16"></svg></button>"""), "icon bấm được") },
            { assertTrue(opens("""<button title="Restart" aria-disabled="true" style="opacity:.4" onclick="$OPEN">R</button>"""), "chỉ mờ đi") },
            { assertTrue(opens("""<svg width="16" height="16" onclick="$OPEN"><rect width="16" height="16"/></svg>"""), "hình bấm được, không phải nút") },
            { assertTrue(opens("""<button title="Restart" onclick="$OPEN">R</button>""", above = 1_500), "dòng nằm dưới vùng đang nhìn thấy") },
        )
    }

    @Test
    @DisplayName("Bảng thiếu dòng của dịch vụ thì trả null ngay, không chờ dòng hiện ra")
    fun readsMissingRowWithoutWaiting() = withMarkup(servicesTable("Running")) {
        val page = EdgeServicesPage(it)
        val started = System.nanoTime()
        assertNull(page.rowOrNull("Đếm heo"), "không có dòng")
        assertTrue(System.nanoTime() - started < 5_000_000_000L, "không chờ")
        assertEquals(page.rowData(PPE), page.rowOrNull(PPE), "có dòng thì đọc như rowData")
    }

    private fun edgePage(content: String) = """<div><div><div><h1>Edge Devices</h1><p>Máy Edge</p></div>
        <div><span>Updated 14:05:10</span><button>Refresh</button></div></div>$content</div>"""

    private fun servicesTable(status: String, actions: String = "") = """<table><tbody><tr><th colspan="7">AI</th></tr>
        <tr><td><p>$PPE</p><p class="font-mono">ai_camera_ppe</p></td><td>$status</td><td>2 h</td><td>0</td><td>1%</td><td>1 GB</td><td>$actions</td></tr>
        </tbody></table>"""

    private companion object {
        const val PPE = "Tuân thủ PPE"
        const val OPEN = "document.getElementById('box').hidden=false"
        const val DIALOG = """<div id="box" role="dialog" hidden>Restart Tuân thủ PPE?</div>"""
    }
}
