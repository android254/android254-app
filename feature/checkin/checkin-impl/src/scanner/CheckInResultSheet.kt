package ke.kotlinke.android254.feature.checkin.impl.scanner

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import ke.kotlinke.android254.core.domain.attendance.EntryType
import ke.kotlinke.android254.core.domain.time.toEatDateTime
import ke.kotlinke.android254.core.ui.components.BottomSheetAction
import ke.kotlinke.android254.core.ui.components.BottomSheetContent
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.feature.checkin.impl.scanner.viewmodel.CheckInOutcome
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

@Composable
internal fun CheckInResultSheetContent(
    result: CheckInOutcome,
    onScanNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = Android254Theme.spacing
    val title =
        stringResource(
            when (result) {
                is CheckInOutcome.CheckedIn -> Android254Strings.CheckInResultCheckedIn
                is CheckInOutcome.AlreadyCheckedIn -> Android254Strings.CheckInResultAlreadyTitle
                is CheckInOutcome.NotOnList -> Android254Strings.CheckInResultNotOnList
            },
        )
    BottomSheetContent(
        title = title,
        onClose = onScanNext,
        closeContentDescription = stringResource(Android254Strings.SheetClose),
        modifier = modifier,
        primaryAction = BottomSheetAction(stringResource(Android254Strings.CheckInResultScanNext), onScanNext),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.space24, vertical = spacing.space8),
            verticalArrangement = Arrangement.spacedBy(spacing.space4),
        ) {
            when (result) {
                is CheckInOutcome.CheckedIn -> {
                    ResultHeadline(result.attendeeName)
                    result.entryType?.let { ResultBody(stringResource(entryTypeLabel(it))) }
                }

                is CheckInOutcome.AlreadyCheckedIn -> {
                    ResultHeadline(result.attendeeName)
                    ResultBody(
                        stringResource(
                            Android254Strings.CheckInResultAlreadyBody,
                            formatCheckInTime(result.firstCheckedInAt),
                        ),
                    )
                }

                is CheckInOutcome.NotOnList -> {
                    ResultBody(stringResource(Android254Strings.CheckInResultNotOnListBody, result.code))
                }
            }
        }
    }
}

@Composable
private fun ResultHeadline(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.onSurface,
    )
}

@Composable
private fun ResultBody(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

private fun entryTypeLabel(entryType: EntryType): StringResource =
    when (entryType) {
        EntryType.General -> Android254Strings.TicketEntryGeneral
        EntryType.Speaker -> Android254Strings.TicketEntrySpeaker
        EntryType.Organiser -> Android254Strings.TicketEntryOrganiser
        EntryType.Sponsor -> Android254Strings.TicketEntrySponsor
        EntryType.Volunteer -> Android254Strings.TicketEntryVolunteer
    }

internal fun formatCheckInTime(instant: Instant): String {
    val value = instant.toEatDateTime()
    val hour =
        if (value.hour % 12 == 0) {
            12
        } else {
            value.hour % 12
        }
    val period =
        if (value.hour < 12) {
            "AM"
        } else {
            "PM"
        }
    return "$hour:${value.minute.toString().padStart(2, '0')} $period"
}

private class CheckInOutcomeProvider : PreviewParameterProvider<CheckInOutcome> {
    override val values =
        sequenceOf(
            CheckInOutcome.CheckedIn("Njeri Kamau", EntryType.General),
            CheckInOutcome.AlreadyCheckedIn("Njeri Kamau", Instant.parse("2026-12-15T07:42:00Z")),
            CheckInOutcome.NotOnList("njeri-meetup-X9Z2"),
        )
}

@Android254ComponentPreviews
@Composable
private fun CheckInResultSheetContentPreview(
    @PreviewParameter(CheckInOutcomeProvider::class) result: CheckInOutcome,
) {
    ComponentPreviewWrapper {
        CheckInResultSheetContent(result = result, onScanNext = {})
    }
}
