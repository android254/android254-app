package ke.kotlinke.android254.feature.events.impl.session

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.text.toUpperCase
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import ke.kotlinke.android254.core.domain.events.Session
import ke.kotlinke.android254.core.domain.events.SessionFormat
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.ids.SessionId
import ke.kotlinke.android254.core.domain.ids.TopicId
import ke.kotlinke.android254.core.domain.people.Topic
import ke.kotlinke.android254.core.domain.rules.Phase
import ke.kotlinke.android254.core.domain.time.formatEatClockTime
import ke.kotlinke.android254.core.ui.components.StatusBadge
import ke.kotlinke.android254.core.ui.components.StatusBadgeTone
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SessionDetailHeader(
    session: Session,
    phase: Phase,
    number: Int?,
    eventCancelled: Boolean,
    modifier: Modifier = Modifier,
) {
    val spacing = Android254Theme.spacing
    val badge = sessionBadge(phase, eventCancelled)
    val room = session.room?.takeIf(String::isNotBlank)
    val badgeText =
        when (badge) {
            SessionBadge.Cancelled -> stringResource(Android254Strings.EventDetailEventCancelled)
            SessionBadge.Upcoming -> stringResource(Android254Strings.SessionDetailBadgeUpcoming, session.startsAt.formatEatClockTime())
            SessionBadge.Live -> stringResource(Android254Strings.SessionDetailBadgeLive)
            SessionBadge.Ended -> stringResource(Android254Strings.SessionDetailBadgeEnded)
        }
    val tone =
        when (badge) {
            SessionBadge.Cancelled -> StatusBadgeTone.Error
            SessionBadge.Live -> StatusBadgeTone.Success
            else -> StatusBadgeTone.Neutral
        }
    val minutes = ((session.endsAt - session.startsAt).inWholeMinutes).toInt()
    val meta =
        listOfNotNull(
            number?.let { stringResource(Android254Strings.SessionDetailNumber, it) },
            sessionTimeRange(session.startsAt, session.endsAt),
            stringResource(Android254Strings.SessionDetailMinutes, minutes),
        ).joinToString(" · ").toUpperCase(Locale.current)
    Column(
        modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(spacing.space8),
    ) {
        StatusBadge(
            label = listOfNotNull(badgeText, room).joinToString(" · "),
            tone = tone,
            showIcon = true,
        )
        Text(
            text = meta,
            style = Android254Theme.monoTypography.meta,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = session.title,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.semantics { heading() },
        )
        if (session.topics.isNotEmpty()) {
            FlowRow(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.inlineGap),
                verticalArrangement = Arrangement.spacedBy(spacing.inlineGap),
            ) {
                session.topics.forEach { topic -> StatusBadge(label = topic.name) }
            }
        }
    }
}

private val previewStart = Instant.parse("2027-01-23T06:45:00Z")

internal val previewSession =
    Session(
        id = SessionId("ses_opening"),
        eventId = EventId("evt_jan"),
        title = "Compose previews that earn their place",
        description = "How to make previews part of the test suite.",
        format = SessionFormat.Talk,
        startsAt = previewStart,
        endsAt = Instant.parse("2027-01-23T07:30:00Z"),
        speakers = emptyList(),
        room = "Hall A",
        poll = null,
        topics = listOf(Topic(TopicId("compose"), "Compose"), Topic(TopicId("architecture"), "Architecture")),
    )

private data class SessionDetailHeaderSample(
    val session: Session,
    val phase: Phase,
    val number: Int?,
    val eventCancelled: Boolean,
)

private class SessionDetailHeaderPreviewProvider : PreviewParameterProvider<SessionDetailHeaderSample> {
    override val values: Sequence<SessionDetailHeaderSample> =
        sequenceOf(
            SessionDetailHeaderSample(previewSession, Phase.Upcoming, 1, false),
            SessionDetailHeaderSample(previewSession, Phase.Live, 1, false),
            SessionDetailHeaderSample(previewSession, Phase.Ended, 1, false),
            SessionDetailHeaderSample(previewSession, Phase.Upcoming, 1, true),
            SessionDetailHeaderSample(previewSession.copy(room = null, topics = emptyList()), Phase.Upcoming, null, false),
        )
}

@Android254ComponentPreviews
@Composable
private fun SessionDetailHeaderPreview(
    @PreviewParameter(SessionDetailHeaderPreviewProvider::class) sample: SessionDetailHeaderSample,
) {
    ComponentPreviewWrapper {
        SessionDetailHeader(sample.session, sample.phase, sample.number, sample.eventCancelled)
    }
}
