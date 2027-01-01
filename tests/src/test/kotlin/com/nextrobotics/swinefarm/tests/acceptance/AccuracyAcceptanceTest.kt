package com.nextrobotics.swinefarm.tests.acceptance

import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.tests.performance.Measurement
import com.nextrobotics.swinefarm.tests.support.FieldEvidence
import com.nextrobotics.swinefarm.tests.support.ObservedFields
import com.nextrobotics.swinefarm.tests.support.blockedAt
import java.time.Instant
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

@Tag("TCACC")
@Tag("manual")
@Tag("AccuracyAcceptanceCase")
class AccuracyAcceptanceTest {
    @Test
    @Tag("TCACC_001")
    @DisplayName("TCACC_001 FaceID đạt từ 99% trên 200 lượt trước và sau đăng ký tại hai trại")
    fun TCACC_001() = run("TCACC_001") { proof ->
        val selected = mutableListOf<ActualTurn>()
        val batches = (1..2).flatMap { farm ->
            var registered: Map<String, String>? = null
            var registrationRequested = false
            withRestoration({
                try {
                    if (registrationRequested) {
                        val disabled = proof.profiles(farm, 8, "Disabled", "Khóa đúng các hồ sơ đã tạo trong lượt")
                        val ids = registered
                        if (ids != null) assertEquals(ids, disabled, "Bước 8: Khóa đúng 10 hồ sơ vừa tạo")
                    }
                } finally {
                    proof.pipeline(farm, false, 8, "Tắt pipeline ở trại $farm")
                }
            }) {
                proof.pipeline(farm, true, 1, "Bật FaceID Access Control ở cổng của trại $farm")
                val before = proof.turns(2, "farm-$farm-before", "Cho 10 người đặt mặt trước đăng ký, 5 lượt mỗi người. Đối chiếu Access Log và khối gần đây")
                registrationRequested = true
                val activeProfiles = proof.profiles(farm, 3, "Active", "Đăng ký 10 hồ sơ test trong FaceID Registration")
                registered = activeProfiles
                val after = proof.turns(4, "farm-$farm-after", "Cho cùng 10 người đặt mặt sau đăng ký, 5 lượt mỗi người. Đối chiếu Access Log và khối gần đây")
                val validBefore = before.concluded()
                val validAfter = after.concluded()
                val subjects = validBefore.map { it.first.subject }.toSet()
                proof.farm(farm, before + after, 5)
                assertEquals(10, subjects.size, "Bước 5: 10 người khác nhau mỗi trại")
                assertEquals(subjects, activeProfiles.keys, "Bước 5: Mười người thử có đúng hồ sơ vừa đăng ký")
                assertEquals(subjects, validAfter.map { it.first.subject }.toSet(), "Bước 5: Cùng 10 người sau đăng ký")
                listOf(validBefore to "Denied", validAfter to "Approved").forEach { (phase, expected) ->
                    assertEquals(50, phase.size, "Bước 5: 50 lượt hợp lệ mỗi giai đoạn")
                    assertTrue(phase.groupingBy { it.first.subject }.eachCount().values.all { it == 5 }, "Bước 5: 5 lượt hợp lệ mỗi người")
                    assertTrue(phase.all { it.first.expected == expected }, "Bước 5: Phân loại trước và sau đăng ký")
                }
                if (farm == 1) selected += validBefore.map { it.second }
                validBefore + validAfter
            }
        }
        assertEquals(2, batches.map { it.first.farm }.distinct().size, "Bước 6: Kết quả từ hai trại")
        checkAccuracy(batches, 200, 2, 7) { standard, actual ->
            actual.result == standard.expected && if (standard.expected == "Approved") actual.person == standard.subject
            else actual.person == "Unknown Face"
        }
        val run = EnvConfig.optional("SF_TCACC_RUN") ?: blockedAt(7, "thiếu SF_TCACC_RUN để xuất 50 mã cho TCPERF_007")
        val csv = listOf("run,id,recentRows") + selected.map { "${csvCell(run)},${csvCell(it.id)},${it.recentRows}" }
        assertEquals(selected.map { it.id }, Measurement(run, 7, csv).exportedTurns(), "Bước 7: 50 mã lượt đọc được bởi TCPERF_007")
        proof.field.export("tcp-perf-007", csv.joinToString("\n"))
    }

