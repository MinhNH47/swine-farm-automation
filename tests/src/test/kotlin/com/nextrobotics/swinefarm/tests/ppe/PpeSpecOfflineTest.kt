package com.nextrobotics.swinefarm.tests.ppe

import com.nextrobotics.swinefarm.api.spec.PpeSpec
import com.nextrobotics.swinefarm.api.spec.PpeSpec.Item
import com.nextrobotics.swinefarm.api.spec.PpeSpec.Status
import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.tests.support.readAllPages
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull
import java.time.LocalDate

/** Kiểm phần đọc JSON bằng dữ liệu tự đặt; tên trường ở đây không phải hợp đồng API thật. */
class PpeSpecOfflineTest {
    private val contract = PpeSpec.LogContract("id|event|t|cam|st|miss|img", "ok|bad|unknown", "shirt|trousers|boots")

    private fun row(id: Int, time: String = "2026-12-24T03:00:00Z", status: String = "bad", missing: String = """["boots"]""") =
        """{"id":$id,"event":"E$id","t":"$time","cam":"CAM-A","st":"$status","miss":$missing,"img":null}"""

    private fun list(vararg rows: String) = ApiResult(200, rows.joinToString(",", "[", "]"))

    @Test
    fun readsStatusMissingItemsAndNullEvidence() {
        val entry = PpeSpec.entries(list(row(1, missing = """["trousers","boots"]""")), contract)?.single()
        assertNotNull(entry)
        assertEquals(listOf(Status.NON_COMPLIANT, listOf(Item.TROUSERS, Item.BOOTS), null), listOf(entry.status, entry.missing, entry.evidence))
    }

    @Test
    fun missingFieldOrUnknownValueIsNotEmptyList() {
        assertNull(PpeSpec.entries(list("""{"id":1}"""), contract))
        assertNull(PpeSpec.entries(list(row(1, status = "other")), contract))
        assertNull(PpeSpec.entries(list(row(1, missing = "null")), contract))
        assertNull(PpeSpec.entries(ApiResult(200, "{}"), contract))
        assertEquals(emptyList<Any>(), PpeSpec.entries(ApiResult(200, """{"items":[],"total":0}"""), contract))
    }

    @Test
    fun countsUseVietnamMidnight() {
        val entries = PpeSpec.entries(
            list(row(1, "2026-12-23T16:59:59Z"), row(2, "2026-12-23T17:00:00Z"), row(3, "2026-12-24T16:59:59Z", "ok", "[]"), row(4, "2026-12-24T17:00:00Z")),
            contract,
        )
        assertNotNull(entries)
        assertEquals(listOf(2, 1), PpeSpec.counts(entries, LocalDate.of(2026, 12, 24)))
    }

    @Test
    fun summaryNeedsEveryField() {
        assertEquals(listOf(3, 1, 0), PpeSpec.summary(ApiResult(200, """{"data":{"a":3,"b":1,"c":0}}"""), "a|b|c"))
        assertNull(PpeSpec.summary(ApiResult(200, """{"a":3,"b":1}"""), "a|b|c"))
    }

    @Test
    fun uncheckedItemMustBeJsonNull() {
        fun rules(boots: String) = PpeSpec.rules(ApiResult(200, """[{"n":"Set","a":"Blue","b":"Blue"$boots}]"""), "n|a|b|c")
        assertEquals(mapOf(Item.SHIRT to "Blue", Item.TROUSERS to "Blue", Item.BOOTS to null), rules(""","c":null""")?.single()?.colours)
        listOf("", ""","c":"""", ""","c":"null"""").forEach { assertNull(rules(it), it) }
        assertEquals(emptyList<Any>(), PpeSpec.rules(ApiResult(200, "[]"), "n|a|b|c"))
    }

    @Test
    fun renamedRulesKeepOtherSetsAndSource() {
        val source = ApiResult(200, """[{"n":"One","a":null,"id":1},{"n":"Two","a":"Blue","id":2}]""")
        assertEquals("""[{"n":"New","a":null,"id":1}, {"n":"Two","a":"Blue","id":2}]""", PpeSpec.renamedRules(source, "n|a|b|c", "New"))
        assertEquals("""[{"n":"One","a":null,"id":1}, {"n":"Two","a":"Blue","id":2}]""", PpeSpec.rawRules(source))
        assertNull(PpeSpec.renamedRules(ApiResult(200, "[]"), "n|a|b|c", "New"))
    }

    @Test
    fun colourWithoutHueNeedsBothNulls() {
        fun colours(from: String, to: String) = PpeSpec.colours(ApiResult(200, """[{"n":"Red","f":$from,"t":$to}]"""), "n|f|t")
        assertEquals(PpeSpec.Colour("Red", 95 to 140), colours("95", "140")?.single())
        assertEquals(PpeSpec.Colour("Red", null), colours("null", "null")?.single())
        assertNull(colours("95", "null"))
    }

    @Test
    fun workZoneReadsOnlyThePpePart() {
        val body = """{"pig":{"p":[[0,0]],"a":"x","n":9},"ppe":{"p":[[0,0],[960,540],{"x":1920,"y":1080}],"a":"bottom","n":3}}"""
        val zone = PpeSpec.workZone(ApiResult(200, body), "ppe.p|ppe.a|ppe.n", "1920|1080")
        assertEquals(PpeSpec.WorkZone(listOf(0.0 to 0.0, 0.5 to 0.5, 1.0 to 1.0), "bottom", 3), zone)
        assertNull(PpeSpec.workZone(ApiResult(200, body), "ppe.p|ppe.a|ppe.missing", "1920|1080"))
        assertNull(PpeSpec.workZone(ApiResult(200, body), "ppe.p|ppe.a|ppe.n", "1|1"))
    }

    @Test
    fun restoredZoneKeepsNewestPigZone() {
        fun zone(pig: Int, ppe: Int) = ApiResult(200, """{"data":{"pig":{"n":$pig},"ppe":{"p":[[$ppe,0]],"a":"b$ppe","n":$ppe},"at":$pig}}""")
        val paths = "data.ppe.p|data.ppe.a|data.ppe.n"
        assertEquals("""{"pig":{"n":9},"ppe":{"p":[[3,0]],"a":"b3","n":3},"at":9}""", PpeSpec.restoredZone(zone(9, 5), zone(1, 3), paths))
        assertNull(PpeSpec.restoredZone(ApiResult(200, """{"data":{"pig":{}}}"""), zone(1, 3), paths))
        assertNull(PpeSpec.restoredZone(zone(9, 5), ApiResult(200, "{}"), paths))
    }

    @Test
    fun readsEveryPageBeforeComparing() {
        val pages = mapOf(0 to """{"items":[${row(1)},${row(2)}],"total":3}""", 2 to """{"items":[${row(3)}],"total":3}""")
        fun read(source: Map<Int, String>) = readAllPages(
            { PpeSpec.entries(it, contract).orEmpty() }, { it.id }, { error(it) }, { ApiResult(200, source.getValue(it)) },
        )
        assertEquals(listOf("1", "2", "3"), read(pages).map { it.id })
        assertThrows(IllegalStateException::class.java) { read(pages + (2 to """{"items":[${row(2)}],"total":3}""")) }
        assertThrows(IllegalStateException::class.java) { read(pages + (2 to """{"items":[],"total":4}""")) }
    }
}
