package ke.kotlinke.android254.feature.events.impl.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.foundation.BorderStroke
import coil3.compose.SubcomposeAsyncImage
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import org.jetbrains.compose.resources.painterResource
import ke.kotlinke.android254.core.domain.events.SponsorRole
import ke.kotlinke.android254.core.domain.events.Event
import ke.kotlinke.android254.core.domain.events.EventLocation
import ke.kotlinke.android254.core.domain.events.EventSponsor
import ke.kotlinke.android254.core.domain.events.EventStatus
import ke.kotlinke.android254.core.domain.events.Session
import ke.kotlinke.android254.core.domain.events.SessionFormat
import ke.kotlinke.android254.core.domain.events.Speaker
import ke.kotlinke.android254.core.domain.events.Sponsor
import ke.kotlinke.android254.core.domain.events.Venue
import ke.kotlinke.android254.core.domain.common.CappedList
import ke.kotlinke.android254.core.domain.ids.ChapterId
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.ids.SessionId
import ke.kotlinke.android254.core.domain.ids.SpeakerId
import ke.kotlinke.android254.core.domain.ids.SponsorId
import ke.kotlinke.android254.core.domain.ids.VenueId
import ke.kotlinke.android254.core.ui.components.Android254Scaffold
import ke.kotlinke.android254.core.ui.components.ListItemIcon
import ke.kotlinke.android254.core.ui.components.IconButton
import ke.kotlinke.android254.core.ui.components.Skeleton
import ke.kotlinke.android254.core.ui.components.StatTile
import ke.kotlinke.android254.core.ui.components.StatTileTone
import ke.kotlinke.android254.core.ui.components.StateMessage
import ke.kotlinke.android254.core.ui.components.StateMessageType
import ke.kotlinke.android254.core.ui.components.StatusBadge
import ke.kotlinke.android254.core.ui.components.StatusBadgeTone
import ke.kotlinke.android254.core.ui.preview.Android254ScreenPreviews
import ke.kotlinke.android254.core.ui.preview.ScreenPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.feature.events.impl.detail.viewmodel.EventDetailUiState
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

