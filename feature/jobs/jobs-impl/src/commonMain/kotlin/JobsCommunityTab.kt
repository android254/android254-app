package ke.kotlinke.android254.feature.jobs.impl

import androidx.compose.runtime.Composable
import ke.kotlinke.android254.core.ui.components.DetailPlaceholder
import ke.kotlinke.android254.core.ui.preview.Android254ScreenPreviews
import ke.kotlinke.android254.core.ui.preview.ScreenPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.feature.community.api.CommunityTab
import ke.kotlinke.android254.feature.community.api.CommunityTabOrder
import ke.kotlinke.android254.feature.jobs.impl.board.JobBoardRoute
import org.jetbrains.compose.resources.stringResource

/** The Jobs tab on the Community root. Its body is the Job board. */
internal class JobsCommunityTab : CommunityTab {
    override val order: Int = CommunityTabOrder.JOBS

    @Composable
    override fun label(): String = stringResource(Android254Strings.JobsLabel)

    @Composable
    override fun Content() {
        JobBoardRoute()
    }

    @Composable
    override fun DetailPlaceholder() {
        DetailPlaceholder(
            title = stringResource(Android254Strings.JobsDetailPlaceholderTitle),
            body = stringResource(Android254Strings.JobsDetailPlaceholderBody),
        )
    }
}

@Android254ScreenPreviews
@Composable
private fun JobsDetailPlaceholderPreview() {
    ScreenPreviewWrapper { JobsCommunityTab().DetailPlaceholder() }
}
