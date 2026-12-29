package ke.kotlinke.android254.core.ui.resources

import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun failureText(
    offline: Boolean,
    whenOffline: StringResource,
): String =
    when {
        offline -> stringResource(whenOffline)
        else -> stringResource(Android254Strings.ServerError)
    }
