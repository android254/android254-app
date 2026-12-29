package ke.kotlinke.android254.core.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RadialGradientShader
import androidx.compose.ui.graphics.Shader
import androidx.compose.ui.graphics.ShaderBrush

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
    val checkInCardContainer: Color,
    /** The plate behind a QR code: white in both themes, so door scanners read it (Figma: palette neutral-0). */
    val qrPlate: Color,
    /** The dark modules of a QR code: black in both themes, so scanners read it (Figma: palette neutral-0). */
    val qrModule: Color,
    /** The camera surface behind a scanner: black in both themes (Figma: palette neutral-0). */
    val cameraSurface: Color,
    /** Content on the camera surface: white in both themes (Figma: palette neutral-100). */
    val onCameraSurface: Color,
)

/** Brand accents. Use the gradient for accents only. */
@Immutable
data class BrandColors(
    val kotlinGradient: Brush,
    val kotlinMark: Brush,
    /** Content on `kotlinGradient` (Figma neutral-100). The same in both themes. */
    val onGradient: Color,
)

/**
 * Figma Icon/brand/kotlin glyph fill, official Kotlin radial gradient; for the K mark only, not for accents.
 * The radial gradient is centred on the top-right corner of the fill and runs out to the fill's width.
 */
internal class KotlinMarkBrush : ShaderBrush() {
    override fun createShader(size: Size): Shader =
        RadialGradientShader(
            center = kotlinMarkCenter(size),
            radius = kotlinMarkRadius(size),
            colors = listOf(Color(0xFFE44857), Color(0xFFC711E1), Color(0xFF7F52FF)),
            colorStops = listOf(0f, 0.504f, 1f),
        )
}

internal fun kotlinMarkCenter(size: Size): Offset = Offset(size.width, 0f)

internal fun kotlinMarkRadius(size: Size): Float = size.width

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
        checkInCardContainer = Color(0xFFE8DEFF),
        qrPlate = Color(0xFFFFFFFF),
        qrModule = Color(0xFF000000),
        cameraSurface = Color(0xFF000000),
        onCameraSurface = Color(0xFFFFFFFF),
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
        checkInCardContainer = Color(0xFF34343C),
        qrPlate = Color(0xFFFFFFFF),
        qrModule = Color(0xFF000000),
        cameraSurface = Color(0xFF000000),
        onCameraSurface = Color(0xFFFFFFFF),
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
        kotlinMark = KotlinMarkBrush(),
        onGradient = Color(0xFFFFFFFF),
    )

internal val LocalExtendedColors = staticCompositionLocalOf { LightExtendedColors }
internal val LocalBrandColors = staticCompositionLocalOf { BrandColorsDefault }
