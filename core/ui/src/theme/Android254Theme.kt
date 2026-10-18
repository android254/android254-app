package ke.kotlinke.android254.core.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable

// Placeholder typography and shape still come from Material defaults until tasks 4-5 replace them.
@Composable
fun Android254Theme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        LocalExtendedColors provides if (darkTheme) DarkExtendedColors else LightExtendedColors,
        LocalBrandColors provides BrandColorsDefault,
    ) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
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
}
