package com.nextrobotics.swinefarm.tests.compat

import com.nextrobotics.swinefarm.core.config.*
import com.nextrobotics.swinefarm.pages.camera.*
import com.nextrobotics.swinefarm.pages.common.*
import com.nextrobotics.swinefarm.pages.common.NavBarPage.Companion.ADMIN_MENU_COUNT
import com.nextrobotics.swinefarm.pages.common.NavBarPage.Companion.MENU_EN
import com.nextrobotics.swinefarm.pages.common.NavBarPage.Companion.MENU_VI
import com.nextrobotics.swinefarm.pages.events.EventsPage
import com.nextrobotics.swinefarm.pages.user.UserManagementPage
import com.nextrobotics.swinefarm.pages.face.FaceLogPage
import com.nextrobotics.swinefarm.tests.support.AppTest
import com.nextrobotics.swinefarm.tests.support.near
import org.junit.jupiter.api.*
import org.junit.jupiter.api.Assertions.assertTrue
import org.opentest4j.TestAbortedException
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Tag("TCCOMPAT")
@Tag("HappyCase")
class CompatibilityTest : AppTest() {
    override val captureSessionArtifacts = false
    private val view = CompatibilityPage()
    private val layout = LayoutPage()
    private val wall = CameraWallPage()
    private val pig = PigCountingHistoryPage()
    private val face = FaceLogPage()
    private val gaps = mutableListOf<String>()
    private var mobile = false
    private lateinit var environment: String

    override fun browserTarget(profile: DeviceProfile): BrowserTarget {
        if (!EnvConfig.boolean("SF_TCCOMPAT_QA", false)) blocked("chỉ chạy trên QA riêng")
        mobile = profile.isMobile
        if (mobile) {
            environment = "giả lập $profile"
            return BrowserTarget(profile.engine)
        }
        val selection = Compatibility.select(EnvConfig.optional("SF_TCCOMPAT_TARGET").orEmpty(),
            testId.takeLast(3).toInt() in 4..6)
        environment = "$selection"
        log.info("Yêu cầu {}", environment)
        return selection.verifiedTarget()
    }

    private fun verify(step: Int, result: Boolean, what: String) =
        assertTrue(result, "Bước $step: $what ($environment)")

    private fun independent(check: () -> Unit) {
        try {
            check()
        } catch (missing: TestAbortedException) {
            gaps += missing.message.orEmpty()
        }
    }

    private fun finish() {
        if (gaps.isNotEmpty()) blocked("partial " + gaps.joinToString())
    }

    private fun login(w: Int = 1440, h: Int = 900) {
        view.setViewport(w, h)
        val admin = credentialsOf(Role.SYSTEM_ADMIN)
        loginPage.open()
        log.info("{} / {} / {} / {}", environment, view.browserInfo(), view.dimensions(), System.getProperty("os.name"))
        verify(1, layout.viewportMatches(w, h), "viewport CSS ${w}x$h")
        loginPage.fillUsername(admin.username)
        loginPage.fillPassword(admin.password)
        val start = System.nanoTime()
        loginPage.submitByClick()
        verify(1, view.waitForPath("/", LIMIT) &&
            view.waitUntil { ready(0) } && elapsed(start) <= LIMIT, "Dashboard / trong 10 giây")
        verify(1, view.localStorageItem("cpf_lang") == "en", "EN")
        if (!mobile) verify(1, navBar.waitForSidebar() && navBar.menuNames() == MENU_EN, "12 mục EN")
    }

