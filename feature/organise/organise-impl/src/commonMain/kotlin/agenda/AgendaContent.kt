package ke.kotlinke.android254.feature.organise.impl.agenda

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import ke.kotlinke.android254.core.domain.events.SessionFormat
import ke.kotlinke.android254.core.ui.components.Android254Scaffold
import ke.kotlinke.android254.core.ui.components.Button
import ke.kotlinke.android254.core.ui.components.ButtonStyle
import ke.kotlinke.android254.core.ui.components.ConfirmDialog
import ke.kotlinke.android254.core.ui.components.InlineNote
import ke.kotlinke.android254.core.ui.components.ListItem
import ke.kotlinke.android254.core.ui.components.MenuItem
import ke.kotlinke.android254.core.ui.components.OverflowMenuButton
import ke.kotlinke.android254.core.ui.components.SectionHeader
import ke.kotlinke.android254.core.ui.components.SkeletonListItem
import ke.kotlinke.android254.core.ui.components.StateMessage
import ke.kotlinke.android254.core.ui.components.StateMessageType
import ke.kotlinke.android254.core.ui.components.StatusBadge
import ke.kotlinke.android254.core.ui.components.StatusBadgeTone
import ke.kotlinke.android254.core.ui.components.TopBar
import ke.kotlinke.android254.core.ui.layout.rememberWideLayout
import ke.kotlinke.android254.core.ui.layout.sideMargin
import ke.kotlinke.android254.core.ui.preview.Android254ScreenPreviews
import ke.kotlinke.android254.core.ui.preview.ScreenPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.feature.organise.impl.agenda.viewmodel.AgendaEvent
import ke.kotlinke.android254.feature.organise.impl.agenda.viewmodel.AgendaItem
import ke.kotlinke.android254.feature.organise.impl.agenda.viewmodel.AgendaUiState
import ke.kotlinke.android254.feature.organise.impl.agenda.viewmodel.PLANNED_TIMES
import ke.kotlinke.android254.feature.organise.impl.form.HelpText
import ke.kotlinke.android254.feature.organise.impl.formatLabel
import ke.kotlinke.android254.feature.organise.impl.loadFailedBody
import org.jetbrains.compose.resources.stringResource

private const val SKELETON_ROWS = 4

@Composable
internal fun AgendaContent(
    state: AgendaUiState,
    onEvent: (AgendaEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = Android254Theme.spacing
    Android254Scaffold(
        modifier = modifier,
        topBar = { TopBar(title = stringResource(Android254Strings.OrganiseAgenda), onBack = onBack) },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = rememberWideLayout().sideMargin(), vertical = spacing.space16),
            verticalArrangement = Arrangement.spacedBy(spacing.space16),
        ) {
            when {
                state.loading -> {
                    repeat(SKELETON_ROWS) { SkeletonListItem() }
                }

                state.failed -> {
                    StateMessage(
                        type = StateMessageType.Error,
                        title = stringResource(Android254Strings.OrganiseAgendaError),
                        body = loadFailedBody(state.offline),
                        actionLabel = stringResource(Android254Strings.OrganiseTryAgain),
                        onAction = { onEvent(AgendaEvent.RetryClicked) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                else -> {
                    AgendaList(state = state, onEvent = onEvent)
                }
            }
        }
    }
    if (state.removing != null) {
        ConfirmDialog(
            title = stringResource(Android254Strings.OrganiseAgendaRemoveTitle),
            body =
                when (state.removing.isBreak) {
                    true -> stringResource(Android254Strings.OrganiseBreakRemoveBody, state.removing.title)
                    false -> stringResource(Android254Strings.OrganiseAgendaRemoveBody, state.removing.title)
                },
            confirmLabel = stringResource(Android254Strings.OrganiseAgendaRemove),
            dismissLabel = stringResource(Android254Strings.OrganiseKeep),
            onConfirm = { onEvent(AgendaEvent.RemoveConfirmed) },
            onDismiss = { onEvent(AgendaEvent.RemoveDismissed) },
            destructive = true,
        )
    }
    state.breakForm?.let { BreakSheet(form = it, onEvent = onEvent) }
    state.timesForm?.let { TimesSheet(form = it, onEvent = onEvent) }
}

@Composable
private fun AgendaList(
    state: AgendaUiState,
    onEvent: (AgendaEvent) -> Unit,
) {
    if (!state.open) {
        InlineNote(text = stringResource(Android254Strings.OrganiseAgendaClosed))
    }
    if (state.items.isEmpty()) {
        StateMessage(
            type = StateMessageType.Empty,
            title = stringResource(Android254Strings.OrganiseAgendaEmptyTitle),
            body = stringResource(Android254Strings.OrganiseAgendaEmptyBody),
            modifier = Modifier.fillMaxWidth(),
        )
    }
    if (state.running && state.items.isNotEmpty()) {
        RunningTheDay(state = state, onEvent = onEvent)
    }
    Column(Modifier.fillMaxWidth()) {
        state.items.forEach { item ->
            AgendaRow(item = item, open = state.open, enabled = state.changingId == null, changing = item.id == state.changingId, onEvent = onEvent)
        }
    }
    if (state.open) {
        val breakTitle = stringResource(Android254Strings.OrganiseBreakUsualName)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space8),
            verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space8),
        ) {
            Button(
                text = stringResource(Android254Strings.OrganiseAgendaAdd),
                onClick = { onEvent(AgendaEvent.AddClicked) },
                enabled = state.changingId == null,
            )
            if (state.items.isNotEmpty()) {
                Button(
                    text = stringResource(Android254Strings.OrganiseBreakAdd),
                    onClick = { onEvent(AgendaEvent.AddBreakClicked(breakTitle)) },
                    style = ButtonStyle.Outlined,
                    enabled = state.changingId == null,
                )
            }
        }
    }
}