@Composable
internal fun EventDetailContent(
    state: EventDetailUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
) {
    Android254Scaffold(
        topBar = { EventDetailTopBar(onBack) },
    ) { insets ->
        when (state) {
            EventDetailUiState.Loading -> EventDetailLoading(Modifier.fillMaxSize().padding(insets))
            EventDetailUiState.Error ->
                Box(Modifier.fillMaxSize().padding(insets), contentAlignment = Alignment.Center) {
                    StateMessage(
                        type = StateMessageType.Error,
                        title = stringResource(Android254Strings.EventDetailErrorTitle),
                        body = stringResource(Android254Strings.EventDetailErrorBody),
                        actionLabel = stringResource(Android254Strings.EventDetailTryAgain),
                        onAction = onRetry,
                    )
                }
            EventDetailUiState.UnsupportedOnline ->
                Box(Modifier.fillMaxSize().padding(insets), contentAlignment = Alignment.Center) {
                    Text(
                        stringResource(Android254Strings.EventDetailOnlineUnsupported),
                        modifier = Modifier.padding(horizontal = Android254Theme.spacing.space24),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                }
            is EventDetailUiState.Content -> EventDetailBody(state, Modifier.fillMaxSize().padding(insets))
        }
    }
}

@Composable
private fun EventDetailBody(state: EventDetailUiState.Content, modifier: Modifier = Modifier) {
    val event = state.event
    val venue = inPersonVenue(event.location)
    val stats = eventStats(event)
    val dateTime = formatEatDateTime(event.startsAt, event.endsAt)
    val sponsors = sponsorAttributions(event.sponsors)
    Column(
        modifier.verticalScroll(rememberScrollState()).padding(horizontal = Android254Theme.spacing.screenMargin)
            .padding(top = Android254Theme.spacing.space8, bottom = Android254Theme.spacing.space32),
        verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.sectionGap),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space16)) {
            Column(verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space12)) {
                StatusBadge(
                    label = stringResource(Android254Strings.EventDetailStatusOpen),
                    tone = StatusBadgeTone.Success,
                    showIcon = true,
                )
                Column(verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space8)) {
                    Text(stringResource(Android254Strings.EventDetailInPerson), style = Android254Theme.monoTypography.overline, color = MaterialTheme.colorScheme.primary)
                    Text(event.title, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.semantics { heading() })
                    Text(event.description, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space16)) {
                Row(horizontalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space16), verticalAlignment = Alignment.CenterVertically) {
                    ListItemIcon(Android254Icons.CalendarMonth)
                    Column(verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space4)) {
                        Text(dateTime.date, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                        Text(dateTime.time, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                venue?.let { detailVenue ->
                    Row(horizontalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space16), verticalAlignment = Alignment.CenterVertically) {
                        ListItemIcon(Android254Icons.LocationOn)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space4)) {
                            Text(detailVenue.name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                            Text(detailVenue.address, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Icon(painterResource(Android254Icons.ChevronRight), null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space8)) {
            Text(
                stats.capacity?.let { stringResource(Android254Strings.EventDetailCapacity, it) } ?: stringResource(Android254Strings.EventDetailOpenCapacity),
                style = Android254Theme.monoTypography.overline,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(stringResource(Android254Strings.EventDetailSeats), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.semantics { heading() })
            val statTiles: @Composable (Modifier) -> Unit = { tileModifier ->
                StatTile(stats.going, stringResource(Android254Strings.EventDetailGoing), tileModifier, StatTileTone.Primary)
                StatTile(stats.seatsLeft, stringResource(Android254Strings.EventDetailSeatsLeft), tileModifier)
                StatTile(stats.sessions, stringResource(Android254Strings.EventDetailSessions), tileModifier)
            }
            if (androidx.compose.ui.platform.LocalDensity.current.fontScale >= 1.5f) {
                Column(verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space8)) {
                    statTiles(Modifier.fillMaxWidth())
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space8)) {
                    statTiles(Modifier.weight(1f))
                }
            }
            Text(
                text = stringResource(Android254Strings.EventDetailRsvp),
                modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.primary, Android254Theme.shapes.pill)
                    .padding(vertical = Android254Theme.spacing.space12),
                color = MaterialTheme.colorScheme.onPrimary,
                style = MaterialTheme.typography.titleMedium,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
        if (sponsors.isNotEmpty()) {
            EventSponsorStrip(sponsors)
        }
        if (state.sessions.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space12)) {
                Text(
                    stringResource(Android254Strings.EventDetailSessionCount, event.sessionCount),
                    style = Android254Theme.monoTypography.overline,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(stringResource(Android254Strings.EventDetailAgenda), style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.semantics { heading() })
                state.sessions.sortedBy { it.startsAt }.forEach { session ->
                    EventAgendaCard(session)
                }
            }
        }
        venue?.let { detailVenue ->
            Column(verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space12)) {
                Text(stringResource(Android254Strings.EventDetailGettingThere), style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.semantics { heading() })
                Text(
                    buildString {
                        append(stringResource(Android254Strings.EventDetailDoorsOpen, formatEatTime(event.doorsOpenAt)))
                        detailVenue.directions?.let { append(" "); append(it) }
                        detailVenue.wifiNetwork?.let { append(" "); append(stringResource(Android254Strings.EventDetailWifi)); append(": "); append(it) }
                        detailVenue.wifiPassword?.let { append(" "); append(stringResource(Android254Strings.EventDetailWifiPassword)); append(": "); append(it) }
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun EventSponsorStrip(sponsors: List<SponsorAttribution>) {
    val hosts = sponsors.filter { it.role == SponsorRole.Host }.joinToString(" + ") { it.name }
    val hasSupporters = sponsors.any { it.role == SponsorRole.Support }
    val label = when {
        hosts.isNotBlank() && hasSupporters -> stringResource(Android254Strings.EventDetailHostedBy, hosts) + " · " + stringResource(Android254Strings.EventDetailSupportedBy)
        hosts.isNotBlank() -> stringResource(Android254Strings.EventDetailHostedBy, hosts)
        else -> stringResource(Android254Strings.EventDetailSupportedBy)
    }
    Column(verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space8)) {
        Text(label, style = Android254Theme.monoTypography.overline, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space8),
        ) {
            sponsors.forEach { sponsor -> SponsorLogoCard(sponsor.name, sponsor.logoUrl) }
        }
    }
}

@Composable
private fun SponsorLogoCard(name: String, logoUrl: String?) {
    val sizes = Android254Theme.sizes
    Surface(
        modifier = Modifier.width(sizes.logoTile * 3).height(sizes.logoTile),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(sizes.outlineBorder, MaterialTheme.colorScheme.outlineVariant),
    ) {
        if (!logoUrl.isNullOrBlank()) {
            SubcomposeAsyncImage(
                model = logoUrl,
                contentDescription = name,
                modifier = Modifier.fillMaxSize().padding(horizontal = Android254Theme.spacing.space8, vertical = Android254Theme.spacing.space4),
                loading = { SponsorFallback(name, logoUrl) },
                error = { SponsorFallback(name, logoUrl) },
            )
        } else {
            SponsorFallback(name, logoUrl)
        }
    }
}

@Composable
private fun SponsorFallback(name: String, logoUrl: String?) {
    val fallbackName = sponsorFallbackLabel(name, logoUrl, logoUnavailable = true) ?: return
    Box(Modifier.fillMaxSize().padding(horizontal = Android254Theme.spacing.space8), contentAlignment = Alignment.Center) {
        Text(fallbackName, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.labelMedium, maxLines = 2, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
    }
}

@Composable
private fun EventAgendaCard(session: Session) {
    val duration = (session.endsAt - session.startsAt).inWholeMinutes
    Column(
        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerLowest, Android254Theme.shapes.card)
            .border(Android254Theme.sizes.outlineBorder, MaterialTheme.colorScheme.outlineVariant, Android254Theme.shapes.card)
            .padding(Android254Theme.spacing.cardPadding),
        verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space16),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "${formatEatTime(session.startsAt)} – ${formatEatTime(session.endsAt)} EAT",
                Modifier.weight(1f),
                style = Android254Theme.monoTypography.meta,
                color = MaterialTheme.colorScheme.primary,
            )
            Text("$duration MIN", style = Android254Theme.monoTypography.meta, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(session.title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
        session.speakers.forEach { speaker ->
            Row(
                Modifier.clearAndSetSemantics {
                    contentDescription = listOfNotNull(speaker.name, speakerSubtitle(speaker)).joinToString(", ")
                },
                horizontalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space12),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ke.kotlinke.android254.core.ui.components.Avatar(
                    name = speaker.name,
                    modifier = Modifier.size(Android254Theme.sizes.avatarMd),
                    size = ke.kotlinke.android254.core.ui.components.AvatarSize.MD,
                    model = speaker.avatarUrl,
                )
                Column(verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space2)) {
                    Text(speaker.name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    speakerSubtitle(speaker)?.let {
                        Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        val details = listOfNotNull(
            session.format.takeIf { it != SessionFormat.Break }?.name?.lowercase()?.replaceFirstChar(Char::uppercase),
            session.room?.takeIf(String::isNotBlank),
        )
        if (details.isNotEmpty()) {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space8)) {
                details.forEach { label ->
                    Surface(shape = Android254Theme.shapes.pill, color = MaterialTheme.colorScheme.surfaceContainerHighest) {
                        Text(label, Modifier.padding(horizontal = Android254Theme.spacing.space12, vertical = Android254Theme.spacing.space4), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(Android254Strings.EventDetailTalkDetails), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.weight(1f))
            Icon(painterResource(Android254Icons.Bookmark), null, modifier = Modifier.size(Android254Theme.sizes.iconMd), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun EventDetailTopBar(onBack: () -> Unit) {
    val sizes = Android254Theme.sizes
    val spacing = Android254Theme.spacing
    val shareLabel = stringResource(Android254Strings.EventDetailShareLabel)
    val bookmarkLabel = stringResource(Android254Strings.EventDetailBookmarkLabel)
    Row(
        Modifier.fillMaxWidth().padding(horizontal = spacing.space4).height(sizes.topBarHeight),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.inlineGap),
    ) {
        IconButton(Android254Icons.ArrowBack, stringResource(Android254Strings.TopBarBack), onBack)
        Text(
            text = stringResource(Android254Strings.EventDetailTitle),
            modifier = Modifier.weight(1f).semantics { heading() },
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
        Box(
            Modifier.size(sizes.touchMin).semantics { contentDescription = shareLabel },
            contentAlignment = Alignment.Center,
        ) {
            Icon(painterResource(Android254Icons.Share), contentDescription = null, modifier = Modifier.size(sizes.iconMd), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Box(
            Modifier.size(sizes.touchMin).semantics { contentDescription = bookmarkLabel },
            contentAlignment = Alignment.Center,
        ) {
            Icon(painterResource(Android254Icons.Bookmark), contentDescription = null, modifier = Modifier.size(sizes.iconMd), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun EventDetailLoading(modifier: Modifier = Modifier) {
    val spacing = Android254Theme.spacing
    val sizes = Android254Theme.sizes
    Column(
        modifier.verticalScroll(rememberScrollState()).padding(spacing.screenMargin),
        verticalArrangement = Arrangement.spacedBy(spacing.space16),
    ) {
        Column(
            Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerLow, Android254Theme.shapes.card)
                .padding(spacing.cardPadding),
            verticalArrangement = Arrangement.spacedBy(spacing.space8),
        ) {
            Skeleton(Modifier.fillMaxWidth(0.42f).height(sizes.skeletonLineSmall))
            Skeleton(Modifier.fillMaxWidth(0.86f).height(sizes.skeletonLineLarge))
            Skeleton(Modifier.fillMaxWidth().height(sizes.skeletonLineLarge))
            Row(horizontalArrangement = Arrangement.spacedBy(spacing.space8)) {
                repeat(3) { Skeleton(Modifier.weight(1f).height(sizes.skeletonListItemHeight)) }
            }
        }
        repeat(2) {
            Column(
                Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerLow, Android254Theme.shapes.card)
                    .padding(spacing.cardPadding),
                verticalArrangement = Arrangement.spacedBy(spacing.space8),
            ) {
                Skeleton(Modifier.fillMaxWidth(0.55f).height(sizes.skeletonLineSmall))
                Skeleton(Modifier.fillMaxWidth().height(sizes.skeletonLineLarge))
            }
        }
    }
}

private data class EventDetailPreview(val state: EventDetailUiState)

private class EventDetailPreviewProvider : PreviewParameterProvider<EventDetailPreview> {
    override val values = sequenceOf(
        EventDetailPreview(EventDetailUiState.Loading),
        EventDetailPreview(EventDetailUiState.Error),
        EventDetailPreview(EventDetailUiState.UnsupportedOnline),
        EventDetailPreview(EventDetailUiState.Content(sampleEvent, sampleSessions)),
        EventDetailPreview(EventDetailUiState.Content(sampleEvent.copy(location = EventLocation.InPerson(sampleVenue.copy(directions = null, wifi = null, mapUrl = null)), sponsors = emptyList(), capacity = null, sessionCount = 0), emptyList())),
    )
}

@Android254ScreenPreviews
@Composable
private fun EventDetailScreenPreview(@PreviewParameter(EventDetailPreviewProvider::class) sample: EventDetailPreview) =
    ScreenPreviewWrapper { EventDetailContent(sample.state, {}, {}) }

private val sampleVenue = Venue(VenueId("venue-demo"), "iHub Nairobi", "6th Floor, Senteu Plaza, Kilimani", "Take the lift to the 6th floor.", null, null)
private val sampleSponsor = Sponsor(SponsorId("sponsor-demo"), "Savanna Cloud", "", null, null)
private val sampleEvent = Event(
    id = EventId("event-detail-preview"),
    chapterId = ChapterId("nairobi"),
    title = "January Android254 & Kotlin Meetup",
    description = "Kick off 2027 with deep dives into Compose for large screens, coroutines in production and KMP architecture.",
    startsAt = Instant.parse("2027-01-24T06:30:00Z"),
    endsAt = Instant.parse("2027-01-24T10:30:00Z"),
    doorsOpenAt = Instant.parse("2027-01-24T06:00:00Z"),
    location = EventLocation.InPerson(sampleVenue),
    capacity = 280,
    attendees = CappedList(emptyList(), 240),
    sessionCount = 4,
    status = EventStatus.Scheduled,
    sponsors = listOf(EventSponsor(sampleSponsor, SponsorRole.Host)),
    coverImageUrl = null,
)
private val sampleSpeaker = Speaker(SpeakerId("speaker-demo"), "Amina Otieno", "Android Engineer", "Savanna Cloud", null, null, null)
private val sampleFaith = Speaker(SpeakerId("speaker-faith"), "Faith Achieng", "Mobile lead, KMP", "Pwani Labs", null, "Shares one codebase between Android and iOS, and writes about what breaks.", null)
private val sampleJoseph = Speaker(SpeakerId("speaker-joseph"), "Joseph Mutua", null, null, null, null, null)
private val sampleSessions = listOf(
    Session(SessionId("session-opening"), sampleEvent.id, "Compose previews that earn their place", "Which previews to write, and which ones to leave out.", SessionFormat.Talk, Instant.parse("2027-01-24T06:15:00Z"), Instant.parse("2027-01-24T06:45:00Z"), listOf(sampleSpeaker.copy(name = "Amina Yusuf", headline = "Staff engineer")), "Hall A", null),
    Session(SessionId("session-break"), sampleEvent.id, "Tea and networking", "Tea, samosas and time to meet people.", SessionFormat.Break, Instant.parse("2027-01-24T06:45:00Z"), Instant.parse("2027-01-24T07:00:00Z"), emptyList(), null, null),
    Session(SessionId("session-panel"), sampleEvent.id, "Testing shared Kotlin code", "Two people who test shared code on Android and iOS, and what breaks.", SessionFormat.Panel, Instant.parse("2027-01-24T07:00:00Z"), Instant.parse("2027-01-24T07:45:00Z"), listOf(sampleFaith, sampleJoseph), "Hall A", null),
    Session(SessionId("session-on-device"), sampleEvent.id, "Running models on the phone", "What fits on a phone, what does not, and how to tell the difference.", SessionFormat.Talk, Instant.parse("2027-01-24T07:45:00Z"), Instant.parse("2027-01-24T08:15:00Z"), listOf(sampleJoseph), "Hall A", null),
)