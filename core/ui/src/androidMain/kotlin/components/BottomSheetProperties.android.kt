package ke.kotlinke.android254.core.ui.components

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheetDefaults
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

@OptIn(ExperimentalMaterial3Api::class)
internal actual fun bottomSheetProperties(
    lightStatusBarIcons: Boolean,
    sheetColor: Color,
): ModalBottomSheetProperties =
    if (lightStatusBarIcons) {
        ModalBottomSheetProperties(
            isAppearanceLightStatusBars = false,
            isAppearanceLightNavigationBars = sheetColor.luminance() > LIGHT_SURFACE_LUMINANCE,
        )
    } else {
        ModalBottomSheetDefaults.properties
    }

private const val LIGHT_SURFACE_LUMINANCE = 0.5f
