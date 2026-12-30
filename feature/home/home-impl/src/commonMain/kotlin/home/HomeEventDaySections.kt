package ke.kotlinke.android254.feature.home.impl.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import ke.kotlinke.android254.core.domain.time.formatEatClockTime
import ke.kotlinke.android254.core.platform.qr.QrCode
import ke.kotlinke.android254.core.ui.components.ListItem
import ke.kotlinke.android254.core.ui.components.ListItemIcon
import ke.kotlinke.android254.core.ui.components.SectionHeader
import ke.kotlinke.android254.core.ui.components.SettingsRow
import ke.kotlinke.android254.core.ui.components.SettingsRowTrailing
import ke.kotlinke.android254.core.ui.components.SponsorLogo
import ke.kotlinke.android254.core.ui.components.SponsorRow
import ke.kotlinke.android254.core.ui.components.TicketCardCompact
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.feature.home.impl.home.viewmodel.HomeAgendaItem
import ke.kotlinke.android254.feature.home.impl.home.viewmodel.HomeEventDay
import ke.kotlinke.android254.feature.home.impl.home.viewmodel.HomeHost
import ke.kotlinke.android254.feature.home.impl.home.viewmodel.HomeTicket
import ke.kotlinke.android254.feature.home.impl.home.viewmodel.HomeVenue
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

@Composable
internal fun EventDayHeader(
    doorsOpenAt: Instant,
    firstName: String?,
    modifier: Modifier = Modifier,
    ended: Boolean = false,
) {
    Column(modifier) {
        val overline =
            if (ended) {
                stringResource(Android254Strings.HomeEventDayOverlineEnded)
            } else {
                stringResource(Android254Strings.HomeEventDayOverline, doorsTimeLabel(doorsOpenAt))
            }
        Text(
            text = overline.uppercase(),
            style = Android254Theme.monoTypography.overline,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            text =
                if (firstName != null) {
                    stringResource(Android254Strings.HomeEventDayGreetingNamed, firstName)
                } else {
                    stringResource(Android254Strings.HomeEventDayGreeting)
                },
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.semantics { heading() },
        )
    }
}

