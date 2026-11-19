package ke.kotlinke.android254.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import ke.kotlinke.android254.core.ui.preview.Android254ScreenPreviews
import ke.kotlinke.android254.core.ui.preview.ScreenPreviewWrapper
import ke.kotlinke.android254.core.ui.theme.Android254Theme

/**
 * The root of every screen: Material's [Scaffold] with the app's background and edge-to-edge insets.
 *
 * Put the screen's [TopBar] in [topBar] and its [BottomActionBar] in [bottomBar]. The scroll content goes in [content],
 * which receives the padding the bars take, so it never sits under them. Don't build a screen root from a `Column`.
 *
 * Edge-to-edge is on, so the [topBar] slot is padded for the status bar here, and the bar's height includes it. Pass a
 * bar that handles its own navigation-bar inset in [bottomBar], as [BottomActionBar] does. [content] gets the system
 * insets on the sides, and on the top and bottom only when the matching bar is absent.
 *
 * [containerColor] is the app background (`colorScheme.background`), so a screen never paints its own. The [topBar] slot is
 * painted with that background too, status bar included, so content that scrolls under it via contentPadding is hidden.
 */
@Composable
fun Android254Scaffold(
    modifier: Modifier = Modifier,
    topBar: @Composable () -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    content: @Composable (PaddingValues) -> Unit,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            // Always present, so Scaffold takes the status bar into account even when the screen has no top bar.
            Box(
                Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
                    .windowInsetsPadding(WindowInsets.statusBars),
            ) {
                topBar()
            }
        },
        bottomBar = bottomBar,
        containerColor = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground,
        content = content,
    )
}

@Android254ScreenPreviews
@Composable
private fun Android254ScaffoldPreview() {
    ScreenPreviewWrapper {
        Android254Scaffold(
            topBar = { TopBar(title = "Submit a talk", onBack = {}) },
            bottomBar = {
                BottomActionBar(
                    secondaryLabel = "Save draft",
                    onSecondary = {},
                    primaryLabel = "Continue",
                    onPrimary = {},
                )
            },
        ) { padding ->
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(padding)
                    .padding(horizontal = Android254Theme.spacing.screenMargin),
            ) {
                Text(
                    text = "Scrolling content sits between the top bar and the action bar.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
        }
    }
}
