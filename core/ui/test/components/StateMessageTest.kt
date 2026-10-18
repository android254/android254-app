package ke.kotlinke.android254.core.ui.components

import ke.kotlinke.android254.core.ui.theme.LightColorScheme
import kotlin.test.Test
import kotlin.test.assertEquals

class StateMessageTest {

    @Test
    fun `empty uses a tonal action`() {
        assertEquals(StateMessageActionStyle.Tonal, StateMessageType.Empty.actionStyle())
    }

    @Test
    fun `error and offline use an outlined action`() {
        assertEquals(StateMessageActionStyle.Outlined, StateMessageType.Error.actionStyle())
        assertEquals(StateMessageActionStyle.Outlined, StateMessageType.Offline.actionStyle())
    }

    @Test
    fun `empty tile uses primaryContainer with onPrimaryContainer`() {
        assertEquals(
            StateMessageIconTileColors(LightColorScheme.primaryContainer, LightColorScheme.onPrimaryContainer),
            StateMessageType.Empty.iconTileColors(LightColorScheme),
        )
    }

    @Test
    fun `error tile uses errorContainer with onErrorContainer`() {
        assertEquals(
            StateMessageIconTileColors(LightColorScheme.errorContainer, LightColorScheme.onErrorContainer),
            StateMessageType.Error.iconTileColors(LightColorScheme),
        )
    }

    @Test
    fun `offline tile uses surfaceContainerHighest with onSurfaceVariant`() {
        assertEquals(
            StateMessageIconTileColors(LightColorScheme.surfaceContainerHighest, LightColorScheme.onSurfaceVariant),
            StateMessageType.Offline.iconTileColors(LightColorScheme),
        )
    }
}
