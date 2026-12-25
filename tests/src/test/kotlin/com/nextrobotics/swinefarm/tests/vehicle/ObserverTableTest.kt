package com.nextrobotics.swinefarm.tests.vehicle

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull
import java.time.Duration
import java.time.Instant

/** Bài offline: đọc bảng đối chiếu của quan sát viên và tính chênh lệch mốc giờ. */
class ObserverTableTest {
    private val limit = Duration.ofSeconds(30)

    private fun table(vararg rows: String) = ObserverTable.parse((listOf(ObserverTable.header()) + rows).joinToString("\r\n"))

    @Test
    fun readsVietnamTimes() {
        val rows = table("1,25/12/2026 06:59:50,25/12/2026 07:02:00,25/12/2026 07:04:00,25/12/2026 07:06:10")
        assertNotNull(rows)
        assertEquals("2026-12-24T23:59:50Z", rows.single().first().toString())
        assertEquals(4, rows.single().size)
    }

    @Test
    fun rejectsMissingOrInvalidMarks() {
        assertEquals(null, table("1,25/12/2026 07:00:00,25/12/2026 07:02:00,25/12/2026 07:04:00"))
        assertEquals(null, table("1,25/12/2026 07:00:00,,25/12/2026 07:04:00,25/12/2026 07:06:10"))
        assertEquals(null, table("1,2026-12-25,25/12/2026 07:02:00,25/12/2026 07:04:00,25/12/2026 07:06:10"))
    }

    @Test
    fun allowsThirtySecondsBothWays() {
        val start = Instant.parse("2026-12-25T00:00:00Z")
        val observed = List(2) { List(4) { start } }
        val edge = listOf(listOf(30L, -30L, 0L, 29L), listOf(0L, 0L, 0L, 0L)).map { row -> row.map(start::plusSeconds) }
        assertEquals(emptyList<String>(), ObserverTable.tooFar(observed, edge, limit))
        val late = listOf(edge[0], listOf(0L, -31L, 0L, 45L).map(start::plusSeconds))
        assertEquals(
            listOf("lượt 2, vào nhà khử trùng lệch -31.0 giây", "lượt 2, rời khu cách ly lệch 45.0 giây"),
            ObserverTable.tooFar(observed, late, limit),
        )
        assertEquals(1, ObserverTable.tooFar(observed, listOf(edge[0].map { it.plusMillis(100) }, edge[1]), limit).size, "lệch 30,1 giây")
    }
}
