package com.nextrobotics.swinefarm.tests.vehicle

import com.nextrobotics.swinefarm.tests.support.InstallationCheckpoints
import java.time.Duration

/** Nơi có loa và đèn. */
internal enum class AlarmSpot(val title: String, val slug: String) {
    TST("Tiền sát trùng", "tien-sat-trung"),
    GATE("Cổng bảo vệ", "cong-bao-ve"),
    GUARD("phòng bảo vệ", "phong-bao-ve"),
}

/** Nhờ người tại chỗ tắt loa, đèn do ca làm bật. Đây là thiết bị thật, test không tự tắt được. */
internal class AlarmSwitchOff(private val checkpoints: InstallationCheckpoints, private val limit: Duration = Duration.ofMinutes(10)) {

    /** Trả các nơi chưa xác nhận sau [limit], tính chung cho mọi nơi trong [spots]. [name] phải khác nhau giữa các lần nhờ của một ca. */
    fun ask(name: String, spots: Collection<AlarmSpot>): List<AlarmSpot> {
        val requests = spots.associateWith { checkpoints.request("tat-den-$name-${it.slug}", listOf("Vị trí: ${it.title}") + NOTE) }
        val deadline = System.nanoTime() + limit.toNanos()
        return requests.filterValues { checkpoints.await(it, Duration.ofNanos(deadline - System.nanoTime())) == null }.keys.toList()
    }

    private companion object {
        val NOTE = listOf(
            "Tắt loa, đèn tại chỗ hoặc nhờ dev tắt. Loa, đèn đang tắt sẵn thì chỉ cần xác nhận.",
            "Khi loa và đèn đều đã tắt, ghi giờ hiện tại vào tệp confirmed, ví dụ 2026-12-16T21:14:32+07:00.",
        )
    }
}