    @Test
    @Tag("TCACC_002")
    @DisplayName("TCACC_002 Tỉ lệ cho qua hoặc nhận nhầm người lạ và hồ sơ hết hạn không quá 1%")
    fun TCACC_002() = run("TCACC_002") { proof ->
        val unknown = positiveSize("SF_TCACC_002_STRANGERS")
        val expired = positiveSize("SF_TCACC_002_EXPIRED")
        val unknownReason = EnvConfig.optional("SF_TCACC_002_REASON") ?: blockedAt(3, "cần nhãn lý do chưa đăng ký")
        withRestoration({ proof.pipeline(1, false, 5, "Tắt pipeline FaceID") }) {
            proof.pipeline(1, true, 1, "Bật pipeline FaceID cho camera nghiệm thu")
            val rows = proof.turns(2, "face-denials", "Phát đủ lượt người lạ và hết hạn. Xuất nhật ký, lý do và thay đổi khối gần đây")
            assertTrue(rows.all { it.first.eligible }, "Bước 2: Toàn bộ lượt thử đáp ứng điều kiện mẫu")
            assertEquals(unknown, rows.count { it.first.expected == "Stranger" }, "Bước 3: Đủ lượt người lạ")
            assertEquals(expired, rows.count { it.first.expected == "Expired" }, "Bước 3: Đủ lượt hết hạn")
            checkAccuracy(rows, unknown + expired, (unknown + expired) / 100, 4) { standard, actual ->
                val stranger = standard.expected == "Stranger"
                val person = if (stranger) "Unknown Face" else standard.subject
                assertTrue(actual.result == "Approved" || actual.result == "Denied", "Bước 3: Mỗi lượt phải có quyết định; Unknown chưa đáp ứng")
                val correct = actual.result == "Denied" && actual.person == person
                if (correct) assertEquals(if (stranger) unknownReason else "FaceID expired", actual.reason, "Bước 3: Lý do từ chối")
                correct
            }
        }
    }

    @Test
    @Tag("TCACC_003")
    @DisplayName("TCACC_003 Face Monitoring nhận đúng mỗi người ít nhất một lần và tạo đúng event")
    fun TCACC_003() = run("TCACC_003") { proof ->
        withRestoration({ proof.pipeline(1, false, 5, "Tắt pipeline Face Monitoring") }) {
            proof.pipeline(1, true, 1, "Bật pipeline Face Monitoring")
            val rows = proof.turns(2, "monitoring", "Hai người quen, hai người lạ. Ghi từng lượt, đối chiếu Access Log và AI Events")
            val byPerson = rows.groupBy { it.first.subject }
            assertEquals(4, byPerson.size, "Bước 2: Bốn người khác nhau")
            assertTrue(byPerson.values.all { trials -> trials.size in 1..3 && trials.map { it.first.expected }.distinct().size == 1 },
                "Bước 2: Mỗi người tối đa ba lượt và cùng nhóm")
            assertEquals(2, byPerson.values.count { it.first().first.expected == "Approved" }, "Bước 2: Hai người quen")
            assertEquals(2, byPerson.values.count { it.first().first.expected == "Denied" }, "Bước 2: Hai người lạ")
            assertTrue(rows.none { (standard, actual) -> standard.expected == "Approved" && actual.eventId.isNotBlank() },
                "Bước 4: Không có event AI Events của người đã đăng ký ở bất kỳ lượt nào")
            val ids = mutableSetOf<String>()
            for (trials in byPerson.values) {
                val correct = trials.filter { (standard, actual) ->
                    standard.eligible && actual.id.isNotBlank() && actual.result == standard.expected &&
                        (standard.expected != "Approved" || actual.person == standard.subject)
                }
                assertTrue(correct.isNotEmpty(), "Bước 3: Mỗi người có ít nhất một lượt đúng trong nhật ký")
                correct.forEach { (standard, actual) ->
                    if (standard.expected == "Approved") {
                        assertEquals("Low", actual.severity, "Bước 4: Lượt quen có mức Low trong nhật ký")
                    } else {
                        assertEquals("Critical", actual.severity, "Bước 4: Lượt lạ có event Critical")
                        assertTrue(actual.eventId.isNotBlank() && ids.add(actual.eventId) && actual.image.isNotBlank(),
                            "Bước 4: Mỗi lượt Critical khớp một event có ảnh")
                    }
                }
            }
        }
    }

