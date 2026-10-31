package ke.kotlinke.android254.core.ui.components

import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.theme.LightColorScheme
import ke.kotlinke.android254.core.ui.theme.LightExtendedColors
import kotlin.test.Test
import kotlin.test.assertEquals

class StatusBadgeTest {
    private val scheme = LightColorScheme
    private val extended = LightExtendedColors

    @Test
    fun `primary uses the primaryContainer pill with onPrimaryContainer text`() {
        assertEquals(
            StatusBadgeColors(scheme.primaryContainer, scheme.onPrimaryContainer),
            StatusBadgeTone.Primary.colors(scheme, extended),
        )
    }

    @Test
    fun `success uses the successContainer pill with onSuccessContainer text`() {
        assertEquals(
            StatusBadgeColors(extended.successContainer, extended.onSuccessContainer),
            StatusBadgeTone.Success.colors(scheme, extended),
        )
    }

    @Test
    fun `warning uses the warningContainer pill with onWarningContainer text`() {
        assertEquals(
            StatusBadgeColors(extended.warningContainer, extended.onWarningContainer),
            StatusBadgeTone.Warning.colors(scheme, extended),
        )
    }

    @Test
    fun `error uses the errorContainer pill with onErrorContainer text`() {
        assertEquals(
            StatusBadgeColors(scheme.errorContainer, scheme.onErrorContainer),
            StatusBadgeTone.Error.colors(scheme, extended),
        )
    }

    @Test
    fun `neutral uses the surfaceContainerHighest pill with onSurfaceVariant text`() {
        assertEquals(
            StatusBadgeColors(scheme.surfaceContainerHighest, scheme.onSurfaceVariant),
            StatusBadgeTone.Neutral.colors(scheme, extended),
        )
    }

    @Test
    fun `each tone has its fixed glyph`() {
        assertEquals(Android254Icons.Bolt, StatusBadgeTone.Primary.icon())
        assertEquals(Android254Icons.CheckCircle, StatusBadgeTone.Success.icon())
        assertEquals(Android254Icons.Schedule, StatusBadgeTone.Warning.icon())
        assertEquals(Android254Icons.Error, StatusBadgeTone.Error.icon())
        assertEquals(Android254Icons.Info, StatusBadgeTone.Neutral.icon())
    }

    @Test
    fun `counts up to 99 show the number`() {
        assertEquals("3", countLabel(3))
        assertEquals("99", countLabel(99))
    }

    @Test
    fun `counts above 99 show 99 plus`() {
        assertEquals("99+", countLabel(100))
        assertEquals("99+", countLabel(120))
    }
}
