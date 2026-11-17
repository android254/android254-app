package ke.kotlinke.android254.feature.talks.impl.submit

import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.window.core.layout.WindowSizeClass
import ke.kotlinke.android254.core.ui.theme.Android254Theme

/**
 * The width class Submit a talk lays out for: Compact below 600dp, Medium from 600dp, Expanded from 840dp.
 * The Foldable book-portrait width (673dp) is Medium.
 */
internal enum class SubmitLayout {
    Compact,
    Medium,
    Expanded,
}

/** The layout for the current window width. */
@Composable
internal fun rememberSubmitLayout(): SubmitLayout {
    val sizeClass = currentWindowAdaptiveInfo().windowSizeClass
    return when {
        sizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_EXPANDED_LOWER_BOUND) -> SubmitLayout.Expanded
        sizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND) -> SubmitLayout.Medium
        else -> SubmitLayout.Compact
    }
}

/**
 * The side margin of the step content and its progress header. Expanded pitch is the narrower, centred column in Figma.
 * Panel speakers keeps the compact margin at every width, as in its Medium, Foldable and Expanded frames.
 */
@Composable
internal fun SubmitLayout.sideMargin(step: SubmitTalkStep): Dp {
    val spacing = Android254Theme.spacing
    if (step == SubmitTalkStep.PanelSpeakers) {
        return spacing.screenMargin
    }
    return when (this) {
        SubmitLayout.Compact -> {
            spacing.screenMargin
        }

        SubmitLayout.Medium -> {
            spacing.space40
        }

        SubmitLayout.Expanded -> {
            when (step) {
                SubmitTalkStep.Pitch -> spacing.space64 + spacing.space12
                else -> spacing.space32
            }
        }
    }
}

/** How many format cards sit in a row on the pitch step. */
internal val SubmitLayout.formatColumns: Int
    get() =
        when (this) {
            SubmitLayout.Expanded -> 2
            else -> 1
        }

/** Previews at the Foldable book-portrait (673x841) and Expanded (840x900) widths, which `@Android254ScreenPreviews` doesn't cover. */
@Preview(name = "Foldable 673x841", showBackground = true, widthDp = 673, heightDp = 841)
@Preview(name = "Expanded 840x900", showBackground = true, widthDp = 840, heightDp = 900)
annotation class SubmitWidePreviews
