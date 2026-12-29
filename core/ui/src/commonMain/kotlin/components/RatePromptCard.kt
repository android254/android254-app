package ke.kotlinke.android254.core.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.Month
import org.jetbrains.compose.resources.stringResource

private const val SHORT_DAY_LETTERS = 3

@Composable
fun RatePromptCard(
    month: Month,
    closesOn: DayOfWeek,
    onRate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    PromoCard(
        overline = stringResource(Android254Strings.RatePromptOverline).uppercase(),
        title = stringResource(Android254Strings.RatePromptTitle, month.title()),
        body = stringResource(Android254Strings.RatePromptBody),
        actionLabel = stringResource(Android254Strings.RatePromptAction),
        onAction = onRate,
        modifier = modifier.fillMaxWidth(),
        icon = Android254Icons.StarFilled,
        badge = {
            StatusBadge(
                label = stringResource(Android254Strings.RatePromptUntil, closesOn.title().take(SHORT_DAY_LETTERS)),
                tone = StatusBadgeTone.Warning,
                showIcon = true,
            )
        },
    )
}

fun Month.title(): String = name.lowercase().replaceFirstChar { it.uppercase() }

fun DayOfWeek.title(): String = name.lowercase().replaceFirstChar { it.uppercase() }

@Android254ComponentPreviews
@Composable
private fun RatePromptCardPreview() {
    ComponentPreviewWrapper {
        RatePromptCard(month = Month.JANUARY, closesOn = DayOfWeek.FRIDAY, onRate = {})
    }
}
