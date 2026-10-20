package ke.kotlinke.android254.core.ui.components

import ke.kotlinke.android254.core.ui.theme.LightColorScheme
import ke.kotlinke.android254.core.ui.theme.LightExtendedColors
import kotlin.test.Test
import kotlin.test.assertEquals

class InlineNoteTest {

    @Test
    fun `neutral uses surfaceContainer with primary icon and onSurface title and onSurfaceVariant body`() {
        assertEquals(
            InlineNoteColors(
                container = LightColorScheme.surfaceContainer,
                icon = LightColorScheme.primary,
                title = LightColorScheme.onSurface,
                body = LightColorScheme.onSurfaceVariant,
            ),
            InlineNoteTone.Neutral.colors(LightColorScheme, LightExtendedColors),
        )
    }

    @Test
    fun `info uses secondaryContainer with onSecondaryContainer`() {
        assertEquals(
            InlineNoteColors(
                container = LightColorScheme.secondaryContainer,
                icon = LightColorScheme.onSecondaryContainer,
                title = LightColorScheme.onSecondaryContainer,
                body = LightColorScheme.onSecondaryContainer,
            ),
            InlineNoteTone.Info.colors(LightColorScheme, LightExtendedColors),
        )
    }

    @Test
    fun `success uses the extended successContainer with onSuccessContainer`() {
        assertEquals(
            InlineNoteColors(
                container = LightExtendedColors.successContainer,
                icon = LightExtendedColors.onSuccessContainer,
                title = LightExtendedColors.onSuccessContainer,
                body = LightExtendedColors.onSuccessContainer,
            ),
            InlineNoteTone.Success.colors(LightColorScheme, LightExtendedColors),
        )
    }

    @Test
    fun `warning uses the extended warningContainer with onWarningContainer`() {
        assertEquals(
            InlineNoteColors(
                container = LightExtendedColors.warningContainer,
                icon = LightExtendedColors.onWarningContainer,
                title = LightExtendedColors.onWarningContainer,
                body = LightExtendedColors.onWarningContainer,
            ),
            InlineNoteTone.Warning.colors(LightColorScheme, LightExtendedColors),
        )
    }

    @Test
    fun `error uses errorContainer with onErrorContainer`() {
        assertEquals(
            InlineNoteColors(
                container = LightColorScheme.errorContainer,
                icon = LightColorScheme.onErrorContainer,
                title = LightColorScheme.onErrorContainer,
                body = LightColorScheme.onErrorContainer,
            ),
            InlineNoteTone.Error.colors(LightColorScheme, LightExtendedColors),
        )
    }
}
