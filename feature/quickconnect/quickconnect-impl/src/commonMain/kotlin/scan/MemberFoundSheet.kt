package ke.kotlinke.android254.feature.quickconnect.impl.scan

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import ke.kotlinke.android254.core.domain.common.CappedList
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.ids.TagId
import ke.kotlinke.android254.core.domain.ids.TopicId
import ke.kotlinke.android254.core.domain.people.Member
import ke.kotlinke.android254.core.domain.people.MemberTag
import ke.kotlinke.android254.core.domain.people.Topic
import ke.kotlinke.android254.core.ui.components.ActionButtonRow
import ke.kotlinke.android254.core.ui.components.Android254BottomSheet
import ke.kotlinke.android254.core.ui.components.Avatar
import ke.kotlinke.android254.core.ui.components.AvatarSize
import ke.kotlinke.android254.core.ui.components.BottomSheetContent
import ke.kotlinke.android254.core.ui.components.Button
import ke.kotlinke.android254.core.ui.components.ButtonColorsSpec
import ke.kotlinke.android254.core.ui.components.ButtonStyle
import ke.kotlinke.android254.core.ui.components.Chip
import ke.kotlinke.android254.core.ui.components.ChipInsets
import ke.kotlinke.android254.core.ui.components.StatusBadge
import ke.kotlinke.android254.core.ui.components.StatusBadgeTone
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.feature.quickconnect.impl.scan.viewmodel.ScanSheet
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

private const val COUNT_TOKEN = "{count}"
private const val TAG_SEPARATOR = " · "
private const val TOPIC_PRESSED_ALPHA = 0.1f

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MemberFoundSheet(
    sheet: ScanSheet.MemberFound,
    onConnect: () -> Unit,
    onDismiss: () -> Unit,
    onViewProfile: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val connecting by rememberUpdatedState(sheet.connecting)
    Android254BottomSheet(
        onDismissRequest = onDismiss,
        title = stringResource(Android254Strings.QuickConnectFoundTitle),
        closeContentDescription = stringResource(Android254Strings.TopBarClose),
        modifier = modifier,
        sheetState =
            rememberBottomSheetState(
                initialValue = SheetValue.Hidden,
                enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
                confirmValueChange = { !connecting },
            ),
    ) {
        MemberFoundBody(sheet, onConnect, onDismiss, onViewProfile)
    }
}

