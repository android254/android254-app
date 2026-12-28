package ke.kotlinke.android254.feature.events.impl.session

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import ke.kotlinke.android254.core.domain.events.Speaker
import ke.kotlinke.android254.core.domain.events.models.SessionResourceDomain
import ke.kotlinke.android254.core.domain.events.models.SessionResourceKindDomain
import ke.kotlinke.android254.core.domain.events.models.SessionTakeawayDomain
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.ids.SpeakerId
import ke.kotlinke.android254.core.ui.components.Avatar
import ke.kotlinke.android254.core.ui.components.ListItem
import ke.kotlinke.android254.core.ui.components.ListItemIcon
import ke.kotlinke.android254.core.ui.components.SectionHeader
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.feature.events.impl.detail.speakerSubtitle
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun SpeakersSection(
    speakers: List<Speaker>,
    onSpeakerClick: (MemberId) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = Android254Theme.spacing
    val speakersTitle =
        if (speakers.size > 1) {
            Android254Strings.SessionDetailSpeakers
        } else {
            Android254Strings.SessionDetailSpeaker
        }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(spacing.space8)) {
        SectionHeader(
            title = stringResource(speakersTitle),
            modifier = Modifier.padding(horizontal = spacing.screenMargin),
        )
        speakers.forEach { speaker ->
            val memberId = speaker.memberId
            Column(verticalArrangement = Arrangement.spacedBy(spacing.space4)) {
                ListItem(
                    headline = speaker.name,
                    overline = speaker.tag?.takeIf(String::isNotBlank)?.uppercase(),
                    supporting = speakerSubtitle(speaker),
                    leading = { Avatar(name = speaker.name, model = speaker.avatarUrl) },
                    trailing =
                        memberId?.let {
                            { Icon(painterResource(Android254Icons.ChevronRight), contentDescription = null) }
                        },
                    onClick = memberId?.let { { onSpeakerClick(it) } },
                )
                speaker.bio?.takeIf(String::isNotBlank)?.let { bio ->
                    Text(
                        text = bio,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = spacing.screenMargin),
                    )
                }
            }
        }
    }
}

