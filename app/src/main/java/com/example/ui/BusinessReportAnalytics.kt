package com.example.ui

import com.example.data.Beam
import com.example.data.Powerloom
import com.example.data.Taka
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** Inclusive start day, exclusive end day, both in the device's local calendar. */
data class BusinessReportWindow(
    val startMillis: Long,
    val endExclusiveMillis: Long,
    val dayCount: Int
) {
    init { require(dayCount in 1..31 && endExclusiveMillis > startMillis) }
}

private fun shiftLocalDay(timestamp: Long, days: Int): Long =
    Calendar.getInstance().apply {
        timeInMillis = businessLocalStartOfDay(timestamp)
        add(Calendar.DAY_OF_YEAR, days)
    }.timeInMillis

internal fun businessReportWindow(
    period: String,
    now: Long,
    fromDay: Long,
    throughDay: Long
): BusinessReportWindow? {
    val today = businessLocalStartOfDay(now)
    val end = businessLocalNextDayStart(now)
    val start = when (period) {
        "Today" -> today
        "Last 7 days" -> shiftLocalDay(today, -6)
        "Last 30 days" -> shiftLocalDay(today, -29)
        "This month" -> Calendar.getInstance().apply {
            timeInMillis = today
            set(Calendar.DAY_OF_MONTH, 1)
        }.timeInMillis
        "Custom" -> {
            if (!businessProductionDateValid(fromDay, now) ||
                !businessProductionDateValid(throughDay, now)) return null
            businessLocalStartOfDay(fromDay)
        }
        else -> return null
    }
    val endExclusive = if (period == "Custom") {
        if (businessLocalStartOfDay(throughDay) < start) return null
        businessLocalNextDayStart(throughDay)
    } else end
    var cursor = start
    var count = 0
    while (cursor < endExclusive && count <= 31) {
        cursor = shiftLocalDay(cursor, 1)
        count++
    }
    return if (cursor == endExclusive && count in 1..31) {
        BusinessReportWindow(start, endExclusive, count)
    } else null
}

internal fun businessPreviousReportWindow(window: BusinessReportWindow): BusinessReportWindow =
    BusinessReportWindow(
        shiftLocalDay(window.startMillis, -window.dayCount),
        window.startMillis,
        window.dayCount
    )

/** Uses the recorded backdated timestamp, not the date when the row was edited. */
internal fun businessReportDays(
    takas: List<Taka>,
    window: BusinessReportWindow
): List<ProductionDay> {
    val formatter = SimpleDateFormat("dd MMM", Locale.getDefault())
    val days = (0 until window.dayCount).map { index ->
        val start = shiftLocalDay(window.startMillis, index)
        ProductionDay(
            start, shiftLocalDay(start, 1),
            formatter.format(Date(start)), 0, 0.0, 0.0
        )
    }
    val counts = IntArray(days.size)
    val meters = DoubleArray(days.size)
    val weights = DoubleArray(days.size)
    takas.forEach { record ->
        val time = record.updateTime ?: return@forEach
        if (record.status != "PRODUCED" ||
            time < window.startMillis || time >= window.endExclusiveMillis) return@forEach
        val index = days.indexOfFirst { time >= it.startMillis && time < it.endMillis }
        if (index >= 0) {
            counts[index]++
            meters[index] += record.meter
            weights[index] += record.weight
        }
    }
    return days.mapIndexed { i, day ->
        day.copy(cuts = counts[i], meters = meters[i], weight = weights[i])
    }
}

internal fun businessReportedTakas(takas: List<Taka>, window: BusinessReportWindow): List<Taka> =
    takas.filter { t -> t.status == "PRODUCED" && t.updateTime != null &&
        t.updateTime >= window.startMillis && t.updateTime < window.endExclusiveMillis }

internal data class BusinessQualityOutput(
    val name: String,
    val cuts: Int,
    val meters: Double,
    val weight: Double
)

internal fun businessQualityOutputs(
    produced: List<Taka>,
    beams: List<Beam>
): List<BusinessQualityOutput> {
    val byId = beams.associateBy { it.id }
    return produced.groupBy { byId[it.beamId]?.beamType ?: "Unknown quality" }
        .map { (name, rows) ->
            BusinessQualityOutput(name, rows.size, rows.sumOf { it.meter }, rows.sumOf { it.weight })
        }
        .sortedByDescending { it.meters }
}

internal data class BusinessUnitAssignment(val unit: String, val total: Int, val mounted: Int)

internal fun businessUnitAssignments(looms: List<Powerloom>): List<BusinessUnitAssignment> =
    looms.groupBy { it.unitId }.map { (unit, rows) ->
        BusinessUnitAssignment(unit, rows.size, rows.count { !it.activeBeamId.isNullOrBlank() })
    }.sortedBy { it.unit }

internal fun businessPeriodLabel(window: BusinessReportWindow): String {
    val from = businessDateLabel(window.startMillis)
    val until = businessDateLabel(window.endExclusiveMillis - 1L)
    return if (from == until) from else "$from – $until"
}
