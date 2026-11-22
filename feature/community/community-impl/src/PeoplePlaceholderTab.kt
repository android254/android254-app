package ke.kotlinke.android254.feature.community.impl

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
import ke.kotlinke.android254.feature.community.api.CommunityTabOrder
import org.jetbrains.compose.resources.stringResource

/** The People tab until the real one exists. It says People is coming soon. */
internal class PeoplePlaceholderTab : CommunityTab {
    override val order: Int = CommunityTabOrder.PEOPLE

    @Composable
    override fun label(): String = stringResource(Android254Strings.CommunityPeopleLabel)

    @Composable
    override fun Content() {
        StateMessage(
            type = StateMessageType.Empty,
            title = stringResource(Android254Strings.CommunityPeopleSoonTitle),
            body = stringResource(Android254Strings.CommunityPeopleSoonBody),
            modifier = Modifier.fillMaxSize(),
        )
    }

    @Composable
    override fun DetailPlaceholder() {
        DetailPlaceholder(
            title = stringResource(Android254Strings.CommunityPeopleDetailPlaceholderTitle),
            body = stringResource(Android254Strings.CommunityPeopleDetailPlaceholderBody),
        )
    }
}

@Android254ScreenPreviews
@Composable
private fun PeopleDetailPlaceholderPreview() {
    ScreenPreviewWrapper { PeoplePlaceholderTab().DetailPlaceholder() }
}
