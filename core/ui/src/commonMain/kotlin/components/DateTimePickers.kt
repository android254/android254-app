package ke.kotlinke.android254.core.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TimePickerDialog
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

private const val MILLIS_PER_DAY = 86_400_000L

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Android254DatePicker(
    selected: LocalDate?,
    earliest: LocalDate,
    confirmLabel: String,
    dismissLabel: String,
    onPick: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
) {
    val selectableDates =
        remember(earliest) {
            object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean = utcTimeMillis.toLocalDate() >= earliest

                override fun isSelectableYear(year: Int): Boolean = year >= earliest.year
            }
        }
    val state =
        rememberDatePickerState(
            initialSelectedDateMillis = selected?.toUtcMillis(),
            initialDisplayedMonthMillis = (selected ?: earliest).toUtcMillis(),
            selectableDates = selectableDates,
        )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            Button(
                text = confirmLabel,
                onClick = { state.selectedDateMillis?.let { onPick(it.toLocalDate()) } },
                style = ButtonStyle.Text,
                enabled = state.selectedDateMillis != null,
            )
        },
        dismissButton = { Button(text = dismissLabel, onClick = onDismiss, style = ButtonStyle.Text) },
    ) {
        DatePicker(state = state, modifier = Modifier.verticalScroll(rememberScrollState()))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Android254TimePicker(
    title: String,
    selected: LocalTime,
    confirmLabel: String,
    dismissLabel: String,
    onPick: (LocalTime) -> Unit,
    onDismiss: () -> Unit,
) {
    val state = rememberTimePickerState(initialHour = selected.hour, initialMinute = selected.minute, is24Hour = false)
    TimePickerDialog(
        onDismissRequest = onDismiss,
        title = { SectionHeader(title = title) },
        confirmButton = {
            Button(
                text = confirmLabel,
                onClick = { onPick(LocalTime(state.hour, state.minute)) },
                style = ButtonStyle.Text,
            )
        },
        dismissButton = { Button(text = dismissLabel, onClick = onDismiss, style = ButtonStyle.Text) },
    ) {
        TimeInput(state = state)
    }
}

internal fun LocalDate.toUtcMillis(): Long = toEpochDays() * MILLIS_PER_DAY

internal fun Long.toLocalDate(): LocalDate = LocalDate.fromEpochDays(floorDiv(MILLIS_PER_DAY))

// The dialogs open their own window, which a preview can't draw, so this shows what's inside them.
@OptIn(ExperimentalMaterial3Api::class)
@Android254ComponentPreviews
@Composable
private fun DateTimePickersPreview() {
    ComponentPreviewWrapper {
        Column(
            Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space16),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            DatePicker(state = rememberDatePickerState(initialSelectedDateMillis = LocalDate(2027, 3, 20).toUtcMillis()))
            TimeInput(state = rememberTimePickerState(initialHour = 9, initialMinute = 0, is24Hour = false))
        }
    }
}
