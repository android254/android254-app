package ke.kotlinke.android254.core.ui.components

import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals

class TextLineIconTest {

    @Test
    fun `icon keeps its base size at 100 percent font scale`() {
        assertEquals(20.dp, fontScaledSize(20.dp, 1f))
    }

    @Test
    fun `icon grows to 1 and a half times at 150 percent font scale`() {
        assertEquals(30.dp, fontScaledSize(20.dp, 1.5f))
    }

    @Test
    fun `icon doubles at 200 percent font scale`() {
        assertEquals(40.dp, fontScaledSize(20.dp, 2f))
    }
}
