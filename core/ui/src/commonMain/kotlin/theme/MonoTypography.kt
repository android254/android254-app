package ke.kotlinke.android254.core.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import ke.kotlinke.android254.core.ui.resources.Res
import ke.kotlinke.android254.core.ui.resources.jetbrains_mono

/** Monospace metadata styles from Figma (JetBrains Mono). Use for metadata only. */
@Immutable
data class MonoTypography(
    val meta: TextStyle,
    val overline: TextStyle,
    val code: TextStyle,
)

internal fun monoTypography(mono: FontFamily): MonoTypography =
    MonoTypography(
        meta = textStyle(mono, FontWeight.Bold, 12.sp, 16.sp, 0.sp),
        overline = textStyle(mono, FontWeight.Bold, 12.sp, 16.sp, 0.5.sp),
        code = textStyle(mono, FontWeight.Medium, 13.sp, 20.sp, 0.sp),
    )

@Composable
internal fun rememberMonoTypography(): MonoTypography = monoTypography(variableFontFamily(Res.font.jetbrains_mono, FontWeight.Medium, FontWeight.Bold))

internal val LocalMonoTypography = staticCompositionLocalOf { monoTypography(FontFamily.Default) }
