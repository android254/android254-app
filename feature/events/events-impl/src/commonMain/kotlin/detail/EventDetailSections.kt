package ke.kotlinke.android254.feature.events.impl.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.people.MemberSummary
import ke.kotlinke.android254.core.platform.image.RemoteImage
import ke.kotlinke.android254.core.ui.components.Avatar
import ke.kotlinke.android254.core.ui.components.AvatarSize
import ke.kotlinke.android254.core.ui.components.SectionHeader
import ke.kotlinke.android254.core.ui.components.StatusBadge
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import org.jetbrains.compose.resources.stringResource

private const val POSTER_RATIO = 1200f / 675f

@Composable
internal fun EventPoster(url: String) {
    RemoteImage(
        url = url,
        contentDescription = null,
        modifier = Modifier.fillMaxWidth().aspectRatio(POSTER_RATIO).clip(Android254Theme.shapes.card),
    )
}

@Composable
internal fun EventTopics(topics: List<String>) {
    Column(verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space12)) {
        SectionHeader(title = stringResource(Android254Strings.EventDetailTopics))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space8),
            verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space8),
        ) {
            topics.forEach { StatusBadge(label = it) }
        }
    }
}

@Composable
internal fun EventOrganisers(organisers: List<MemberSummary>) {
    Column(verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space12)) {
        SectionHeader(title = stringResource(Android254Strings.EventDetailOrganisers))
        organisers.forEach { organiser ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space12),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Avatar(name = organiser.displayName, size = AvatarSize.SM, model = organiser.avatarUrl)
                Text(organiser.displayName, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

@Android254ComponentPreviews
@Composable
private fun EventTopicsPreview() {
    ComponentPreviewWrapper {
        EventTopics(listOf("Compose", "Kotlin Multiplatform", "Testing"))
    }
}

@Android254ComponentPreviews
@Composable
private fun EventOrganisersPreview() {
    ComponentPreviewWrapper {
        EventOrganisers(
            listOf(
                MemberSummary(MemberId("njeri"), "Njeri Kariuki", "njerikariuki", null, tags = emptyList()),
                MemberSummary(MemberId("brian"), "Brian Otieno", "brianotieno", null, tags = emptyList()),
            ),
        )
    }
}

@Android254ComponentPreviews
@Composable
private fun EventPosterPreview() {
    ComponentPreviewWrapper {
        EventPoster("")
    }
}
