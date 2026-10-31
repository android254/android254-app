package ke.kotlinke.android254.core.ui.resources

import kotlin.test.Test
import kotlin.test.assertEquals

class Android254StringsTest {
    @Test
    fun `plain accessor is wired to its string key`() {
        assertEquals(Res.string.tab_home, Android254Strings.TabHome)
    }

    @Test
    fun `formatted accessor is wired to its string key`() {
        assertEquals(Res.string.placeholder_item_title, Android254Strings.PlaceholderItemTitle)
    }
}
