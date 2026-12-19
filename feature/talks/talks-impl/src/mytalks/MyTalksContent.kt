package ke.kotlinke.android254.feature.talks.impl.mytalks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.paging.LoadState
import androidx.paging.LoadStates
import androidx.paging.PagingData
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import ke.kotlinke.android254.core.ui.components.Android254Scaffold
import ke.kotlinke.android254.core.ui.components.Button
import ke.kotlinke.android254.core.ui.components.InlineNote
import ke.kotlinke.android254.core.ui.components.ListItem
import ke.kotlinke.android254.core.ui.components.ListItemIcon
import ke.kotlinke.android254.core.ui.components.SectionHeader
import ke.kotlinke.android254.core.ui.components.SkeletonListItem
import ke.kotlinke.android254.core.ui.components.StateMessage
import ke.kotlinke.android254.core.ui.components.StateMessageType
import ke.kotlinke.android254.core.ui.components.TopBar
import ke.kotlinke.android254.core.ui.preview.Android254ScreenPreviews
import ke.kotlinke.android254.core.ui.preview.ScreenPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.feature.talks.impl.mytalks.viewmodel.MyTalksEvent
import ke.kotlinke.android254.feature.talks.impl.mytalks.viewmodel.MyTalksItem
import ke.kotlinke.android254.feature.talks.impl.mytalks.viewmodel.MyTalksUiState
import ke.kotlinke.android254.feature.talks.impl.submit.callClosesLabel
import kotlinx.coroutines.flow.flowOf
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private const val SKELETON_ROWS = 4
private const val DRAFT = "Draft"

