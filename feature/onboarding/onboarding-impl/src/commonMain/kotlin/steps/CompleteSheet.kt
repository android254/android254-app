package ke.kotlinke.android254.feature.onboarding.impl.steps

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import ke.kotlinke.android254.core.ui.components.BottomSheetAction
import ke.kotlinke.android254.core.ui.components.CelebrationSheet
import ke.kotlinke.android254.core.ui.components.CelebrationSheetContent
import ke.kotlinke.android254.core.ui.motion.TimelinePlayback
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun CompleteSheet(
    firstName: String?,
    topicCount: Int,
    onGoHome: () -> Unit,
    modifier: Modifier = Modifier,
) {
    CelebrationSheet(
        title = completeTitle(firstName),
        body = completeBody(topicCount),
        onDismissRequest = onGoHome,
        closeContentDescription = stringResource(Android254Strings.SheetClose),
        modifier = modifier,
        icon = Android254Icons.Groups,
        primaryAction = BottomSheetAction(stringResource(Android254Strings.OnboardingCompleteGoHome), onGoHome),
    )
}

@Composable
private fun completeTitle(firstName: String?): String =
    when (firstName) {
        null -> stringResource(Android254Strings.OnboardingCompleteTitle)
        else -> stringResource(Android254Strings.OnboardingCompleteTitleNamed, firstName)
    }

@Composable
private fun completeBody(topicCount: Int): String = pluralStringResource(Android254Strings.OnboardingCompleteBody, topicCount, topicCount)

data class CompleteSheetSample(
    val firstName: String?,
    val topicCount: Int,
)

private class CompleteSheetPreviewProvider : PreviewParameterProvider<CompleteSheetSample> {
    override val values: Sequence<CompleteSheetSample> =
        sequenceOf(
            CompleteSheetSample(firstName = "Zawadi", topicCount = 6),
            CompleteSheetSample(firstName = null, topicCount = 1),
        )
}

@Android254ComponentPreviews
@Composable
private fun CompleteSheetPreview(
    @PreviewParameter(CompleteSheetPreviewProvider::class) sample: CompleteSheetSample,
) {
    ComponentPreviewWrapper {
        CelebrationSheetContent(
            title = completeTitle(sample.firstName),
            body = completeBody(sample.topicCount),
            playback = TimelinePlayback(progress = { 1f }),
            onClose = {},
            closeContentDescription = stringResource(Android254Strings.SheetClose),
            icon = Android254Icons.Groups,
            primaryAction = BottomSheetAction(stringResource(Android254Strings.OnboardingCompleteGoHome)) {},
        )
    }
}
