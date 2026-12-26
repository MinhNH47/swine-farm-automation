package com.nextrobotics.swinefarm.tests.support

import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.time.Duration
import java.time.Instant

/** Giờ người thao tác ghi so với lúc test thấy trạng thái đổi. Điều phải giữ: đồng hồ lệch chỉ làm phép đo chặt hơn, không làm lượt chậm thành đạt. */
class ActionTimeOfflineTest {
    @Test
    fun usesTheWrittenTimeWhenItComesBeforeTheChange() {
        assertEquals(at(0) to at(0), range(written = 0, changed = 5))
        assertEquals(at(5) to at(5), range(written = 5, changed = 5))
    }

    @Test
    fun aFastClockGivesARangeAndALateRecordGivesNothing() {
        assertAll(
            { assertEquals(at(-22) to at(0), range(written = 8, changed = 0)) },
            { assertEquals(at(0) to at(0), range(written = 30, changed = 0)) },
            { assertNull(range(written = 31, changed = 0)) },
        )
    }

    /** Máy dừng ở giây 0, giới hạn 60 giây, giờ ghi nhanh 8 giây: mở lại ở giây 65 mà tính từ giờ ghi thì ra 57 giây. */
    @Test
    fun aFastClockNeverTurnsASlowResultIntoAPass() {
        val start = checkNotNull(ActionTime.of(at(8), at(0)))
        assertAll(
            { assertEquals(true, start.within(LIMIT, at(36), at(38))) },
            { assertNull(start.within(LIMIT, at(63), at(65)).takeIf { it == true }, "quá hạn thật không được đạt") },
            { assertNull(start.within(LIMIT, at(48), at(50)), "trong hạn thật nhưng chưa đủ chắc") },
            { assertEquals(false, start.within(LIMIT, at(60), at(62))) },
            { assertEquals(false, start.within(LIMIT, at(40), null)) },
        )
    }

    @Test
    fun aResultSeenBetweenTwoReadsAroundTheLimitIsNotConcluded() {
        val start = ActionTime(at(0), at(0))
        assertAll(
            { assertEquals(true, start.within(LIMIT, at(58), at(60))) },
            { assertNull(start.within(LIMIT, at(59), at(61))) },
            { assertEquals(false, start.within(LIMIT, at(60), at(62))) },
            { assertNull(start.within(LIMIT, null, at(61))) },
        )
    }

    private fun range(written: Long, changed: Long) = ActionTime.of(at(written), at(changed))?.let { it.earliest to it.latest }

    private fun at(second: Long): Instant = Instant.parse("2026-12-26T07:00:00Z").plusSeconds(second)

    private companion object {
        val LIMIT: Duration = Duration.ofSeconds(60)
    }
}