    @Test
    @Tag("TCACC_004")
    @DisplayName("TCACC_004 Biển số đạt 99% trên 100 lượt tại tiền sát trùng và cổng bảo vệ")
    fun TCACC_004() = run("TCACC_004") { proof ->
        val rows = (1..2).flatMap { farm ->
            listOf("prewash" to 35, "gate" to 15).flatMap { (point, size) ->
                withRestoration({ proof.pipeline(farm, false, 5, "Tắt pipeline của $point", point) }) {
                    proof.pipeline(farm, true, 1, "Tick đủ camera và bật Vehicle Access Control ở $point", point)
                    proof.turns(2, "lpr-$farm-$point", "Phát lượt xe, xuất kết quả cuối của Access Log; ghi trại, vị trí và biển chuẩn").concluded().also {
                        proof.farm(farm, it, 4)
                        assertEquals(size, it.size, "Bước 4: Đủ lượt hợp lệ mỗi vị trí")
                        assertTrue(it.all { row -> row.first.point == point }, "Bước 4: Đúng vị trí của lượt")
                        if (point == "prewash") assertEquals(20, it.count { row -> row.first.subject == "A" }, "Bước 4: 20 xe nhóm A")
                        assertEquals(15, it.count { row -> row.first.subject == "B" }, "Bước 4: 15 xe nhóm B")
                    }
                }
            }
        }
        assertEquals(listOf(50, 50), rows.groupingBy { it.first.farm }.eachCount().values.sorted(), "Bước 4: Hai trại, mỗi trại 50 lượt")
        for (farm in rows.groupBy { it.first.farm }.values) {
            val groupB = farm.filter { it.first.subject == "B" }.groupBy { it.first.point }
            val prewash = groupB.getValue("prewash").map { plateOf(it.first.expected) }.toSet()
            val gate = groupB.getValue("gate").map { plateOf(it.first.expected) }.toSet()
            assertEquals(15, prewash.size, "Bước 4: 15 xe nhóm B riêng biệt")
            assertEquals(prewash, gate, "Bước 4: Cùng xe nhóm B qua hai vị trí")
            val groupA = farm.filter { it.first.subject == "A" }.map { plateOf(it.first.expected) }.toSet()
            assertEquals(20, groupA.size, "Bước 4: 20 xe khác nhau nhóm A")
            assertTrue(groupA.intersect(groupB.getValue("prewash").map { plateOf(it.first.expected) }.toSet()).isEmpty(),
                "Bước 4: Không trùng xe giữa hai nhóm")
        }
        checkAccuracy(rows, 100, 1, 4) { standard, actual -> plateOf(standard.expected) == plateOf(actual.result) }
    }