    private fun ready(i: Int): Boolean {
        if (layout.titleText() != titles[i]) return false
        return when (i) {
            HOME -> DashboardPage().run {
                subtitle() && DashboardPage.LABELS.all(layout::contentHasText) &&
                    panelBoxes().all { it != null }
            }
            EVENTS -> EventsPage().run { isTableVisible() && summaryValues().isNotEmpty() }
            WALL -> wall.gridVisible() && wall.tileCount() > 0
            PLAYBACK -> CameraPlaybackPage().blocks().let {
                it.camera != null && it.date != null && it.timeline != null && it.player != null
            }
            CAMERAS -> CameraManagementPage().run { addVisible() && isCameraTableVisible() && total() != null }
            EDGE -> EdgeDevicesPage().overviewDataVisible()
            USERS -> UserManagementPage().showsUserData() && view.tableVisible() && view.summaryVisible()
            FACE -> view.tabsPresent(LOG, REGISTRATION) && view.summaryVisible()
            MONITOR -> view.tabsPresent(LOG) && layout.contentHasText("Sightings Today")
            VEHICLE -> view.tabsPresent(LOG, "Vehicle Registration") && view.summaryVisible()
            PIG -> view.tabsPresent(PigCountingHistoryPage.HISTORY) && layout.contentHasText("Counting Section")
            PPE -> view.tabsPresent(LOG, "PPE Verification") && view.summaryVisible()
            else -> false
        }
    }

    private fun drawer(step: Int) {
        verify(step, navBar.mobileMenuVisible(), "nút ≡")
        navBar.tapMobileMenu()
        verify(step, view.waitUntil { navBar.mobileSidebarVisible() && navBar.menuNames() == MENU_EN },
            "mở đủ $ADMIN_MENU_COUNT mục")
    }

    private fun visit(i: Int, step: Int, direct: Boolean = false, opened: Boolean = false) {
        val path = routes[i]
        val name = MENU_EN[i]
        val where = "$name $path"
        if (mobile && !opened) drawer(step)
        val start = System.nanoTime()
        when {
            direct -> view.navigate(path)
            mobile -> navBar.tapMenu(name)
            else -> navBar.clickMenu(name, settleMs = 0)
        }
        verify(step, view.waitUntil(LIMIT) { view.currentPath() == path && ready(i) && view.settled() } &&
            view.currentPath() == path && (direct || elapsed(start) <= LIMIT), "$where đủ nội dung")
        if (mobile) verify(step, view.waitUntil { !navBar.mobileSidebarVisible() }, "$where tự đóng sidebar")
        if (direct || mobile) verify(step, !view.hasHorizontalScroll() && view.sectionsFit(false, false),
            "$where không tràn hay chồng khối")
    }

    @Test @Tag("TCCOMPAT_001")
    @DisplayName("TCCOMPAT_001 Đăng nhập, chuyển trang, đổi ngôn ngữ và đăng xuất")
    fun TCCOMPAT_001() {
        login()
        routes.indices.forEach { i ->
            visit(i, 2)
            verify(2, consoleErrors().isEmpty() && pageErrors().isEmpty(), "${MENU_EN[i]} ${routes[i]} Console")
        }
        val document = view.documentIdentity()
        for ((code, names) in listOf("VI" to MENU_VI, "EN" to MENU_EN)) {
            navBar.clickLanguage(code)
            verify(3, view.waitUntil(1000) { navBar.menuNames() == names } &&
                document == view.documentIdentity(), "$code không reload")
        }
        navBar.collapse()
        val icons = navBar.menuIconShapes()
        verify(4, navBar.isCollapsed() && navBar.visibleMenuLabels().all(String::isBlank) && icons.size == ADMIN_MENU_COUNT && icons.none(String::isBlank), "thanh icon")
        navBar.expand()
        verify(4, !navBar.isCollapsed() && navBar.visibleMenuLabels() == MENU_EN, "mở lại đủ chữ")
        navBar.logout()
        verify(5, view.waitForPath("/login") && view.tokenAbsent(), "đăng xuất và xóa khóa phiên")
        verify(5, consoleErrors().isEmpty() && pageErrors().isEmpty(), "Console toàn phiên")
    }

    @Test @Tag("TCCOMPAT_004")
    @DisplayName("TCCOMPAT_004 Bố cục, cuộn bảng và hộp thoại 1366×768")
    fun TCCOMPAT_004() = compact(1366, 768)

    @Test @Tag("TCCOMPAT_006")
    @DisplayName("TCCOMPAT_006 Bố cục, cuộn bảng và hộp thoại 1440×900")
    fun TCCOMPAT_006() = compact(1440, 900)

