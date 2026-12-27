package ke.kotlinke.android254.core.ui.components

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheetDefaults
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.ui.graphics.Color

@OptIn(ExperimentalMaterial3Api::class)
internal actual fun bottomSheetProperties(
    lightStatusBarIcons: Boolean,
    sheetColor: Color,
): ModalBottomSheetProperties = ModalBottomSheetDefaults.properties
