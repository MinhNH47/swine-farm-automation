package com.nextrobotics.swinefarm.tests.role

import com.google.gson.Gson
import com.nextrobotics.swinefarm.core.config.Role
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path

class AcceptanceDocumentsOfflineTest {
    @TempDir
    private lateinit var workspace: Path

    @Test
    fun agreesWithTheSameMatrixUsedByTheLiveChecks() {
        val input = Role.entries.associate { it.name to RoleAcceptanceMatrix(it).documentRows() }
        documents(input).check(EMPTY_PERMISSIONS)
    }

    @Test
    fun twoDocumentsAgreeingOnIncorrectOperatorAccessStillFail() {
        val input = Role.entries.associate { role ->
            val rows = RoleAcceptanceMatrix(role).documentRows()
            role.name to if (role == Role.OPERATOR) rows + ("10" to "allowed") else rows
        }
        val documents = documents(input)
        assertThrows(AssertionError::class.java) { documents.check(EMPTY_PERMISSIONS) }
    }

    private fun documents(input: Map<String, Map<String, String>>): AcceptanceDocuments {
        val matrix = mapOf(
            "id" to "matrix-qa", "version" to "v1", "approvals" to mapOf("developer" to "dev", "client" to "client"),
            "permissionGroups" to EMPTY_PERMISSIONS, "rows" to input,
        )
        val results = input.mapValues { (_, entries) ->
            val channel = entries.mapValues { (_, value) -> mapOf("expected" to value, "observed" to value, "result" to "pass") }
            mapOf("web" to channel, "api" to channel)
        }
        val report = mapOf("matrixId" to "matrix-qa", "matrixVersion" to "v1", "results" to results)
        val gson = Gson()
        val matrixPath = Files.writeString(workspace.resolve("matrix.json"), gson.toJson(matrix))
        val reportPath = Files.writeString(workspace.resolve("report.json"), gson.toJson(report))
        return AcceptanceDocuments.read(matrixPath.toString(), reportPath.toString())
    }

    private companion object {
        val EMPTY_PERMISSIONS = emptyMap<String, Map<String, String>>()
    }
}
