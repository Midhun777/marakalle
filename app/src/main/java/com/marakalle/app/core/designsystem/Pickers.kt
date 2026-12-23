package com.marakalle.app.core.designsystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NeoTimePickerDialog(
    initialHour: Int,
    initialMinute: Int,
    is24Hour: Boolean,
    title: String = "Select Time",
    onDismiss: () -> Unit,
    onConfirm: (hour: Int, minute: Int) -> Unit,
) {
    val colors = MarakalleTheme.colors
    val state = rememberTimePickerState(
        initialHour = initialHour.coerceIn(0, 23),
        initialMinute = initialMinute.coerceIn(0, 59),
        is24Hour = is24Hour,
    )

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = colors.surface,
            border = BorderStroke(2.dp, colors.borderStrong),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.ink,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(16.dp))
                TimePicker(
                    state = state,
                    colors = TimePickerDefaults.colors(
                        clockDialColor = colors.surfaceMuted,
                        clockDialSelectedContentColor = Color.White,
                        clockDialUnselectedContentColor = colors.ink,
                        selectorColor = colors.vermilionDeep,
                        containerColor = colors.surface,
                        periodSelectorBorderColor = colors.borderStrong,
                        periodSelectorSelectedContainerColor = colors.marigold,
                        periodSelectorUnselectedContainerColor = colors.surfaceMuted,
                        periodSelectorSelectedContentColor = Color(0xFF18171B),
                        periodSelectorUnselectedContentColor = colors.inkMuted,
                        timeSelectorSelectedContainerColor = colors.surfaceButter,
                        timeSelectorUnselectedContainerColor = colors.surfaceMuted,
                        timeSelectorSelectedContentColor = colors.ink,
                        timeSelectorUnselectedContentColor = colors.inkMuted,
                    ),
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel", color = colors.inkMuted, style = MaterialTheme.typography.labelLarge)
                    }
                    Spacer(Modifier.width(8.dp))
                    NeoButton(
                        text = "Set Time",
                        onClick = { onConfirm(state.hour, state.minute) },
                        containerColor = colors.ctaDark,
                        contentColor = colors.onCtaDark,
                        minHeight = 42.dp,
                        shadowOffset = 2.dp,
                        modifier = Modifier.width(120.dp),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NeoDatePickerDialog(
    initialDate: LocalDate,
    onDismiss: () -> Unit,
    onConfirm: (LocalDate) -> Unit,
) {
    val colors = MarakalleTheme.colors
    val initialMillis = initialDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    val state = rememberDatePickerState(initialSelectedDateMillis = initialMillis)

    DatePickerDialog(
        onDismissRequest = onDismiss,
        colors = DatePickerDefaults.colors(containerColor = colors.surface),
        confirmButton = {
            TextButton(
                onClick = {
                    val picked = state.selectedDateMillis?.let {
                        Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()
                    } ?: initialDate
                    onConfirm(picked)
                },
            ) {
                Text("Select", color = colors.vermilionDeep, style = MaterialTheme.typography.labelLarge)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = colors.inkMuted, style = MaterialTheme.typography.labelLarge)
            }
        },
    ) {
        DatePicker(
            state = state,
            colors = DatePickerDefaults.colors(
                containerColor = colors.surface,
                titleContentColor = colors.ink,
                headlineContentColor = colors.ink,
                selectedDayContainerColor = colors.vermilionDeep,
                selectedDayContentColor = Color.White,
                todayDateBorderColor = colors.marigold,
                todayContentColor = colors.ink,
            ),
        )
    }
}
