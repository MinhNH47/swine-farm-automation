package com.nextrobotics.swinefarm.tests.role

import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.tests.support.blockedAt
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import java.nio.file.Files
import java.nio.file.Path

/** Hai tài liệu nghiệm thu do hai bên bàn giao, được đọc trước các lượt kiểm trực tiếp. */
internal class AcceptanceDocuments private constructor(private val signed: JsonObject, private val submitted: JsonObject) {
    fun check(expectedApi: Map<String, Map<String, String>>) {
        val version = signature(signed, "version")
        assertTrue(version.isNotBlank() && version == signature(submitted, "matrixVersion") &&
            signature(signed, "id") == signature(submitted, "matrixId") && signature(signed, "id").isNotBlank(),
            "Bước 1: báo cáo đã nộp tham chiếu đúng mã và phiên bản ma trận")
        val approvals = signed.get("approvals")?.takeIf { it.isJsonObject }?.asJsonObject
        val developerApproval = approvals?.let { signature(it, "developer") }.orEmpty()
        val clientApproval = approvals?.let { signature(it, "client") }.orEmpty()
        assertTrue(developerApproval.isNotBlank() && clientApproval.isNotBlank() && developerApproval != clientApproval,
            "Bước 1: ma trận lưu hai mã phê duyệt của các bên")
        assertTrue(signed.get("permissionGroups") == Gson().toJsonTree(expectedApi),
            "Bước 1: ma trận API đã ký khớp bảng quyền cấu hình cho đợt nghiệm thu")
        val matrixRows = section(signed, "rows")
        val report = section(submitted, "results")
        for (role in Role.entries) {
            val signedRows = section(matrixRows, role.name)
            val requirement = RoleAcceptanceMatrix(role).documentRows()
            val usage = section(report, role.name)
            for (channel in listOf("web", "api")) {
                val testedRows = section(usage, channel)
                val rowIds = (1..12).map(Int::toString).toSet()
                assertEquals(rowIds, testedRows.keySet(), "Bước 1: báo cáo có đủ mười hai chức năng")
                assertEquals(rowIds, signedRows.keySet(), "Bước 1: ma trận của nhóm có đủ mười hai chức năng")
                for (key in rowIds) {
                    val expected = signature(signedRows, key)
                    val entry = section(testedRows, key)
                    assertTrue(expected == requirement.getValue(key) && signature(entry, "expected") == expected &&
                        signature(entry, "observed") == expected && signature(entry, "result") == "pass",
                        "Bước 1: kết quả báo cáo của từng chức năng khớp nội dung đã ký")
                }
            }
        }
    }

    private fun section(parent: JsonObject, key: String): JsonObject =
        parent.get(key)?.takeIf { it.isJsonObject }?.asJsonObject
            ?: blockedAt(1, "tài liệu nghiệm thu thiếu mục $key")

    private fun signature(parent: JsonObject, key: String): String =
        parent.get(key)?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }?.asString.orEmpty()

    companion object {
        fun read(matrixPath: String, reportPath: String): AcceptanceDocuments {
            val matrix = resolve(matrixPath)
            val report = resolve(reportPath)
            if (matrix == report) blockedAt(1, "cần hai tài liệu nguồn của ma trận và báo cáo")
            return AcceptanceDocuments(document(matrix), document(report))
        }

        private fun resolve(path: String): Path =
            runCatching { Path.of(path).toRealPath() }.getOrNull()?.takeIf { Files.isRegularFile(it) && it.fileName.toString().endsWith(".json", ignoreCase = true) }
                ?: blockedAt(1, "chưa có tài liệu nghiệm thu gốc đã cấp")

        private fun document(path: Path): JsonObject =
            runCatching { JsonParser.parseString(Files.readString(path)).asJsonObject }.getOrNull()
                ?: blockedAt(1, "cần tài liệu nghiệm thu dạng JSON và đọc được")
    }
}
