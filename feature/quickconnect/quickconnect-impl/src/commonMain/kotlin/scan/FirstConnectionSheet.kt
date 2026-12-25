package ke.kotlinke.android254.feature.quickconnect.impl.scan

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import ke.kotlinke.android254.core.domain.people.Member
import ke.kotlinke.android254.core.ui.components.Android254BottomSheet
import ke.kotlinke.android254.core.ui.components.BottomSheetAction
import ke.kotlinke.android254.core.ui.components.BottomSheetContent
import ke.kotlinke.android254.core.ui.components.CelebrationSection
import ke.kotlinke.android254.core.ui.components.rememberCelebrationPlayback
import ke.kotlinke.android254.core.ui.motion.TimelinePlayback
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FirstConnectionSheet(
    member: Member,
    onScanAnother: () -> Unit,
    onViewProfile: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val firstName = member.displayName.substringBefore(' ')
    val playback = rememberCelebrationPlayback(member.id)
    Android254BottomSheet(
        onDismissRequest = onDismiss,
        title = stringResource(Android254Strings.QuickConnectFirstSheetTitle),
        closeContentDescription = stringResource(Android254Strings.TopBarClose),
        modifier = modifier,
        primaryAction = BottomSheetAction(stringResource(Android254Strings.QuickConnectViewProfile, firstName), onViewProfile),
        secondaryAction = BottomSheetAction(stringResource(Android254Strings.QuickConnectScanAnother), onScanAnother),
    ) {
        FirstConnectionBody(firstName, playback)
    }
}

@Composable
private fun FirstConnectionSheetContent(
    member: Member,
    playback: TimelinePlayback,
    onScanAnother: () -> Unit,
    onViewProfile: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val firstName = member.displayName.substringBefore(' ')
    BottomSheetContent(
        title = stringResource(Android254Strings.QuickConnectFirstSheetTitle),
        onClose = onDismiss,
        closeContentDescription = stringResource(Android254Strings.TopBarClose),
        modifier = modifier,
        primaryAction = BottomSheetAction(stringResource(Android254Strings.QuickConnectViewProfile, firstName), onViewProfile),
        secondaryAction = BottomSheetAction(stringResource(Android254Strings.QuickConnectScanAnother), onScanAnother),
    ) {
        FirstConnectionBody(firstName, playback)
    }
}

@Composable
private fun FirstConnectionBody(
    firstName: String,
    playback: TimelinePlayback,
) {
    CelebrationSection(
        title = stringResource(Android254Strings.QuickConnectFirstTitle),
        body = stringResource(Android254Strings.QuickConnectFirstBody, firstName),
        playback = playback,
        modifier = Modifier.fillMaxWidth(),
        icon = Android254Icons.Groups,
    )
}

@Android254ComponentPreviews
@Composable
private fun FirstConnectionSheetContentPreview() {
    ComponentPreviewWrapper {
        FirstConnectionSheetContent(
            member = previewMember(),
            playback = TimelinePlayback(progress = { 1f }),
            onScanAnother = {},
            onViewProfile = {},
            onDismiss = {},
        )
    }
}
