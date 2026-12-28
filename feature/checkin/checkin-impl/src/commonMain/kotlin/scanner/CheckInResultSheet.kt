package ke.kotlinke.android254.feature.checkin.impl.scanner

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import ke.kotlinke.android254.core.domain.attendance.EntryType
import ke.kotlinke.android254.core.ui.components.Android254BottomSheet
import ke.kotlinke.android254.core.ui.components.BottomSheetAction
import ke.kotlinke.android254.core.ui.components.BottomSheetContent
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.feature.checkin.impl.scanner.viewmodel.CheckInOutcome
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

@Composable
internal fun CheckInResultSheet(
    result: CheckInOutcome,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    frame: CheckInResultSheetFrame = ModalCheckInResultSheetFrame,
) {
    val actionLabel =
        when (result) {
            is CheckInOutcome.CheckedIn -> stringResource(Android254Strings.CheckInResultNextAttendee)
            is CheckInOutcome.AlreadyCheckedIn -> stringResource(Android254Strings.CheckInResultScanNext)
            CheckInOutcome.NotOnList -> stringResource(Android254Strings.CheckInResultScanAgain)
        }
    Android254Theme(darkTheme = true) {
        frame(
            stringResource(Android254Strings.CheckInResultTitle),
            stringResource(Android254Strings.SheetClose),
            BottomSheetAction(actionLabel, onDismiss),
            onDismiss,
        ) {
            CheckInPanel(
                content = CheckInPanelContent.Result(result),
                size = CheckInPanelSize.Sheet,
                modifier = modifier,
                animatesIn = true,
            )
        }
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
