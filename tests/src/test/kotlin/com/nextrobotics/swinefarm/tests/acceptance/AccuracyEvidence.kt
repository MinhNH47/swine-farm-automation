package com.nextrobotics.swinefarm.tests.acceptance

import com.nextrobotics.swinefarm.tests.support.ObservedFields
import com.nextrobotics.swinefarm.tests.support.blockedAt
import java.time.Instant

internal data class StandardTurn(
    val key: String, val farm: String, val point: String, val subject: String,
    val eligible: Boolean, val expected: String, val seconds: Int, val gap: Int, val finding: String, val reference: String,
)

internal data class ActualTurn(
    val key: String, val id: String, val time: Instant, val recentRows: Int, val result: String,
    val person: String, val reason: String, val eventId: String, val severity: String, val image: String,
    val finding: String, val count: Int, val historyRows: Int,
)

internal fun groundTruth(row: ObservedFields) = StandardTurn(
    row.text("key"), row.text("farm"), row.text("point"), row.text("subject"), row.flag("eligible"),
    row.text("expected"), row.int("seconds"), row.int("gap"), row.text("finding"), row.text("reference"),
)

internal fun productRow(row: ObservedFields) = ActualTurn(
    row.text("key"), row.text("id"), runCatching { Instant.parse(row.text("time")) }.getOrElse {
        blockedAt(3, "cần thời điểm của lượt trong Access Log hoặc Counting History")
    }, row.int("recentRows"), row.text("result"), row.text("person"), row.text("reason"),
    row.text("eventId"), row.text("severity"), row.text("image"), row.text("finding"), row.int("count"),
    row.int("historyRows"),
)

internal fun pairTurns(standard: List<StandardTurn>, actual: List<ActualTurn>): List<Pair<StandardTurn, ActualTurn>> {
    require(standard.isNotEmpty())
    require(standard.map { it.key }.let { it.none(String::isBlank) && it.distinct().size == it.size })
    require(actual.map { it.key }.let { it.distinct().size == it.size && it.toSet() == standard.map(StandardTurn::key).toSet() })
    require(actual.map { it.id }.filter(String::isNotBlank).let { it.distinct().size == it.size })
    val byKey = actual.associateBy { it.key }
    return standard.map { it to byKey.getValue(it.key) }
}

internal fun monitoringStrangerEvidenceIsValid(rows: List<Pair<StandardTurn, ActualTurn>>): Boolean {
    val received = rows.mapNotNull { (standard, actual) ->
        actual.takeIf { standard.eligible && standard.expected == "Denied" && it.id.isNotBlank() }
    }
    return received.all { it.severity == "Critical" && it.eventId.isNotBlank() && it.image.isNotBlank() } &&
        received.distinctBy { it.eventId }.size == received.size
}

internal fun timedOutcome(seconds: Int): String? = when {
    seconds < 0 -> error("Cần số giây thực tế")
    seconds < 54 -> "Failed"
    seconds > 66 -> "Passed"
    else -> null
}

internal fun plateOf(raw: String): String = raw.filterNot { it == '-' || it == '.' }
