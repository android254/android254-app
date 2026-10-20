package ke.kotlinke.android254.core.ui.components

import ke.kotlinke.android254.core.ui.theme.LightColorScheme
import kotlin.test.Test
import kotlin.test.assertEquals

class SettingsRowTest {

    private val scheme = LightColorScheme

    @Test
    fun `destructive title is error`() {
        assertEquals(scheme.error, SettingsRowTrailing.Destructive.titleColor(scheme))
    }

    @Test
    fun `switch title is onSurface`() {
        assertEquals(scheme.onSurface, SettingsRowTrailing.Switch(checked = true, onCheckedChange = {}).titleColor(scheme))
    }

    @Test
    fun `chevron title is onSurface`() {
        assertEquals(scheme.onSurface, SettingsRowTrailing.Chevron.titleColor(scheme))
    }

    @Test
    fun `value title is onSurface`() {
        assertEquals(scheme.onSurface, SettingsRowTrailing.Value("System").titleColor(scheme))
    }

    @Test
    fun `external title is onSurface`() {
        assertEquals(scheme.onSurface, SettingsRowTrailing.External.titleColor(scheme))
    }

    @Test
    fun `action title is onSurface`() {
        assertEquals(scheme.onSurface, SettingsRowTrailing.Action("Revoke", onClick = {}).titleColor(scheme))
    }
}
