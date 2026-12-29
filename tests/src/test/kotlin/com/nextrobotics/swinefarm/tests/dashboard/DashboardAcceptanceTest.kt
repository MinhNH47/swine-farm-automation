package com.nextrobotics.swinefarm.tests.dashboard

import com.nextrobotics.swinefarm.api.client.ApiCall
import com.nextrobotics.swinefarm.api.client.ConfiguredApiClient
import com.nextrobotics.swinefarm.api.client.FaceApiClient
import com.nextrobotics.swinefarm.api.client.MonitoringClient
import com.nextrobotics.swinefarm.api.client.VehicleApiClient
import com.nextrobotics.swinefarm.api.spec.DashboardSpec
import com.nextrobotics.swinefarm.api.spec.DashboardSpec.Pass
import com.nextrobotics.swinefarm.api.spec.FaceSpec.LogField
import com.nextrobotics.swinefarm.api.spec.MonitoringSpec
import com.nextrobotics.swinefarm.api.spec.VehicleLogSpec
import com.nextrobotics.swinefarm.api.spec.VehicleWhitelistSpec
import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.utils.TimeText
import com.nextrobotics.swinefarm.pages.common.AccessLogPage
import com.nextrobotics.swinefarm.pages.common.DashboardPage.Panel
import com.nextrobotics.swinefarm.pages.common.PpeResultsPage
import com.nextrobotics.swinefarm.pages.face.FaceAccessPage
import com.nextrobotics.swinefarm.pages.face.FaceLogPage
import com.nextrobotics.swinefarm.pages.fmon.MonitoringLogPage
import com.nextrobotics.swinefarm.pages.fmon.MonitoringPage
import com.nextrobotics.swinefarm.pages.fmon.MonitoringVideoPage
import com.nextrobotics.swinefarm.pages.vehicle.VehicleAccessPage
import com.nextrobotics.swinefarm.pages.vehicle.VehicleLogPage
import com.nextrobotics.swinefarm.tests.support.InstallationCheckpoints
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import java.nio.file.Path
import java.time.Instant
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Biểu đồ có số liệu từ lượt AI do dev giả lập hoặc phát video mẫu. */
@Tag("TCDASH")
@Tag("AccuracyAcceptanceCase")
class DashboardAcceptanceTest : DashboardTestSupport() {
    @Test
    @Tag("TCDASH_029")
    @DisplayName("TCDASH_029 Biểu đồ Biosecurity và tỉ lệ rửa xe, khử trùng, cách ly chỉ tính lượt Đạt hoặc Không đạt, khớp Access Log và API")
    fun TCDASH_029() {
        val day = duringDay(1)
        val names = dayLabels(day)
        val fields = devTexts(2, "SF_TCVEH_LOG_FIELDS", "tên trường kết quả rửa xe, khử trùng, cách ly", 3) ?: blocked(2, "chờ tên trường nhật ký xe")
        val values = devTexts(2, "SF_TCVEH_LOG_VALUES", "giá trị đạt, không đạt, không áp dụng", 3) ?: blocked(2, "chờ giá trị kết quả của nhật ký xe")
        val decimals = fixture(4, "SF_DASH_BIO_RATE_DECIMALS", "Cần số chữ số thập phân của tỉ lệ").toIntOrNull()
            ?: blocked(4, "SF_DASH_BIO_RATE_DECIMALS phải là số nguyên")
        val lines = devTexts(4, "SF_DASH_BIO_LABELS", "chú thích 2 đường khử trùng, cách ly", 2) ?: blocked(4, "chờ chữ 2 đường của biểu đồ")
        val plates = devTexts(3, "SF_DASH_BIO_PLATES", "biển số của 7 lượt A đến G", VehiclePass.entries.size) ?: blocked(3, "chờ biển số 7 lượt")
        val checkpoints = InstallationCheckpoints(Path.of(fixture(3, "SF_DASH_CHECKPOINTS", "Dev giả lập 7 lượt xe theo tín hiệu")), testId)
        fun tally(entries: List<VehicleLogSpec.Entry>, stage: Int, days: ClosedRange<LocalDate>): Tally {
            val results = entries.filter { entry -> entry.date?.let { it in days } == true }.map { it.value(fields[stage]) }
            return Tally(results.count { it == values[0] }, results.count { it == values[1] })
        }

        openWeekDashboard()
        assertEquals(names, dashboard.chartDates(Panel.BIO), "Bước 1: Bảy mốc của biểu đồ Biosecurity")
        val before = vehicleLog(2, day)
        val current = listOf(SPRAY, ISOLATION).map { tally(before, it, day..day) }
        val expected = listOf(SPRAY, ISOLATION).mapIndexed { index, stage ->
            current[index] + Tally(VehiclePass.entries.count { it.outcomes[stage] == true }, VehiclePass.entries.count { it.outcomes[stage] == false })
        }
        val rates = expected.map { it.rate(decimals) }
        fun shownRates(): List<String?>? = tooltip(Panel.BIO, 6, names.last())?.let { text -> lines.map { figure(text, it)?.replace(" ", "") } }
        if (current.any { it.total > 0 }) dashboard.waitUntil { shownRates() != null }
        val unchanged = unchangedRates(current, expected, decimals, shownRates()).map(lines::get)
        if (unchanged.isNotEmpty()) {
            blocked(3, "tỉ lệ ${unchanged.joinToString()} của hôm nay đã bằng tỉ lệ mong đợi trước khi giả lập, cần thêm lượt khác để thấy biểu đồ cập nhật")
        }
        val since = Instant.now().truncatedTo(ChronoUnit.SECONDS)
        clearNetwork()
        val started = signal(checkpoints, "vehicle-passes", 3, VehiclePass.entries.zip(plates) { pass, plate -> "${pass.name}: $plate, ${pass.plan}" })
        assertConfirmedWithin(4, started, UPDATE_LIMIT, "Tỉ lệ khử trùng, cách ly hôm nay chưa thành $rates trong 60 giây") {
            shownRates() == rates.map { "$it%" }
        }
        assertNoReload(4)

        val after = vehicleLog(5, day)
        val week = day.minusDays(6)..day
        val weekRates = fields.indices.map { tally(after, it, week).rate(decimals) }
        assertShownFigures(5, Panel.BIO, "Tỉ lệ đạt rửa xe, khử trùng, cách ly", weekRates.map { "$it%" })
        assertTrue(dashboard.lineChart(Panel.BIO) && dashboard.yTicks(Panel.BIO).let { ticks -> ticks.isNotEmpty() && ticks.all { it.endsWith("%") } },
            "Bước 6: Biểu đồ đường, trục tung phần trăm")
        assertEquals(lines.toSet(), dashboard.legendColors(Panel.BIO).keys, "Bước 6: Chú thích 2 đường")
        (6L downTo 0L).map { day.minusDays(it) }.forEachIndexed { index, date ->
            if (listOf(SPRAY, ISOLATION).all { tally(after, it, date..date).total == 0 }) {
                val text = dashboard.chartTooltip(Panel.BIO, index).joinToString(" ")
                assertTrue(!RATE_OR_NAN.containsMatchIn(text), "Bước 7: Mốc ${names[index]} không có lượt phải để trống, đang hiện $text")
            }
        }

        val passes = VehiclePass.entries.zip(plates) { pass, plate ->
            val entry = after.filter { it.time?.isBefore(since) == false && VehicleWhitelistSpec.samePlate(it.plate.orEmpty(), plate) }
            assertEquals(1, entry.size, "Bước 3: Số lượt ${pass.name} trong nhật ký")
            pass.outcomes.forEachIndexed { stage, outcome ->
                val value = entry.single().value(fields[stage])
                if (outcome == null) assertTrue(value !in values.take(2), "Bước 8: Lượt ${pass.name} không có kết quả ở ${fields[stage]}")
                else assertEquals(values[if (outcome) 0 else 1], value, "Bước 8: Lượt ${pass.name}, ${fields[stage]}")
            }
            pass to entry.single()
        }.toMap()
        assertNotEquals(values[2], passes.getValue(VehiclePass.G).value(fields[SPRAY]), "Bước 8: Kết quả khử trùng của lượt G phải là Unknown, không phải không áp dụng")
        assertVehicleRows(8, passes, day)

        val api = response(9)
        assertSeriesPoint(9, "SF_DASH_BIO_SERIES", Panel.BIO.en, names.last(), rates.map { it?.toBigDecimal() }, api, decimals)
        assertDevNumbers(9, "SF_DASH_BIO_RATE_FIELDS", "tỉ lệ đạt rửa xe, khử trùng, cách ly",
            weekRates.map { present(it, "Bước 9: Thiếu tỉ lệ 7 ngày").toBigDecimal() }, api, decimals)
        finishWithBlockers()
    }

