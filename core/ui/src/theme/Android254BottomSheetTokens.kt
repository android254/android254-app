package ke.kotlinke.android254.core.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.dp

/**
 * Layout values for `components/BottomSheet.kt` (Figma BottomSheet, node `70:279`). The padding around them uses
 * [Android254Spacing], and the sheet's corners come from `Android254Theme.shapes.sheet`, so only the values Figma gives
 * for the sheet itself live here.
 */
@Immutable
internal object Android254BottomSheetTokens {
    /** Drag handle width (Figma: BottomSheet / Drag handle, 32dp). */
    val dragHandleWidth = 32.dp

    /** Drag handle height (Figma: BottomSheet / Drag handle, 4dp). */
    val dragHandleHeight = 4.dp

    /** Drag handle opacity over onSurfaceVariant (Figma: opacity 40%). */
    const val DRAG_HANDLE_ALPHA = 0.4f

    /** Scrim opacity over `colorScheme.scrim` behind a modal sheet (Figma: 32%). */
    const val SCRIM_ALPHA = 0.32f
}
