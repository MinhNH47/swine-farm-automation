package com.nextrobotics.swinefarm.tests.wall

import com.nextrobotics.swinefarm.api.client.CameraApiClient
import com.nextrobotics.swinefarm.api.spec.CameraListSpec.ManagementCamera
import com.nextrobotics.swinefarm.api.spec.EventResponseSpec
import com.nextrobotics.swinefarm.pages.camera.CameraWallPage
import com.nextrobotics.swinefarm.pages.camera.CameraWallPage.Mode
import com.nextrobotics.swinefarm.pages.events.EventsPage
import com.nextrobotics.swinefarm.tests.support.ActionTime
import com.nextrobotics.swinefarm.tests.support.CameraOutage
import com.nextrobotics.swinefarm.tests.support.CameraRecovery
import com.nextrobotics.swinefarm.tests.support.SharedCameras
import com.nextrobotics.swinefarm.tests.support.cameraCheckpoints
import com.nextrobotics.swinefarm.tests.support.cameraReached
import com.nextrobotics.swinefarm.tests.support.WallRecovery
import com.nextrobotics.swinefarm.tests.support.cameraReconnectLimit
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertAll
import org.junit.jupiter.api.assertNotNull
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode
import java.time.Duration
import java.time.Instant

/** Camera mất kết nối hoặc mất hình rồi trở lại. Người trực thao tác theo tệp ở SF_CAMERA_CHECKPOINTS; event Camera Offline sinh ra được xử lý ở cuối ca. */
@Tag("TCWALL")
@Execution(ExecutionMode.SAME_THREAD)
class CameraWallRecoveryTest : WallAlertSupport() {
    @Test
    @Tag("TCWALL_014") @Tag("RecoveryCase") @Tag("manual")
    @DisplayName("TCWALL_014 Mất kết nối thì ô, box, danh sách chuyển OFFLINE trong 60 giây; cắm lại thì camera tự Online, ô còn Alert tới khi xử lý event Camera Offline")
    fun TCWALL_014() {
        qaOrigin()
        val checkpoints = cameraCheckpoints(testId, 2)
        val inventory = openInventory()
        requireWallPair(inventory)
        val camera = recoveryCamera(inventory)
        val recovery = CameraRecovery(wall, checkpoints, describe(camera), log)
        val outage = Outage(camera, 8)
        val picture = WallRecovery(wall, setOf(camera.name to camera.zone), cameraReconnectLimit(6))
        var listed: Boolean? = null
        CameraApiClient(browserToken(loginPage)).use { api ->
            recovery.verify({ online -> cameraReached(online, camera.id, if (online) 6 else 3, api.list()) }, { online ->
                if (listed != online && outage.wallShows(online)) {
                    listed = online
                    wall.selectMode(Mode.LIST)
                }
                listed == online && wall.tableRows().singleOrNull { it.cameraId == camera.id }?.status == if (online) ONLINE else OFFLINE
            }, picture::observe, { since ->
                wall.selectMode(Mode.GRID)
                picture.verify(6, ActionTime(since, since))
            }) { online ->
                wall.selectMode(Mode.GRID)
                if (!online) outage.happened = true
                else if (outage.happened) {
                    assertTrue(wall.waitUntil(UPDATE_MS) { alertIs(camera, true) }, "Bước 7: ô còn nhãn Alert, viền đỏ vì event Camera Offline chưa xử lý")
                    outage.resolveOnPage(UPDATE_MS)
                }
            }
        }
    }

    @Test
    @Tag("TCWALL_016") @Tag("RecoveryCase") @Tag("manual")
    @DisplayName("TCWALL_016 Camera còn kết nối nhưng hình đen thì chuyển Offline: ô hiện OFFLINE, No Signal, box đổi số, có 1 event Camera Offline mức Critical; có hình lại thì camera tự Online")
    fun TCWALL_016() {
        qaOrigin()
        val blackPicture = CameraOutage.blackPicture()
        val checkpoints = cameraCheckpoints(testId, 2)
        val camera = recoveryCamera(openInventory())
        val recovery = CameraRecovery(wall, checkpoints, describe(camera), log, outage = blackPicture)
        val picture = WallRecovery(wall, setOf(camera.name to camera.zone), cameraReconnectLimit(7))
        val outage = Outage(camera, 8)
        CameraApiClient(browserToken(loginPage)).use { api ->
            recovery.verify({ online -> cameraReached(online, camera.id, if (online) 7 else 3, api.list()) },
                outage::wallShows, picture::observe, { since -> picture.verify(7, ActionTime(since, since)) }) { online ->
                if (!online) {
                    outage.happened = true
                    outage.assertOneEvent(5)
                } else if (outage.happened) outage.resolveOnPage(OPEN_LIMIT, expectedCount = 1)
            }
        }
    }

    private fun describe(camera: Target) = listOf("Camera: ${camera.id}", "Tên: ${camera.name}")

    /** Camera riêng để ngắt, đang Online. Camera ca khác đang dùng thì không được ngắt. */
    private fun recoveryCamera(inventory: List<ManagementCamera>): Target {
        val id = config(1, RECOVERY_ID)
        val item = inventory.singleOrNull { it.identity == id && it.cameraStatus.equals(ONLINE, true) }
        val name = item?.name
        val zone = item?.zone
        if (name == null || zone == null) blocked(1, "cần camera QA đang Online, có tên và khu vực ($RECOVERY_ID)")
        SharedCameras.keyOf(id, name, RECOVERY_ID)?.let { blocked(2, "camera dùng để ngắt không được trùng camera của $it") }
        return Target(id, name, zone)
    }

