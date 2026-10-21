package ke.kotlinke.android254.core.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

/**
 * Layout values for `components/BottomSheet.kt` (Figma BottomSheet, node `70:279`). The padding around them uses
 * [Android254Spacing], so only the values Figma gives for the sheet itself live here.
 */
@Immutable
internal object Android254BottomSheetTokens {
    /** Only the top corners are rounded, because the sheet sits on the bottom edge (Figma: rounded-tl/tr, 24dp). */
    val sheetShape: Shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)

    /** Drag handle width (Figma: BottomSheet / Drag handle, 32dp). */
    val dragHandleWidth = 32.dp

    /** Drag handle height (Figma: BottomSheet / Drag handle, 4dp). */
    val dragHandleHeight = 4.dp

    /** Drag handle opacity over onSurfaceVariant (Figma: opacity 40%). */
    const val DRAG_HANDLE_ALPHA = 0.4f
}