    @Test
    @io.qameta.allure.Issue("BUG-101")
    @io.qameta.allure.Issue("BUG-067")
    @Tag("TCDASH_030")
    @DisplayName("TCDASH_030 Xác minh biểu đồ \"PPE Compliance\": mỗi mốc 1 cột chồng Đạt (lượt Compliant) và Vi phạm (lượt Violation), kèm tỉ lệ đạt trung bình của khoảng đang chọn; lượt không xác định không tính; tự cập nhật trong tối đa 60 giây không cần F5; khớp Access Log của PPE Compliance và API.")
    fun TCDASH_030() {
        val day = duringDay(1)
        val names = dayLabels(day)
        val labels = devTexts(1, "SF_DASH_PPE_LABELS", "chú thích Đạt, Vi phạm của PPE Compliance", 2) ?: blocked(1, "chờ chú thích biểu đồ PPE")
        val statuses = PPE_RESULTS
        val checkpoints = InstallationCheckpoints(Path.of(fixture(2, "SF_DASH_CHECKPOINTS", "Dev phát video mẫu theo tín hiệu")), testId)
        openWeekDashboard()
        val initial = tooltipCounts(1, Panel.PPE, labels, names, 6)
        val expected = listOf(initial[0] + 1, initial[1] + 1)

        openNewTab()
        val results = PpeResultsPage()
        results.navigate(PpeResultsPage.PATH)
        assertTrue(results.waitForRecent(OPEN_LIMIT), "Bước 2: Trang PPE Compliance có khối Recent PPE results")
        val shown = results.recent(statuses).toSet()
        val since = Instant.now().truncatedTo(ChronoUnit.SECONDS)
        checkpoints.request("ppe-video", listOf("1 công nhân mặc đủ bộ", "1 công nhân thiếu ủng", "1 công nhân bị che khuất nửa người"))
        var fresh = emptyList<PpeResultsPage.Recent>()
        if (!results.waitUntil(VIDEO_LIMIT) {
                fresh = results.recent(statuses) - shown
                fresh.size >= statuses.size
            }) blocked(2, "Chưa thấy đủ 3 lượt sau khi báo dev phát video mẫu")
        val started = System.nanoTime()
        assertEquals(statuses.sorted(), fresh.map { it.status }.sorted(), "Bước 2: Kết quả của 3 lượt")

        switchToTab(0)
        clearNetwork()
        assertTrue(observedWithin(started, UPDATE_LIMIT) { counts(Panel.PPE, labels, names, 6) == expected },
            "Bước 3: Cột hôm nay chưa thành $expected trong 60 giây")
        assertNoReload(3)
        val colors = dashboard.legendColors(Panel.PPE)
        val passed = present(colors[labels[0]], "Bước 3: Thiếu màu lượt đạt")
        assertTrue(passed.g > maxOf(passed.r, passed.b) && colors[labels[1]]?.isRed == true, "Bước 3: Đạt màu xanh, Vi phạm màu đỏ")
        val week = names.indices.map { tooltipCounts(4, Panel.PPE, labels, names, it) }
        val average = Tally(week.sumOf { it[0] }, week.sumOf { it[1] }).rate(1)
        assertShownFigures(4, Panel.PPE, "Tỉ lệ đạt trung bình", listOf("$average%"))

        switchToTab(1)
        results.openLog()
        val rows = dayRows(5, results, day)
        val until = Instant.now().truncatedTo(ChronoUnit.SECONDS)
        assertEquals(expected, listOf(COMPLIANT, VIOLATION).map { status -> rows.count { it["PPE STATUS"] == status } }, "Bước 5: Số lượt của hôm nay ở Access Log")
        assertPpeApi(6, since, until, rows)
        switchToTab(0)
        assertSeriesPoint(7, "SF_DASH_PPE_SERIES", Panel.PPE.en, names.last(), expected, response(7))
        finishWithBlockers()
    }

