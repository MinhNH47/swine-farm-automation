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
