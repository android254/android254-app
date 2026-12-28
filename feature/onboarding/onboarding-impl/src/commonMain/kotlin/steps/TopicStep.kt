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
import ke.kotlinke.android254.core.domain.ids.TopicId
import ke.kotlinke.android254.core.domain.people.Topic
import ke.kotlinke.android254.core.domain.people.TopicCategoryDomain
import ke.kotlinke.android254.core.ui.components.SelectableCard
import ke.kotlinke.android254.core.ui.components.SelectableCardControl
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun TopicStep(
    title: String,
    intro: String,
    topics: List<Topic>,
    selectedTopicIds: Set<TopicId>,
    onTopicToggle: (TopicId) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = Android254Theme.spacing
    val colors = MaterialTheme.colorScheme
    val selectedCount = topics.count { it.id in selectedTopicIds }
    Column(modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = colors.onSurface,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = intro,
            style = MaterialTheme.typography.bodyLarge,
            color = colors.onSurfaceVariant,
            modifier = Modifier.padding(top = spacing.inlineGap),
        )
        Text(
            text =
                when (selectedCount) {
                    0 -> stringResource(Android254Strings.OnboardingTopicsPickOne)
                    else -> stringResource(Android254Strings.OnboardingTopicsSelected, selectedCount)
                },
            style = MaterialTheme.typography.titleSmall,
            color = colors.onSurfaceVariant,
            modifier = Modifier.padding(top = spacing.space24),
        )
        Column(
            modifier = Modifier.padding(top = spacing.inlineGap),
            verticalArrangement = Arrangement.spacedBy(spacing.inlineGap),
        ) {
            topics.forEach { topic ->
                SelectableCard(
                    selected = topic.id in selectedTopicIds,
                    title = topic.name,
                    description = topic.description,
                    onClick = { onTopicToggle(topic.id) },
                    control = SelectableCardControl.Checkbox,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
internal fun StackStep(
    firstName: String?,
    topics: List<Topic>,
    selectedTopicIds: Set<TopicId>,
    onTopicToggle: (TopicId) -> Unit,
    modifier: Modifier = Modifier,
) {
    TopicStep(
        title =
            when (firstName) {
                null -> stringResource(Android254Strings.OnboardingStackTitle)
                else -> stringResource(Android254Strings.OnboardingStackTitleNamed, firstName)
            },
        intro = stringResource(Android254Strings.OnboardingStackIntro),
        topics = topics,
        selectedTopicIds = selectedTopicIds,
        onTopicToggle = onTopicToggle,
        modifier = modifier,
    )
}

@Composable
internal fun ArchitectureStep(
    topics: List<Topic>,
    selectedTopicIds: Set<TopicId>,
    onTopicToggle: (TopicId) -> Unit,
    modifier: Modifier = Modifier,
) {
    TopicStep(
        title = stringResource(Android254Strings.OnboardingArchitectureTitle),
        intro = stringResource(Android254Strings.OnboardingArchitectureIntro),
        topics = topics,
        selectedTopicIds = selectedTopicIds,
        onTopicToggle = onTopicToggle,
        modifier = modifier,
    )
}

@Composable
internal fun EmergingStep(
    firstName: String?,
    topics: List<Topic>,
    selectedTopicIds: Set<TopicId>,
    onTopicToggle: (TopicId) -> Unit,
    modifier: Modifier = Modifier,
) {
    TopicStep(
        title =
            when (firstName) {
                null -> stringResource(Android254Strings.OnboardingEmergingTitle)
                else -> stringResource(Android254Strings.OnboardingEmergingTitleNamed, firstName)
            },
        intro = stringResource(Android254Strings.OnboardingEmergingIntro),
        topics = topics,
        selectedTopicIds = selectedTopicIds,
        onTopicToggle = onTopicToggle,
        modifier = modifier,
    )
}

internal val previewArchitectureTopics =
    listOf(
        Topic(TopicId("topic-architecture"), "Modern architecture", TopicCategoryDomain.Architecture),
        Topic(TopicId("topic-testing"), "Testing & CI/CD", TopicCategoryDomain.Architecture),
        Topic(TopicId("topic-di"), "Dependency injection", TopicCategoryDomain.Architecture),
    )

internal val previewEmergingTopics =
    listOf(
        Topic(TopicId("topic-ai-on-device"), "AI & Gemini Nano", TopicCategoryDomain.Emerging),
        Topic(TopicId("topic-performance"), "Performance & benchmarks", TopicCategoryDomain.Emerging),
        Topic(TopicId("topic-wear-foldables"), "Wear OS & foldables", TopicCategoryDomain.Emerging),
    )

internal val previewStackTopics =
    listOf(
        Topic(TopicId("topic-compose"), "Jetpack Compose", TopicCategoryDomain.Stack, "Declarative UI for Android"),
        Topic(TopicId("topic-kotlin"), "Kotlin 2.0+", TopicCategoryDomain.Stack, "The K2 compiler and new language features"),
        Topic(TopicId("topic-coroutines"), "Coroutines & Flow", TopicCategoryDomain.Stack, "Async work and reactive streams"),
        Topic(TopicId("topic-kmp"), "Kotlin Multiplatform", TopicCategoryDomain.Stack, "Share code across Android, iOS and web"),
        Topic(TopicId("topic-cmp"), "Compose Multiplatform", TopicCategoryDomain.Stack, null),
    )

data class StackStepSample(
    val firstName: String?,
    val selectedTopicIds: Set<TopicId>,
)

private class StackStepPreviewProvider : PreviewParameterProvider<StackStepSample> {
    override val values: Sequence<StackStepSample> =
        sequenceOf(
            StackStepSample(firstName = "Zawadi", selectedTopicIds = previewStackTopics.take(3).map { it.id }.toSet()),
            StackStepSample(firstName = null, selectedTopicIds = emptySet()),
        )
}

@Android254ComponentPreviews
@Composable
private fun StackStepPreview(
    @PreviewParameter(StackStepPreviewProvider::class) sample: StackStepSample,
) {
    ComponentPreviewWrapper {
        StackStep(
            firstName = sample.firstName,
            topics = previewStackTopics,
            selectedTopicIds = sample.selectedTopicIds,
            onTopicToggle = {},
        )
    }
}

@Android254ComponentPreviews
@Composable
private fun ArchitectureStepPreview() {
    ComponentPreviewWrapper {
        ArchitectureStep(
            topics = previewArchitectureTopics,
            selectedTopicIds = setOf(previewArchitectureTopics.first().id),
            onTopicToggle = {},
        )
    }
}

@Android254ComponentPreviews
@Composable
private fun EmergingStepPreview() {
    ComponentPreviewWrapper {
        EmergingStep(
            firstName = "Zawadi",
            topics = previewEmergingTopics,
            selectedTopicIds = emptySet(),
            onTopicToggle = {},
        )
    }
}