@Composable
internal fun MemberFoundSheetContent(
    sheet: ScanSheet.MemberFound,
    onConnect: () -> Unit,
    onDismiss: () -> Unit,
    onViewProfile: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BottomSheetContent(
        title = stringResource(Android254Strings.QuickConnectFoundTitle),
        onClose = onDismiss,
        closeContentDescription = stringResource(Android254Strings.TopBarClose),
        modifier = modifier,
    ) {
        MemberFoundBody(sheet, onConnect, onDismiss, onViewProfile)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColumnScope.MemberFoundBody(
    sheet: ScanSheet.MemberFound,
    onConnect: () -> Unit,
    onDismiss: () -> Unit,
    onViewProfile: () -> Unit,
) {
    val spacing = Android254Theme.spacing
    val member = sheet.member
    val firstName = member.displayName.substringBefore(' ')
    Column(
        Modifier.weight(1f, fill = false).fillMaxWidth().verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(spacing.stackGap),
    ) {
        Avatar(name = member.displayName, size = AvatarSize.XL, model = member.avatarUrl)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(spacing.space8),
        ) {
            Text(
                text = member.displayName,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            member.headline?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
            if (member.tags.isNotEmpty()) {
                StatusBadge(
                    label = member.tags.joinToString(TAG_SEPARATOR) { it.label },
                    tone = StatusBadgeTone.Primary,
                    showIcon = true,
                )
            }
        }
        if (sheet.sharedTopics.isNotEmpty()) {
            Text(
                text =
                    if (sheet.sharedTopics.size == 1) {
                        stringResource(Android254Strings.PeopleTopicsInCommonOne)
                    } else {
                        stringResource(Android254Strings.PeopleTopicsInCommonMany)
                            .replace(COUNT_TOKEN, sheet.sharedTopics.size.toString())
                    },
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            val colorScheme = MaterialTheme.colorScheme
            val chipColors =
                ButtonColorsSpec(
                    container = colorScheme.surfaceContainerHighest,
                    content = colorScheme.onSurfaceVariant,
                    border = Color.Transparent,
                    pressedOverlay = colorScheme.onSurface.copy(alpha = TOPIC_PRESSED_ALPHA),
                    disabledContainer = colorScheme.surfaceContainerHighest,
                    disabledContent = colorScheme.onSurfaceVariant,
                    disabledBorder = Color.Transparent,
                )
            val chipInsets = ChipInsets(start = spacing.space12, end = spacing.space12)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(spacing.space8, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(spacing.space8),
            ) {
                sheet.sharedTopics.forEach {
                    Chip(
                        label = it.name,
                        onClick = {},
                        colors = chipColors,
                        labelStyle = MaterialTheme.typography.labelLarge,
                        insets = chipInsets,
                    )
                }
            }
        }
        if (!sheet.alreadyConnected) {
            Text(
                text = stringResource(Android254Strings.QuickConnectFoundNote),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
    if (sheet.alreadyConnected) {
        Text(
            text = stringResource(Android254Strings.QuickConnectAlreadyConnected),
            modifier = Modifier.padding(top = spacing.stackGap),
            style = MaterialTheme.typography.titleSmall,
        )
        Button(
            text = stringResource(Android254Strings.QuickConnectViewProfile, firstName),
            onClick = onViewProfile,
            modifier = Modifier.fillMaxWidth().padding(top = spacing.space8),
        )
    } else {
        ActionButtonRow(Modifier.fillMaxWidth().padding(top = spacing.stackGap)) {
            Button(
                text = stringResource(Android254Strings.QuickConnectNotNow),
                onClick = onDismiss,
                style = ButtonStyle.Outlined,
                enabled = !sheet.connecting,
            )
            Button(
                text =
                    if (sheet.connecting) {
                        stringResource(Android254Strings.QuickConnectConnecting)
                    } else {
                        stringResource(Android254Strings.QuickConnectConnectWith, firstName)
                    },
                onClick = onConnect,
                enabled = !sheet.connecting,
            )
        }
    }
}

internal fun previewMember(
    withTags: Boolean = true,
    avatarUrl: String? = null,
): Member =
    Member(
        id = MemberId("preview-member"),
        displayName = "Wanjiru Kamau",
        githubHandle = "wanjiru",
        avatarUrl = avatarUrl,
        headline = "Android engineer at Safaricom",
        bio = null,
        homeChapter = null,
        followedChapters = CappedList(emptyList(), 0),
        topics = CappedList(emptyList(), 0),
        links = emptyList(),
        tags =
            if (withTags) {
                listOf(MemberTag(TagId("gde"), "GDE"), MemberTag(TagId("mentor"), "Mentor"))
            } else {
                emptyList()
            },
        acceptsMentees = false,
        openToWork = false,
        joinedOn = LocalDate(2024, 1, 1),
        isOrganiser = false,
    )

private class MemberFoundPreviewProvider : PreviewParameterProvider<ScanSheet.MemberFound> {
    private val topics =
        listOf(
            Topic(TopicId("kotlin"), "Kotlin"),
            Topic(TopicId("compose"), "Compose"),
            Topic(TopicId("kmp"), "KMP"),
        )

    override val values: Sequence<ScanSheet.MemberFound> =
        sequenceOf(
            ScanSheet.MemberFound(previewMember(), topics, alreadyConnected = false),
            ScanSheet.MemberFound(previewMember(withTags = false), emptyList(), alreadyConnected = false),
            ScanSheet.MemberFound(previewMember(), topics, alreadyConnected = true),
            ScanSheet.MemberFound(previewMember(), topics, alreadyConnected = false, connecting = true),
        )
}

@Android254ComponentPreviews
@Composable
private fun MemberFoundSheetContentPreview(
    @PreviewParameter(MemberFoundPreviewProvider::class) sheet: ScanSheet.MemberFound,
) {
    ComponentPreviewWrapper {
        MemberFoundSheetContent(sheet = sheet, onConnect = {}, onDismiss = {}, onViewProfile = {})
    }
}
