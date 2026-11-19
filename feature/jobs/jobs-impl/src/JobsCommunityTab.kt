package ke.kotlinke.android254.feature.jobs.impl

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import ke.kotlinke.android254.core.ui.components.StateMessage
import ke.kotlinke.android254.core.ui.components.StateMessageType
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.feature.community.api.CommunityTab
import org.jetbrains.compose.resources.stringResource

/** The Jobs tab on the Community root. Its body is a placeholder until the Job board screen lands. */
internal class JobsCommunityTab : CommunityTab {
    override val order: Int = ORDER

    @Composable
    override fun label(): String = stringResource(Android254Strings.JobsLabel)

    @Composable
    override fun Content() {
        StateMessage(
            type = StateMessageType.Empty,
            title = stringResource(Android254Strings.JobsSoonTitle),
            body = stringResource(Android254Strings.JobsSoonBody),
            modifier = Modifier.fillMaxSize(),
        )
    }

    private companion object {
        const val ORDER = 10
    }
}
