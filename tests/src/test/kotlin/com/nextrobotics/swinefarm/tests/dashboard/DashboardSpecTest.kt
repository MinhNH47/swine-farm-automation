package com.nextrobotics.swinefarm.tests.dashboard

import com.nextrobotics.swinefarm.api.spec.CameraListSpec
import com.nextrobotics.swinefarm.api.spec.DashboardSpec
import com.nextrobotics.swinefarm.api.spec.DashboardSpec.SeriesFields
import com.nextrobotics.swinefarm.api.spec.PigCountingSpec
import com.nextrobotics.swinefarm.core.base.ApiResult
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull
import java.math.BigDecimal
import java.time.Instant

class DashboardSpecTest {
    private fun ok(body: String) = ApiResult(200, body)

    @Test
    fun findsCameraByIdOrCameraId() {
        val result = ok("""{"items":[{"id":"CAM-1","cameraStatus":"Online"},{"cameraId":"CAM-2","id":"7","cameraStatus":"Offline"}],"total":2}""")
        assertEquals("Online", CameraListSpec.managementCamera(result, "CAM-1")?.cameraStatus)
        assertEquals("Offline", CameraListSpec.managementCamera(result, "CAM-2")?.cameraStatus)
        assertNull(CameraListSpec.managementCamera(result, "CAM-3"))
    }

    @Test
    fun readsNumbersUnderKpiOrRoot() {
        val result = ok("""{"kpi":{"criticalToday":3,"rates":{"wash":87.5},"alert":null},"differenceToday":2,"name":"7"}""")
        assertEquals(BigDecimal("3"), DashboardSpec.number(result, "criticalToday"))
        assertEquals(BigDecimal("87.5"), DashboardSpec.number(result, "rates.wash"))
        assertEquals(BigDecimal("2"), DashboardSpec.number(result, "differenceToday"))
        listOf("name", "alert", "missing", "rates.missing", "missing.wash").forEach { assertNull(DashboardSpec.number(result, it), it) }
    }

    @Test
    fun missingFieldIsNotNullValue() {
        val result = ok("""{"kpi":{"alert":null,"process":0}}""")
        assertTrue(DashboardSpec.isNull(result, "alert"))
        assertFalse(DashboardSpec.isNull(result, "process"))
        assertFalse(DashboardSpec.isNull(result, "missing"))
    }

    @Test
    fun readsSeriesByDayAndMonth() {
        val fields = SeriesFields.parse("charts.pig | date | in | out", 2)
        assertNotNull(fields)
        val result = ok("""{"charts":{"pig":[{"date":"2026-12-25","in":5,"out":0},{"date":"2026-12-26T00:00:00+07:00","in":null,"out":2},{"date":"2026-11","in":9,"out":1}]}}""")
        assertEquals(listOf(BigDecimal("5"), BigDecimal("0")), DashboardSpec.valuesAt(result, fields, "25/12"))
        assertEquals(listOf(null, BigDecimal("2")), DashboardSpec.valuesAt(result, fields, "26/12"))
        assertEquals(listOf(BigDecimal("9"), BigDecimal("1")), DashboardSpec.valuesAt(result, fields, "11/2026"))
        assertNull(DashboardSpec.valuesAt(result, fields, "24/12"))
        assertNull(DashboardSpec.valuesAt(result, fields, "12/2026"), "Hai mốc cùng tháng thì không chọn đại một mốc")
        assertNull(DashboardSpec.valuesAt(result, fields.copy(values = listOf("in", "missing")), "25/12"))
    }

    @Test
    fun rejectsIncompleteSeriesFields() {
        listOf("pig|date|in", "pig|date|in|out|extra", "pig||in|out", "").forEach { assertNull(SeriesFields.parse(it, 2), it) }
    }

    @Test
    fun readsPassesWithConfiguredFields() {
        val result = ok("""{"items":[{"ts":"2026-12-26T01:00:00Z","status":"Approved"},{"ts":"2026-12-26T09:00:00+07:00"}]}""")
        assertEquals(
            listOf(DashboardSpec.Pass(Instant.parse("2026-12-26T01:00:00Z"), "Approved"), DashboardSpec.Pass(Instant.parse("2026-12-26T02:00:00Z"), "")),
            DashboardSpec.passes(result, "ts", "status"),
        )
        assertNull(DashboardSpec.passes(result, "time", "status"))
        assertNull(DashboardSpec.passes(ok("{}"), "ts", "status"))
    }

    @Test
    fun readsSessionStatusByIdOrBatch() {
        val result = ok("""{"items":[{"sessionId":"CNT-1","lot":"TCK1","state":"Matched"},{"sessionId":"CNT-2","lot":"TCH1","state":"Cancelled"},{"sessionId":"CNT-3","lot":"TCL1"}]}""")
        assertEquals("Cancelled", PigCountingSpec.status(result, "CNT-2", "state"))
        assertEquals("Matched", PigCountingSpec.status(result, "TCK1", "state"))
        assertNull(PigCountingSpec.status(result, "CNT-3", "state"))
        assertNull(PigCountingSpec.status(result, "CNT-9", "state"))
    }
}
