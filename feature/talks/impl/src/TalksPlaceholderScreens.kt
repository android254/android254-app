package ke.kotlinke.android254.feature.talks.impl

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import ke.kotlinke.android254.core.ui.preview.Android254ScreenPreviews
import ke.kotlinke.android254.core.ui.preview.ScreenPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import org.jetbrains.compose.resources.stringResource

/** A placeholder talks screen. It has no ViewModel yet, so it only shows its message. */
@Composable
internal fun TalksPlaceholderRoute(placeholder: TalksPlaceholder) {
    TalksPlaceholderContent(message = stringResource(placeholder.message))
}

/** The stateless placeholder: one centred line of text. */
@Composable
internal fun TalksPlaceholderContent(
    message: String,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier
            .fillMaxSize()
            .padding(Android254Theme.spacing.screenMargin),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
    }
}

@Android254ScreenPreviews
@Composable
private fun TalksPlaceholderContentPreview() {
    ScreenPreviewWrapper {
        TalksPlaceholderContent(message = stringResource(Android254Strings.TalksSubmitPlaceholder))
    }
}
