package ke.kotlinke.android254.core.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable

// Shapes still come from Material defaults until task 5 replaces them.
@Composable
fun Android254Theme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val typography = rememberAndroid254Typography()
    val monoTypography = rememberMonoTypography()
    CompositionLocalProvider(
        LocalExtendedColors provides if (darkTheme) DarkExtendedColors else LightExtendedColors,
        LocalBrandColors provides BrandColorsDefault,
        LocalMonoTypography provides monoTypography,
    ) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
            typography = typography,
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
}
