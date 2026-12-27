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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import ke.kotlinke.android254.core.domain.attendance.EntryType
import ke.kotlinke.android254.core.domain.time.formatEatClockTime
import ke.kotlinke.android254.core.ui.components.Android254BottomSheet
import ke.kotlinke.android254.core.ui.components.Avatar
import ke.kotlinke.android254.core.ui.components.AvatarSize
import ke.kotlinke.android254.core.ui.components.BottomSheetAction
import ke.kotlinke.android254.core.ui.components.BottomSheetContent
import ke.kotlinke.android254.core.ui.components.StatusBadge
import ke.kotlinke.android254.core.ui.components.StatusBadgeTone
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.feature.checkin.impl.scanner.viewmodel.CheckInOutcome
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

@Composable
internal fun CheckInResultSheet(
    result: CheckInOutcome,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    frame: CheckInResultSheetFrame = ModalCheckInResultSheetFrame,
) {
    val avatarName =
        when (result) {
            is CheckInOutcome.CheckedIn -> result.attendeeName
            is CheckInOutcome.AlreadyCheckedIn -> result.attendeeName
            CheckInOutcome.NotOnList -> "?"
        }
    val avatarUrl =
        when (result) {
            is CheckInOutcome.CheckedIn -> result.attendeeAvatarUrl
            is CheckInOutcome.AlreadyCheckedIn -> result.attendeeAvatarUrl
            CheckInOutcome.NotOnList -> null
        }
    val headline =
        when (result) {
            is CheckInOutcome.CheckedIn -> result.attendeeName
            is CheckInOutcome.AlreadyCheckedIn -> result.attendeeName
            CheckInOutcome.NotOnList -> stringResource(Android254Strings.CheckInResultNotOnListName)
        }
    val actionLabel =
        when (result) {
            is CheckInOutcome.CheckedIn -> stringResource(Android254Strings.CheckInResultNextAttendee)
            is CheckInOutcome.AlreadyCheckedIn -> stringResource(Android254Strings.CheckInResultScanNext)
            CheckInOutcome.NotOnList -> stringResource(Android254Strings.CheckInResultScanAgain)
        }
    frame(
        stringResource(Android254Strings.CheckInResultTitle),
        stringResource(Android254Strings.SheetClose),
        BottomSheetAction(actionLabel, onDismiss),
        onDismiss,
    ) {
        CheckInResultSheetContent(
            avatarName = avatarName,
            avatarUrl = avatarUrl,
            chip = outcomeChip(result),
            tone = outcomeTone(result),
            headline = headline,
            body = outcomeBody(result),
            modifier = modifier,
        )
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
            lightStatusBarIcons = true,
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
    avatarName: String,
    avatarUrl: String?,
    chip: String,
    tone: StatusBadgeTone,
    headline: String,
    body: String?,
    modifier: Modifier = Modifier,
) {
    val spacing = Android254Theme.spacing
    Column(
        modifier
            .fillMaxWidth()
            .padding(vertical = spacing.space16),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(spacing.space8),
    ) {
        Avatar(name = avatarName, size = AvatarSize.LG, model = avatarUrl, modifier = Modifier.clearAndSetSemantics {})
        StatusBadge(label = chip, tone = tone, showIcon = true)
        ResultHeadline(headline)
        body?.let { ResultBody(it) }
    }
}

@Composable
private fun ResultHeadline(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun ResultBody(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
    )
}

@Composable
internal fun outcomeChip(result: CheckInOutcome): String =
    when (result) {
        is CheckInOutcome.CheckedIn -> {
            stringResource(Android254Strings.CheckInResultCheckedInChip, result.checkedInAt.formatEatClockTime())
        }

        is CheckInOutcome.AlreadyCheckedIn -> {
            stringResource(Android254Strings.CheckInResultAlreadyChip, result.firstCheckedInAt.formatEatClockTime())
        }

        CheckInOutcome.NotOnList -> {
            stringResource(Android254Strings.CheckInResultNotOnListChip)
        }
    }

internal fun outcomeTone(result: CheckInOutcome): StatusBadgeTone =
    when (result) {
        is CheckInOutcome.CheckedIn -> StatusBadgeTone.Success
        is CheckInOutcome.AlreadyCheckedIn -> StatusBadgeTone.Warning
        CheckInOutcome.NotOnList -> StatusBadgeTone.Error
    }

@Composable
internal fun outcomeBody(result: CheckInOutcome): String? =
    when (result) {
        is CheckInOutcome.CheckedIn -> result.entryType?.let { stringResource(entryTypeLabel(it)) }
        is CheckInOutcome.AlreadyCheckedIn -> stringResource(Android254Strings.CheckInResultAlreadyBody)
        CheckInOutcome.NotOnList -> stringResource(Android254Strings.CheckInResultNotOnListBody)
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
            CheckInOutcome.CheckedIn("Njeri Kamau", EntryType.General, Instant.parse("2026-12-15T06:21:00Z")),
            CheckInOutcome.CheckedIn(
                "Zawadi Otieno",
                EntryType.Speaker,
                Instant.parse("2026-12-15T06:21:00Z"),
                attendeeAvatarUrl = "https://example.com/zawadi.png",
            ),
            CheckInOutcome.AlreadyCheckedIn("Njeri Kamau", Instant.parse("2026-12-15T07:42:00Z")),
            CheckInOutcome.NotOnList,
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
