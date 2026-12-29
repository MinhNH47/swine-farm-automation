package com.nextrobotics.swinefarm.tests.installation

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.nextrobotics.swinefarm.core.utils.TimeText
import java.nio.file.Files
import java.nio.file.Path
import java.time.Duration
import java.time.Instant
import java.time.format.DateTimeFormatter

internal object InstallationFixtures {
    fun onTime(elapsedNanos: Long?): Boolean =
        elapsedNanos != null && elapsedNanos in 0..Duration.ofSeconds(10).toNanos()

    /** Mỗi camera hoạt động có một cặp khung hình lấy độc lập từ nguồn gửi và tile trên trình duyệt. */
    fun frameDelays(
        lines: List<String>, expected: Map<String, String>, issued: Instant, confirmed: Instant,
    ): Map<String, Long>? {
        val delays = mutableMapOf<String, Long>()
        for (line in lines) {
            val fields = line.split('|').map(String::trim)
            if (fields.size != 6 || fields.any(String::isBlank)) return null
            val code = fields[0]
            if (code in delays || expected[code] != fields[1] || fields[2] != fields[4]) return null
            val sent = TimeText.parseInstant(fields[3]) ?: return null
            val shown = TimeText.parseInstant(fields[5]) ?: return null
            if (sent < issued || shown < sent || shown > confirmed) return null
            delays[code] = Duration.between(sent, shown).toNanos()
        }
        return delays.takeIf { it.isNotEmpty() && it.keys == expected.keys }
    }

    data class Camera(
        val cpCode: String, val webId: String, val name: String, val zone: String, val ip: String,
        val hardwareDown: Boolean,
    )

    /** [label] là tên hiện trên web theo Testcases; tên của rửa xe và cách ly do dev cung cấp. */
    enum class Service(val label: String?) {
        LPR("LPR"), WASH(null), ISOLATION(null), DISINFECTION("Disinfection Time Analysis"), PIG("Pig Counting"),
        FACE("Face Recognition"), MONITORING("Face Monitoring"), PPE("PPE / Uniform Detection"),
    }

    data class Inventory(val edge: String, val cameras: List<Camera>)

    fun readInventory(path: Path, farm: String): Inventory {
        val json = runCatching { JsonParser.parseString(Files.readString(path)).asJsonObject }.getOrNull()
            ?: error("Inventory $farm cần là JSON đúng schema")
        val rows = json.getAsJsonArray("cameras") ?: error("Inventory $farm thiếu cameras")
        val cameras = rows.map { entry ->
            val row = entry.asJsonObject
            val broken = row.getAsJsonPrimitive("hardwareDown")
            require(broken?.isBoolean == true) { "Inventory $farm cần hardwareDown do IT xác nhận" }
            Camera(row.string("cpCode"), row.string("webId"), row.string("name"), row.string("zone"),
                row.string("ip"), broken.asBoolean)
        }
        val codes = assignments(farm).keys
        require(json.string("farm") == farm && cameras.size == codes.size && cameras.map { it.cpCode }.toSet() == codes &&
            cameras.map { it.webId }.toSet().size == codes.size && cameras.map { it.name to it.zone }.toSet().size == codes.size) {
            "Inventory $farm sai trại, thiếu hoặc dư mã camera CP, hoặc trùng định danh (cần ${codes.size} camera)"
        }
        return Inventory(json.string("edgeDevice"), cameras)
    }

    /** Bảng gán AI service của trại theo mã camera CP, ghi bằng tên hiện trên web; null là tên dev chưa cung cấp. */
    fun services(farm: String, wash: String?, isolation: String?): Map<String, List<String?>> =
        assignments(farm).mapValues { (_, services) ->
            services.map { it.label ?: if (it == Service.WASH) wash else isolation }
        }

    /** [actual] có đúng các AI service trong [expected]. Tên chưa biết thì chỉ kiểm được số lượng. */
    fun sameServices(expected: List<String?>, actual: List<String>): Boolean =
        actual.size == expected.size && actual.distinct().size == actual.size && actual.containsAll(expected.filterNotNull())

    fun assignments(farm: String): Map<String, Set<Service>> = if (farm == "TC1") {
        assign(
            listOf("CA21", "CI01", "CI06") to setOf(Service.LPR, Service.WASH),
            listOf("CA01") to setOf(Service.LPR, Service.WASH, Service.ISOLATION, Service.MONITORING),
            listOf("CI02", "CI05") to setOf(Service.DISINFECTION),
            listOf("CI07") to setOf(Service.ISOLATION),
            listOf("CI03", "CI04") to setOf(Service.PIG),
            listOf("FA01") to setOf(Service.FACE),
            analog(2..3, 8..8, 10..13) to setOf(Service.MONITORING, Service.PPE),
            analog(4..7, 9..9, 14..20, 22..22) to setOf(Service.PPE),
        )
    } else {
        assign(
            listOf("CA01", "CI04", "CI02") to setOf(Service.LPR, Service.WASH),
            listOf("CA02") to setOf(Service.LPR, Service.WASH, Service.ISOLATION, Service.MONITORING),
            listOf("CI03", "CI01") to setOf(Service.DISINFECTION),
            listOf("CI07") to setOf(Service.ISOLATION),
            listOf("CI05", "CI06") to setOf(Service.PIG),
            listOf("FA01") to setOf(Service.FACE),
            analog(3..4, 18..26) to setOf(Service.MONITORING, Service.PPE),
            analog(5..17, 27..30) to setOf(Service.PPE),
        )
    }

    private fun assign(vararg groups: Pair<List<String>, Set<Service>>): Map<String, Set<Service>> =
        groups.flatMap { (codes, services) -> codes.map { it to services } }.toMap()

    private fun analog(vararg numbers: IntRange): List<String> = numbers.flatMap { it }.map { "CA%02d".format(it) }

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
