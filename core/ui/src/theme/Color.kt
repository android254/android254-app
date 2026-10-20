package ke.kotlinke.android254.core.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// Values come from the Figma Foundations page (Color collection, Theme / Light and Theme / Dark).
// See design.md → Figma is the token source. Roles Figma doesn't define are derived and commented.

internal val LightColorScheme: ColorScheme =
    lightColorScheme(
        primary = Color(0xFF6633E5),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFE8DEFF),
        onPrimaryContainer = Color(0xFF20005F),
        inversePrimary = Color(0xFFCDBDFF), // Figma Primary/inversePrimary
        secondary = Color(0xFF615B71),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFE7DEF8),
        onSecondaryContainer = Color(0xFF1D192B),
        tertiary = Color(0xFF006C47),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFF8EF7C1),
        onTertiaryContainer = Color(0xFF002113),
        error = Color(0xFFBA1B1A),
        onError = Color(0xFFFFFFFF),
        errorContainer = Color(0xFFFFDAD5),
        onErrorContainer = Color(0xFF410002),
        background = Color(0xFFFBF8FF),
        onBackground = Color(0xFF1A1B22), // Derived: equals onSurface
        surface = Color(0xFFFBF8FF),
        onSurface = Color(0xFF1A1B22),
        surfaceVariant = Color(0xFFE3E1EB), // Derived: equals surfaceContainerHighest
        onSurfaceVariant = Color(0xFF494455),
        surfaceTint = Color(0xFF6633E5), // Derived: equals primary
        inverseSurface = Color(0xFF2F3037),
        inverseOnSurface = Color(0xFFF1EFFA),
        outline = Color(0xFF7A7487),
        outlineVariant = Color(0xFFCBC3D8),
        scrim = Color(0xFF000000), // Derived: black
        surfaceBright = Color(0xFFFBF8FF),
        surfaceDim = Color(0xFFDAD9E3),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFF4F2FD),
        surfaceContainer = Color(0xFFEEEDF7),
        surfaceContainerHigh = Color(0xFFE9E7F1),
        surfaceContainerHighest = Color(0xFFE3E1EB),
    )

internal val DarkColorScheme: ColorScheme =
    darkColorScheme(
        primary = Color(0xFFCDBDFF),
        onPrimary = Color(0xFF370095),
        primaryContainer = Color(0xFF54348A),
        onPrimaryContainer = Color(0xFFE8DEFF),
        inversePrimary = Color(0xFF6633E5), // Derived: the light primary, the inverse of this scheme's primary
        secondary = Color(0xFFCBC3DC),
        onSecondary = Color(0xFF322E41),
        secondaryContainer = Color(0xFF494458),
        onSecondaryContainer = Color(0xFFE7DEF8),
        tertiary = Color(0xFF71DAA6),
        onTertiary = Color(0xFF003823),
        tertiaryContainer = Color(0xFF224F3F),
        onTertiaryContainer = Color(0xFF8EF7C1),
        error = Color(0xFFFFB4AB),
        onError = Color(0xFF690004),
        errorContainer = Color(0xFF782E33),
        onErrorContainer = Color(0xFFFFDAD5),
        background = Color(0xFF12131A),
        onBackground = Color(0xFFE3E1EB), // Derived: equals onSurface
        surface = Color(0xFF12131A),
        onSurface = Color(0xFFE3E1EB),
        surfaceVariant = Color(0xFF34343C), // Derived: equals surfaceContainerHighest
        onSurfaceVariant = Color(0xFFCBC3D8),
        surfaceTint = Color(0xFFCDBDFF), // Derived: equals primary
        inverseSurface = Color(0xFFE3E1EB),
        inverseOnSurface = Color(0xFF2F3037),
        outline = Color(0xFF948EA1),
        outlineVariant = Color(0xFF494455),
        scrim = Color(0xFF000000), // Derived: black
        surfaceBright = Color(0xFF383940),
        surfaceDim = Color(0xFF12131A),
        surfaceContainerLowest = Color(0xFF0D0E14),
        surfaceContainerLow = Color(0xFF1A1B22),
        surfaceContainer = Color(0xFF1E1F26),
        surfaceContainerHigh = Color(0xFF292931),
        surfaceContainerHighest = Color(0xFF34343C),
    )
