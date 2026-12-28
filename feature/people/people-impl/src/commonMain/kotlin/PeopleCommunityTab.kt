package ke.kotlinke.android254.feature.people.impl

import androidx.compose.runtime.Composable
import ke.kotlinke.android254.core.ui.components.DetailPlaceholder
import ke.kotlinke.android254.core.ui.preview.Android254ScreenPreviews
import ke.kotlinke.android254.core.ui.preview.ScreenPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.feature.community.api.CommunityTab
import ke.kotlinke.android254.feature.community.api.CommunityTabOrder
import ke.kotlinke.android254.feature.people.impl.network.DeveloperNetworkRoute
import org.jetbrains.compose.resources.stringResource

/** The People tab on the Community root: the Developer network. */
internal class PeopleCommunityTab : CommunityTab {
    override val order: Int = CommunityTabOrder.PEOPLE

    @Composable
    override fun label(): String = stringResource(Android254Strings.PeopleLabel)

    @Composable
    override fun Content() {
        DeveloperNetworkRoute()
    }

    @Composable
    override fun DetailPlaceholder() {
        DetailPlaceholder(
            title = stringResource(Android254Strings.PeopleDetailPlaceholderTitle),
            body = stringResource(Android254Strings.PeopleDetailPlaceholderBody),
        )
    }
}

@Android254ScreenPreviews
@Composable
private fun PeopleDetailPlaceholderPreview() {
    ScreenPreviewWrapper { PeopleCommunityTab().DetailPlaceholder() }
}