    @Test
    @Tag("TCDASH_031")
    @DisplayName("TCDASH_031 Face Monitoring cộng lượt của cả Face Monitoring và FaceID trong 60 giây, tổng Denied khớp 7 mốc, 2 nhật ký và API")
    fun TCDASH_031() {
        val day = duringDay(1)
        val names = dayLabels(day)
        val checkpoints = InstallationCheckpoints(Path.of(fixture(2, "SF_DASH_CHECKPOINTS", "Dev cho người đi qua camera theo tín hiệu")), testId)
        openWeekDashboard()
        val initial = tooltipCounts(1, Panel.FACE, FACE_LABELS, names, 6)
        val expected = listOf(initial[0] + 2, initial[1] + 1, initial[2] + 1)
        val since = Instant.now().truncatedTo(ChronoUnit.SECONDS)
        clearNetwork()
        val started = signal(checkpoints, "face-passes", 2, listOf(
            "Camera Face Monitoring: người A có hồ sơ Active, người B chưa đăng ký, người C có hồ sơ và đeo khẩu trang, lần lượt từng người",
            "Camera FaceID: người A",
        ))
        assertConfirmedWithin(3, started, UPDATE_LIMIT, "Cột hôm nay chưa thành $expected trong 60 giây") {
            counts(Panel.FACE, FACE_LABELS, names, 6) == expected
        }
        assertNoReload(3)
        val colors = dashboard.legendColors(Panel.FACE)
        val (approved, denied, unknown) = FACE_LABELS.map { present(colors[it], "Bước 4: Thiếu chú thích $it") }
        assertTrue(approved.g > maxOf(approved.r, approved.b) && denied.isRed && unknown.r > unknown.g && unknown.g > unknown.b,
            "Bước 4: Approved xanh, Denied đỏ, Unknown cam")
        val total = names.indices.sumOf { tooltipCounts(4, Panel.FACE, FACE_LABELS, names, it)[1] }
        assertDeniedTotal(4, total)

        val monitored = monitoringPasses(6, since)
        val entered = faceIdPasses(6, since)
        assertPasses(6, monitored, FACE_LABELS, "Face Monitoring")
        assertPasses(6, entered, FACE_LABELS.take(1), "FaceID Access Control")
        navBar.clickMenu("Face Monitoring")
        val monitoring = MonitoringPage()
        assertTrue(monitoring.waitForTitle(MonitoringPage.TITLE, OPEN_LIMIT), "Bước 5: Trang Face Monitoring")
        devTexts(2, "SF_TCFMON_TYPES", "2 nhãn Loại của khối Recent recognitions", 2)?.let { types ->
            val clocks = MonitoringVideoPage().recent(types).map { it.key[1] }
            assertTrue(monitored.orEmpty().all { TimeText.vietnamLines(it.at).last() in clocks }, "Bước 2: Recent recognitions phải có đủ 3 lượt")
        }
        monitoring.openLog()
        assertRows(5, MonitoringLogPage(), "RESULT", day, monitored)
        navBar.clickMenu("FaceID Access Control")
        val faceId = FaceAccessPage()
        assertTrue(faceId.waitForTitle(FaceAccessPage.TITLE_EN, OPEN_LIMIT), "Bước 5: Trang FaceID Access Control")
        faceId.openTab(FaceAccessPage.Tab.LOG)
        assertRows(5, FaceLogPage(), FaceLogPage.STATUS, day, entered)
        assertSeriesPoint(7, "SF_DASH_FACE_SERIES", Panel.FACE.en, names.last(), expected, response(7))
        finishWithBlockers()
    }