@Composable
internal fun AboutSection(
    description: String,
    modifier: Modifier = Modifier,
) {
    val spacing = Android254Theme.spacing
    Column(modifier.padding(horizontal = spacing.screenMargin), verticalArrangement = Arrangement.spacedBy(spacing.space8)) {
        SectionHeader(title = stringResource(Android254Strings.SessionDetailAbout))
        Text(
            text = description,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
internal fun TakeawaysSection(
    takeaways: List<SessionTakeawayDomain>,
    modifier: Modifier = Modifier,
) {
    val count =
        if (takeaways.size == 1) {
            stringResource(Android254Strings.SessionDetailTakeawayOne)
        } else {
            stringResource(Android254Strings.SessionDetailTakeawayMany, takeaways.size)
        }
    Column(modifier) {
        SectionHeader(
            title = stringResource(Android254Strings.SessionDetailLearn),
            overline = count.uppercase(),
            modifier = Modifier.padding(horizontal = Android254Theme.spacing.screenMargin, vertical = Android254Theme.spacing.space8),
        )
        takeaways.forEach { takeaway ->
            ListItem(
                headline = takeaway.title,
                supporting = takeaway.description?.takeIf(String::isNotBlank),
                leading = { ListItemIcon(Android254Icons.Check) },
            )
        }
    }
}

@Composable
internal fun ResourcesSection(
    resources: List<SessionResourceDomain>,
    onResourceClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val ready = readyCount(resources)
    Column(modifier) {
        SectionHeader(
            title = stringResource(Android254Strings.SessionDetailResources),
            overline = stringResource(Android254Strings.SessionDetailResourcesReady, ready, resources.size).uppercase(),
            modifier = Modifier.padding(horizontal = Android254Theme.spacing.screenMargin, vertical = Android254Theme.spacing.space8),
        )
        resources.forEach { resource ->
            val url = resource.url?.takeIf(String::isNotBlank)
            val supporting =
                if (url != null) {
                    resource.detail?.takeIf(String::isNotBlank)
                } else if (resource.kind == SessionResourceKindDomain.Recording) {
                    stringResource(Android254Strings.SessionDetailRecordingPending)
                } else {
                    stringResource(Android254Strings.SessionDetailResourcePending)
                }
            ListItem(
                headline = stringResource(resourceTitle(resource.kind)),
                supporting = supporting,
                leading = { ListItemIcon(resourceIcon(resource.kind)) },
                trailing =
                    url?.let {
                        { Icon(painterResource(Android254Icons.ChevronRight), contentDescription = null) }
                    },
                onClick = url?.let { { onResourceClick(it) } },
            )
        }
    }
}

private fun resourceTitle(kind: SessionResourceKindDomain) =
    when (kind) {
        SessionResourceKindDomain.Slides -> Android254Strings.SessionDetailResourceSlides
        SessionResourceKindDomain.DemoRepo -> Android254Strings.SessionDetailResourceDemo
        SessionResourceKindDomain.Recording -> Android254Strings.SessionDetailResourceRecording
    }

private fun resourceIcon(kind: SessionResourceKindDomain) =
    when (kind) {
        SessionResourceKindDomain.Slides -> Android254Icons.Article
        SessionResourceKindDomain.DemoRepo -> Android254Icons.Code
        SessionResourceKindDomain.Recording -> Android254Icons.PlayCircle
    }

internal val previewSpeakers =
    listOf(
        Speaker(
            id = SpeakerId("spk_amina"),
            name = "Amina Otieno",
            headline = "Android GDE",
            company = "Safaricom",
            avatarUrl = null,
            bio = "Amina builds Compose tooling and speaks about testing UI.",
            memberId = MemberId("mem_amina"),
            tag = "Google Developer Expert",
        ),
        Speaker(
            id = SpeakerId("spk_brian"),
            name = "Brian Kamau",
            headline = "Engineer",
            company = null,
            avatarUrl = null,
            bio = null,
            memberId = null,
        ),
    )

internal val previewTakeaways =
    listOf(
        SessionTakeawayDomain("Treat previews as tests", "Screenshot tests catch regressions before review."),
        SessionTakeawayDomain("Share fixtures", null),
        SessionTakeawayDomain("Keep previews fast", "Small state, no network."),
    )

internal val previewResources =
    listOf(
        SessionResourceDomain(SessionResourceKindDomain.Slides, "https://slides.example.com/previews", "PDF · 14 MB"),
        SessionResourceDomain(SessionResourceKindDomain.DemoRepo, "https://github.com/android254/compose-previews", "android254/compose-previews"),
        SessionResourceDomain(SessionResourceKindDomain.Recording, null, null),
    )

private class SpeakersPreviewProvider : PreviewParameterProvider<List<Speaker>> {
    override val values: Sequence<List<Speaker>> = sequenceOf(previewSpeakers, previewSpeakers.take(1))
}

private class TakeawaysPreviewProvider : PreviewParameterProvider<List<SessionTakeawayDomain>> {
    override val values: Sequence<List<SessionTakeawayDomain>> = sequenceOf(previewTakeaways, previewTakeaways.take(1))
}

private class ResourcesPreviewProvider : PreviewParameterProvider<List<SessionResourceDomain>> {
    override val values: Sequence<List<SessionResourceDomain>> =
        sequenceOf(
            previewResources,
            previewResources.map { it.copy(url = null, detail = null) },
        )
}

@Android254ComponentPreviews
@Composable
private fun SpeakersSectionPreview(
    @PreviewParameter(SpeakersPreviewProvider::class) speakers: List<Speaker>,
) {
    ComponentPreviewWrapper { SpeakersSection(speakers, onSpeakerClick = {}) }
}

@Android254ComponentPreviews
@Composable
private fun AboutSectionPreview() {
    ComponentPreviewWrapper { AboutSection(previewSession.description.orEmpty()) }
}

@Android254ComponentPreviews
@Composable
private fun TakeawaysSectionPreview(
    @PreviewParameter(TakeawaysPreviewProvider::class) takeaways: List<SessionTakeawayDomain>,
) {
    ComponentPreviewWrapper { TakeawaysSection(takeaways) }
}

@Android254ComponentPreviews
@Composable
private fun ResourcesSectionPreview(
    @PreviewParameter(ResourcesPreviewProvider::class) resources: List<SessionResourceDomain>,
) {
    ComponentPreviewWrapper { ResourcesSection(resources, onResourceClick = {}) }
}
