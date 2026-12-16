package com.nextrobotics.swinefarm.tests.installation

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.nextrobotics.swinefarm.core.utils.TimeText
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardOpenOption.CREATE_NEW
import java.nio.file.StandardWatchEventKinds.ENTRY_CREATE
import java.nio.file.StandardWatchEventKinds.ENTRY_MODIFY
import java.time.Duration
import java.time.Instant
import java.time.format.DateTimeFormatter
import java.util.concurrent.TimeUnit

internal object InstallationFixtures {
    data class Camera(
        val cpCode: String, val webId: String, val name: String, val zone: String, val ip: String,
        val models: Set<String>, val hardwareDown: Boolean,
    )

    data class Inventory(val edge: String, val cameras: List<Camera>)

    fun readInventory(path: Path, farm: String, count: Int): Inventory {
        val json = runCatching { JsonParser.parseString(Files.readString(path)).asJsonObject }.getOrNull()
            ?: error("Inventory $farm cần là JSON đúng schema")
        val rows = json.getAsJsonArray("cameras") ?: error("Inventory $farm thiếu cameras")
        val cameras = rows.map { entry ->
            val row = entry.asJsonObject
            val models = row.getAsJsonArray("aiModels") ?: error("Inventory $farm thiếu aiModels")
            val broken = row.getAsJsonPrimitive("hardwareDown")
            require(broken?.isBoolean == true) { "Inventory $farm cần hardwareDown do IT xác nhận" }
            val assignments = models.map { model ->
                require(model.isJsonPrimitive && model.asJsonPrimitive.isString && model.asString.isNotBlank()) {
                    "Inventory $farm có nhãn AI không hợp lệ"
                }
                model.asString
            }
            require(assignments.toSet().size == assignments.size) { "Inventory $farm trùng gán AI" }
            Camera(row.string("cpCode"), row.string("webId"), row.string("name"), row.string("zone"),
                row.string("ip"), assignments.toSet(), broken.asBoolean)
        }
        require(json.string("farm") == farm && cameras.size == count && cameras.map { it.webId }.toSet().size == count &&
            cameras.map { it.cpCode }.toSet().size == count && cameras.map { it.name to it.zone }.toSet().size == count) {
            "Inventory $farm sai trại, số lượng hoặc trùng định danh"
        }
        val dedicated = assignments(farm)
        require(dedicated.all { (code, services) -> cameras.singleOrNull { it.cpCode == code }?.models == services }) {
            "Inventory $farm lệch bảng gán CI/FA/CA trong Testcases"
        }
        return Inventory(json.string("edgeDevice"), cameras)
    }

    private fun assignments(farm: String): Map<String, Set<String>> {
        val lpr = setOf("LPR", "Disinfection Time Analysis")
        val pig = setOf("Pig Counting")
        val ppe = setOf("PPE / Uniform Detection")
        val shared = mapOf("CI01" to lpr, "CI02" to lpr, "FA01" to setOf("Face Recognition"))
        return shared + if (farm == "TC1") {
            mapOf("CI03" to pig, "CI04" to pig, "CI05" to lpr, "CI06" to lpr, "CA05" to ppe, "CA19" to ppe)
        } else {
            mapOf("CI03" to lpr, "CI04" to lpr, "CI05" to pig, "CI06" to pig, "CA07" to ppe, "CA08" to ppe)
        }
    }

    private fun JsonObject.string(field: String): String {
        val value = get(field)
        require(value?.isJsonPrimitive == true && value.asJsonPrimitive.isString && value.asString.isNotBlank()) {
            "Inventory thiếu trường $field"
        }
        return value.asString.trim()
    }

    private val DISPLAY_TIME = DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm:ss")
    private val UI_TIME = Regex("""\d{2}/\d{2}/\d{4}\s+\d{2}:\d{2}:\d{2}""")

    fun uiTime(value: String): Instant? {
        val displayed = UI_TIME.find(value)?.value?.replace(Regex("""\s+"""), " ")
        return displayed?.let {
            runCatching { java.time.LocalDateTime.parse(it, DISPLAY_TIME).atZone(TimeText.VN_ZONE).toInstant() }.getOrNull()
        } ?: TimeText.parseInstant(value.trim())
    }

    fun near(observed: Instant?, actual: Instant): Boolean =
        observed != null && Duration.between(observed, actual).abs() <= Duration.ofMinutes(1)
}

/** Hands off operator actions using fresh files for each run. No infrastructure commands are issued. */
internal class InstallationCheckpoints(root: Path, testId: String) {
    private val directory = Files.createTempDirectory(root, "$testId-")

    class Request internal constructor(internal val confirmed: Path, internal val issued: Instant, val label: String)

    fun request(label: String): Request {
        val issued = Instant.now()
        Files.writeString(directory.resolve("$label.ready"), issued.toString(), CREATE_NEW)
        return Request(directory.resolve("$label.confirmed"), issued, directory.resolve(label).toString())
    }

    fun await(request: Request, timeout: Duration = Duration.ofMinutes(10)): Instant? {
        val deadline = System.nanoTime() + timeout.toNanos()
        directory.fileSystem.newWatchService().use { watcher ->
            directory.register(watcher, ENTRY_CREATE, ENTRY_MODIFY)
            while (true) {
                val confirmation = request.confirmed.takeIf(Files::isRegularFile)?.let {
                    try {
                        TimeText.parseInstant(Files.readString(it).trim())
                    } catch (_: java.io.IOException) {
                        null
                    }
                }
                if (confirmation != null && !confirmation.isBefore(request.issued.truncatedTo(java.time.temporal.ChronoUnit.SECONDS)) &&
                    !confirmation.isAfter(Instant.now())) return confirmation
                val remaining = deadline - System.nanoTime()
                if (remaining <= 0) return null
                val tick = watcher.poll(minOf(remaining, TimeUnit.SECONDS.toNanos(1)), TimeUnit.NANOSECONDS)
                tick?.pollEvents()
                tick?.reset()
            }
        }
    }
}
