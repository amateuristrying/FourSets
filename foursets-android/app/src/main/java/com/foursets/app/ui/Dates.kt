package com.foursets.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.background
import androidx.compose.material3.AlertDialog
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

object Dates {
    private val zone: ZoneId get() = ZoneId.systemDefault()
    fun today(): LocalDate = LocalDate.now()
    fun toLocal(millis: Long): LocalDateTime = Instant.ofEpochMilli(millis).atZone(zone).toLocalDateTime()
    fun millis(date: LocalDateTime): Long = date.atZone(zone).toInstant().toEpochMilli()
    fun dayLong(date: LocalDate): String = date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL))
    fun dayMedium(date: LocalDate): String = date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))
    fun monthDay(date: LocalDate): String = date.format(DateTimeFormatter.ofPattern("MMM d"))
    fun time(millis: Long): String = toLocal(millis).format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT))
    fun dateTime(millis: Long): String =
        toLocal(millis).format(DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT))
}

/** A compact date chip that opens the Material date picker; future days are disabled. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateChip(date: LocalDate, onChange: (LocalDate) -> Unit, allowFuture: Boolean = false, modifier: Modifier = Modifier) {
    var open by remember { mutableStateOf(false) }
    Row(
        modifier
            .heightIn(min = 40.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Brand.surface)
            .pressable(label = "Choose day") { open = true }
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(Icons.Outlined.CalendarToday, null, tint = Brand.ink, modifier = Modifier.padding(vertical = 2.dp).heightIn(max = 16.dp))
        Text(Dates.dayMedium(date), color = Brand.ink, fontSize = 15.sp)
    }
    if (open) {
        val todayUtc = Dates.today().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val state = rememberDatePickerState(
            initialSelectedDateMillis = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long) = allowFuture || utcTimeMillis <= todayUtc
            },
        )
        DatePickerDialog(
            onDismissRequest = { open = false },
            confirmButton = {
                TextButton({
                    state.selectedDateMillis?.let { onChange(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()) }
                    open = false
                }) { Text("Done") }
            },
            dismissButton = { TextButton({ open = false }) { Text("Cancel") } },
        ) { DatePicker(state) }
    }
}

/** Date and time, edited with the Material pickers. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateTimeRow(label: String, millis: Long, onChange: (Long) -> Unit, allowFuture: Boolean) {
    var pickingDate by remember { mutableStateOf(false) }
    var pickingTime by remember { mutableStateOf(false) }
    val current = Dates.toLocal(millis)
    Row(Modifier.heightIn(min = 44.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontSize = 15.sp, color = Brand.ink, modifier = Modifier.weight(1f))
        Box(Modifier.clip(RoundedCornerShape(10.dp)).background(Brand.surface).pressable { pickingDate = true }.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text(Dates.dayMedium(current.toLocalDate()), fontSize = 15.sp, color = Brand.ink)
        }
        Box(Modifier.padding(start = 8.dp).clip(RoundedCornerShape(10.dp)).background(Brand.surface).pressable { pickingTime = true }.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text(Dates.time(millis), fontSize = 15.sp, color = Brand.ink)
        }
    }
    if (pickingDate) {
        val todayUtc = Dates.today().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val state = rememberDatePickerState(
            initialSelectedDateMillis = current.toLocalDate().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long) = allowFuture || utcTimeMillis <= todayUtc
            },
        )
        DatePickerDialog(
            onDismissRequest = { pickingDate = false },
            confirmButton = {
                TextButton({
                    state.selectedDateMillis?.let {
                        val day = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()
                        var next = Dates.millis(LocalDateTime.of(day, current.toLocalTime()))
                        if (!allowFuture) next = minOf(next, System.currentTimeMillis())
                        onChange(next)
                    }
                    pickingDate = false
                }) { Text("Done") }
            },
            dismissButton = { TextButton({ pickingDate = false }) { Text("Cancel") } },
        ) { DatePicker(state) }
    }
    if (pickingTime) {
        val state = rememberTimePickerState(current.hour, current.minute)
        AlertDialog(
            onDismissRequest = { pickingTime = false },
            confirmButton = {
                TextButton({
                    var next = Dates.millis(LocalDateTime.of(current.toLocalDate(), LocalTime.of(state.hour, state.minute)))
                    if (!allowFuture) next = minOf(next, System.currentTimeMillis())
                    onChange(next)
                    pickingTime = false
                }) { Text("Done") }
            },
            dismissButton = { TextButton({ pickingTime = false }) { Text("Cancel") } },
            text = { Column { TimePicker(state) } },
        )
    }
}