    @Test
    @Tag("TCACC_005")
    @DisplayName("TCACC_005 Kiểm 100 phiên Pig Counting theo số đếm thực tế tại hai trại")
    fun TCACC_005() = run("TCACC_005") { proof ->
        val runCode = EnvConfig.optional("SF_TCACC_RUN")?.takeIf { it.matches(Regex("[0-9]{14}")) }
            ?: blockedAt(1, "cần SF_TCACC_RUN dạng yyyymmddhhmmss")
        val rows = (1..2).flatMap { farm ->
            proof.turns(1, "pig-$farm", "Tạo các phiên có Batch ID ACC và mã chạy, nhập Expected Count theo số heo thật, chọn đúng chiều, Start, phát heo, Stop và xác nhận. Xuất Counting History.",
                countRows = ActualTurn::historyRows).also {
                proof.farm(farm, it, 4)
                assertTrue(it.all { (standard, actual) ->
                    standard.expected.toIntOrNull()?.let { n -> n in 1..150 } == true &&
                        standard.point in setOf("Inbound", "Outbound") && actual.count >= 0 &&
                        actual.result == standard.point && actual.person == "ACC$runCode"
                }, "Bước 3: Mỗi phiên đã lưu một dòng, đúng chiều, mã lô và có AI Count")
            }.filter { it.first.eligible }
        }
        assertEquals(2, rows.map { it.first.farm }.distinct().size, "Bước 4: Có hai trại")
        checkAccuracy(rows, 100, 1, 5) { s, a -> a.count == s.expected.toInt() }
    }

    @Test
    @Tag("TCACC_006")
    @DisplayName("TCACC_006 PPE đạt 99% trên 200 lượt và 5 event Violation có ảnh")
    fun TCACC_006() = run("TCACC_006") { proof ->
        val rows = (1..2).flatMap { farm ->
            listOf("in", "out").flatMap { point ->
                withRestoration({ proof.pipeline(farm, false, 6, "Bấm Stop Pipeline ở PPE Verification", point) }) {
                    proof.pipeline(farm, true, 1, "Kiểm bộ đồng phục và bật pipeline PPE ở cổng $point", point)
                    proof.turns(2, "ppe-$farm-$point", "Phát mẫu PPE; xuất Access Log, event ID, severity, ảnh đã mở và món thiếu/sai đối chiếu bảng chuẩn").concluded().also {
                        proof.farm(farm, it, 5)
                        assertTrue(it.isNotEmpty() && it.all { row -> row.first.point == point }, "Bước 5: Có lượt đúng cổng tại trại")
                    }
                }
            }
        }
        assertEquals(2, rows.map { it.first.farm }.distinct().size, "Bước 5: Hai trại")
        for (farm in rows.groupBy { it.first.farm }.values) {
            assertEquals(10, farm.map { it.first.subject }.distinct().size, "Bước 5: 10 người mỗi trại")
            assertEquals(setOf("in", "out"), farm.map { it.first.point }.toSet(), "Bước 5: Có dữ liệu ở hai cổng")
            for (person in farm.groupBy { it.first.subject }.values) {
                assertEquals(mapOf("Compliant" to 5, "Violation" to 5), person.groupingBy { it.first.expected }.eachCount(), "Bước 5: 5 lượt đúng và 5 lượt sai mỗi người")
            }
        }
        val checked = rows.filter { it.second.result == "Violation" }.take(5)
        assertEquals(5, checked.size, "Bước 4: Có năm lượt Violation mở được ảnh")
        assertEquals(5, checked.map { it.second.eventId }.filter(String::isNotBlank).distinct().size, "Bước 4: Năm event riêng")
        assertTrue(checked.all { (standard, actual) -> actual.severity == "High" && actual.image.isNotBlank() && standard.finding.isNotBlank() && actual.finding == standard.finding },
            "Bước 4: Violation tạo event High, có thông tin món thiếu hoặc sai")
        assertTrue(rows.none { it.second.result == "Compliant" && it.second.eventId.isNotBlank() }, "Bước 4: Compliant không lên AI Events")
        checkAccuracy(rows, 200, 2, 5) { s, a -> s.expected == a.result }
    }

