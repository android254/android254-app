package ke.kotlinke.android254.feature.people.impl

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import ke.kotlinke.android254.core.ui.components.DetailPlaceholder
import ke.kotlinke.android254.core.ui.components.StateMessage
import ke.kotlinke.android254.core.ui.components.StateMessageType
import ke.kotlinke.android254.core.ui.preview.Android254ScreenPreviews
import ke.kotlinke.android254.core.ui.preview.ScreenPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.feature.community.api.CommunityTab
import org.jetbrains.compose.resources.stringResource

/** The People tab on the Community root. Its body is a temporary message until the Developer network screen lands. */
internal class PeopleCommunityTab : CommunityTab {
    override val order: Int = ORDER

    @Composable
    override fun label(): String = stringResource(Android254Strings.PeopleLabel)

    @Composable
    override fun Content() {
        PeopleTemporaryMessage()
    }

    @Composable
    override fun DetailPlaceholder() {
        DetailPlaceholder(
            title = stringResource(Android254Strings.PeopleDetailPlaceholderTitle),
            body = stringResource(Android254Strings.PeopleDetailPlaceholderBody),
        )
    }

    private companion object {
        const val ORDER = 20
    }
}

/** A temporary stand-in for the People tab body and the member profile. */
@Composable
internal fun PeopleTemporaryMessage(modifier: Modifier = Modifier) {
    StateMessage(
        type = StateMessageType.Empty,
        title = stringResource(Android254Strings.PeopleTemporaryTitle),
        body = stringResource(Android254Strings.PeopleTemporaryBody),
        modifier = modifier.fillMaxSize(),
    )
}

@Android254ScreenPreviews
@Composable
private fun PeopleDetailPlaceholderPreview() {
    ScreenPreviewWrapper { PeopleCommunityTab().DetailPlaceholder() }
}
