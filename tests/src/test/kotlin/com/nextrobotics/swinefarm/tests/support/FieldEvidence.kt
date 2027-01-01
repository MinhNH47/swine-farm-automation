package com.nextrobotics.swinefarm.tests.support

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.nextrobotics.swinefarm.core.config.EnvConfig
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import org.junit.jupiter.api.Assertions.assertTrue

/** Mỗi checkpoint có tệp JSON riêng, tạo trước khi xác nhận mốc của lần thao tác hiện tại. */
internal class FieldEvidence(testId: String, directoryKey: String) {
    private val checkpoints: InstallationCheckpoints
    private val accepted = mutableMapOf<String, InstallationCheckpoints.Request>()

    init {
        val root = EnvConfig.optional(directoryKey)?.let(Path::of)
        if (root == null || !Files.isDirectory(root)) blockedAt(1, "cần thư mục $directoryKey")
        checkpoints = InstallationCheckpoints(root, testId)
    }

    fun read(step: Int, label: String, instruction: String, vararg fields: String, observe: () -> Unit = {}): JsonObject {
        val request = checkpoints.request(label, listOf(instruction, "Ghi $label.json với các trường: ${fields.joinToString()}. Xác nhận sau khi ghi xong."))
        val completed = checkpoints.await(request, observe = observe) ?: blockedAt(step, "thiếu xác nhận $label")
        val file = request.confirmed.resolveSibling("$label.json")
        val data = try {
            val modified = Files.getLastModifiedTime(file).toInstant()
            if (modified < request.issued || modified > completed.plusSeconds(1)) blockedAt(step, "bằng chứng $label ngoài thời gian thao tác")
            JsonParser.parseString(Files.readString(file)).takeIf { it.isJsonObject }?.asJsonObject
        } catch (_: IOException) {
            null
        } catch (_: com.google.gson.JsonParseException) {
            null
        }
        if (data == null || fields.any { !data.has(it) || data.get(it).isJsonNull }) blockedAt(step, "thiếu hoặc sai định dạng bằng chứng $label")
        accepted[label] = request
        return data
    }

    fun attachment(label: String, suffix: String, step: Int): ByteArray {
        val request = accepted[label] ?: blockedAt(step, "chưa xác nhận checkpoint $label")
        require(suffix in setOf(".pdf", "-farm.png", "-driver.png"))
        val file = request.confirmed.resolveSibling(label + suffix)
        return try {
            if (Files.getLastModifiedTime(file).toInstant() < request.issued) blockedAt(step, "tệp $label$suffix có từ trước lượt")
            Files.readAllBytes(file).takeIf { it.isNotEmpty() } ?: blockedAt(step, "tệp $label$suffix rỗng")
        } catch (_: IOException) {
            blockedAt(step, "không đọc được tệp $label$suffix")
        }
    }

    fun export(name: String, contents: String) {
        val request = checkpoints.request(name, listOf("Tệp máy tạo, dùng lại với RUN của bộ đo nếu cần."))
        Files.writeString(request.confirmed.resolveSibling("$name.csv"), contents)
    }
}

internal class ObservedFields(private val row: JsonObject, private val step: Int) {
    fun text(key: String): String = row.get(key)?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }?.asString
        ?: blockedAt(step, "thiếu chuỗi $key trong bằng chứng")

    fun flag(key: String): Boolean = row.get(key)?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isBoolean }?.asBoolean
        ?: blockedAt(step, "thiếu giá trị đúng/sai $key trong bằng chứng")

    fun int(key: String): Int = row.get(key)?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isNumber }?.asString?.toIntOrNull()
        ?: blockedAt(step, "thiếu số nguyên $key trong bằng chứng")

    fun rows(key: String): List<ObservedFields> = row.get(key)?.takeIf { it.isJsonArray }?.asJsonArray?.map {
        ObservedFields(it.takeIf { value -> value.isJsonObject }?.asJsonObject ?: blockedAt(step, "$key phải chứa object"), step)
    } ?: blockedAt(step, "thiếu danh sách $key trong bằng chứng")

    fun expect(message: String, value: Boolean) = assertTrue(value, "Bước $step: $message")
}
