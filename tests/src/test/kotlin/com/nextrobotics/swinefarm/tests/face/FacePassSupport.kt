package com.nextrobotics.swinefarm.tests.face

import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.pages.face.FaceVerificationPage.Button
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.function.Executable
import java.time.Duration
import java.time.Instant

/**
 * Lượt nhận dạng do người thật đứng trước camera. Test ghi tệp `ready` kèm hướng dẫn, vừa chờ tệp `confirmed` vừa đọc trang.
 * Tệp `confirmed` ghi mốc người bước vào hình bầu dục, tạo sau khi người đó rời đi. Không gửi MQTT để giả lượt.
 */
abstract class FacePassSupport : FaceTestSupport() {

    /** Một điều phải hiện trong 5 giây từ lúc người bước vào; [shown] phải còn sai trước khi người thao tác bắt đầu. */
    protected class Live(val what: String, val shown: () -> Boolean) {
        var seenAt: Instant? = null
            private set

        fun observe() {
            if (seenAt == null && shown()) seenAt = Instant.now()
        }
    }

    /** Danh sách lượt đang hiện ở một màn hình; mỗi lượt là tên, giờ, kết quả. */
    protected class Screen(val name: String, val keys: () -> List<List<String>>)

    /** [entered] là lúc người bước vào, [key] là lượt mới duy nhất, giống nhau ở mọi màn hình. */
    protected class Arrival(val entered: Instant, val key: List<String>)

    protected fun requirePeople() {
        if (!EnvConfig.boolean("SF_TCFACE_PEOPLE_READY", false)) blocked(1, "cần người test đứng trước camera (SF_TCFACE_PEOPLE_READY=true)")
        requireConfig(checkpointKey)
    }

    /** Camera QA có pipeline đang chạy; test tự bật nếu cần và trả về trạng thái đầu. */
    protected fun runningCamera(): FaceCamera {
        val camera = faceCamera(running = null)
        openModule()
        chooseCamera(camera)
        val running = isRunning(camera, 1)
        keepPipeline(camera, running)
        if (!running) {
            assertTrue(face.waitUntil { verification.button(Button.START)?.enabled == true }, "Bước 1: Start Pipeline bấm được")
            issueStart { verification.press(Button.START) }
            assertTrue(face.waitUntil(startLimit()) { isRunning(camera, 1) }, "Bước 1: pipeline chạy")
        }
        return camera
    }

    /** Nhờ người thao tác theo [instruction], gọi [observe] liên tục tới khi có tệp xác nhận; trả về mốc người bước vào. */
    protected fun awaitPerson(step: Int, label: String, instruction: String, observe: () -> Unit): Instant {
        val request = requestAction(label, listOf(instruction, "Tệp confirmed ghi mốc giờ người bước vào hình bầu dục, tạo sau khi người đó rời đi."))
        val deadline = System.nanoTime() + WAIT_FOR_PERSON.toNanos()
        while (System.nanoTime() < deadline) {
            observe()
            checkpoints().await(request, OBSERVE_EVERY)?.let { return it }
        }
        blocked(step, "hết hạn chờ người thao tác $label")
    }

    /** Mỗi màn hình trong [screens] thêm đúng 1 lượt, cùng một lượt; mọi [live] hiện trong 5 giây. */
    protected fun arrival(step: Int, label: String, instruction: String, screens: List<Screen>, vararg live: Live): Arrival {
        val before = screens.associateWith { it.keys().toSet() }
        fun added(screen: Screen) = screen.keys().filterNot { it in before.getValue(screen) }
        live.firstOrNull { it.shown() }?.let { blocked(step, "trang đã đúng trước khi người vào, không phân biệt được lượt mới (${it.what})") }
        val checks = screens.map { screen -> Live("${screen.name} thêm lượt mới") { added(screen).isNotEmpty() } } + live
        val entered = awaitPerson(step, label, instruction) { checks.forEach(Live::observe) }
        val deadline = entered.plusMillis(LIVE_LIMIT)
        val left = Duration.between(Instant.now(), deadline).toMillis()
        if (left > 0) face.waitUntil(left) { checks.forEach(Live::observe); checks.all { it.seenAt != null } }
        assertAll(checks.map { check -> Executable {
            val seen = check.seenAt
            assertTrue(seen != null && !seen.isAfter(deadline), "Bước $step: ${check.what} trong 5 giây từ lúc người bước vào")
        } })
        // Người đã rời đi: chờ thêm để thấy lượt ghi lặp nếu có.
        face.waitUntil(REPEAT_WINDOW) { screens.any { added(it).size > 1 } }
        val rows = screens.map(::added)
        assertAll(screens.zip(rows).map { (screen, added) -> Executable { assertEquals(1, added.size, "Bước $step: ${screen.name} chỉ thêm 1 lượt") } })
        assertSame(1, rows.distinct().size, "Bước $step: các màn hình ghi cùng một lượt (tên, giờ, kết quả)")
        return Arrival(entered, rows.first().single())
    }

    protected companion object {
        const val LIVE_LIMIT = 5_000L
        private const val REPEAT_WINDOW = 5_000L
        private val OBSERVE_EVERY: Duration = Duration.ofMillis(200)
        private val WAIT_FOR_PERSON: Duration = Duration.ofMinutes(10)
    }
}
