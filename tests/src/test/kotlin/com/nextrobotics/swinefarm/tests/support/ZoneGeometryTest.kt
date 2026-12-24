package com.nextrobotics.swinefarm.tests.support

import com.nextrobotics.swinefarm.api.spec.FaceRoiSpec
import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.pages.face.Zone
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull

class ZoneGeometryTest {
    @Test
    fun letterboxAndResize() {
        val wide = Zone(10.0, 20.0, 800.0, 600.0).fitted(1600.0, 900.0)
        val narrow = Zone(0.0, 0.0, 600.0, 200.0).fitted(800.0, 400.0)
        assertEquals(Zone(10.0, 95.0, 800.0, 450.0), wide)
        assertEquals(Zone(100.0, 0.0, 400.0, 200.0), narrow)
        val box = Zone(12.0, 40.0, 856.0, 481.5)
        assertTrue(box.values.zip(box.fitted(1280.0, 720.0, cover = true).values).all { (a, b) -> near(a, b, 1e-9) })
        val cropped = Zone(0.0, 0.0, 400.0, 300.0).fitted(800.0, 400.0, cover = true)
        assertEquals(Zone(-100.0, 0.0, 600.0, 300.0), cropped)
        val region = Zone(10.0, 20.0, 50.0, 40.0)
        assertEquals(region, Zone(90.0, 185.0, 400.0, 180.0).relativeTo(wide))
        assertEquals(region, Zone(140.0, 40.0, 200.0, 80.0).relativeTo(narrow))
        assertEquals(8, region.grips.distinct().size)
    }

    @Test
    fun oneDecimalPlace() {
        val text = "Position 33.3%, 5.0% · Size 25.0% × 50.0%"
        val label = Zone.parse(text)
        assertNotNull(label)
        assertTrue(near(label.x, 100.0 / 3, 0.05))
        assertNull(Zone.parse(text.replace("33.3", "33.33")))
        assertNull(Zone.parse(text.replace("5.0%", "5%")))
    }

    @Test
    fun namedFieldsOnly() {
        val fields = listOf("roi.x", "roi.y", "roi.w", "roi.h")
        val result = ApiResult(200, """{"id":10,"x":15,"roi":{"w":0.25,"y":0.2,"h":0.5,"x":0.1}}""")
        assertEquals(listOf(10.0, 20.0, 25.0, 50.0), FaceRoiSpec.percentages(result, fields, 1.0))
        assertNull(FaceRoiSpec.percentages(ApiResult(200, "{}"), fields, 100.0))
        assertNull(FaceRoiSpec.percentages(result, fields.dropLast(1) + "missing", 1.0))
        assertNull(FaceRoiSpec.percentages(result, fields.dropLast(1) + "roi.x", 1.0))
        assertNull(FaceRoiSpec.percentages(result, fields, 10.0))
        assertEquals(listOf(10.0, 20.0, 25.0, 50.0), FaceRoiSpec.payload(result.body, fields, 1.0))
        assertNull(FaceRoiSpec.payload("invalid", fields, 1.0))
        assertNull(FaceRoiSpec.payload(result.body.replace("0.25", "\"0.25\""), fields, 1.0))
        assertNull(FaceRoiSpec.payload(result.body.replace("\"roi\"", "roi"), fields, 1.0))
        assertNull(FaceRoiSpec.payload(result.body.replace("0.25", "0.99"), fields, 1.0))
    }
}