    /**
     * Lần mất camera của ca. Khi tạo thì mở Camera Wall ở bước 1, ghi hai box, ghi mã các event Camera Offline có sẵn và đăng ký xử lý event mới ở cuối ca.
     * Event mới của camera trong lúc chạy là event của ca vì camera chỉ dùng cho ca này. [tickStep] là bước xử lý event trên AI Events.
     */
    private inner class Outage(private val camera: Target, private val tickStep: Int) {
        private val oldEvents = eventWindow(camera, 1, CAMERA_OFFLINE).ids
        private val online: Int
        private val offline: Int
        private var frame: Double? = null

        /** API đã báo camera Offline nên phải có event của ca. */
        var happened = false

        init {
            wall.navigate(CameraWallPage.PATH)
            assertTrue(wall.waitUntil(OPEN_LIMIT) { wall.tileVisible(camera.name, camera.zone) && isLive() }, "Bước 1: ô camera ở LIVE và có hình")
            if (!alertIs(camera, false)) blocked(1, "camera còn event Critical hoặc High chưa xử lý từ trước ca")
            val counts = listOf(ONLINE, OFFLINE).map(::box)
            val (before, down) = counts
            assertNotNull(before, "Bước 1: số ở box Online")
            assertNotNull(down, "Bước 1: số ở box Offline")
            online = before
            offline = down
            onTeardown("event Camera Offline của ca") { resolveLeftovers() }
        }

        /** Ô và hai box theo trạng thái [back]: false là đang mất camera, true là camera đã trở lại. */
        fun wallShows(back: Boolean): Boolean {
            val lost = if (back) 0 else 1
            return (if (back) isLive() else isOffline()) && box(ONLINE) == online - lost && box(OFFLINE) == offline + lost
        }

        /** Hình đang chạy: vị trí phát tăng so với lần đọc ngay trước. */
        private fun isLive(): Boolean {
            val last = frame
            val now = wall.playbackPosition(camera.name, camera.zone)
            frame = now
            return wall.tileBadge(camera.name, camera.zone) == LIVE && last != null && now != null && now > last
        }

        private fun isOffline(): Boolean {
            frame = null
            return wall.tileBadge(camera.name, camera.zone) == OFFLINE_BADGE && wall.tileSignal(camera.name, camera.zone) == NO_SIGNAL
        }

        private fun newEvents(): List<Evidence> = eventWindow(camera, tickStep, CAMERA_OFFLINE).records.filter { it.id !in oldEvents }

        /** Event mới của ca. Event có thể vào API sau lúc camera đổi trạng thái nên chờ thêm; vẫn chưa có thì trả danh sách rỗng. */
        fun awaitEvents(): List<Evidence> {
            var found = emptyList<Evidence>()
            wall.waitUntil(EVENT_EVIDENCE_MS) { newEvents().also { found = it }.isNotEmpty() }
            return found
        }

        /** Đúng 1 event mới, mức Critical, còn New, ở API và ở AI Events mở trong tab khác. */
        fun assertOneEvent(step: Int) {
            awaitEvents()
            wall.waitUntil(DUPLICATE_MS) { newEvents().size > 1 }
            val events = newEvents()
            assertEquals(1, events.size, "Bước $step: đúng 1 event Camera Offline mới của camera")
            val (id, event) = events.single()
            assertEquals(CRITICAL to NEW, EventResponseSpec.severity(event) to EventResponseSpec.status(event), "Bước $step: mức và Status của event")
            openEventTab(step)
            try {
                fun labels() = eventTab.rows().singleOrNull { it.id == id }?.values.orEmpty().flatMap(String::lines).map(String::trim)
                assertTrue(eventTab.waitUntil { labels().containsAll(listOf(CAMERA_OFFLINE, CRITICAL, NEW)) },
                    "Bước $step: AI Events có dòng Camera Offline, Critical, New của event")
            } finally {
                switchToTab(0)
            }
        }

        /** Bấm icon tick ở đúng event của ca, ô phải hết Alert và viền đỏ trong [limitMs] kể từ lần bấm cuối. */
        fun resolveOnPage(limitMs: Long, expectedCount: Int? = null) {
            val events = awaitEvents()
            assertTrue(events.isNotEmpty(), "Bước $tickStep: có event Camera Offline mới của camera")
            if (expectedCount != null) assertEquals(expectedCount, events.size, "Bước $tickStep: vẫn đúng một event Camera Offline mới")
            val clicked = events.map { changeThroughUi(camera, it, CAMERA_OFFLINE, CRITICAL, EventsPage.RESOLVED, tickStep) }.last()
            val left = Duration.between(Instant.now(), clicked.plusMillis(limitMs)).toMillis()
            assertTrue(left > 0 && wall.waitUntil(left) { alertIs(camera, false) }, "Bước $tickStep: ô không còn nhãn Alert và viền đỏ")
            events.forEach { awaitStatus(camera, it, CAMERA_OFFLINE, CRITICAL, EventsPage.RESOLVED, tickStep) }
            if (expectedCount != null) assertEquals(expectedCount, newEvents().size, "Bước $tickStep: không sinh thêm event khi xử lý")
        }

        /** Ca dừng giữa chừng thì event còn New, ô còn Alert: xử lý qua API đúng các event của ca. */
        private fun resolveLeftovers() {
            val events = if (happened) awaitEvents() else newEvents()
            assertAll(events.map { { resolveOwned(camera, it, CAMERA_OFFLINE, EventResponseSpec.severity(it.event).orEmpty(), tickStep) } })
        }
    }

    private companion object {
        const val RECOVERY_ID = "SF_TCWALL_RECOVERY_CAMERA_ID"
        const val OFFLINE_BADGE = "OFFLINE"
        const val NO_SIGNAL = "No Signal"

        /** Thời gian theo dõi thêm để thấy event thứ hai của cùng lần mất hình. */
        const val DUPLICATE_MS = 5_000L
    }
}
