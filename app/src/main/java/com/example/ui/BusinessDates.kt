package com.example.ui

import android.app.DatePickerDialog
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** Local calendar dates, rather than UTC-midnight picker timestamps. */
internal fun businessLocalDateNoon(year: Int, zeroBasedMonth: Int, day: Int): Long =
    Calendar.getInstance().apply {
        clear()
        set(year, zeroBasedMonth, day, 12, 0, 0)
    }.timeInMillis

internal fun businessLocalStartOfDay(timestamp: Long): Long =
    Calendar.getInstance().apply {
        timeInMillis = timestamp
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

internal fun businessLocalNextDayStart(timestamp: Long): Long =
    Calendar.getInstance().apply {
        timeInMillis = businessLocalStartOfDay(timestamp)
        add(Calendar.DAY_OF_YEAR, 1)
    }.timeInMillis

internal fun businessProductionDateValid(selectedDate: Long, now: Long): Boolean =
    selectedDate > 0 && businessLocalStartOfDay(selectedDate) <= businessLocalStartOfDay(now)

internal fun businessProductionTimestamp(selectedDate: Long, now: Long): Long =
    if (businessLocalStartOfDay(selectedDate) == businessLocalStartOfDay(now)) now
    else selectedDate

internal fun businessDateLabel(timestamp: Long): String =
    SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(timestamp))

/** Date picker shows local dates and never offers future days. */
@Composable
internal fun BusinessDatePickerField(
    label: String,
    selectedDate: Long,
    onSelect: (Long) -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "business_date_picker",
    maxDate: Long = System.currentTimeMillis()
) {
    val context = LocalContext.current
    OutlinedButton(
        onClick = {
            val calendar = Calendar.getInstance().apply { timeInMillis = selectedDate }
            val dialog = DatePickerDialog(
                context,
                { _, year, month, day ->
                    val selected = businessLocalDateNoon(year, month, day)
                    if (businessProductionDateValid(selected, maxDate)) {
                        onSelect(selected)
                    }
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
            )
            dialog.datePicker.maxDate = businessLocalNextDayStart(maxDate) - 1L
            dialog.show()
        },
        shape = androidx.compose.foundation.shape.RoundedCornerShape(10.dp),
        modifier = modifier.height(44.dp).testTag(testTag)
    ) {
        Icon(Icons.Default.CalendarToday, contentDescription = null)
        Text("  $label: ${businessDateLabel(selectedDate)}", fontWeight = FontWeight.Medium)
    }
}