@Composable
internal fun EventDayTicketSection(
    ticket: HomeTicket,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (ticket.checkedInAt != null) {
        CheckedInRow(checkedInAt = ticket.checkedInAt, onClick = onClick, modifier = modifier)
    } else {
        val qrDescription = stringResource(Android254Strings.TicketQrDescription)
        TicketCardCompact(
            overline = stringResource(Android254Strings.TicketOverlineToday),
            name = ticket.attendeeName,
            detail = stringResource(Android254Strings.HomeEventDayTicketDetail),
            qr = { QrCode(ticket.qrPayload, qrDescription, Modifier.fillMaxSize()) },
            onClick = onClick,
            modifier = modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun CheckedInRow(
    checkedInAt: Instant,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ListItem(
        headline = stringResource(Android254Strings.TicketCheckedIn, checkedInAt.formatEatClockTime()),
        leading = {
            ListItemIcon(
                icon = Android254Icons.CheckCircle,
                containerColor = Android254Theme.extendedColors.successContainer,
                contentColor = Android254Theme.extendedColors.onSuccessContainer,
            )
        },
        trailing = {
            Icon(
                painter = painterResource(Android254Icons.ChevronRight),
                contentDescription = null,
                modifier = Modifier.size(Android254Theme.sizes.iconLg),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
    )
}

@Composable
internal fun NowAndNextSection(
    hall: String?,
    floor: String?,
    now: HomeAgendaItem?,
    next: HomeAgendaItem?,
    onSeeAllClick: () -> Unit,
    onSessionClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (now == null && next == null) {
        return
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space8)) {
        SectionHeader(
            title = stringResource(Android254Strings.HomeNowAndNext),
            overline = listOfNotNull(hall, floor).takeIf { it.isNotEmpty() }?.joinToString(" · ")?.uppercase(),
            actionLabel = stringResource(Android254Strings.HomeNowAndNextSeeAll),
            onAction = onSeeAllClick,
        )
        if (now != null) {
            AgendaRow(
                item = now,
                overline = stringResource(Android254Strings.HomeNowOverline, sessionTimeLabel(now.startsAt, now.endsAt)),
                supporting = now.speakerNames.joinToString(", ").ifEmpty { null },
                icon = Android254Icons.PlayCircle,
                onSessionClick = onSessionClick,
            )
        }
        if (next != null) {
            val minutes = (next.endsAt - next.startsAt).inWholeMinutes.toInt()
            val length = stringResource(Android254Strings.HomeSessionMinutes, minutes)
            AgendaRow(
                item = next,
                overline = stringResource(Android254Strings.HomeNextOverline, startTimeLabel(next.startsAt)),
                supporting = (listOf(next.speakerNames.joinToString(", ")).filter { it.isNotEmpty() } + length).joinToString(" · "),
                icon = Android254Icons.Schedule,
                onSessionClick = onSessionClick,
            )
        }
    }
}

@Composable
private fun AgendaRow(
    item: HomeAgendaItem,
    overline: String,
    supporting: String?,
    icon: DrawableResource,
    onSessionClick: (String) -> Unit,
) {
    ListItem(
        headline = item.title,
        overline = overline,
        supporting = supporting,
        leading = { ListItemIcon(icon = icon) },
        trailing =
            if (item.opens) {
                {
                    Icon(
                        painter = painterResource(Android254Icons.ChevronRight),
                        contentDescription = null,
                        modifier = Modifier.size(Android254Theme.sizes.iconLg),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                null
            },
        onClick =
            if (item.opens) {
                { onSessionClick(item.sessionId) }
            } else {
                null
            },
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
internal fun VenueSection(
    venue: HomeVenue,
    onCopyClick: () -> Unit,
    onDirectionsClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space8)) {
        SectionHeader(
            title = stringResource(Android254Strings.HomeAtTheVenue),
            overline = venue.name.uppercase(),
        )
        if (venue.wifi != null) {
            SettingsRow(
                title = stringResource(Android254Strings.HomeWifiNetwork, venue.wifi.network),
                subtitle = stringResource(Android254Strings.HomeWifiPassword, venue.wifi.password),
                icon = Android254Icons.Wifi,
                trailing =
                    SettingsRowTrailing.Action(
                        label = stringResource(Android254Strings.HomeWifiCopy),
                        onClick = onCopyClick,
                        contentDescription = stringResource(Android254Strings.HomeWifiCopyDescription),
                    ),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        ListItem(
            headline = venue.address,
            supporting = venue.directions,
            leading = {
                Icon(
                    painter = painterResource(Android254Icons.LocationOn),
                    contentDescription = null,
                    modifier = Modifier.size(Android254Theme.sizes.iconLg),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            trailing =
                if (venue.mapUrl != null) {
                    {
                        Icon(
                            painter = painterResource(Android254Icons.OpenInNew),
                            contentDescription = null,
                            modifier = Modifier.size(Android254Theme.sizes.iconLg),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    null
                },
            onClick =
                if (venue.mapUrl != null) {
                    onDirectionsClick
                } else {
                    null
                },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
internal fun HostSection(
    host: HomeHost,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space8)) {
        SectionHeader(title = stringResource(Android254Strings.HomeTodaysHost))
        SponsorRow(
            label = stringResource(Android254Strings.HomeHostedBy).uppercase(),
            name = host.name,
            roleLine = host.description ?: stringResource(Android254Strings.HomeVenuePartner),
            onClick = onClick,
            logo = SponsorLogo(iconUrl = host.logoUrl),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

private class EventDayPreviewProvider : PreviewParameterProvider<HomeEventDay> {
    override val values: Sequence<HomeEventDay> = sequenceOf(HomePreviewData.eventDay, HomePreviewData.eventDayBare)
}

@Android254ComponentPreviews
@Composable
private fun EventDayHeaderPreview(
    @PreviewParameter(EventDayPreviewProvider::class) eventDay: HomeEventDay,
) {
    ComponentPreviewWrapper {
        EventDayHeader(
            doorsOpenAt = eventDay.doorsOpenAt,
            firstName =
                if (eventDay === HomePreviewData.eventDay) {
                    "Njeri"
                } else {
                    null
                },
        )
    }
}

@Android254ComponentPreviews
@Composable
private fun EventDayTicketSectionPreview() {
    ComponentPreviewWrapper {
        EventDayTicketSection(ticket = checkNotNull(HomePreviewData.eventDay.ticket), onClick = {})
    }
}

@Android254ComponentPreviews
@Composable
private fun NowAndNextSectionPreview(
    @PreviewParameter(EventDayPreviewProvider::class) eventDay: HomeEventDay,
) {
    val ticket = checkNotNull(eventDay.ticket)
    ComponentPreviewWrapper {
        NowAndNextSection(
            hall = ticket.hall,
            floor = ticket.floor,
            now = eventDay.now,
            next = eventDay.next,
            onSeeAllClick = {},
            onSessionClick = {},
        )
    }
}

@Android254ComponentPreviews
@Composable
private fun VenueSectionPreview(
    @PreviewParameter(EventDayPreviewProvider::class) eventDay: HomeEventDay,
) {
    ComponentPreviewWrapper {
        VenueSection(venue = eventDay.venue, onCopyClick = {}, onDirectionsClick = {})
    }
}

@Android254ComponentPreviews
@Composable
private fun HostSectionPreview(
    @PreviewParameter(EventDayPreviewProvider::class) eventDay: HomeEventDay,
) {
    ComponentPreviewWrapper {
        HostSection(host = checkNotNull(eventDay.host), onClick = {})
    }
}