    /** Tổng lượt Denied hiện cạnh chữ Denied. Có số đúng ở chỗ khác trong khối thì ghi blocker, vì chưa biết đó có phải tổng Denied không. */
    private fun assertDeniedTotal(step: Int, total: Int) {
        fun shown() = numberOfLabel(dashboard.textOutsideChart(Panel.FACE), DENIED, grouped(total))
        dashboard.waitUntil { shown() == ShownNumber.RIGHT }
        val result = shown()
        assertTrue(result != ShownNumber.WRONG, "Bước $step: Tổng số lượt Denied kèm biểu đồ phải là ${grouped(total)}, khối đang hiện ${dashboard.textOutsideChart(Panel.FACE)}")
        if (result == ShownNumber.UNCLEAR) block("Bước $step cần dev chỉ rõ chỗ hiện tổng Denied: có số ${grouped(total)} trong khối nhưng không chắc là số cạnh chữ Denied")
    }

    /** Lượt xe của TC; [outcomes] theo thứ tự rửa xe, khử trùng, cách ly, null là bước không có kết quả Đạt hay Không đạt. */
    private enum class VehiclePass(val plan: String, vararg val outcomes: Boolean?) {
        A("xe tải đã đăng ký, rửa xe đạt, khử trùng đủ, cách ly đủ", true, true, true),
        B("xe tải đã đăng ký, rửa xe đạt, khử trùng đủ, cách ly thiếu", true, true, false),
        C("xe tải đã đăng ký, rửa xe đạt, khử trùng thiếu, dừng trước khu cách ly", true, false, null),
        D("xe máy đã đăng ký, rửa xe đạt", true, null, null),
        E("xe tải biển chưa đăng ký", null, null, null),
        F("xe tải đã đăng ký nhưng quá Hiệu lực đến", null, null, null),
        G("xe tải đã đăng ký, rửa xe đạt, khử trùng không đủ điều kiện giám sát (Unknown), dừng trước khu cách ly", true, null, null),
    }

