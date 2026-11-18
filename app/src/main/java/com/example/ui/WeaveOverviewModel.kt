package com.example.ui

import com.example.data.Beam
import com.example.data.Powerloom
import com.example.data.Taka
import java.util.Calendar

/**
 * WEAVE OS 2.0 dashboard metrics use *recorded* Room state.
 * In particular, "mounted" is an assignment, not proof a physical loom is running.
 */
data class MillOverviewMetrics(
    val totalLooms: Int,
    val mountedLooms: Int,
    val emptyLooms: Int,
    val createdOrStoredBeams: Int,
    val recordedTodayCuts: Int,
    val recordedTodayMeters: Double,
    val recordedTodayWeight: Double
)

fun calculateMillOverview(
    looms: List<Powerloom>,
    beams: List<Beam>,
    takas: List<Taka>,
    dayStartInclusive: Long,
    nextDayExclusive: Long
): MillOverviewMetrics {
    require(nextDayExclusive > dayStartInclusive) { "Invalid report day range." }
    val mounted = looms.count { !it.activeBeamId.isNullOrBlank() }
    val today = takas.filter {
        it.status == "PRODUCED" &&
            it.updateTime != null &&
            it.updateTime >= dayStartInclusive &&
            it.updateTime < nextDayExclusive
    }
    return MillOverviewMetrics(
        totalLooms = looms.size,
        mountedLooms = mounted,
        emptyLooms = looms.size - mounted,
        createdOrStoredBeams = beams.count { it.status == "WAREHOUSE" || it.status == "CREATED" },
        recordedTodayCuts = today.size,
        recordedTodayMeters = today.sumOf { it.meter },
        recordedTodayWeight = today.sumOf { it.weight }
    )
}

/** Calendar rather than fixed +86,400,000 milliseconds supports DST days. */
fun recordedLocalDayBounds(epochMillis: Long): Pair<Long, Long> {
    val calendar = Calendar.getInstance().apply {
        timeInMillis = epochMillis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val first = calendar.timeInMillis
    calendar.add(Calendar.DAY_OF_YEAR, 1)
    return first to calendar.timeInMillis
}

fun loomNumberComparator(): Comparator<Powerloom> =
    compareBy<Powerloom> { it.loomNumber.toIntOrNull() ?: Int.MAX_VALUE }
        .thenBy { it.loomNumber }
