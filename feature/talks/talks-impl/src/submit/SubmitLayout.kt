package ke.kotlinke.android254.feature.talks.impl.submit

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import ke.kotlinke.android254.core.ui.layout.WideLayout
import ke.kotlinke.android254.core.ui.layout.sideMargin
import ke.kotlinke.android254.core.ui.theme.Android254Theme

/**
 * The side margin of the step content and its progress header. Expanded pitch is the narrower, centred column in Figma.
 * Panel speakers keeps the compact margin at every width, as in its Medium, Foldable and Expanded frames.
 */
@Composable
internal fun WideLayout.submitSideMargin(step: SubmitTalkStep): Dp {
    val spacing = Android254Theme.spacing
    if (step == SubmitTalkStep.PanelSpeakers) {
        return spacing.screenMargin
    }
    if (this == WideLayout.Expanded && step == SubmitTalkStep.Pitch) {
        return spacing.space64 + spacing.space12
    }
    return sideMargin()
}

/** How many format cards sit in a row on the pitch step. */
internal val WideLayout.formatColumns: Int
    get() =
        when (this) {
            WideLayout.Expanded -> 2
            else -> 1
        }
