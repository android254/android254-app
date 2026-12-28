package ke.kotlinke.android254.feature.profile.impl.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import ke.kotlinke.android254.core.domain.ids.ChapterId
import ke.kotlinke.android254.core.domain.theme.models.ThemeDomain
import ke.kotlinke.android254.core.ui.components.Android254BottomSheet
import ke.kotlinke.android254.core.ui.components.BottomSheetContent
import ke.kotlinke.android254.core.ui.components.InlineNote
import ke.kotlinke.android254.core.ui.components.RadioListItem
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.feature.profile.impl.profile.bleed
import ke.kotlinke.android254.feature.profile.impl.settings.viewmodel.SettingsChapter
import ke.kotlinke.android254.feature.profile.impl.settings.viewmodel.SettingsEvent
import ke.kotlinke.android254.feature.profile.impl.settings.viewmodel.SettingsSheet
import ke.kotlinke.android254.feature.profile.impl.settings.viewmodel.SettingsUiState
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

internal fun ThemeDomain.label(): StringResource =
    when (this) {
        ThemeDomain.System -> Android254Strings.SettingsThemeSystem
        ThemeDomain.Light -> Android254Strings.SettingsThemeLight
        ThemeDomain.Dark -> Android254Strings.SettingsThemeDark
    }

private fun ThemeDomain.optionLabel(): StringResource =
    when (this) {
        ThemeDomain.System -> Android254Strings.SettingsThemeSystemOption
        ThemeDomain.Light, ThemeDomain.Dark -> label()
    }

internal fun networkLabel(showInNetwork: Boolean): StringResource =
    when {
        showInNetwork -> Android254Strings.SettingsNetworkEveryone
        else -> Android254Strings.SettingsNetworkNoOne
    }

private fun SettingsSheet.title(): StringResource =
    when (this) {
        SettingsSheet.Network -> Android254Strings.SettingsNetwork
        SettingsSheet.Theme -> Android254Strings.SettingsTheme
        SettingsSheet.Chapter -> Android254Strings.SettingsChapter
    }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SettingsSheets(
    state: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
) {
    val sheet = state.sheet ?: return
    Android254BottomSheet(
        onDismissRequest = { onEvent(SettingsEvent.SheetClosed) },
        title = stringResource(sheet.title()),
        closeContentDescription = stringResource(Android254Strings.TopBarClose),
    ) {
        when (sheet) {
            SettingsSheet.Network -> {
                NetworkSheetBody(
                    showInNetwork = state.profile?.showInNetwork,
                    onPick = { onEvent(SettingsEvent.NetworkPicked(it)) },
                )
            }

            SettingsSheet.Theme -> {
                ThemeSheetBody(theme = state.theme, onPick = { onEvent(SettingsEvent.ThemePicked(it)) })
            }

            SettingsSheet.Chapter -> {
                ChapterSheetBody(
                    chapters = state.chapters,
                    homeChapterId = state.homeChapter?.id,
                    onPick = { onEvent(SettingsEvent.ChapterPicked(it)) },
                    onRetry = { onEvent(SettingsEvent.RetryClicked) },
                )
            }
        }
    }
}

@Composable
private fun ColumnScope.SheetOptions(content: @Composable () -> Unit) {
    Column(
        Modifier
            .weight(1f, fill = false)
            .verticalScroll(rememberScrollState())
            .selectableGroup(),
    ) { content() }
}

@Composable
private fun ColumnScope.NetworkSheetBody(
    showInNetwork: Boolean?,
    onPick: (Boolean) -> Unit,
) {
    val rowModifier = Modifier.bleed(Android254Theme.spacing.screenMargin)
    SheetOptions {
        RadioListItem(
            headline = stringResource(networkLabel(true)),
            supporting = stringResource(Android254Strings.SettingsNetworkEveryoneBody),
            selected = showInNetwork == true,
            onClick = { onPick(true) },
            modifier = rowModifier,
        )
        RadioListItem(
            headline = stringResource(networkLabel(false)),
            supporting = stringResource(Android254Strings.SettingsNetworkNoOneBody),
            selected = showInNetwork == false,
            onClick = { onPick(false) },
            modifier = rowModifier,
        )
    }
}

@Composable
private fun ColumnScope.ThemeSheetBody(
    theme: ThemeDomain?,
    onPick: (ThemeDomain) -> Unit,
) {
    SheetOptions {
        ThemeDomain.entries.forEach { option ->
            RadioListItem(
                headline = stringResource(option.optionLabel()),
                supporting =
                    stringResource(Android254Strings.SettingsThemeSystemBody).takeIf { option == ThemeDomain.System },
                selected = option == theme,
                onClick = { onPick(option) },
                modifier = Modifier.bleed(Android254Theme.spacing.screenMargin),
            )
        }
    }
}

@Composable
private fun ColumnScope.ChapterSheetBody(
    chapters: List<SettingsChapter>,
    homeChapterId: ChapterId?,
    onPick: (SettingsChapter) -> Unit,
    onRetry: () -> Unit,
) {
    if (chapters.isEmpty()) {
        InlineNote(
            text = stringResource(Android254Strings.SettingsChaptersMissing),
            actionLabel = stringResource(Android254Strings.ProfileTryAgain),
            onAction = onRetry,
        )
    } else {
        SheetOptions {
            chapters.forEach { chapter ->
                RadioListItem(
                    headline = chapter.name,
                    selected = chapter.id == homeChapterId,
                    onClick = { onPick(chapter) },
                    modifier = Modifier.bleed(Android254Theme.spacing.screenMargin),
                )
            }
        }
    }
}

@Composable
private fun SheetPreview(
    title: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    ComponentPreviewWrapper {
        BottomSheetContent(title = title, onClose = {}, closeContentDescription = "Close", content = content)
    }
}

@Android254ComponentPreviews
@Composable
private fun NetworkSheetPreview() {
    SheetPreview("Developer network") { NetworkSheetBody(showInNetwork = true, onPick = {}) }
}

@Android254ComponentPreviews
@Composable
private fun ThemeSheetPreview() {
    SheetPreview("Theme") { ThemeSheetBody(theme = ThemeDomain.System, onPick = {}) }
}

@Android254ComponentPreviews
@Composable
private fun ChapterSheetPreview() {
    val chapters = listOf("Mombasa", "Nairobi").map { SettingsChapter(ChapterId(it), it) }
    SheetPreview("Chapter") {
        ChapterSheetBody(chapters = chapters, homeChapterId = chapters.last().id, onPick = {}, onRetry = {})
    }
}

@Android254ComponentPreviews
@Composable
private fun ChapterSheetMissingPreview() {
    SheetPreview("Chapter") {
        ChapterSheetBody(chapters = emptyList(), homeChapterId = null, onPick = {}, onRetry = {})
    }
}
