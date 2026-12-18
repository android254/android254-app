package ke.kotlinke.android254.feature.checkin.impl.scanner

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import ke.kotlinke.android254.core.domain.attendance.EntryType
import ke.kotlinke.android254.core.domain.time.formatEatClockTime
import ke.kotlinke.android254.core.ui.components.Android254BottomSheet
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

internal fun checkInResultTitle(result: CheckInOutcome): StringResource =
    when (result) {
        is CheckInOutcome.CheckedIn -> Android254Strings.CheckInResultCheckedIn
        is CheckInOutcome.AlreadyCheckedIn -> Android254Strings.CheckInResultAlreadyTitle
        is CheckInOutcome.NotOnList -> Android254Strings.CheckInResultNotOnList
    }

@Composable
internal fun CheckInResultSheet(
    result: CheckInOutcome,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    frame: CheckInResultSheetFrame = ModalCheckInResultSheetFrame,
) {
    val headline =
        when (result) {
            is CheckInOutcome.CheckedIn -> result.attendeeName
            is CheckInOutcome.AlreadyCheckedIn -> result.attendeeName
            is CheckInOutcome.NotOnList -> null
        }
    val body =
        when (result) {
            is CheckInOutcome.CheckedIn -> {
                result.entryType?.let { stringResource(entryTypeLabel(it)) }
            }

            is CheckInOutcome.AlreadyCheckedIn -> {
                stringResource(Android254Strings.CheckInResultAlreadyBody, result.firstCheckedInAt.formatEatClockTime())
            }

            is CheckInOutcome.NotOnList -> {
                val code = result.code
                if (code != null) {
                    stringResource(Android254Strings.CheckInResultNotOnListBody, code)
                } else {
                    stringResource(Android254Strings.CheckInResultNotOnListBodyNoCode)
                }
            }
        }
    frame(
        stringResource(checkInResultTitle(result)),
        stringResource(Android254Strings.SheetClose),
        BottomSheetAction(stringResource(Android254Strings.CheckInResultScanNext), onDismiss),
        onDismiss,
    ) {
        CheckInResultSheetContent(headline = headline, body = body, modifier = modifier)
    }
}

internal typealias CheckInResultSheetFrame =
    @Composable (
        title: String,
        closeContentDescription: String,
        primaryAction: BottomSheetAction,
        onDismiss: () -> Unit,
        content: @Composable ColumnScope.() -> Unit,
    ) -> Unit

@OptIn(ExperimentalMaterial3Api::class)
private val ModalCheckInResultSheetFrame: CheckInResultSheetFrame =
    { title, closeContentDescription, primaryAction, onDismiss, content ->
        Android254BottomSheet(
            onDismissRequest = onDismiss,
            title = title,
            closeContentDescription = closeContentDescription,
            primaryAction = primaryAction,
            content = content,
        )
    }

private val InlineCheckInResultSheetFrame: CheckInResultSheetFrame =
    { title, closeContentDescription, primaryAction, onDismiss, content ->
        BottomSheetContent(
            title = title,
            onClose = onDismiss,
            closeContentDescription = closeContentDescription,
            primaryAction = primaryAction,
            content = content,
        )
    }

@Composable
private fun CheckInResultSheetContent(
    headline: String?,
    body: String?,
    modifier: Modifier = Modifier,
) {
    val spacing = Android254Theme.spacing
    Column(
        modifier
            .fillMaxWidth()
            .padding(vertical = spacing.space8),
        verticalArrangement = Arrangement.spacedBy(spacing.space4),
    ) {
        headline?.let { ResultHeadline(it) }
        body?.let { ResultBody(it) }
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

private class CheckInOutcomeProvider : PreviewParameterProvider<CheckInOutcome> {
    override val values =
        sequenceOf(
            CheckInOutcome.CheckedIn("Njeri Kamau", EntryType.General),
            CheckInOutcome.AlreadyCheckedIn("Njeri Kamau", Instant.parse("2026-12-15T07:42:00Z")),
            CheckInOutcome.NotOnList("X9Z2KQ"),
            CheckInOutcome.NotOnList(null),
        )
}

@Android254ComponentPreviews
@Composable
private fun CheckInResultSheetPreview(
    @PreviewParameter(CheckInOutcomeProvider::class) result: CheckInOutcome,
) {
    ComponentPreviewWrapper {
        CheckInResultSheet(result = result, onDismiss = {}, frame = InlineCheckInResultSheetFrame)
    }
}
