package ke.kotlinke.android254.feature.jobs.impl

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import ke.kotlinke.android254.core.ui.components.StateMessage
import ke.kotlinke.android254.core.ui.components.StateMessageType
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import org.jetbrains.compose.resources.stringResource

/** The job detail until the real screen exists. */
@Composable
internal fun JobDetailPlaceholder() {
    StateMessage(
        type = StateMessageType.Empty,
        title = stringResource(Android254Strings.JobsSoonTitle),
        body = stringResource(Android254Strings.JobsSoonBody),
        modifier = Modifier.fillMaxSize(),
    )
}
