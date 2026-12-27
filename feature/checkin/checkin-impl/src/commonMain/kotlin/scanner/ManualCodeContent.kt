package ke.kotlinke.android254.feature.checkin.impl.scanner

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import ke.kotlinke.android254.core.domain.attendance.EntryType
import ke.kotlinke.android254.core.ui.components.Android254Scaffold
import ke.kotlinke.android254.core.ui.components.Avatar
import ke.kotlinke.android254.core.ui.components.AvatarSize
import ke.kotlinke.android254.core.ui.components.Button
import ke.kotlinke.android254.core.ui.components.ManualCodeField
import ke.kotlinke.android254.core.ui.components.StatusBadge
import ke.kotlinke.android254.core.ui.components.TopBar
import ke.kotlinke.android254.core.ui.preview.Android254ScreenPreviews
import ke.kotlinke.android254.core.ui.preview.ScreenPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.feature.checkin.impl.scanner.viewmodel.CheckInOutcome
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

@Composable
internal fun ManualCodeContent(
    checkedIn: Int?,
    totalAttendees: Int?,
    countFailed: Boolean,
    code: String,
    isChecking: Boolean,
    canSubmit: Boolean,
    result: CheckInOutcome?,
    hasFailed: Boolean,
    onCodeChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onRetryCount: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    fieldModifier: Modifier = Modifier,
) {
    Android254Theme(darkTheme = true) {
        val spacing = Android254Theme.spacing
        Android254Scaffold(
            modifier = modifier.imePadding(),
            topBar = {
                TopBar(
                    title = stringResource(Android254Strings.CheckInScannerEnterCode),
                    onBack = onBack,
                )
            },
        ) { padding ->
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = spacing.space24, vertical = spacing.space16),
                verticalArrangement = Arrangement.spacedBy(spacing.space24),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                CheckedInCount(checkedIn, totalAttendees, countFailed, onRetryCount)
                when (result) {
                    is CheckInOutcome.CheckedIn -> ManualResultRow(result, result.attendeeName, result.attendeeAvatarUrl)
                    is CheckInOutcome.AlreadyCheckedIn -> ManualResultRow(result, result.attendeeName, result.attendeeAvatarUrl)
                    CheckInOutcome.NotOnList, null -> Unit
                }
                ManualCodeField(
                    value = code,
                    onValueChange = onCodeChange,
                    label = stringResource(Android254Strings.CheckInManualCodeLabel),
                    modifier = fieldModifier.fillMaxWidth(),
                    placeholder = stringResource(Android254Strings.CheckInManualCodePlaceholder),
                    supportingText = stringResource(Android254Strings.CheckInManualCodeHelp),
                    errorText =
                        when {
                            hasFailed -> stringResource(Android254Strings.CheckInManualCodeFailed)
                            result == CheckInOutcome.NotOnList -> stringResource(Android254Strings.CheckInManualCodeNotOnList)
                            else -> null
                        },
                    onDone = onSubmit,
                )
                Button(
                    text =
                        if (isChecking) {
                            stringResource(Android254Strings.CheckInScannerChecking)
                        } else {
                            stringResource(Android254Strings.CheckInManualCodeSubmit)
                        },
                    onClick = onSubmit,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = canSubmit,
                )
            }
        }
    }
}

@Composable
private fun ManualResultRow(
    result: CheckInOutcome,
    attendeeName: String,
    attendeeAvatarUrl: String?,
) {
    val spacing = Android254Theme.spacing
    Row(
        Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        horizontalArrangement = Arrangement.spacedBy(spacing.space12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Avatar(name = attendeeName, size = AvatarSize.LG, model = attendeeAvatarUrl, modifier = Modifier.clearAndSetSemantics {})
        Column(
            Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(spacing.space4),
        ) {
            Text(
                text = attendeeName,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            StatusBadge(label = outcomeChip(result), tone = outcomeTone(result), showIcon = true)
            outcomeBody(result)?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private data class ManualCodeScreenSample(
    val code: String,
    val isChecking: Boolean = false,
    val canSubmit: Boolean = false,
    val result: CheckInOutcome? = null,
    val hasFailed: Boolean = false,
)

private class ManualCodeScreenSampleProvider : PreviewParameterProvider<ManualCodeScreenSample> {
    override val values =
        sequenceOf(
            ManualCodeScreenSample(code = ""),
            ManualCodeScreenSample(code = PREVIEW_CODE, canSubmit = true),
            ManualCodeScreenSample(code = PREVIEW_CODE, isChecking = true),
            ManualCodeScreenSample(
                code = "",
                result = CheckInOutcome.CheckedIn(PREVIEW_NAME, EntryType.General, Instant.parse(PREVIEW_TIME)),
            ),
            ManualCodeScreenSample(
                code = "",
                result = CheckInOutcome.AlreadyCheckedIn(PREVIEW_NAME, Instant.parse(PREVIEW_TIME)),
            ),
            ManualCodeScreenSample(code = "ZZ99ZZ", canSubmit = true, result = CheckInOutcome.NotOnList),
            ManualCodeScreenSample(code = PREVIEW_CODE, canSubmit = true, hasFailed = true),
        )
}

@Android254ScreenPreviews
@Composable
private fun ManualCodeContentPreview(
    @PreviewParameter(ManualCodeScreenSampleProvider::class) sample: ManualCodeScreenSample,
) {
    ScreenPreviewWrapper {
        ManualCodeContent(
            checkedIn = 12,
            totalAttendees = 141,
            countFailed = false,
            code = sample.code,
            isChecking = sample.isChecking,
            canSubmit = sample.canSubmit,
            result = sample.result,
            hasFailed = sample.hasFailed,
            onCodeChange = {},
            onSubmit = {},
            onRetryCount = {},
            onBack = {},
        )
    }
}

private const val PREVIEW_CODE = "M4XK7Q"
private const val PREVIEW_NAME = "Njeri Mwangi"
private const val PREVIEW_TIME = "2027-01-23T06:21:00Z"