    private fun compact(w: Int, h: Int) {
        login(w, h)
        routes.indices.forEach { i ->
            visit(i, 1, direct = true)
            val where = "${MENU_EN[i]} ${routes[i]}"
            verify(1, view.scrollAndCheckControls() && !view.hasHorizontalScroll(), "$where chữ và nút suốt trang")
        }
        visit(CAMERAS, 2, direct = true)
        val cameras = CameraManagementPage()
        verify(2, view.waitUntil { cameras.total() != null } && view.scrollTable() && !view.hasHorizontalScroll(),
            "cuộn riêng bảng camera")
        val before = cameras.total()
        val wizard = view.onSameTab(::CameraWizardPage)
        cameras.openAdd()
        verify(3, view.waitUntil { wizard.isOpen() && wizard.fitsWithFooter() }, "biên hộp, Cancel và Next Step")
        wizard.cancel()
        verify(3, view.waitUntil { !wizard.isOpen() }, "đóng hộp")
        view.reload()
        verify(3, before != null && view.waitUntil { cameras.total() == before }, "không tạo camera")
        visit(PPE, 4, direct = true)
        if (!view.selectPpe(setting("PPE_ZONE", 4), setting("PPE", 4))) blocked("Bước 4–5: thiếu camera PPE Online")
        for ((step, name, save) in listOf(Triple(4, "Uniform colours", "Save"), Triple(5, "Work zone", "Save zone"))) {
            view.press(name)
            verify(step, view.waitUntil { view.dialogVisible() && view.dialogFits() }, "$name vừa màn hình")
            if (step == 4) verify(step, view.scrollDialog(), "cuộn thân hộp")
            verify(step, view.footerAvailable(listOf("Close", save)), "$name Close và $save")
            view.closeDialog()
            verify(step, view.waitUntil { !view.dialogVisible() }, "đóng $name")
        }
    }

    @Test @Tag("TCCOMPAT_005")
    @DisplayName("TCCOMPAT_005 Bố cục rộng và lưới camera 1920×1080")
    fun TCCOMPAT_005() {
        login(1920, 1080)
        routes.indices.forEach { i ->
            visit(i, 1, direct = true)
            verify(2, view.sectionsFit(true, i >= FACE, i in metricPages, i in tablePages), "${MENU_EN[i]} ${routes[i]} hàng box, bảng và cột")
        }
        visit(WALL, 3, direct = true)
        grid(3)
        val width = layout.contentBox()?.width
        val sidebar = navBar.sidebarWidth()
        navBar.collapse()
        verify(4, width != null && sidebar != null && view.waitUntil {
            val delta = sidebar - (navBar.sidebarWidth() ?: return@waitUntil false)
            delta > 0 && near(layout.contentBox()?.width, width + delta, 3.0)
        } && !view.hasHorizontalScroll(), "nội dung giãn theo sidebar")
        grid(4)
    }

    private fun grid(step: Int) {
        val cells = wall.gridBounds().filterNotNull()
        val n = wall.gridColumns() ?: 0
        verify(step, n >= 2 && cells.size == wall.tileCount() && cells.size >= n, "lưới có đủ ô")
        val first = cells.first()
        val dx = cells[1].x - first.x
        val dy = cells.getOrNull(n)?.let { it.y - first.y } ?: first.height
        verify(step, dx >= first.width - 1 && dy >= first.height - 1 && cells.withIndex().all { (i, r) ->
            near(r.width, first.width) && near(r.height, first.height) && r.width > 0 && r.height > 0 &&
                near(r.x, first.x + i % n * dx, 2.0) && near(r.y, first.y + i / n * dy, 2.0) &&
                r.x >= 0 && r.x + r.width <= 1921 && r.y >= 0 && r.y + r.height <= 1081
        }, "ô cùng kích thước, đều và không bị cắt")
    }

    @Test @Tag("TCCOMPAT_007") @Tag("Android")
    @DisplayName("TCCOMPAT_007 Điều hướng và phát video trên Android giả lập")
    fun TCCOMPAT_007() = phone()

    @Test @Tag("TCCOMPAT_008") @Tag("iOS")
    @DisplayName("TCCOMPAT_008 Điều hướng và phát video trên iOS giả lập")
    fun TCCOMPAT_008() = phone()