    /** Nhật ký xe đủ 7 ngày tính tới [day]. */
    private fun vehicleLog(step: Int, day: LocalDate): List<VehicleLogSpec.Entry> {
        fun read(limit: Int): ApiResult = VehicleApiClient(tokenOf()).use { it.log(limit) }.also {
            assertEquals(200, it.status, "Bước $step: GET ${VehicleApiClient.LOG}?limit=$limit")
        }
        val first = read(LOG_PAGE)
        val total = VehicleLogSpec.total(first) ?: 0
        val entries = VehicleLogSpec.entries(if (total > LOG_PAGE) read(total) else first)
        val days = entries.map { it.date ?: blocked(step, "chưa nhận ra giờ lượt trong nhật ký xe") }
        if (entries.size < total && days.all { it >= day.minusDays(6) }) {
            blocked(step, "nhật ký xe chưa trả đủ 7 ngày: ${entries.size}/$total lượt")
        }
        return entries
    }

    private fun assertVehicleRows(step: Int, passes: Map<VehiclePass, VehicleLogSpec.Entry>, day: LocalDate) {
        navBar.clickMenu("Vehicle Access Control")
        val vehicle = VehicleAccessPage()
        assertTrue(vehicle.waitForTitle(VehicleAccessPage.TITLE_EN, OPEN_LIMIT), "Bước $step: Trang Vehicle Access Control")
        vehicle.openTab(VehicleAccessPage.Tab.LOG)
        val rows = dayRows(step, VehicleLogPage(), day)
        val shown = passes.mapValues { (pass, entry) ->
            val time = entry.time?.let(TimeText::vietnamLines).orEmpty().joinToString(" ")
            present(rows.singleOrNull { VehicleWhitelistSpec.mentions(it[VehicleLogPage.PLATE].orEmpty(), entry.plate.orEmpty()) && it[VehicleLogPage.TIME] == time },
                "Bước $step: Access Log thiếu dòng của lượt ${pass.name}")
        }
        assertEquals("–", shown.getValue(VehiclePass.D)[VehicleLogPage.DISINFECTION], "Bước $step: DISINFECTION của xe máy")
        listOf(VehiclePass.E, VehiclePass.F).forEach {
            assertEquals("Not Performed", shown.getValue(it)[VehicleLogPage.COMPLIANCE], "Bước $step: COMPLIANCE của lượt ${it.name}")
        }
        val spray = devText(step, "SF_DASH_BIO_SPRAY_COLUMN", "tên cột kết quả khử trùng ở Access Log")
        if (spray != null) assertCells(step, VehiclePass.G, shown.getValue(VehiclePass.G), mapOf(spray to UNKNOWN))
        val extra = devTexts(step, "SF_TCVEH_EN_LOG_EXTRA", "tên cột kết quả rửa xe, cách ly, người quyết định", 3)
        val outcomes = devTexts(step, "SF_TCVEH_EN_OUTCOMES", "chữ đạt, không đạt, không áp dụng", 3) ?: return
        val columns = listOf(extra?.get(0), spray, extra?.get(1))
        listOf(VehiclePass.A, VehiclePass.B, VehiclePass.C).forEach { pass ->
            val expected = columns.zip(pass.outcomes.toList()).mapNotNull { (column, passed) ->
                if (column == null || passed == null) null else column to outcomes[if (passed) 0 else 1]
            }.toMap()
            assertCells(step, pass, shown.getValue(pass), expected)
        }
    }