@Composable
internal fun MyTalksContent(
    state: MyTalksUiState,
    items: LazyPagingItems<MyTalksItem>,
    onEvent: (MyTalksEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = Android254Theme.spacing
    val refresh = items.loadState.refresh
    val loading = refresh is LoadState.Loading && items.itemCount == 0
    val failed = refresh is LoadState.Error && items.itemCount == 0
    val empty = refresh is LoadState.NotLoading && items.itemCount == 0
    val closesLabel = callClosesLabel(state.closesAt)
    Android254Scaffold(
        modifier = modifier,
        topBar = { TopBar(title = stringResource(Android254Strings.TalksMineTitle), onBack = onBack) },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(horizontal = spacing.screenMargin, vertical = spacing.space8),
            verticalArrangement = Arrangement.spacedBy(spacing.stackGap),
        ) {
            item(key = "note") {
                MyTalksNote(state = state, closesLabel = closesLabel)
            }
            if (!state.callClosed && !empty) {
                item(key = "start") {
                    Button(
                        text = stringResource(Android254Strings.TalksMineStart),
                        onClick = { onEvent(MyTalksEvent.StartNewTalkClicked) },
                        leadingIcon = Android254Icons.Add,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            when {
                loading -> {
                    items(count = SKELETON_ROWS, key = { "skeleton-$it" }) { SkeletonListItem() }
                }

                failed -> {
                    item(key = "error") {
                        StateMessage(
                            type = StateMessageType.Error,
                            title = stringResource(Android254Strings.TalksMineErrorTitle),
                            body = stringResource(Android254Strings.TalksMineErrorBody),
                            actionLabel = stringResource(Android254Strings.TalksMineTryAgain),
                            onAction = { onEvent(MyTalksEvent.RetryClicked) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                empty -> {
                    item(key = "empty") {
                        StateMessage(
                            type = StateMessageType.Empty,
                            title = stringResource(Android254Strings.TalksMineEmptyTitle),
                            body = stringResource(Android254Strings.TalksMineEmptyBody),
                            icon = Android254Icons.Edit,
                            actionLabel = stringResource(Android254Strings.TalksMineStart).takeIf { !state.callClosed },
                            onAction = { onEvent(MyTalksEvent.StartNewTalkClicked) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                else -> {
                    items(count = items.itemCount, key = { index -> items.peek(index).itemKey(index) }) { index ->
                        when (val item = items[index]) {
                            is MyTalksItem.Header -> {
                                SectionHeader(title = stringResource(item.section.label()))
                            }

                            is MyTalksItem.Row -> {
                                MyTalkListItem(row = item.row, onClick = { onEvent(MyTalksEvent.RowClicked(item.row.id, item.row.opensForm)) })
                            }

                            null -> {}
                        }
                    }
                }
            }
        }
    }
}

private fun MyTalksItem?.itemKey(index: Int): String =
    when (this) {
        is MyTalksItem.Header -> "header-${section.name}"
        is MyTalksItem.Row -> "row-${row.id}"
        null -> "placeholder-$index"
    }

private fun MyTalksSection.label() =
    when (this) {
        MyTalksSection.Drafts -> Android254Strings.TalksMineSectionDrafts
        MyTalksSection.Submitted -> Android254Strings.TalksMineSectionSubmitted
        MyTalksSection.Decided -> Android254Strings.TalksMineSectionDecided
    }

@Composable
private fun MyTalksNote(
    state: MyTalksUiState,
    closesLabel: String,
) {
    when {
        state.callClosed -> {
            InlineNote(
                title = stringResource(Android254Strings.TalksMineCallClosedTitle, closesLabel),
                text = stringResource(Android254Strings.TalksMineCallClosedBody),
                icon = Android254Icons.Schedule,
            )
        }

        state.offline -> {
            InlineNote(
                title = stringResource(Android254Strings.TalksMineOfflineTitle),
                text = stringResource(Android254Strings.TalksMineOfflineBody, closesLabel),
                icon = Android254Icons.Wifi,
            )
        }

        else -> {
            InlineNote(
                title = stringResource(Android254Strings.TalksMineCallOpenTitle, closesLabel),
                text = stringResource(Android254Strings.TalksMineCallOpenBody),
                icon = Android254Icons.Schedule,
            )
        }
    }
}

@Composable
private fun MyTalkListItem(
    row: MyTalkRow,
    onClick: () -> Unit,
) {
    val overlineColor =
        when (row.tone) {
            MyTalkTone.Normal -> MaterialTheme.colorScheme.primary
            MyTalkTone.Error -> MaterialTheme.colorScheme.error
        }
    ListItem(
        headline = row.title,
        supporting = row.supporting.joined(),
        status = {
            Text(
                text = row.overline.joined().uppercase(),
                style = Android254Theme.monoTypography.overline,
                color = overlineColor,
            )
        },
        leading = { ListItemIcon(icon = row.icon) },
        trailing = { Icon(painterResource(Android254Icons.ChevronRight), contentDescription = null) },
        onClick = onClick,
    )
}

@Composable
internal fun List<MyTalkText>.joined(): String = map { it.resolve() }.joinToString(" · ")

@Composable
internal fun MyTalkText.resolve(): String =
    when (this) {
        is MyTalkText.Verbatim -> {
            value
        }

        is MyTalkText.Text -> {
            val formatArgs =
                args.map { arg ->
                    if (arg is MyTalkText) {
                        arg.resolve()
                    } else {
                        arg
                    }
                }
            stringResource(resource, *formatArgs.toTypedArray())
        }

        is MyTalkText.Plural -> {
            pluralStringResource(resource, quantity, quantity)
        }
    }

private data class MyTalksSample(
    val state: MyTalksUiState,
    val items: List<MyTalksItem>,
    val refresh: LoadState = LoadState.NotLoading(endOfPaginationReached = true),
)

private fun previewRow(
    id: String,
    title: String,
    icon: DrawableResource,
    overline: List<MyTalkText>,
    supporting: List<MyTalkText>,
    tone: MyTalkTone = MyTalkTone.Normal,
    opensForm: Boolean = false,
) = MyTalksItem.Row(MyTalkRow(id, title, icon, tone, overline, supporting, opensForm), MyTalksSection.Submitted)

private fun verbatim(vararg values: String) = values.map { MyTalkText.Verbatim(it) }

private val previewDrafts =
    listOf(
        MyTalksItem.Header(MyTalksSection.Drafts),
        previewRow(
            "offline",
            "Offline-first sync with Room and WorkManager",
            Android254Icons.Edit,
            verbatim(DRAFT, "Saved 2 h ago"),
            verbatim("Workshop", "60 min", "2 fields left"),
            opensForm = true,
        ),
        previewRow(
            "panel",
            "State of Android in Kenya 2027",
            Android254Icons.Groups,
            verbatim(DRAFT, "Saved yesterday"),
            verbatim("Panel", "45 min", "Waiting for 1 speaker to accept"),
            opensForm = true,
        ),
    )

private val previewSubmitted =
    listOf(
        MyTalksItem.Header(MyTalksSection.Submitted),
        previewRow(
            "kmp",
            "KMP with Ktor & SQLDelight",
            Android254Icons.Schedule,
            verbatim("Submitted"),
            verbatim("Full session", "35 min", "Edit until Wed, 10 Feb"),
        ),
    )

private val previewDecided =
    listOf(
        MyTalksItem.Header(MyTalksSection.Decided),
        previewRow(
            "accepted",
            "Compose performance in the wild",
            Android254Icons.CheckCircle,
            verbatim("Accepted"),
            verbatim("Droidcon Nairobi", "Fri, 20 Mar, 2:00 pm"),
        ),
        previewRow(
            "declined",
            "Gradle build caching",
            Android254Icons.Info,
            verbatim("Not selected"),
            verbatim("Lightning", "10 min", "Reuse it as a new draft"),
        ),
    )

private val previewDefault = MyTalksSample(MyTalksUiState(), previewDrafts + previewSubmitted + previewDecided)

private val previewNotSent =
    MyTalksSample(
        MyTalksUiState(offline = true),
        listOf(
            MyTalksItem.Header(MyTalksSection.Drafts),
            previewRow(
                "offline",
                "Offline-first sync with Room and WorkManager",
                Android254Icons.Edit,
                verbatim(DRAFT, "Sending…"),
                verbatim("Workshop", "60 min", "Sends when you’re back online"),
                opensForm = true,
            ),
            MyTalksItem.Header(MyTalksSection.Submitted),
            previewRow(
                "kmp",
                "KMP with Ktor & SQLDelight",
                Android254Icons.Error,
                verbatim("Submitted", "Not sent"),
                verbatim("Your last edit wasn’t saved. Open it to try again."),
                tone = MyTalkTone.Error,
            ),
        ),
    )

private class MyTalksPreviewProvider : PreviewParameterProvider<MyTalksSample> {
    override val values =
        sequenceOf(
            previewDefault,
            previewDefault.copy(state = MyTalksUiState(callClosed = true)),
            previewNotSent,
            MyTalksSample(MyTalksUiState(), emptyList()),
            MyTalksSample(MyTalksUiState(), emptyList(), LoadState.Error(IllegalStateException("Preview failure"))),
            MyTalksSample(MyTalksUiState(), emptyList(), LoadState.Loading),
        )
}

@Android254ScreenPreviews
@Composable
private fun MyTalksContentPreview(
    @PreviewParameter(MyTalksPreviewProvider::class) sample: MyTalksSample,
) {
    val loadStates = LoadStates(refresh = sample.refresh, prepend = LoadState.NotLoading(true), append = LoadState.NotLoading(true))
    ScreenPreviewWrapper {
        MyTalksContent(
            state = sample.state,
            items = flowOf(PagingData.from(sample.items, sourceLoadStates = loadStates)).collectAsLazyPagingItems(),
            onEvent = {},
            onBack = {},
        )
    }
}
