package com.nextrobotics.swinefarm.tests.role

import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.pages.camera.CameraManagementPage
import com.nextrobotics.swinefarm.pages.camera.CameraManagementPage.PipelineAction
import com.nextrobotics.swinefarm.pages.events.EventsPage
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

/** Đợt 2: giao diện của Operator khi quyền nhóm đang ở mặc định. */
class RoleScreenTest : RoleTestSupport() {
    private val events = EventsPage()
    private val management = CameraManagementPage()

    @Test
    @Tag("TCROLE_012") @Tag("SecurityPermissionCase")
    @DisplayName("TCROLE_012 Operator gọi thẳng API đổi Status hoặc gỡ khóa nút dừng pipeline đều bị từ chối, dữ liệu không đổi")
    fun TCROLE_012() {
        requireDefaultPermissions()
        val camera = serviceCamera()
        loginAs(Role.OPERATOR)
        loginPage.setViewport(1440, 900)
        val operator = browserToken(loginPage)
        val seed = publishEvents(1, "E1").single()
        val id = fixtures.seededId(seed, 1)
        openEvents(events, 2, seed)
        val detail = openDetail(events, seed, id, 2)
        var wasRunning = false
        independently(
            { assertNoStatusButtons(detail, 3) },
            { assertDenied(changeStatus(id, RESOLVED, operator), 4, "Operator đổi Status") },
            {
                detail.reload()
                assertTrue(detail.waitForContent(OPEN_LIMIT) && detail.waitForStatus(NEW), "Bước 5: Status vẫn New sau khi tải lại")
            },
            {
                openList(management, 6)
                requireRunning(camera, 6)
                wasRunning = true
                independently({ assertStopLocked(management, camera, 6, press = false) }, { pressUnlockedStop(camera) })
            },
            { assertEquals(listOf(NEW), eventStatuses(8, listOf(seed), operator), "Bước 8: status E1") },
            {
                if (!wasRunning) blocked(9, "service đã dừng trước bước 6 nên không kết luận được")
                assertEquals(RUNNING, serviceState(camera, 9, operator), "Bước 9: service vẫn chạy")
            },
        )
    }

    /**
     * Bước 6, 7: gỡ khóa nút dừng rồi bấm; web có thể không gửi request, đã gửi thì mọi response phải là 403.
     * Request ghi mà trang đã tự gửi trước lần bấm là request nền, không tính.
     */
    private fun pressUnlockedStop(camera: ServiceCamera) {
        assertTrue(management.waitUntil(OPEN_LIMIT) { management.serviceHasStatus(camera.target, RUNNING_LABEL) }, "Bước 6: nhãn service là $RUNNING_LABEL")
        waitForQuietNetwork(management)
        val background = startedWrites().toSet()
        clearNetwork()
        management.unlockServiceAction(camera.target, RUNNING_LABEL, PipelineAction.STOP)
        assertTrue(management.serviceActionEnabled(camera.target, RUNNING_LABEL, PipelineAction.STOP), "Bước 6: nút dừng không còn thuộc tính khóa")
        val pressed = System.nanoTime()
        forceStop(management, camera)
        waitOut(management, pressed, STOP_LIMIT)
        val sent = startedWrites() - background
        val answered = apiCalls().filter { it.method != "GET" }.map { "${it.method} ${it.path}" to it.status }.filter { it.first !in background }
        assertAll(
            { assertEquals(sent.map { it to 403 }.sortedBy { it.first }, answered.sortedBy { it.first }, "Bước 7: request phát sinh khi bấm nút dừng") },
            { assertTrue(management.serviceHasStatus(camera.target, RUNNING_LABEL), "Bước 7: nhãn giữ $RUNNING_LABEL") },
        )
    }

    private fun startedWrites(): List<String> =
        startedRequests().filter { it.path.startsWith("/api/") && it.method != "GET" }.map { "${it.method} ${it.path}" }
}