    @Test
    @Tag("TCACC_007")
    @DisplayName("TCACC_007 Rửa xe, khử trùng và cách ly đạt 99% riêng trên từng bộ 100 lượt")
    fun TCACC_007() = run("TCACC_007") { proof ->
        val rows = (1..2).flatMap { farm ->
            val key = "SF_TCACC_007_AREAS_$farm"
            val areas = EnvConfig.optional(key)?.split('|')?.map(String::trim)?.takeIf {
                it.isNotEmpty() && it.distinct().size == it.size && it.all { area -> area.matches(Regex("[A-Za-z0-9_-]+")) }
            } ?: blockedAt(1, "cần danh sách mã khu vực thử ở $key")
            areas.flatMap { area ->
                val label = "vehicle-config-$farm-$area"
                val pre = proof.observe(1, "$label-before", "Chỉ đọc cấu hình gốc của riêng khu vực $area", "spray", "isolation")
                withRestoration({
                    try {
                        proof.pipeline(farm, false, 6, "Tắt pipeline ở khu vực $area", area)
                    } finally {
                        val after = proof.observe(6, "$label-restored", "Trả cả hai thời gian của $area về giá trị lúc đầu", "spray", "isolation")
                        assertEquals(pre.int("spray"), after.int("spray"), "Bước 6: Khôi phục thời gian khử trùng")
                        assertEquals(pre.int("isolation"), after.int("isolation"), "Bước 6: Khôi phục thời gian cách ly")
                    }
                }) {
                    val set = proof.observe(1, "$label-set", "Đặt và đọc lại thời gian phun và cách ly ở khu vực $area", "spray", "isolation")
                    assertEquals(listOf(60, 60), listOf(set.int("spray"), set.int("isolation")), "Bước 1: Hai cấu hình thử là 1 phút")
                    proof.pipeline(farm, true, 1, "Tick đủ camera, bật pipeline khu vực $area", area)
                    proof.turns(2, "vehicle-stages-$farm-$area", "Phát video TCACC_004, ghi tham chiếu từng video trong bảng chuẩn và kết quả cuối từng bước").also {
                        proof.farm(farm, it, 4)
                        assertTrue(it.isNotEmpty() && it.all { row -> row.first.reference.isNotBlank() }, "Bước 3: Có tham chiếu video/lượt TCACC_004")
                    }.concluded()
                }
            }
        }
        for (stage in listOf("wash", "spray", "isolation")) {
            val included = rows.filter { (standard, _) ->
                standard.point == stage && (stage == "wash" || timedOutcome(standard.seconds) != null) &&
                    (stage != "spray" || standard.gap in 0..10)
            }
            assertEquals(2, included.map { it.first.farm }.distinct().size, "Bước 4: Mỗi bước có hai trại")
            checkAccuracy(included, 100, 1, 5) { s, a ->
                a.result == (if (stage == "wash") s.expected else timedOutcome(s.seconds))
            }
        }
    }

    private fun run(id: String, block: (AccuracyRun) -> Unit) = block(AccuracyRun(id))

    private fun positiveSize(key: String): Int = EnvConfig.optional(key)?.toIntOrNull()?.takeIf { it > 0 }
        ?: blockedAt(2, "cần số lượt dương ở $key")

    private fun csvCell(value: String) = "\"" + value.replace("\"", "\"\"") + "\""

    private fun List<Pair<StandardTurn, ActualTurn>>.concluded() =
        filter { (standard, actual) -> standard.eligible && actual.result.isNotBlank() && !actual.result.equals("Unknown", true) }

    private fun checkAccuracy(rows: List<Pair<StandardTurn, ActualTurn>>, total: Int, maxWrong: Int, step: Int,
                              correct: (StandardTurn, ActualTurn) -> Boolean) {
        assertEquals(total, rows.size, "Bước $step: Cỡ mẫu hợp lệ")
        assertEquals(rows.size, rows.map { it.second.id }.filter(String::isNotBlank).distinct().size, "Bước $step: Mã lượt kết luận riêng biệt")
        val wrong = rows.count { (standard, actual) -> !correct(standard, actual) }
        assertTrue(wrong <= maxWrong && wrong * 100L <= total, "Bước $step: Sai $wrong/$total lượt, giới hạn ${maxWrong} và 1%")
    }

