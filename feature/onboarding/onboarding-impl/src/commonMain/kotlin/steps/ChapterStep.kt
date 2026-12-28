package ke.kotlinke.android254.feature.onboarding.impl.steps

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import ke.kotlinke.android254.core.domain.ids.ChapterId
import ke.kotlinke.android254.core.domain.people.Chapter
import ke.kotlinke.android254.core.domain.people.ChapterKind
import ke.kotlinke.android254.core.ui.components.SelectableCard
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun ChapterStep(
    firstName: String?,
    chapters: List<Chapter>,
    selectedChapterId: ChapterId?,
    onChapterSelect: (ChapterId) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = Android254Theme.spacing
    val colors = MaterialTheme.colorScheme
    Column(modifier.fillMaxWidth()) {
        Text(
            text =
                when (firstName) {
                    null -> stringResource(Android254Strings.OnboardingChapterTitle)
                    else -> stringResource(Android254Strings.OnboardingChapterTitleNamed, firstName)
                },
            style = MaterialTheme.typography.headlineSmall,
            color = colors.onSurface,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = stringResource(Android254Strings.OnboardingChapterIntro),
            style = MaterialTheme.typography.bodyLarge,
            color = colors.onSurfaceVariant,
            modifier = Modifier.padding(top = spacing.inlineGap),
        )
        Text(
            text = stringResource(Android254Strings.OnboardingChapterHeading),
            style = MaterialTheme.typography.titleSmall,
            color = colors.onSurfaceVariant,
            modifier = Modifier.padding(top = spacing.space24),
        )
        Column(
            modifier = Modifier.padding(top = spacing.inlineGap),
            verticalArrangement = Arrangement.spacedBy(spacing.inlineGap),
        ) {
            chapters.forEach { chapter ->
                SelectableCard(
                    selected = chapter.id == selectedChapterId,
                    title = chapter.name,
                    description = pluralStringResource(Android254Strings.OnboardingChapterMembers, chapter.memberCount, chapter.memberCount.grouped()),
                    onClick = { onChapterSelect(chapter.id) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

internal fun Int.grouped(): String =
    toString()
        .reversed()
        .chunked(3)
        .joinToString(",")
        .reversed()

internal val previewChapters =
    listOf(
        Chapter(ChapterId("chapter-nairobi"), "Nairobi", "Nairobi", ChapterKind.City, 1240),
        Chapter(ChapterId("chapter-kampala"), "Kampala", "Kampala", ChapterKind.City, 520),
        Chapter(ChapterId("chapter-mombasa"), "Mombasa", "Mombasa", ChapterKind.City, 310),
        Chapter(ChapterId("chapter-kisumu"), "Kisumu", "Kisumu", ChapterKind.City, 140),
        Chapter(ChapterId("chapter-online"), "Online", null, ChapterKind.Online, 230),
    )

data class ChapterStepSample(
    val firstName: String?,
    val selectedChapterId: ChapterId?,
)

private class ChapterStepPreviewProvider : PreviewParameterProvider<ChapterStepSample> {
    override val values: Sequence<ChapterStepSample> =
        sequenceOf(
            ChapterStepSample(firstName = "Zawadi", selectedChapterId = ChapterId("chapter-nairobi")),
            ChapterStepSample(firstName = null, selectedChapterId = null),
        )
}

@Android254ComponentPreviews
@Composable
private fun ChapterStepPreview(
    @PreviewParameter(ChapterStepPreviewProvider::class) sample: ChapterStepSample,
) {
    ComponentPreviewWrapper {
        ChapterStep(
            firstName = sample.firstName,
            chapters = previewChapters,
            selectedChapterId = sample.selectedChapterId,
            onChapterSelect = {},
        )
    }
}
