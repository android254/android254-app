package ke.kotlinke.android254.feature.home.impl.home

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.offset
import ke.kotlinke.android254.core.ui.components.Android254BottomSheet
import ke.kotlinke.android254.core.ui.components.BottomSheetContent
import ke.kotlinke.android254.core.ui.components.Button
import ke.kotlinke.android254.core.ui.components.ButtonStyle
import ke.kotlinke.android254.core.ui.components.RadioListItem
import ke.kotlinke.android254.core.ui.components.SettingsRow
import ke.kotlinke.android254.core.ui.components.SettingsRowTrailing
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.feature.home.impl.home.viewmodel.HomeChapterOption
import ke.kotlinke.android254.feature.home.impl.home.viewmodel.HomeChapterSheet
import ke.kotlinke.android254.feature.home.impl.home.viewmodel.HomeFollowOption
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HomeChapterSheet(
    sheet: HomeChapterSheet,
    onDismissRequest: () -> Unit,
    onHomeChapterPick: (String) -> Unit,
    onFollowToggle: (String) -> Unit,
    onStartChapterClick: () -> Unit,
) {
    Android254BottomSheet(
        onDismissRequest = onDismissRequest,
        title = stringResource(Android254Strings.HomeChaptersTitle),
        closeContentDescription = stringResource(Android254Strings.TopBarClose),
    ) {
        HomeChapterSheetBody(
            sheet = sheet,
            onHomeChapterPick = onHomeChapterPick,
            onFollowToggle = onFollowToggle,
            onStartChapterClick = onStartChapterClick,
        )
    }
}

@Composable
internal fun HomeChapterSheetContent(
    sheet: HomeChapterSheet,
    onClose: () -> Unit,
    onHomeChapterPick: (String) -> Unit,
    onFollowToggle: (String) -> Unit,
    onStartChapterClick: () -> Unit,
) {
    BottomSheetContent(
        title = stringResource(Android254Strings.HomeChaptersTitle),
        onClose = onClose,
        closeContentDescription = stringResource(Android254Strings.TopBarClose),
    ) {
        HomeChapterSheetBody(
            sheet = sheet,
            onHomeChapterPick = onHomeChapterPick,
            onFollowToggle = onFollowToggle,
            onStartChapterClick = onStartChapterClick,
        )
    }
}

@Composable
private fun ColumnScope.HomeChapterSheetBody(
    sheet: HomeChapterSheet,
    onHomeChapterPick: (String) -> Unit,
    onFollowToggle: (String) -> Unit,
    onStartChapterClick: () -> Unit,
) {
    val spacing = Android254Theme.spacing
    Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
        SheetHeading(stringResource(Android254Strings.HomeChaptersHomeHeading))
        if (sheet.single) {
            sheet.homeChapters.firstOrNull()?.let { chapter ->
                SingleChapter(chapter = chapter, onStartChapterClick = onStartChapterClick)
            }
        } else {
            sheet.homeChapters.forEach { chapter ->
                RadioListItem(
                    headline = chapter.name,
                    supporting = chapterDetails(chapter),
                    selected = chapter.selected,
                    onClick = { onHomeChapterPick(chapter.id) },
                    modifier = Modifier.bleed(spacing.screenMargin),
                )
            }
            if (sheet.followChapters.isNotEmpty()) {
                SheetHeading(
                    text = stringResource(Android254Strings.HomeChaptersFollowHeading),
                    modifier = Modifier.padding(top = spacing.space16),
                )
                sheet.followChapters.forEach { chapter ->
                    FollowRow(chapter = chapter, onToggle = { onFollowToggle(chapter.id) })
                }
            }
            Text(
                text = stringResource(Android254Strings.HomeChaptersFooter),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = spacing.space16),
            )
        }
    }
}

@Composable
private fun SheetHeading(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text.uppercase(),
        style = Android254Theme.monoTypography.overline,
        color = MaterialTheme.colorScheme.primary,
        modifier =
            modifier
                .padding(vertical = Android254Theme.spacing.space8)
                .semantics { heading() },
    )
}

@Composable
private fun SingleChapter(
    chapter: HomeChapterOption,
    onStartChapterClick: () -> Unit,
) {
    val spacing = Android254Theme.spacing
    Text(
        text = chapter.name,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurface,
    )
    Text(
        text = chapterDetails(chapter),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(
        text = stringResource(Android254Strings.HomeChaptersSingleNote, chapter.name),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.padding(top = spacing.space16),
    )
    Button(
        text = stringResource(Android254Strings.HomeChaptersStart),
        onClick = onStartChapterClick,
        style = ButtonStyle.Text,
        trailingIcon = Android254Icons.OpenInNew,
        modifier = Modifier.padding(top = spacing.space8),
    )
}

@Composable
private fun FollowRow(
    chapter: HomeFollowOption,
    onToggle: () -> Unit,
) {
    val trailing =
        when {
            chapter.following -> {
                SettingsRowTrailing.Action(
                    label = stringResource(Android254Strings.HomeChaptersFollowing),
                    onClick = onToggle,
                    style = ButtonStyle.Tonal,
                    leadingIcon = Android254Icons.Check,
                )
            }

            else -> {
                SettingsRowTrailing.Action(
                    label = stringResource(Android254Strings.HomeChaptersFollow),
                    onClick = onToggle,
                    style = ButtonStyle.Outlined,
                )
            }
        }
    SettingsRow(
        title = chapter.name,
        subtitle = membersLabel(chapter.memberCount),
        trailing = trailing,
        modifier = Modifier.bleed(Android254Theme.spacing.screenMargin),
    )
}

@Composable
private fun chapterDetails(chapter: HomeChapterOption): String {
    val meetup =
        chapter.nextMeetupAt?.let { stringResource(Android254Strings.HomeChapterNextMeetup, weekdayDateLabel(it)) }
            ?: stringResource(Android254Strings.HomeChapterNextMeetupTbc)
    return stringResource(Android254Strings.HomeChapterDetails, membersLabel(chapter.memberCount), meetup)
}

@Composable
private fun membersLabel(count: Int): String = pluralStringResource(Android254Strings.HomeChapterMembers, count, memberCountLabel(count))

private fun Modifier.bleed(horizontal: Dp): Modifier =
    layout { measurable, constraints ->
        val extra = horizontal.roundToPx() * 2
        val placeable = measurable.measure(constraints.offset(horizontal = extra))
        layout(placeable.width - extra, placeable.height) {
            placeable.place(-extra / 2, 0)
        }
    }

private class HomeChapterSheetPreviewProvider : PreviewParameterProvider<HomeChapterSheet> {
    override val values: Sequence<HomeChapterSheet> =
        sequenceOf(HomePreviewData.chapterSheet, HomePreviewData.singleChapterSheet)
}

@Android254ComponentPreviews
@Composable
private fun HomeChapterSheetContentPreview(
    @PreviewParameter(HomeChapterSheetPreviewProvider::class) sheet: HomeChapterSheet,
) {
    ComponentPreviewWrapper {
        HomeChapterSheetContent(
            sheet = sheet,
            onClose = {},
            onHomeChapterPick = {},
            onFollowToggle = {},
            onStartChapterClick = {},
        )
    }
}