    private fun assertCells(step: Int, pass: VehiclePass, row: Map<String, String>, expected: Map<String, String>) =
        assertEquals(emptyList<String>(), cellMismatches(row, expected), "Bước $step: Kết quả từng bước của lượt ${pass.name} ở Access Log")

    /** Các dòng ngày [day] của bảng nhật ký (mới nhất trước), đọc hết các trang có ngày này; tên cột viết hoa. */
    private fun dayRows(step: Int, table: AccessLogPage, day: LocalDate): List<Map<String, String>> {
        assertTrue(table.waitForRows(OPEN_LIMIT), "Bước $step: Bảng Access Log có dòng")
        val found = mutableListOf<Map<String, String>>()
        while (true) {
            val rows = table.rows().map { row -> row.cells.entries.associate { (column, lines) -> column.uppercase() to lines.joinToString(" ") } }
            val ofDay = rows.filter { DATE_LABEL.format(day) in it["TIME"].orEmpty() }
            found += ofDay
            if (ofDay.size < rows.size || !table.nextPageEnabled()) return found
            assertTrue(table.openNextPage(), "Bước $step: Mở trang tiếp của Access Log")
        }
    }

    private fun assertPpeApi(step: Int, since: Instant, until: Instant, rows: List<Map<String, String>>) {
        val result = ConfiguredApiClient(tokenOf()).use { it.send(ApiCall("GET", PPE_LOG, null)) }
        assertEquals(200, result.status, "Bước $step: GET $PPE_LOG")
        val fields = devTexts(step, "SF_TCPPE_LOG_FIELDS", "7 trường của nhật ký PPE", 7) ?: return
        val values = devTexts(step, "SF_TCPPE_STATUS_VALUES", "giá trị đạt, vi phạm, không xác định", 3) ?: return
        val passes = passesSince(step, result, since, fields[2], fields[4]).filter { it.at.epochSecond <= until.epochSecond }
        assertPasses(step, passes, values, "PPE")
        val labels = values.map { it.lowercase() }.zip(PPE_RESULTS).toMap()
        assertEquals(3, labels.size, "Bước $step: ba trạng thái API riêng biệt")
        val api = passes.groupingBy { labels.getValue(it.result.lowercase()) }.eachCount()
        assertEquals(api, ppeLogCounts(rows, since, until), "Bước $step: số lượt từng trạng thái PPE trên Access Log và API")
    }

