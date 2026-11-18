package ke.kotlinke.android254.feature.talks.impl.submit

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import ke.kotlinke.android254.core.domain.talks.CallForSpeakers
import ke.kotlinke.android254.core.ui.components.Android254Scaffold
import ke.kotlinke.android254.core.ui.components.StateMessage
import ke.kotlinke.android254.core.ui.components.StateMessageType
import ke.kotlinke.android254.core.ui.components.TopBar
import ke.kotlinke.android254.core.ui.preview.Android254ScreenPreviews
import ke.kotlinke.android254.core.ui.preview.Android254WidePreviews
import ke.kotlinke.android254.core.ui.preview.ScreenPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import org.jetbrains.compose.resources.stringResource

/**
 * The confirmation shown once a talk is submitted (Figma: 113:497): a "Your talk" bar with a close X, and a message that
 * says the talk is in and when to expect a reply. The close X and Done both run [onDone], which leaves the flow.
 * The reply date is the day the call closes. A signed-in member is thanked by first name.
 */
@Composable
internal fun SubmittedContent(
    onDone: () -> Unit,
    greeting: Greeting,
    modifier: Modifier = Modifier,
) {
    Android254Scaffold(
        modifier = modifier,
        topBar = {
            TopBar(
                title = stringResource(Android254Strings.TalksSubmittedBarTitle),
                onBack = onDone,
                navigationIcon = Android254Icons.Close,
                navigationDescription = stringResource(Android254Strings.TopBarClose),
            )
        },
    ) { padding ->
        Box(
            Modifier.padding(padding).fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            StateMessage(
                type = StateMessageType.Empty,
                title = stringResource(Android254Strings.TalksSubmittedTitle),
                body =
                    stringResource(
                        Android254Strings.TalksSubmittedBody,
                        thanks(greeting),
                        callClosesLabel(CallForSpeakers.closesAt),
                    ),
                icon = Android254Icons.CheckCircle,
                actionLabel = stringResource(Android254Strings.TalksSubmittedDone),
                onAction = onDone,
                modifier = Modifier.padding(horizontal = Android254Theme.spacing.screenMargin),
            )
        }
    }
}

/** The opening line of the body: "Thanks, <first name>." for a signed-in member, otherwise "Thanks.". */
@Composable
private fun thanks(greeting: Greeting): String =
    when (greeting) {
        is Greeting.Named -> stringResource(Android254Strings.TalksSubmittedThanksNamed, greeting.firstName)
        Greeting.Anonymous -> stringResource(Android254Strings.TalksSubmittedThanks)
    }

@Android254ScreenPreviews
@Composable
private fun SubmittedContentPreview() {
    ScreenPreviewWrapper {
        SubmittedContent(onDone = {}, greeting = Greeting.Anonymous)
    }
}

@Android254WidePreviews
@Composable
private fun SubmittedContentWidePreview() {
    ScreenPreviewWrapper {
        SubmittedContent(onDone = {}, greeting = Greeting.Named("Amina"))
    }
}
