package com.nextrobotics.swinefarm.tests.performance

import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.pages.performance.PerformancePage
import com.nextrobotics.swinefarm.tests.playback.OperatorWatch
import com.nextrobotics.swinefarm.tests.support.BlockerTest
import org.junit.jupiter.api.Assertions.assertTrue
import java.nio.file.Files
import java.nio.file.Path
import java.time.Instant

abstract class PerformanceSupport : BlockerTest() {
    protected val view = PerformancePage()
    protected val routes = listOf("/", "/events", "/camera-wall", "/playback", "/camera-management",
        "/edge-devices", "/users", "/applications/faceid-access-control", "/applications/face-monitoring",
        "/applications/vehicle-access-control", "/applications/pig-counting", "/applications/ppe-compliance")

    protected fun login() {
        view.setViewport(1440, 900)
        loginPage.open()
        view.setLocalStorageItem("cpf_lang", "en")
        loginAs()
    }

    protected fun config(name: String, step: Int): String =
        EnvConfig.optional("SF_TCPERF_$name") ?: blocked(step, "thiếu SF_TCPERF_$name")

    protected fun actions(name: String, step: Int) =
        config(name, step).split(">>").forEach { view.click(it.trim()) }

    internal val checkpoints by lazy { OperatorWatch.directory(testId, 1) }
    protected fun confirm(step: Int, label: String, instruction: String): Instant {
        val request = checkpoints.request(label, listOf(instruction))
        val time = checkpoints.await(request)
        verify(!Files.exists(request.confirmed.resolveSibling("$label.failed")), step, "kiểm tra tay $label không đạt")
        return time ?: blocked(step, "thiếu xác nhận $label")
    }

    internal fun <T> measure(name: String, step: Int, read: Measurement.() -> T): T {
        val file = config(name, step)
        val run = config("RUN", step)
        try {
            return Measurement(run, step, Files.readAllLines(Path.of(file))).read()
        } catch (_: java.io.IOException) {
            blocked(step, "không đọc được SF_TCPERF_$name")
        } catch (_: IllegalArgumentException) {
            blocked(step, "SF_TCPERF_$name sai lượt, sai định dạng hoặc thiếu mẫu")
        } catch (_: NoSuchElementException) {
            blocked(step, "SF_TCPERF_$name thiếu dữ liệu")
        }
    }

    protected fun verify(ok: Boolean, step: Int, reason: String) = assertTrue(ok, "Bước $step: $reason")
}
