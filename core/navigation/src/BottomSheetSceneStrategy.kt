package ke.kotlinke.android254.core.navigation

import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.scene.OverlayScene
import androidx.navigation3.scene.Scene
import androidx.navigation3.scene.SceneStrategy
import androidx.navigation3.scene.SceneStrategyScope

/**
 * Shows the top entry as a bottom sheet when it carries [SheetKey]'s metadata, over the scene beneath it. Dismissing the
 * sheet calls [onBack], which pops the entry.
 *
 * [container] draws the sheet. It gets the dismiss callback and the entry's content, so this class doesn't depend on
 * `core/ui`. Any other top entry falls through to the next strategy.
 */
class BottomSheetSceneStrategy<T : Any>(
    private val onBack: () -> Unit,
    private val container: @Composable (onDismissRequest: () -> Unit, content: @Composable () -> Unit) -> Unit,
) : SceneStrategy<T> {
    override fun SceneStrategyScope<T>.calculateScene(entries: List<NavEntry<T>>): Scene<T>? {
        val entry = entries.lastOrNull() ?: return null
        if (entry.metadata[SHEET_METADATA_KEY] != true) {
            return null
        }
        // An OverlayScene must have a non-empty overlaidEntries, so a sheet with nothing beneath it falls through.
        if (entries.size < 2) {
            return null
        }
        return BottomSheetScene(
            key = entry.contentKey,
            entry = entry,
            previousEntries = entries.dropLast(1),
            overlaidEntries = entries.dropLast(1),
            onBack = onBack,
            container = container,
        )
    }
}

private class BottomSheetScene<T : Any>(
    override val key: Any,
    private val entry: NavEntry<T>,
    override val previousEntries: List<NavEntry<T>>,
    override val overlaidEntries: List<NavEntry<T>>,
    private val onBack: () -> Unit,
    private val container: @Composable (onDismissRequest: () -> Unit, content: @Composable () -> Unit) -> Unit,
) : OverlayScene<T> {
    override val entries: List<NavEntry<T>> = listOf(entry)
    override val content: @Composable () -> Unit = {
        container(onBack) { entry.Content() }
    }

    // Equal when the same entry sits over the same entries, so NavDisplay keeps the sheet across recompositions.
    override fun equals(other: Any?): Boolean {
        if (this === other) {
            return true
        }
        if (other == null || this::class != other::class) {
            return false
        }
        other as BottomSheetScene<*>
        return key == other.key &&
            entry == other.entry &&
            previousEntries == other.previousEntries &&
            overlaidEntries == other.overlaidEntries
    }

    override fun hashCode(): Int {
        var result = key.hashCode()
        result = 31 * result + entry.hashCode()
        result = 31 * result + previousEntries.hashCode()
        result = 31 * result + overlaidEntries.hashCode()
        return result
    }
}
