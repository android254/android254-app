package ke.kotlinke.android254.feature.ratings.impl.rate

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import ke.kotlinke.android254.core.ui.components.Button
import ke.kotlinke.android254.core.ui.components.ButtonStyle
import ke.kotlinke.android254.core.ui.components.CelebrationSection
import ke.kotlinke.android254.core.ui.components.rememberCelebrationPlayback
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun RateMeetupThanks(
    firstName: String?,
    speakers: List<String>,
    onBackToHome: () -> Unit,
) {
    val spacing = Android254Theme.spacing
    Column(
        Modifier.fillMaxWidth().padding(top = spacing.space64),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(spacing.space24),
    ) {
        CelebrationSection(
            title =
                when (firstName) {
                    null -> stringResource(Android254Strings.RateThanksNoName)
                    else -> stringResource(Android254Strings.RateThanks, firstName)
                },
            body =
                when {
                    speakers.isEmpty() -> stringResource(Android254Strings.RateThanksOrganisers)
                    else -> stringResource(Android254Strings.RateThanksBody, namesInWords(speakers))
                },
            playback = rememberCelebrationPlayback(),
            icon = Android254Icons.StarFilled,
        )
        Button(
            text = stringResource(Android254Strings.RateBackHome),
            onClick = onBackToHome,
            style = ButtonStyle.Text,
        )
    }
}

@Composable
private fun namesInWords(names: List<String>): String =
    when (names.size) {
        1 -> names.first()
        else -> stringResource(Android254Strings.RateNamesAnd, names.dropLast(1).joinToString(), names.last())
    }
