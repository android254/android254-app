package ke.kotlinke.android254.feature.organise.impl

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import ke.kotlinke.android254.core.domain.organiser.models.EventStageDomain
import ke.kotlinke.android254.core.ui.components.StatusBadge
import ke.kotlinke.android254.core.ui.components.StatusBadgeTone
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun MeetupStageBadge(stage: EventStageDomain) {
    StatusBadge(
        label = stringResource(stage.label()),
        tone =
            when (stage) {
                EventStageDomain.Upcoming -> StatusBadgeTone.Success
                EventStageDomain.Cancelled -> StatusBadgeTone.Error
                EventStageDomain.Draft, EventStageDomain.Past -> StatusBadgeTone.Neutral
            },
    )
}

internal fun EventStageDomain.label(): StringResource =
    when (this) {
        EventStageDomain.Draft -> Android254Strings.OrganiseStageDraft
        EventStageDomain.Upcoming -> Android254Strings.OrganiseStagePublished
        EventStageDomain.Past -> Android254Strings.OrganiseStageEnded
        EventStageDomain.Cancelled -> Android254Strings.OrganiseStageCancelled
    }

@Composable
internal fun seatsLabel(
    goingCount: Int,
    capacity: Int?,
): String =
    when (capacity) {
        null -> stringResource(Android254Strings.OrganiseGoing, goingCount)
        else -> stringResource(Android254Strings.OrganiseSeats, goingCount, capacity)
    }

@Composable
internal fun loadFailedBody(offline: Boolean): String =
    when {
        offline -> stringResource(Android254Strings.OrganiseErrorBody)
        else -> stringResource(Android254Strings.OrganiseServerError)
    }

@Android254ComponentPreviews
@Composable
private fun MeetupStageBadgePreview() {
    ComponentPreviewWrapper {
        Row(horizontalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space8)) {
            EventStageDomain.entries.forEach { MeetupStageBadge(it) }
        }
    }
}
