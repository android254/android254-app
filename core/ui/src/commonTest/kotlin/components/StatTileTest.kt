package ke.kotlinke.android254.core.ui.components

import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.theme.LightColorScheme
import ke.kotlinke.android254.core.ui.theme.LightExtendedColors
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class StatTileTest {
    private val scheme = LightColorScheme
    private val extended = LightExtendedColors

    @Test
    fun `neutral value is onSurface`() {
        assertEquals(scheme.onSurface, StatTileTone.Neutral.valueColor(scheme, extended))
    }

    @Test
    fun `primary value is primary`() {
        assertEquals(scheme.primary, StatTileTone.Primary.valueColor(scheme, extended))
    }

    @Test
    fun `success value is the extended success colour`() {
        assertEquals(extended.success, StatTileTone.Success.valueColor(scheme, extended))
    }

    @Test
    fun `warning value is the extended warning colour`() {
        assertEquals(extended.warning, StatTileTone.Warning.valueColor(scheme, extended))
    }

    @Test
    fun `error value is the error colour`() {
        assertEquals(scheme.error, StatTileTone.Error.valueColor(scheme, extended))
    }

    @Test
    fun `neutral and primary have no icon`() {
        assertNull(StatTileTone.Neutral.icon())
        assertNull(StatTileTone.Primary.icon())
    }

    @Test
    fun `success shows check circle`() {
        assertEquals(Android254Icons.CheckCircle, StatTileTone.Success.icon())
    }

    @Test
    fun `warning shows warning`() {
        assertEquals(Android254Icons.Warning, StatTileTone.Warning.icon())
    }

    @Test
    fun `error shows error`() {
        assertEquals(Android254Icons.Error, StatTileTone.Error.icon())
    }
}
