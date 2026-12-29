package ke.kotlinke.android254.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

@Composable
fun PickerField(
    value: String,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: DrawableResource = Android254Icons.ExpandMore,
    placeholder: String? = null,
    supportingText: String? = null,
    errorText: String? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val sizes = Android254Theme.sizes
    val spacing = Android254Theme.spacing
    val isError = errorText != null
    val borderColor = scheme.outline.orError(isError)
    val quietColor = scheme.onSurfaceVariant.orError(isError)
    val borderWidth =
        when (isError) {
            true -> sizes.fieldFocusBorder
            false -> sizes.outlineBorder
        }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(spacing.space8)) {
        Column(
            Modifier
                .clip(MaterialTheme.shapes.medium)
                .clickable(role = Role.Button, onClick = onClick)
                .semantics(mergeDescendants = true) { errorText?.let { error(it) } },
            verticalArrangement = Arrangement.spacedBy(spacing.space8),
        ) {
            Text(
                text = label,
                style = typography.labelLarge,
                color = scheme.onSurface.orError(isError),
            )
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = sizes.fieldMinHeight)
                    .background(scheme.surfaceContainerLowest, MaterialTheme.shapes.medium)
                    .border(borderWidth, borderColor, MaterialTheme.shapes.medium)
                    .padding(spacing.space16),
                horizontalArrangement = Arrangement.spacedBy(spacing.space12),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = value.ifEmpty { placeholder.orEmpty() },
                    modifier = Modifier.weight(1f),
                    style = typography.bodyLarge,
                    color =
                        when {
                            value.isEmpty() -> scheme.onSurfaceVariant
                            else -> scheme.onSurface
                        },
                )
                Icon(
                    painter = painterResource(icon),
                    contentDescription = null,
                    modifier = Modifier.size(sizes.iconLg),
                    tint = quietColor,
                )
            }
        }
        textFieldMessage(supportingText, errorText)?.let { message ->
            Text(
                text = message,
                style = typography.bodySmall,
                color = quietColor,
            )
        }
    }
}

@Composable
private fun Color.orError(isError: Boolean): Color =
    when (isError) {
        true -> MaterialTheme.colorScheme.error
        false -> this
    }

private data class PickerFieldSample(
    val value: String,
    val errorText: String? = null,
)

private class PickerFieldPreviewProvider : PreviewParameterProvider<PickerFieldSample> {
    override val values =
        sequenceOf(
            PickerFieldSample("Sat 20 Mar 2027"),
            PickerFieldSample(""),
            PickerFieldSample("", errorText = "Choose a date"),
        )
}

@Android254ComponentPreviews
@Composable
private fun PickerFieldPreview(
    @PreviewParameter(PickerFieldPreviewProvider::class) sample: PickerFieldSample,
) {
    ComponentPreviewWrapper {
        PickerField(
            value = sample.value,
            label = "Date",
            onClick = {},
            modifier = Modifier.fillMaxWidth(),
            icon = Android254Icons.CalendarMonth,
            placeholder = "Choose a date",
            errorText = sample.errorText,
        )
    }
}