    private fun phone() {
        login(390, 844)
        view.navigate("/")
        verify(1, view.waitUntil { ready(0) && navBar.mobileMenuVisible() } && !navBar.mobileSidebarVisible(),
            "sidebar ẩn dọc")
        drawer(2)
        routes.indices.forEach { visit(it, 3, opened = it == 0) }
        independent { live(4) }
        independent { movie() }
        val document = view.documentIdentity()
        view.setViewport(844, 390)
        verify(6, layout.viewportMatches(844, 390) && view.documentIdentity() == document, "xoay cùng tab")
        routes.indices.forEach { visit(it, 6) }
        view.reload()
        verify(7, view.waitUntil { ready(PPE) && navBar.mobileMenuVisible() } && !navBar.mobileSidebarVisible()
            && layout.viewportMatches(844, 390), "sidebar ẩn ngang sau reload")
        finish()
    }

    @Test @Tag("TCCOMPAT_002")
    @DisplayName("TCCOMPAT_002 Phát trực tiếp, xem lại và xem ảnh, video bằng chứng")
    fun TCCOMPAT_002() {
        login()
        independent { live(1) }
        independent { playback() }
        independent {
            visit(FACE, 4)
            view.press(LOG)
            if (!face.waitForRows(LIMIT)) blocked("Bước 4: thiếu nhật ký")
            val row = face.rows().firstOrNull { it.text(FaceLogPage.EVIDENCE) == FaceLogPage.PHOTO }
                ?: blocked("Bước 4: thiếu ảnh FaceID")
            verify(4, face.openEvidence(row) && face.waitForEvidenceContent() && face.evidenceIsOpen(), "ảnh hiển thị")
            verify(4, face.closeEvidence(), "đóng ảnh")
        }
        independent { movie() }
        finish()
    }

    private fun live(step: Int) {
        visit(WALL, step)
        val name = setting("CAMERA_NAME", step)
        if (!view.waitUntil { wall.tileVisible(name, null) }) blocked("Bước $step: thiếu camera")
        if (wall.tiles().any { it.name == name && it.status == CameraWallPage.Status.OFFLINE })
            blocked("Bước $step: camera không Online")
        verify(step, wall.hasPlay(name, null), "nút phát camera")
        val start = System.nanoTime()
        if (mobile) wall.tapPlay(name) else wall.clickPlay(name, null, LIMIT)
        var first: Double? = null
        verify(step, view.waitUntil(LIMIT) {
            val pos = wall.playbackPosition(name, null) ?: return@waitUntil false
            pos > (first ?: pos.also { first = it })
        } && elapsed(start) <= LIMIT, "hình chạy trong 10 giây")
        if (mobile) return
        val clock = wall.tileClock(name, null)
        verify(step, clock != null && view.waitUntil { wall.tileClock(name, null)?.let { it != clock } == true }, "đồng hồ chạy")
        wall.expandTile(name, null)
        first = null
        verify(2, view.waitUntil {
            val pos = wall.modalPosition() ?: return@waitUntil false
            pos > (first ?: pos.also { first = it })
        }, "khung lớn phát")
        wall.closeWithX()
        verify(2, view.waitUntil { !wall.modalVisible() }, "X đóng khung")
    }

    private fun playback() {
        visit(PLAYBACK, 3)
        val id = setting("CAMERA_ID", 3)
        val player = CameraPlaybackPage()
        if (!view.waitUntil { player.cameras().any { it.value == id } }) blocked("Bước 3: thiếu camera ghi hình")
        player.chooseCamera(id)
        val now = LocalDateTime.now(ZoneId.of(EnvConfig.timezone))
        val slot = setting("SLOT", 3)
        val start = runCatching { now.toLocalDate().atTime(java.time.LocalTime.parse(slot.substringBefore('–'))) }
            .getOrNull() ?: blocked("Bước 3: sai giờ ghi")
        if (start.isAfter(now) || start.isBefore(now.minusHours(1)) ||
            !view.waitUntil { player.selectedDate() == now.toLocalDate() && player.slots().any { it.label.substringBefore(" · ") == slot && it.enabled } })
            blocked("Bước 3: cần đoạn ghi trong giờ qua")
        player.clickSlot(slot)
        if (player.video()?.paused == true) player.clickControl(CameraPlaybackPage.Control.PLAY)
        verify(3, view.waitUntil { player.clockMark() != null }, "mốc timeline")
        val time = player.clockMark()?.time
        verify(3, player.waitForProgress(null, LIMIT) && view.waitUntil {
            time != null && player.clockMark()?.time?.let { it != time } == true
        } && player.playerMessage().isNullOrBlank(), "video và timeline chạy, không lỗi định dạng")
    }

