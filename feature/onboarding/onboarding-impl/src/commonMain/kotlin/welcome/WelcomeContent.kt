package ke.kotlinke.android254.feature.onboarding.impl.welcome

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import ke.kotlinke.android254.core.domain.legal.models.LegalLinksDomain
import ke.kotlinke.android254.core.ui.components.Android254Scaffold
import ke.kotlinke.android254.core.ui.components.AppLogo
import ke.kotlinke.android254.core.ui.components.Button
import ke.kotlinke.android254.core.ui.components.ButtonStyle
import ke.kotlinke.android254.core.ui.components.ListItem
import ke.kotlinke.android254.core.ui.components.ListItemIcon
import ke.kotlinke.android254.core.ui.preview.Android254ScreenPreviews
import ke.kotlinke.android254.core.ui.preview.Android254WidePreviews
import ke.kotlinke.android254.core.ui.preview.ScreenPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.feature.onboarding.impl.welcome.viewmodel.WelcomeEvent
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun WelcomeContent(
    busy: Boolean,
    legalLinks: LegalLinksDomain?,
    onEvent: (WelcomeEvent) -> Unit,
) {
    Android254Scaffold { padding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val margin = Modifier.padding(horizontal = Android254Theme.spacing.screenMargin)
            Column(
                modifier =
                    Modifier
                        .widthIn(max = MAX_CONTENT_WIDTH)
                        .fillMaxWidth()
                        .padding(vertical = Android254Theme.spacing.screenMargin),
            ) {
                WelcomeHeader(margin)
                Spacer(Modifier.padding(top = Android254Theme.spacing.space24))
                WelcomeFeatures()
                Spacer(Modifier.padding(top = Android254Theme.spacing.space40))
                WelcomeActions(busy = busy, onEvent = onEvent, modifier = margin)
                Spacer(Modifier.padding(top = Android254Theme.spacing.space16))
                WelcomeLegal(legalLinks = legalLinks, modifier = margin)
            }
        }
    }
}

@Composable
private fun WelcomeHeader(modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.inlineGap)) {
        AppLogo(size = 56.dp)
        Text(
            text = stringResource(Android254Strings.OnboardingWelcomeOverline),
            style = Android254Theme.monoTypography.overline,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = stringResource(Android254Strings.OnboardingWelcomeTitle),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = stringResource(Android254Strings.OnboardingWelcomeIntro),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun WelcomeFeatures() {
    Column {
        WelcomeFeature(
            icon = Android254Icons.Groups,
            title = Android254Strings.OnboardingWelcomeDevelopersTitle,
            body = Android254Strings.OnboardingWelcomeDevelopersBody,
        )
        WelcomeFeature(
            icon = Android254Icons.CalendarMonth,
            title = Android254Strings.OnboardingWelcomeMeetupsTitle,
            body = Android254Strings.OnboardingWelcomeMeetupsBody,
        )
        WelcomeFeature(
            icon = Android254Icons.Mic,
            title = Android254Strings.OnboardingWelcomeSpeakTitle,
            body = Android254Strings.OnboardingWelcomeSpeakBody,
        )
    }
}

@Composable
private fun WelcomeFeature(
    icon: DrawableResource,
    title: StringResource,
    body: StringResource,
) {
    ListItem(
        headline = stringResource(title),
        supporting = stringResource(body),
        leading = { ListItemIcon(icon = icon) },
    )
}

@Composable
private fun WelcomeActions(
    busy: Boolean,
    onEvent: (WelcomeEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.inlineGap),
    ) {
        Button(
            text = stringResource(Android254Strings.OnboardingWelcomeGithub),
            onClick = { onEvent(WelcomeEvent.ContinueWithGithub) },
            modifier = Modifier.fillMaxWidth(),
            enabled = !busy,
            leadingIcon = Android254Icons.BrandGithub,
        )
        Button(
            text = stringResource(Android254Strings.OnboardingWelcomeGuest),
            onClick = { onEvent(WelcomeEvent.ExploreAsGuest) },
            style = ButtonStyle.Text,
            enabled = !busy,
        )
    }
}

@Composable
private fun WelcomeLegal(
    legalLinks: LegalLinksDomain?,
    modifier: Modifier = Modifier,
) {
    val codeOfConduct = stringResource(Android254Strings.OnboardingWelcomeCodeOfConduct)
    val terms = stringResource(Android254Strings.OnboardingWelcomeTerms)
    val sentence = stringResource(Android254Strings.OnboardingWelcomeLegal, codeOfConduct, terms)
    val linkStyles =
        TextLinkStyles(
            style =
                SpanStyle(
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                    textDecoration = TextDecoration.Underline,
                ),
        )
    val text =
        buildAnnotatedString {
            val links = legalLinks?.let { listOf(codeOfConduct to it.codeOfConductUrl, terms to it.termsUrl) }.orEmpty()
            var cursor = 0
            links
                .map { (label, url) -> Triple(sentence.indexOf(label), label, url) }
                .filter { it.first >= 0 }
                .sortedBy { it.first }
                .forEach { (start, label, url) ->
                    append(sentence.substring(cursor, start))
                    withLink(LinkAnnotation.Url(url, linkStyles)) { append(label) }
                    cursor = start + label.length
                }
            append(sentence.substring(cursor))
        }
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = modifier.fillMaxWidth(),
    )
}

private val MAX_CONTENT_WIDTH = 480.dp

private val PREVIEW_LINKS =
    LegalLinksDomain(
        termsUrl = "https://example.com/terms",
        codeOfConductUrl = "https://example.com/code-of-conduct",
        privacyPolicyUrl = "https://example.com/privacy",
    )

private class WelcomeBusyProvider : PreviewParameterProvider<Boolean> {
    override val values = sequenceOf(false, true)
}

@Android254ScreenPreviews
@Composable
private fun WelcomeContentPreview(
    @PreviewParameter(WelcomeBusyProvider::class) busy: Boolean,
) {
    ScreenPreviewWrapper {
        WelcomeContent(busy = busy, legalLinks = PREVIEW_LINKS, onEvent = {})
    }
}

@Android254WidePreviews
@Composable
private fun WelcomeContentWidePreview() {
    ScreenPreviewWrapper {
        WelcomeContent(busy = false, legalLinks = PREVIEW_LINKS, onEvent = {})
    }
}
