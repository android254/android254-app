package ke.kotlinke.android254.core.ui.theme

import androidx.compose.runtime.Immutable

/**
 * Tokens for choosing the plate behind a sponsor's wide logo. Plain values, like the motion tokens, so pure helpers
 * can read them without a composition.
 */
@Immutable
object Android254LogoBackdropTokens {
    /** The least contrast ratio a logo needs against its plate before the backdrop changes (WCAG non-text contrast, 3:1). */
    const val MIN_CONTRAST_RATIO = 3f

    /** The square side, in pixels, that a wide logo is drawn into to measure its average luminance. */
    const val SAMPLE_SIZE = 32

    /** Pixels with an alpha below this (out of 255) are transparent and skipped when measuring. */
    const val ALPHA_THRESHOLD = 128
}
