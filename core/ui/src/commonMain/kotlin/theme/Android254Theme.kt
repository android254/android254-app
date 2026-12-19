package ke.kotlinke.android254.core.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import ke.kotlinke.android254.core.ui.motion.LocalReduceMotion
import ke.kotlinke.android254.core.ui.motion.rememberReduceMotion

@Composable
fun Android254Theme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val typography = rememberAndroid254Typography()
    val monoTypography = rememberMonoTypography()
    CompositionLocalProvider(
        LocalExtendedColors provides
            if (darkTheme) {
                DarkExtendedColors
            } else {
                LightExtendedColors
            },
        LocalBrandColors provides BrandColorsDefault,
        LocalMonoTypography provides monoTypography,
        LocalShapeTokens provides Android254ShapeTokens,
        LocalSpacing provides Android254Spacing,
        LocalSizes provides Android254Sizes,
        LocalElevation provides elevationFor(darkTheme),
        LocalReduceMotion provides rememberReduceMotion(),
    ) {
        MaterialTheme(
            colorScheme =
                if (darkTheme) {
                    DarkColorScheme
                } else {
                    LightColorScheme
                },
            typography = typography,
            shapes = Android254Shapes,
            content = content,
        )
    }
}

/** Entry point for Android254 tokens that Material's MaterialTheme doesn't cover. */
object Android254Theme {
    val extendedColors: ExtendedColors
        @Composable
        @ReadOnlyComposable
        get() = LocalExtendedColors.current

    val brand: BrandColors
        @Composable
        @ReadOnlyComposable
        get() = LocalBrandColors.current

    val monoTypography: MonoTypography
        @Composable
        @ReadOnlyComposable
        get() = LocalMonoTypography.current

    val shapes: Android254ShapeTokens
        @Composable
        @ReadOnlyComposable
        get() = LocalShapeTokens.current

    val spacing: Android254Spacing
        @Composable
        @ReadOnlyComposable
        get() = LocalSpacing.current

    val sizes: Android254Sizes
        @Composable
        @ReadOnlyComposable
        get() = LocalSizes.current

    val elevation: Android254Elevation
        @Composable
        @ReadOnlyComposable
        get() = LocalElevation.current

    /** Motion tokens from Figma's Motion collection. Plain values, so they don't depend on the theme. */
    val motion: Android254MotionTokens
        get() = Android254MotionTokens

    /** Backdrop tokens for a sponsor's wide logo: the contrast threshold and the measuring sample. Plain values. */
    val logoBackdrop: Android254LogoBackdropTokens
        get() = Android254LogoBackdropTokens

    /** True when the platform asks for reduced motion. Static or instant alternatives replace animation. */
    val reduceMotion: Boolean
        @Composable
        @ReadOnlyComposable
        get() = LocalReduceMotion.current
}
