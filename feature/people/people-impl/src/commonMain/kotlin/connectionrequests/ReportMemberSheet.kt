package ke.kotlinke.android254.feature.people.impl.connectionrequests

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.Dp
import ke.kotlinke.android254.core.domain.safety.models.ReportReasonDomain
import ke.kotlinke.android254.core.ui.components.BottomSheetContent
import ke.kotlinke.android254.core.ui.components.Button
import ke.kotlinke.android254.core.ui.components.ButtonStyle
import ke.kotlinke.android254.core.ui.components.RadioListItem
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private fun ReportReasonDomain.label(): StringResource =
    when (this) {
        ReportReasonDomain.Spam -> Android254Strings.PeopleReportReasonSpam
        ReportReasonDomain.Harassment -> Android254Strings.PeopleReportReasonHarassment
        ReportReasonDomain.Other -> Android254Strings.PeopleReportReasonOther
    }

private const val SHEET_SCRIM_ALPHA = 0.32f

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ReportMemberSheet(
    firstName: String,
    selected: ReportReasonDomain?,
    sending: Boolean,
    onSelect: (ReportReasonDomain) -> Unit,
    onSend: () -> Unit,
    onCancel: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    ModalBottomSheet(
        onDismissRequest = onCancel,
        sheetState =
            rememberBottomSheetState(
                initialValue = SheetValue.Hidden,
                enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
            ),
        shape = Android254Theme.shapes.sheet,
        containerColor = colorScheme.surfaceContainerLow,
        scrimColor = colorScheme.scrim.copy(alpha = SHEET_SCRIM_ALPHA),
        dragHandle = null,
    ) {
        ReportMemberSheetContent(
            firstName = firstName,
            selected = selected,
            onSelect = onSelect,
            onSend = onSend,
            onCancel = onCancel,
            sending = sending,
        )
    }
}

@Composable
fun ReportMemberSheetContent(
    firstName: String,
    selected: ReportReasonDomain?,
    onSelect: (ReportReasonDomain) -> Unit,
    onSend: () -> Unit,
    onCancel: () -> Unit,
    sending: Boolean,
    modifier: Modifier = Modifier,
) {
    val spacing = Android254Theme.spacing
    BottomSheetContent(
        title = stringResource(Android254Strings.PeopleReportTitle, firstName),
        onClose = null,
        closeContentDescription = stringResource(Android254Strings.TopBarClose),
        modifier = modifier,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(spacing.stackGap)) {
            Column(Modifier.selectableGroup()) {
                ReportReasonDomain.entries.forEach { reason ->
                    RadioListItem(
                        headline = stringResource(reason.label()),
                        selected = reason == selected,
                        onClick = { onSelect(reason) },
                        modifier = Modifier.bleed(spacing.screenMargin),
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(spacing.space8)) {
                Button(
                    text = stringResource(Android254Strings.PeopleReportCancel),
                    onClick = onCancel,
                    style = ButtonStyle.Outlined,
                    modifier = Modifier.weight(1f),
                )
                Button(
                    text = stringResource(Android254Strings.PeopleReportSend),
                    onClick = onSend,
                    enabled = selected != null && !sending,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

private fun Modifier.bleed(horizontal: Dp): Modifier =
    layout { measurable, constraints ->
        val extra = horizontal.roundToPx()
        val width = constraints.maxWidth + extra * 2
        val placeable = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
        layout(constraints.maxWidth, placeable.height) { placeable.place(-extra, 0) }
    }

private class ReportMemberPreviewProvider : PreviewParameterProvider<ReportReasonDomain?> {
    override val values: Sequence<ReportReasonDomain?> = sequenceOf(null, ReportReasonDomain.Harassment)
}

@Android254ComponentPreviews
@Composable
private fun ReportMemberSheetContentPreview(
    @PreviewParameter(ReportMemberPreviewProvider::class) selected: ReportReasonDomain?,
) {
    ComponentPreviewWrapper {
        ReportMemberSheetContent(
            firstName = "Brian",
            selected = selected,
            onSelect = {},
            onSend = {},
            onCancel = {},
            sending = false,
        )
    }
}
