package ke.kotlinke.android254.feature.profile.impl.comingsoon

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import ke.kotlinke.android254.core.navigation.LocalNavigator
import ke.kotlinke.android254.core.ui.components.Android254Scaffold
import ke.kotlinke.android254.core.ui.components.StateMessage
import ke.kotlinke.android254.core.ui.components.StateMessageType
import ke.kotlinke.android254.core.ui.components.TopBar
import ke.kotlinke.android254.core.ui.preview.Android254ScreenPreviews
import ke.kotlinke.android254.core.ui.preview.ScreenPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun ComingSoonRoute(
    title: StringResource,
    body: StringResource,
) {
    val navigator = LocalNavigator.current
    ComingSoonContent(title = stringResource(title), body = stringResource(body), onBack = { navigator.goBack() })
}

@Composable
internal fun ComingSoonContent(
    title: String,
    body: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Android254Scaffold(
        modifier = modifier,
        topBar = { TopBar(title = title, onBack = onBack) },
    ) { padding ->
        Box(
            Modifier.fillMaxSize().padding(padding).padding(horizontal = Android254Theme.spacing.screenMargin),
            contentAlignment = Alignment.Center,
        ) {
            StateMessage(
                type = StateMessageType.Empty,
                title = stringResource(Android254Strings.ProfileComingSoonTitle),
                body = body,
                icon = Android254Icons.Schedule,
            )
        }
    }
}

@Android254ScreenPreviews
@Composable
private fun ComingSoonContentPreview() {
    ScreenPreviewWrapper {
        ComingSoonContent(
            title = "Settings",
            body = "Privacy, notifications, theme and account settings will be here.",
            onBack = {},
        )
    }
}