    private fun <T> withRestoration(restore: () -> Unit, run: () -> T): T {
        var failed: Throwable? = null
        try {
            return run()
        } catch (failure: Throwable) {
            failed = failure
            throw failure
        } finally {
            try {
                restore()
            } catch (restoreError: Throwable) {
                val failure = failed
                if (failure == null) throw restoreError
                if (failure is org.opentest4j.TestAbortedException) throw AssertionError("Cần hoàn nguyên thử nghiệm", restoreError).apply { addSuppressed(failure) }
                failure.addSuppressed(restoreError)
            }
        }
    }
}

private class AccuracyRun(id: String) {
    val field = FieldEvidence(id, "SF_TCACC_CHECKPOINTS")

    fun observe(step: Int, label: String, instruction: String, vararg fields: String) =
        ObservedFields(field.read(step, label, instruction, *fields), step)

    fun pipeline(farm: Int, running: Boolean, step: Int, instruction: String, point: String = "all") {
        val label = "pipeline-$farm-$point-${if (running) "start" else "stop"}"
        val obs = observe(step, label, "$instruction. Cung cấp danh sách camera cấu hình và trạng thái từng camera từ UI/API.", "expected", "cameras")
        val expected = obs.rows("expected").map { it.text("id") }
        val cameras = obs.rows("cameras")
        obs.expect("Đủ camera riêng biệt và đúng trạng thái pipeline", expected.isNotEmpty() && expected.none(String::isBlank) &&
            expected.distinct().size == expected.size && cameras.map { it.text("id") }.sorted() == expected.sorted() &&
            cameras.all { it.flag("running") == running })
    }

    fun profiles(farm: Int, step: Int, status: String, instruction: String): Map<String, String> {
        val obs = observe(step, "profiles-$farm-$status", "$instruction. Xuất id, subject và status từ Registered Profiles.", "profiles")
        val rows = obs.rows("profiles")
        obs.expect("10 hồ sơ có mã riêng biệt ở trạng thái $status", rows.map { it.text("id") }.filter(String::isNotBlank).distinct().size == 10 &&
            rows.size == 10 && rows.all { it.text("status") == status })
        val subjects = rows.associate { it.text("subject") to it.text("id") }
        obs.expect("Mỗi hồ sơ khớp đúng một người thử", subjects.size == 10 && subjects.keys.none(String::isBlank))
        return subjects
    }

    fun farm(farm: Int, rows: List<Pair<StandardTurn, ActualTurn>>, step: Int) {
        val farms = (1..2).map { index ->
            EnvConfig.optional("SF_TCACC_FARM_$index")?.takeIf(String::isNotBlank) ?: blockedAt(step, "cần SF_TCACC_FARM_$index")
        }
        assertNotEquals(farms[0], farms[1], "Bước $step: Mã hai trại khác nhau")
        assertTrue(rows.all { it.first.farm == farms[farm - 1] }, "Bước $step: Bảng chuẩn ghi đúng trại của checkpoint")
    }

    fun turns(step: Int, label: String, instruction: String,
              countRows: (ActualTurn) -> Int = ActualTurn::recentRows): List<Pair<StandardTurn, ActualTurn>> {
        val plan = observe(step, "$label-standard", "Hai bên chỉ ghi bảng chuẩn đã chốt. Chờ checkpoint tiếp theo mới bắt đầu phát mẫu.", "turns")
        val standard = plan.rows("turns").map(::groundTruth)
        val started = Instant.now()
        val observed = observe(step, "$label-evidence", instruction, "turns").rows("turns").map(::productRow)
        val pairs = try {
            pairTurns(standard, observed)
        } catch (_: IllegalArgumentException) {
            blockedAt(step, "mẫu chuẩn và kết quả không đối chiếu được theo mã lượt")
        }
        val identified = observed.filter { it.id.isNotBlank() }
        assertTrue(identified.all { it.time >= started && it.time <= Instant.now() && countRows(it) == 1 },
            "Bước $step: Mỗi lượt AI nhận được có đúng một dòng mới trong khung thời gian chạy")
        assertTrue(observed.all { it.id.isNotBlank() || it.result.isBlank() && countRows(it) == 0 },
            "Bước $step: Lượt chưa nhận không có dòng hay kết luận")
        return pairs
    }
}
