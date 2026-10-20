package ke.kotlinke.android254.core.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/** Status and card colours that Material's ColorScheme doesn't cover. */
@Immutable
data class ExtendedColors(
    val success: Color,
    val onSuccess: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val warning: Color,
    val onWarning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
    /** Card background: surfaceContainerLowest in light, surfaceContainerLow in dark. */
    val surfaceCard: Color,
    /** The plate behind a QR code: white in both themes, so door scanners read it (Figma: palette neutral-0). */
    val qrPlate: Color,
)

/** Brand accents. Use the gradient for accents only. */
@Immutable
data class BrandColors(
    val kotlinGradient: Brush,
)

internal val LightExtendedColors =
    ExtendedColors(
        success = Color(0xFF006C47),
        onSuccess = Color(0xFFFFFFFF),
        successContainer = Color(0xFF8EF7C1),
        onSuccessContainer = Color(0xFF002113),
        warning = Color(0xFF904D03),
        onWarning = Color(0xFFFFFFFF),
        warningContainer = Color(0xFFFFDCC3),
        onWarningContainer = Color(0xFF2F1500),
        surfaceCard = Color(0xFFFFFFFF),
        qrPlate = Color(0xFFFFFFFF),
    )

internal val DarkExtendedColors =
    ExtendedColors(
        success = Color(0xFF71DAA6),
        onSuccess = Color(0xFF003823),
        successContainer = Color(0xFF224F3F),
        onSuccessContainer = Color(0xFF8EF7C1),
        warning = Color(0xFFFFB77D),
        onWarning = Color(0xFF4D2600),
        warningContainer = Color(0xFF5E4121),
        onWarningContainer = Color(0xFFFFDCC3),
        surfaceCard = Color(0xFF1A1B22),
        qrPlate = Color(0xFFFFFFFF),
    )

// Figma Brand/Kotlin Gradient: #7F52FF → #C757BC (50%) → #FF7597, left to right. Same in both modes.
internal val BrandColorsDefault =
    BrandColors(
        kotlinGradient =
            Brush.horizontalGradient(
                colorStops =
                    arrayOf(
                        0f to Color(0xFF7F52FF),
                        0.5f to Color(0xFFC757BC),
                        1f to Color(0xFFFF7597),
                    ),
            ),
    )

internal val LocalExtendedColors = staticCompositionLocalOf { LightExtendedColors }
internal val LocalBrandColors = staticCompositionLocalOf { BrandColorsDefault }
