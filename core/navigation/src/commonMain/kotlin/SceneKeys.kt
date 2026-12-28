package ke.kotlinke.android254.core.navigation

import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.compose.material3.adaptive.navigation3.SupportingPaneSceneStrategy
import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.NavKey

/**
 * Marks a key as the list of a list-detail scene. The list sits beside a [DetailPaneKey] when the
 * window is wide enough, and fills the window otherwise.
 */
interface ListPaneKey : NavKey

/**
 * Marks a key as the detail of a list-detail scene. A tab keeps one open detail: pushing another
 * [DetailPaneKey] replaces it.
 */
interface DetailPaneKey : NavKey

/** Marks a key as the main content of a supporting-pane scene, beside a [SupportingPaneKey]. */
interface MainPaneKey : NavKey

/** Marks a key as the supporting pane of a supporting-pane scene, beside a [MainPaneKey]. */
interface SupportingPaneKey : NavKey

/** Marks a key as a bottom sheet shown over the scene beneath it. */
interface SheetKey : NavKey

/** The metadata key that tells [BottomSheetSceneStrategy] an entry is a sheet. */
internal const val SHEET_METADATA_KEY: String = "ke.kotlinke.android254.core.navigation.sheet"

/**
 * Metadata for each scene role, built once. The Material metadata classes don't implement
 * equality, so one shared instance per role keeps entries' metadata comparable.
 */
@OptIn(ExperimentalMaterial3AdaptiveApi::class)
internal object SceneMetadata {
    val listPane: Map<String, Any> = ListDetailSceneStrategy.listPane()
    val detailPane: Map<String, Any> = ListDetailSceneStrategy.detailPane()
    val mainPane: Map<String, Any> = SupportingPaneSceneStrategy.mainPane()
    val supportingPane: Map<String, Any> = SupportingPaneSceneStrategy.supportingPane()
    val sheet: Map<String, Any> = mapOf(SHEET_METADATA_KEY to true)
}

/** List-pane metadata whose empty detail pane shows [placeholder]. Built once per registration. */
@PublishedApi
@OptIn(ExperimentalMaterial3AdaptiveApi::class)
internal fun listPaneMetadataWith(placeholder: @Composable () -> Unit): Map<String, Any> = ListDetailSceneStrategy.listPane(detailPlaceholder = { placeholder() })

/**
 * The scene metadata for [key], taken from the first scene marker it implements. A key with no
 * marker gets empty metadata and the default single-pane scene.
 */
@PublishedApi
internal fun sceneMetadataOf(
    key: Any,
    listPaneMetadata: Map<String, Any>? = null,
): Map<String, Any> =
    when (key) {
        is ListPaneKey -> listPaneMetadata ?: SceneMetadata.listPane
        is DetailPaneKey -> SceneMetadata.detailPane
        is MainPaneKey -> SceneMetadata.mainPane
        is SupportingPaneKey -> SceneMetadata.supportingPane
        is SheetKey -> SceneMetadata.sheet
        else -> emptyMap()
    }
