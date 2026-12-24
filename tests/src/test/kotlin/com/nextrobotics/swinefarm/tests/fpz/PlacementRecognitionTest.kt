package com.nextrobotics.swinefarm.tests.fpz

import com.nextrobotics.swinefarm.api.spec.FaceSpec.LogField
import com.nextrobotics.swinefarm.api.spec.FaceSpec.ProfileField
import com.nextrobotics.swinefarm.api.spec.FaceSpec.Record
import com.nextrobotics.swinefarm.core.utils.TimeText
import com.nextrobotics.swinefarm.pages.face.FaceVerificationPage
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull
import java.time.Duration
import java.time.Instant

@Tag("TCFPZ")
class PlacementRecognitionTest : PlacementSupport() {
    @Test
    @Tag("TCFPZ_009") @Tag("AccuracyAcceptanceCase")
    @DisplayName("TCFPZ_009 Đứng ngoài vùng 20 giây rồi vào trong, chỉ một lượt Approved trong 5 giây")
    fun TCFPZ_009() {
        requirePeople()
        val camera = fixture(true)
        val zone = saved(camera, 1)
        if (zone.corner.x > 50) blocked(1, "vùng phải nằm trong nửa trái")
        val person = requireConfig(PERSON_A)
        val names = profileNames(1) ?: blocked(1, "thiếu trường hồ sơ")
        val profile = profileRows(1).map { Record(it, names) }.singleOrNull { it.text(ProfileField.FULL_NAME) == person }
        if (!isStatus(profile?.text(ProfileField.STATUS), "Active")) blocked(1, "cần một hồ sơ Active duy nhất")
        val idField = requireConfig("SF_TCFPZ_LOG_ID")
        val fields = logNames(1) ?: blocked(1, "thiếu trường nhật ký")
        select(camera)
        live(camera, zone, 1)
        assertTrue(verification.waitForRecent(OPEN_LIMIT), "Bước 1: danh sách gần đây")
        fun keys() = verification.recentRows().map { it.key }
        fun events(step: Int): Map<String, Record<LogField>> {
            val rows = rowsOf(api { accessLog(LOG_LIMIT, camera.code) }, step, "nhật ký camera")
            val entries = rows.associate { row ->
                val event = Record(row, fields)
                val id = row.get(idField)?.takeIf { it.isJsonPrimitive }?.asString?.takeIf { it.isNotBlank() }
                    ?: blocked(step, "thiếu ID lượt")
                if (event.text(LogField.CAMERA) == null) blocked(step, "thiếu mã camera của lượt")
                assertSame(camera.code, event.text(LogField.CAMERA), "Bước $step: lượt đúng camera")
                id to event
            }
            assertTrue(entries.size == rows.size, "Bước $step: ID lượt duy nhất")
            return entries
        }
        val initial = events(1)
        assertTrue(face.waitUntil { keys().size == minOf(5, initial.size) }, "Bước 1: đủ dòng gần đây")
        val baseline = keys()
        log.info("Bước 1: {} dòng gần đây", baseline.size)
        fun unchanged() = assertSame(baseline, keys(), "Bước 3: không có dòng mới ngoài vùng")
        val outside = requestAction("outside", listOf("Người A đã đồng ý thử, đứng nửa phải ngoài oval ít nhất 20 giây.",
            "Sau 20 giây ghi giờ bắt đầu đứng ngoài vào confirmed. Giữ vị trí tới tín hiệu inside."))
        val end = outside.issued.plusSeconds(600)
        var start: Instant? = null
        while (start == null && Instant.now() < end) {
            unchanged()
            start = checkpoints().await(outside, Duration.ofMillis(200))
        }
        if (start == null || Instant.now() < start.plusSeconds(20) || Instant.now() < outside.issued.plusSeconds(20)) blocked(2, "chưa xác nhận đủ 20 giây ngoài oval")
        unchanged()
        assertSame(initial.keys, events(3).keys, "Bước 3: không thêm ID lượt ngoài vùng")

        val added = mutableMapOf<List<String>, Instant>()
        fun observe() {
            val rows = keys().filterNot { it in baseline }
            assertTrue(rows.size <= 1, "Bước 5: không có hai dòng mới cùng lúc")
            rows.forEach { added.putIfAbsent(it, Instant.now()) }
        }
        val entered = awaitPerson(4, "inside", "Vào trong oval, ghi chính xác giờ vào, rời đi sau ít nhất 5 giây.", ::observe)
        val deadline = entered.plusMillis(LIVE_LIMIT)
        val left = Duration.between(Instant.now(), deadline).toMillis()
        if (left > 0) face.waitUntil(left) { observe(); false }
        observe()
        val seen = added.entries.singleOrNull()
        assertNotNull(seen, "Bước 5: đúng một dòng mới")
        assertTrue(seen.value in entered..deadline, "Bước 5: dòng hiện trong 5 giây từ lúc vào")
        val event = (events(5) - initial.keys).values.singleOrNull()
        assertNotNull(event, "Bước 5: đúng một ID lượt mới")
        val time = event.time(LogField.TIME) ?: blocked(5, "không đọc được giờ lượt")
        if (time.nano == 0 && time < entered && time.epochSecond == entered.epochSecond) {
            blocked(5, "giờ server chỉ đến giây, không phân biệt được lượt trước và sau mốc vào trong cùng giây")
        }
        assertTrue(time in entered..deadline, "Bước 5: giờ lượt thuộc cửa sổ nhận diện")
        assertSame(listOf(person, TimeText.vietnamLines(time).last(), FaceVerificationPage.APPROVED), seen.key,
            "Bước 5: khớp người, giờ và Approved")
        assertTrue(event.text(LogField.PERSON) == person && isStatus(event.text(LogField.STATUS), FaceVerificationPage.APPROVED),
            "Bước 5: API xác nhận đúng hồ sơ và kết quả")
    }
}
