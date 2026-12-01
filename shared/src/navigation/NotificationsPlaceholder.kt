package ke.kotlinke.android254.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import ke.kotlinke.android254.core.navigation.LocalNavigator
import ke.kotlinke.android254.core.ui.components.Android254Scaffold
import ke.kotlinke.android254.core.ui.components.IconButton
import ke.kotlinke.android254.core.ui.components.SectionHeader
import ke.kotlinke.android254.core.ui.preview.Android254ScreenPreviews
import ke.kotlinke.android254.core.ui.preview.ScreenPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import org.jetbrains.compose.resources.stringResource

@Composable
fun NotificationsPlaceholderRoute() {
    val navigator = LocalNavigator.current
    NotificationsPlaceholderContent(onBack = { navigator.goBack() })
}

@Composable
private fun NotificationsPlaceholderContent(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Android254Scaffold(modifier = modifier) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(horizontal = Android254Theme.spacing.screenMargin),
            verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.stackGap, Alignment.Top),
        ) {
            IconButton(Android254Icons.ArrowBack, stringResource(Android254Strings.PlaceholderBack), onBack)
            SectionHeader(stringResource(Android254Strings.EventsNotifications))
        }
    }
}

@Android254ScreenPreviews
@Composable
private fun NotificationsPlaceholderPreview() {
    ScreenPreviewWrapper { NotificationsPlaceholderContent(onBack = {}) }
}
