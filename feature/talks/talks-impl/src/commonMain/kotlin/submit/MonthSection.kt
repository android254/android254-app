package ke.kotlinke.android254.feature.talks.impl.submit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import ke.kotlinke.android254.core.ui.components.Chip
import ke.kotlinke.android254.core.ui.components.ChipStyle
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.feature.talks.impl.monthLabel
import kotlinx.datetime.YearMonth
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MonthSection(
    openMonths: List<YearMonth>,
    selectedMonth: YearMonth?,
    monthError: Boolean,
    onMonthSelect: (YearMonth?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = Android254Theme.spacing
    val months = (openMonths + listOfNotNull(selectedMonth)).distinct().sorted()
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(spacing.stackGap)) {
        Text(
            text = stringResource(Android254Strings.TalksMonthHeading),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = stringResource(Android254Strings.TalksMonthHint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(spacing.inlineGap), verticalArrangement = Arrangement.spacedBy(spacing.inlineGap)) {
            Chip(
                label = stringResource(Android254Strings.TalksMonthAny),
                onClick = { onMonthSelect(null) },
                style = ChipStyle.Filter,
                selected = selectedMonth == null,
            )
            months.forEach { month ->
                Chip(
                    label = monthLabel(month),
                    onClick = { onMonthSelect(month) },
                    style = ChipStyle.Filter,
                    selected = month == selectedMonth,
                )
            }
        }
        if (monthError) {
            ErrorText(stringResource(Android254Strings.TalksMonthError))
        }
    }
}

private data class MonthSectionSample(
    val selectedMonth: YearMonth? = null,
    val monthError: Boolean = false,
)

private class MonthSectionPreviewProvider : PreviewParameterProvider<MonthSectionSample> {
    override val values: Sequence<MonthSectionSample> =
        sequenceOf(
            MonthSectionSample(),
            MonthSectionSample(selectedMonth = YearMonth(2027, 3)),
            MonthSectionSample(selectedMonth = YearMonth(2026, 12), monthError = true),
        )
}

@Android254ComponentPreviews
@Composable
private fun MonthSectionPreview(
    @PreviewParameter(MonthSectionPreviewProvider::class) sample: MonthSectionSample,
) {
    ComponentPreviewWrapper {
        MonthSection(
            openMonths = (1..10).map { month -> YearMonth(2027, month) },
            selectedMonth = sample.selectedMonth,
            monthError = sample.monthError,
            onMonthSelect = {},
        )
    }
}