    private fun movie() {
        visit(PIG, 5)
        if (mobile) view.press(PigCountingHistoryPage.HISTORY, true) else pig.openHistory()
        if (!pig.openPigVideo(mobile)) blocked("Bước 5: thiếu phiên có video")
        verify(5, view.waitUntil { view.dialogVisible() } && (!mobile || view.dialogFits()), "hộp video")
        pig.play(mobile)
        var start: Double? = null
        verify(5, view.waitUntil {
            val t = pig.moviePosition()?.toDouble() ?: return@waitUntil false
            t > (start ?: t.also { start = it })
        }, "video phiên đếm phát")
        if (!mobile) {
            val duration = pig.duration().toDouble()
            if (!duration.isFinite() || duration < 4) blocked("Bước 6: cần video đủ dài để tua")
            val before = pig.playback().toDouble()
            pig.seekMiddle(before / duration)
            var after: Double? = null
            verify(6, view.waitUntil(3000) {
                val position = pig.moviePosition()?.toDouble() ?: return@waitUntil false
                if (after == null && near(pig.seekResult(), duration / 2, 1.0) && near(position, duration / 2, 1.0)) after = position
                after?.let { position > it + 0.1 } == true
            }, "phát tiếp sau khi kéo tới giữa video")
        }
        pig.closeVideo(mobile)
        verify(if (mobile) 5 else 6, view.waitUntil { !view.dialogVisible() }, "đóng video")
    }

    @Test @Tag("TCCOMPAT_003")
    @DisplayName("TCCOMPAT_003 Kiểm file FaceID, mẫu Vehicle và PDF xác nhận phiên đếm")
    fun TCCOMPAT_003() {
        val code = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))
        login()
        visit(FACE, 1)
        val files = CompatibilityFiles()
        independent { files.validate(code) { tokenOf() } }
        independent {
            visit(VEHICLE, 4)
            files.vehicle()
        }
        independent {
            visit(PIG, 5)
            files.confirmation()
        }
        finish()
    }

    companion object {
        private const val LIMIT = 10_000
        private const val HOME = 0
        private const val EVENTS = 1
        private const val EDGE = 5
        private const val USERS = 6
        private const val MONITOR = 8
        internal const val REGISTRATION = "FaceID Registration"
        private const val PIG = 10
        private val metricPages = setOf(HOME, EVENTS, CAMERAS, USERS, FACE, MONITOR, VEHICLE, PIG, PPE)
        private val tablePages = setOf(EVENTS, CAMERAS, USERS)
        internal val titles = MENU_EN.toMutableList().apply {
            this[HOME] = DashboardPage.TITLE
            this[EVENTS] = "AI Event Inbox"
            this[PIG] = "Pig Counting Application"
        }.toList()
        private const val WALL = 2
        private const val PLAYBACK = 3
        private const val CAMERAS = 4
        private const val FACE = 7
        private const val VEHICLE = 9
        private const val PPE = 11
        private const val LOG = "Access Log"
        internal val routes = listOf("/", "/events", "/camera-wall", "/playback", "/camera-management",
            "/edge-devices", "/users", "/applications/faceid-access-control", "/applications/face-monitoring",
            "/applications/vehicle-access-control", "/applications/pig-counting", "/applications/ppe-compliance")

        private fun elapsed(start: Long) = (System.nanoTime() - start) / 1_000_000
    }
}

internal fun setting(key: String, step: Int) =
    EnvConfig.optional("SF_TCCOMPAT_$key") ?: blocked("Bước $step: thiếu SF_TCCOMPAT_$key")
