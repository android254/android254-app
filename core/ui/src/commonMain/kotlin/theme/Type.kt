package ke.kotlinke.android254.core.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import ke.kotlinke.android254.core.ui.resources.Res
import ke.kotlinke.android254.core.ui.resources.inter
import ke.kotlinke.android254.core.ui.resources.space_grotesk
import org.jetbrains.compose.resources.Font
import org.jetbrains.compose.resources.FontResource

/** Named arguments, so the positional first parameter of TextStyle (colour) is never misused. */
internal fun textStyle(
    family: FontFamily,
    weight: FontWeight,
    size: TextUnit,
    lineHeight: TextUnit,
    letterSpacing: TextUnit,
): TextStyle =
    TextStyle(
        fontFamily = family,
        fontWeight = weight,
        fontSize = size,
        lineHeight = lineHeight,
        letterSpacing = letterSpacing,
    )

/**
 * Material typography from Figma Foundations (node 56:263).
 * Display, Headline and Title L use [display]; everything else uses [text].
 */
internal fun android254Typography(
    display: FontFamily,
    text: FontFamily,
): Typography =
    Typography(
        displayLarge = textStyle(display, FontWeight.Bold, 48.sp, 56.sp, (-1).sp),
        displayMedium = textStyle(display, FontWeight.Bold, 40.sp, 48.sp, (-0.5).sp),
        displaySmall = textStyle(display, FontWeight.Bold, 32.sp, 40.sp, (-0.5).sp),
        headlineLarge = textStyle(display, FontWeight.Bold, 28.sp, 36.sp, (-0.5).sp),
        headlineMedium = textStyle(display, FontWeight.Bold, 26.sp, 34.sp, (-0.5).sp),
        headlineSmall = textStyle(display, FontWeight.Bold, 24.sp, 32.sp, (-0.5).sp),
        titleLarge = textStyle(display, FontWeight.Bold, 20.sp, 28.sp, (-0.3).sp),
        titleMedium = textStyle(text, FontWeight.SemiBold, 18.sp, 26.sp, 0.sp),
        titleSmall = textStyle(text, FontWeight.SemiBold, 16.sp, 24.sp, 0.sp),
        bodyLarge = textStyle(text, FontWeight.Normal, 16.sp, 24.sp, 0.sp),
        bodyMedium = textStyle(text, FontWeight.Normal, 14.sp, 22.sp, 0.sp),
        bodySmall = textStyle(text, FontWeight.Normal, 12.sp, 18.sp, 0.sp),
        labelLarge = textStyle(text, FontWeight.SemiBold, 14.sp, 20.sp, 0.sp),
        labelMedium = textStyle(text, FontWeight.SemiBold, 12.sp, 16.sp, 0.2.sp),
        labelSmall = textStyle(text, FontWeight.SemiBold, 12.sp, 16.sp, 0.3.sp),
    )

@Composable
internal fun rememberAndroid254Typography(): Typography {
    val display = variableFontFamily(Res.font.space_grotesk, FontWeight.Bold)
    val text = variableFontFamily(Res.font.inter, FontWeight.Normal, FontWeight.SemiBold)
    return android254Typography(display, text)
}

/**
 * Builds a family from one variable font file, one face per weight. The weight axis is
 * set explicitly so each face renders at the Figma weight.
 */
@Composable
internal fun variableFontFamily(
    resource: FontResource,
    vararg weights: FontWeight,
): FontFamily =
    FontFamily(
        weights.map { weight ->
            Font(
                resource = resource,
                weight = weight,
                variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)),
            )
        },
    )