@Composable
private fun RunningTheDay(
    state: AgendaUiState,
    onEvent: (AgendaEvent) -> Unit,
) {
    val next = state.nextUp
    val changing = stringResource(Android254Strings.OrganiseAgendaChanging)
    Column(verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space12)) {
        SectionHeader(title = stringResource(Android254Strings.OrganiseOnNowTitle))
        HelpText(
            stringResource(
                when {
                    state.picked -> Android254Strings.OrganiseOnNowNote
                    else -> Android254Strings.OrganiseOnNowPlannedNote
                },
            ),
        )
        if (next != null) {
            Text(stringResource(Android254Strings.OrganiseOnNowNext, next.title), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Button(
                text = changing.takeIf { state.changingId == next.id } ?: stringResource(Android254Strings.OrganiseOnNowStartNext),
                onClick = { onEvent(AgendaEvent.StartClicked(next.id)) },
                enabled = state.changingId == null,
            )
        }
        state.live?.let { live ->
            Text(stringResource(Android254Strings.OrganiseOnNowLive, live.title), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Button(
                text = stringResource(Android254Strings.OrganiseOnNowChangeTimes),
                onClick = { onEvent(AgendaEvent.TimesClicked(live.id)) },
                style = ButtonStyle.Outlined,
                enabled = state.changingId == null,
            )
        }
        if (state.picked) {
            Button(
                text = changing.takeIf { state.changingId == PLANNED_TIMES } ?: stringResource(Android254Strings.OrganiseOnNowFollowPlan),
                onClick = { onEvent(AgendaEvent.PlannedTimesClicked) },
                style = ButtonStyle.Text,
                enabled = state.changingId == null,
            )
        }
    }
}

@Composable
private fun AgendaRow(
    item: AgendaItem,
    open: Boolean,
    enabled: Boolean,
    changing: Boolean,
    onEvent: (AgendaEvent) -> Unit,
) {
    val status: @Composable () -> Unit = {
        when {
            changing -> StatusBadge(stringResource(Android254Strings.OrganiseAgendaChanging))
            else -> StatusBadge(stringResource(Android254Strings.SessionDetailBadgeLive), tone = StatusBadgeTone.Success, showIcon = true)
        }
    }
    val openItem = { onEvent(AgendaEvent.ItemClicked(item.id)) }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        ListItem(
            headline = item.title,
            modifier = Modifier.weight(1f),
            overline = item.time,
            supporting = item.details(),
            status = status.takeIf { changing || item.live },
            onClick = openItem.takeIf { open && enabled && item.canOpen },
        )
        if (open && enabled && (item.canOpen || item.canStart || item.canChangeTimes)) {
            OverflowMenuButton(items = item.menu(onEvent))
        }
    }
}

@Composable
internal fun AgendaItem.details(): String = (listOfNotNull(stringResource(formatLabel(format)), room) + speakers).joinToString(" · ")

@Composable
private fun AgendaItem.menu(onEvent: (AgendaEvent) -> Unit): List<MenuItem> =
    listOfNotNull(
        MenuItem(label = stringResource(Android254Strings.OrganiseOnNowStart), onClick = { onEvent(AgendaEvent.StartClicked(id)) }).takeIf { canStart },
        MenuItem(label = stringResource(Android254Strings.OrganiseTimesChange), onClick = { onEvent(AgendaEvent.TimesClicked(id)) }).takeIf { canChangeTimes },
        MenuItem(label = stringResource(Android254Strings.OrganiseAgendaMoveUp), onClick = { onEvent(AgendaEvent.MoveUpClicked(id)) }).takeIf { canMoveUp },
        MenuItem(label = stringResource(Android254Strings.OrganiseAgendaMoveDown), onClick = { onEvent(AgendaEvent.MoveDownClicked(id)) }).takeIf { canMoveDown },
        MenuItem(label = stringResource(Android254Strings.OrganiseAgendaRemove), onClick = { onEvent(AgendaEvent.RemoveClicked(id)) }, destructive = true).takeIf { canOpen },
    )

private class AgendaPreviewProvider : PreviewParameterProvider<AgendaUiState> {
    private val items =
        listOf(
            AgendaItem("ses_1", "Compose previews that earn their place", "9:15 AM – 9:45 AM EAT", SessionFormat.Talk, "Hall A", listOf("Amina Yusuf"), canMoveDown = true),
            AgendaItem("ses_2", "Testing shared Kotlin code", "9:45 AM – 10:30 AM EAT", SessionFormat.Panel, "Hall A", listOf("Faith Achieng", "Joseph Kiprono"), canMoveUp = true),
        )
    private val ready = AgendaUiState(loading = false, items = items)

    override val values =
        sequenceOf(
            ready,
            ready.copy(changingId = items.last().id),
            ready.copy(running = true, nextUpId = items.first().id),
            ready.copy(running = true, picked = true, nextUpId = items.last().id, items = listOf(items.first().copy(live = true), items.last().copy(canStart = true))),
            ready.copy(removing = items.first()),
            ready.copy(open = false),
            ready.copy(items = emptyList()),
            AgendaUiState(),
            AgendaUiState(loading = false, failed = true),
        )
}

@Android254ScreenPreviews
@Composable
private fun AgendaContentPreview(
    @PreviewParameter(AgendaPreviewProvider::class) state: AgendaUiState,
) {
    ScreenPreviewWrapper {
        AgendaContent(state = state, onEvent = {}, onBack = {})
    }
}