    /** null khi dev chưa cung cấp tên trường; response vẫn được kiểm. */
    private fun monitoringPasses(step: Int, since: Instant): List<Pass>? {
        val result = MonitoringClient(tokenOf()).use { it.logPage() }
        assertEquals(200, result.status, "Bước $step: GET nhật ký Face Monitoring")
        val names = devText(step, "SF_TCFMON_LOG_FIELDS", "7 trường của nhật ký Face Monitoring") ?: return null
        val entries = MonitoringSpec.entries(result, names) ?: blocked(step, "nhật ký Face Monitoring không khớp SF_TCFMON_LOG_FIELDS")
        return entries.filter { !it.at.isBefore(since) }.map { Pass(it.at, it.result) }
    }

    private fun faceIdPasses(step: Int, since: Instant): List<Pass>? {
        val result = FaceApiClient(tokenOf()).use { it.accessLog(100) }
        assertEquals(200, result.status, "Bước $step: GET nhật ký FaceID")
        val names = devTexts(step, "SF_TCFACE_LOG_FIELDS", "8 trường của nhật ký FaceID", LogField.entries.size) ?: return null
        return passesSince(step, result, since, names[LogField.TIME.ordinal], names[LogField.STATUS.ordinal])
    }

    private fun passesSince(step: Int, result: ApiResult, since: Instant, timeField: String, resultField: String): List<Pass> =
        (DashboardSpec.passes(result, timeField, resultField) ?: blocked(step, "không đọc được danh sách hoặc giờ của lượt ở trường $timeField"))
            .filter { !it.at.isBefore(since) }

    private fun assertPasses(step: Int, passes: List<Pass>?, results: List<String>, log: String) {
        if (passes == null) return
        assertEquals(results.map(String::lowercase).sorted(), passes.map { it.result.lowercase() }.sorted(),
            "Bước $step: Các lượt vừa qua ở nhật ký $log")
    }

    /** Mỗi lượt của API có đúng 1 dòng cùng giờ và cùng kết quả trên bảng. */
    private fun assertRows(step: Int, table: AccessLogPage, column: String, day: LocalDate, passes: List<Pass>?) {
        val rows = dayRows(step, table, day)
        passes?.forEach { pass ->
            val time = TimeText.vietnamLines(pass.at)
            val shown = rows.filter { row -> time.all { it in row["TIME"].orEmpty() } }.map { it[column].orEmpty().lowercase() }
            assertTrue(pass.result.lowercase() in shown, "Bước $step: Access Log thiếu lượt ${pass.result} lúc ${time.last()}")
        }
    }

    private fun counts(panel: Panel, labels: List<String>, names: List<String>, index: Int): List<Int>? {
        val text = tooltip(panel, index, names[index]) ?: return null
        return labels.map { count(text, it) ?: return null }
    }

    private fun tooltipCounts(step: Int, panel: Panel, labels: List<String>, names: List<String>, index: Int): List<Int> =
        present(counts(panel, labels, names, index), "Bước $step: Tooltip ${panel.en} mốc ${names[index]} thiếu ${labels.joinToString()}")

    companion object {
        private const val DENIED = "Denied"
        private const val UNKNOWN = "Unknown"
        private const val SPRAY = 1
        private const val ISOLATION = 2
        private const val LOG_PAGE = 200
        private const val VIDEO_LIMIT = 600_000L
        private const val COMPLIANT = "Compliant"
        private const val VIOLATION = "Violation"
        internal val PPE_RESULTS = listOf(COMPLIANT, VIOLATION, "Unknown")
        private const val PPE_LOG = "/api/pig-counting/ppe-events?limit=100"
        private val RATE_OR_NAN = Regex("""\d\s*%|NaN""")
    }
}
