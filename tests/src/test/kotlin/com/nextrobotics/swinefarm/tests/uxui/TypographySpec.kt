package com.nextrobotics.swinefarm.tests.uxui

import com.nextrobotics.swinefarm.pages.common.TextStyle
import com.nextrobotics.swinefarm.tests.support.near
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.assertAll
import java.util.Properties

internal enum class TypographySpec(val step: Int) {
    TITLE(2), SUBTITLE(3), MENU(4), PRODUCT(5), LABEL(6), COUNT(7), COLUMN(9);

    data class Expected(val family: String?, val size: Double, val weight: Double, val color: String?) {
        fun verify(step: Int, actual: TextStyle) {
            assertAll("Bước $step",
                {
                    if (family != null) {
                        val families = normalized(family)
                        val measured = normalized(actual.family)
                        assertEquals(families, if (families.size == 1) measured.take(1) else measured, "font-family")
                    }
                },
                { assertTrue(near(actual.sizePx, size)) { "font-size ${actual.sizePx} px, cần $size ±1 px" } },
                { assertEquals(weight, actual.weight, "font-weight") },
                {
                    if (color != null) assertTrue(actual.color.a == 255 && actual.color.matches(color, 0)) {
                        "color ${actual.color}, cần $color"
                    }
                },
            )
        }

        private fun normalized(value: String) = value.split(',').map { it.trim().trim('"', '\'').lowercase() }
    }

    companion object {
        private const val RESOURCE = "/typography-v2.properties"

        fun load(): Map<TypographySpec, Expected> {
            val config = Properties()
            checkNotNull(javaClass.getResourceAsStream(RESOURCE)).bufferedReader().use { config.load(it) }
            return parse(config)
        }

        private fun parse(config: Properties): Map<TypographySpec, Expected> {
            val missing = mutableListOf<String>()
            val fields = entries.associateWith { token ->
                val key = token.name.lowercase()
                val values = config.getProperty(key, "|||").split('|').map(String::trim)
                require(values.size == 4) { "$RESOURCE cần 4 trường cho $key" }
                listOf("family", "size", "weight", "color").forEachIndexed { index, field ->
                    val optional = (field == "family" && token in setOf(SUBTITLE, PRODUCT)) ||
                        (field == "color" && token == COUNT)
                    if (!optional && values[index].isBlank()) missing += "$key.$field"
                }
                values
            }
            assumeTrue(missing.isEmpty()) { "Thiếu chuẩn GEN-14 trong $RESOURCE: ${missing.joinToString()}" }
            return fields.mapValues { (token, values) ->
                val (family, size, weight, color) = values
                require(size.toDouble().let { it.isFinite() && it > 0 } && weight.toDouble() in 1.0..1000.0) {
                    "$RESOURCE sai size hoặc weight của $token"
                }
                require(color.isEmpty() || color.matches(Regex("#[0-9A-Fa-f]{6}"))) { "$RESOURCE sai màu của $token" }
                Expected(family.ifEmpty { null }, size.toDouble(), weight.toDouble(), color.ifEmpty { null })
            }
        }
    }
}
