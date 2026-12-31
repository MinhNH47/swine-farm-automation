package com.nextrobotics.swinefarm.api.spec

import com.google.gson.JsonObject
import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.utils.TimeText
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/** Danh sách xe đã đăng ký. Tên trường theo Review UI tab 05 và danh sách gap, chưa đối chiếu với web test. */
object VehicleWhitelistSpec {
    class Vehicle internal constructor(private val fields: JsonObject) {
        val id: String? get() = fields.get("id")?.takeIf { it.isJsonPrimitive }?.asString
        val plate: String get() = fields.firstText(*PLATE_KEYS).orEmpty()

        /** Tên trường biển số mà API đang dùng. */
        val plateField: String? get() = PLATE_KEYS.firstOrNull(fields::has)
        val vehicleType: String? get() = fields.firstText("vehicleType", "type")
        val vendor: String? get() = fields.firstText("vendor", "company")
        val driver: String? get() = fields.firstText("driver")
        val phone: String? get() = fields.firstText("driverPhone", "phone")
        val gate: String? get() = fields.firstText("gate", "allowedGate", "accessGate")
        val validFrom: String? get() = fields.firstText("validFrom")
        val validTo: String? get() = fields.firstText("validTo")

        /** Rỗng khi xe không có ghi chú; null khi API không trả trường này. */
        val note: String? get() = if (fields.has("note")) fields.firstText("note").orEmpty() else null
        val registrationMethod: String? get() = fields.firstText("registrationMethod")

        /** Trạng thái dạng chữ thường; API chỉ có cờ `active` thì đổi thành active, disabled. */
        val status: String? get() = fields.firstText("status")?.lowercase()
            ?: fields.get("active")?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isBoolean }
                ?.let { if (it.asBoolean) "active" else "disabled" }

        internal fun sameAs(other: Vehicle): Boolean = fields == other.fields

        /** Đã hết hạn ở ngày [on]: API ghi nhãn expired hoặc Valid to đã qua. */
        fun expired(on: LocalDate): Boolean = status == "expired" || validTo?.let(::day)?.isBefore(on) == true
    }

    private fun day(text: String): LocalDate? = runCatching { LocalDate.parse(text) }.getOrNull()
        ?: runCatching { LocalDate.parse(text, DISPLAY_DATE) }.getOrNull()
        ?: TimeText.parseInstant(text)?.atZone(TimeText.VN_ZONE)?.toLocalDate()

    fun vehicles(result: ApiResult): List<Vehicle> = ResponseSpec.items(result.json).map(::Vehicle)

    fun find(result: ApiResult, plate: String): Vehicle? = vehicles(result).firstOrNull { samePlate(it.plate, plate) }

    /** Hồ sơ của [plate] ở hai lần đọc giống nhau: không thêm, không mất, không đổi trường nào. */
    fun sameRecords(before: ApiResult, after: ApiResult, plate: String): Boolean {
        val (old, new) = listOf(before, after).map { result -> vehicles(result).filter { samePlate(it.plate, plate) } }
        return old.size == new.size && old.all { record -> new.any(record::sameAs) }
    }

    /** false khi API trả thiếu xe so với trường tổng. */
    fun isComplete(result: ApiResult): Boolean =
        ResponseSpec.integerField(result.json, "total")?.let { it == vehicles(result).size } ?: true

    /** `51D-678.90` và `51D67890` là một biển. */
    fun samePlate(first: String, second: String): Boolean = canonical(first) == canonical(second)

    /** [text] có chứa [plate], bỏ qua dấu gạch, dấu chấm và khoảng trắng. */
    fun mentions(text: String, plate: String): Boolean = canonical(plate) in canonical(text)

    private val DISPLAY_DATE = DateTimeFormatter.ofPattern("dd/MM/uuuu")
    private val PLATE_KEYS = arrayOf("plate", "licensePlate", "plateNumber")

    private fun canonical(plate: String): String = plate.filter(Char::isLetterOrDigit).uppercase()
}
