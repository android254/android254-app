package ke.kotlinke.android254.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.core.ui.theme.focusRing
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** Whether the clear button shows. It shows whenever the query isn't empty. */
fun showClear(query: String): Boolean = query.isNotEmpty()

/**
 * The state description for the Filters button: [template] (the `search_filters_applied` string) with its count filled
 * in, such as "2 applied". Null when no filter is applied.
 */
fun filtersStateDescription(
    appliedFilters: Int,
    template: String,
): String? =
    if (appliedFilters > 0) {
        template.replace("%1\$d", appliedFilters.toString())
    } else {
        null
    }

/**
 * A single-line search field from Figma (Lists & inputs, node 123:662): a pill with a search icon, the placeholder,
 * a clear button while the query isn't empty, and an optional Filters button. The Filters button shows only when
 * [onFilters] is set. It's a toggle that is selected while [appliedFilters] is above zero, and its state reads
 * "N applied". [onSearch] runs when the keyboard's search action is pressed.
 */
@Composable
fun SearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    onSearch: () -> Unit = {},
    onFilters: (() -> Unit)? = null,
    appliedFilters: Int = 0,
) {
    var focused by remember { mutableStateOf(false) }
    SearchFieldContent(
        query = query,
        onQueryChange = onQueryChange,
        placeholder = placeholder,
        modifier = modifier,
        onSearch = onSearch,
        onFilters = onFilters,
        appliedFilters = appliedFilters,
        focused = focused,
        onFocusChange = { focused = it },
    )
}

/**
 * The stateless body of [SearchField]. [focused] and [onFocusChange] are passed in, so previews can show the
 * Focused state, which draws the shared focus ring.
 */
@Composable
internal fun SearchFieldContent(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier,
    onSearch: () -> Unit,
    onFilters: (() -> Unit)?,
    appliedFilters: Int,
    focused: Boolean,
    onFocusChange: (Boolean) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val sizes = Android254Theme.sizes
    val spacing = Android254Theme.spacing
    val shape = Android254Theme.shapes.pill
    val filtersTemplate = stringResource(Android254Strings.SearchFiltersApplied)

    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = sizes.fieldMinHeight)
            .background(scheme.surfaceContainerHigh, shape)
            .border(sizes.outlineBorder, scheme.outline, shape)
            .focusRing(focused, shape)
            .padding(start = spacing.space16, top = spacing.space4, end = spacing.space4, bottom = spacing.space4),
        horizontalArrangement = Arrangement.spacedBy(spacing.space12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // The search icon and the text field share one merged node, so TalkBack announces "Search, <query>"
        // (or "Search, <placeholder>" while empty) as one focus stop. The clear and Filters buttons stay separate.
        Row(
            Modifier
                .weight(1f)
                .semantics(mergeDescendants = true) {},
            horizontalArrangement = Arrangement.spacedBy(spacing.space12),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(Android254Icons.Search),
                contentDescription = stringResource(Android254Strings.Search),
                modifier = Modifier.size(sizes.iconLg),
                tint = scheme.onSurfaceVariant,
            )
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                modifier =
                    Modifier
                        .weight(1f)
                        .onFocusChanged { onFocusChange(it.isFocused) }
                        .semantics(mergeDescendants = true) {},
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = scheme.onSurface),
                cursorBrush = SolidColor(scheme.primary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onSearch() }),
                decorationBox = { inner ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (query.isEmpty()) {
                            Text(
                                placeholder,
                                style = MaterialTheme.typography.bodyLarge,
                                color = scheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        inner()
                    }
                },
            )
        }
        if (showClear(query)) {
            IconButton(
                icon = Android254Icons.Close,
                contentDescription = stringResource(Android254Strings.SearchClear),
                onClick = { onQueryChange("") },
                style = IconButtonStyle.Standard,
            )
        }
        if (onFilters != null) {
            IconButton(
                icon = Android254Icons.Tune,
                contentDescription = stringResource(Android254Strings.SearchFilters),
                onClick = onFilters,
                style = IconButtonStyle.Standard,
                selected = appliedFilters > 0,
                modifier =
                    Modifier.semantics {
                        filtersStateDescription(appliedFilters, filtersTemplate)?.let { stateDescription = it }
                    },
            )
        }
    }
}

/** One SearchField sample for previews. [filters] is null when the Filters button is hidden. */
internal data class SearchFieldSample(
    val query: String,
    val filters: Int?,
    val focused: Boolean,
)

internal class SearchFieldPreviewProvider : PreviewParameterProvider<SearchFieldSample> {
    override val values: Sequence<SearchFieldSample> =
        sequence {
            yield(SearchFieldSample(query = "", filters = null, focused = false))
            yield(SearchFieldSample(query = "Kotlin Multiplatform", filters = null, focused = false))
            yield(SearchFieldSample(query = "", filters = 0, focused = false))
            yield(SearchFieldSample(query = "Kotlin Multiplatform", filters = 1, focused = false))
            yield(SearchFieldSample(query = "", filters = 0, focused = true))
        }
}

@Android254ComponentPreviews
@Composable
private fun SearchFieldPreview(
    @PreviewParameter(SearchFieldPreviewProvider::class) sample: SearchFieldSample,
) {
    ComponentPreviewWrapper {
        SearchFieldContent(
            query = sample.query,
            onQueryChange = {},
            placeholder = "Search roles, companies, skills",
            modifier = Modifier.fillMaxWidth(),
            onSearch = {},
            onFilters =
                if (sample.filters != null) {
                    ({})
                } else {
                    null
                },
            appliedFilters = sample.filters ?: 0,
            focused = sample.focused,
            onFocusChange = {},
        )
    }
}
