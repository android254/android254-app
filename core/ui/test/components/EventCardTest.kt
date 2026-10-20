package ke.kotlinke.android254.core.ui.components

import kotlin.test.Test
import kotlin.test.assertEquals

class EventCardTest {

    @Test
    fun `five names with max three show three and overflow two`() {
        val stack = avatarStack(listOf("Amani", "Faith", "Mwangi", "Zawadi", "Kasha"), max = 3)
        assertEquals(listOf("Amani", "Faith", "Mwangi"), stack.shown)
        assertEquals(2, stack.overflow)
    }

    @Test
    fun `names within the max show all of them with no overflow`() {
        val stack = avatarStack(listOf("Amani", "Faith"), max = 3)
        assertEquals(listOf("Amani", "Faith"), stack.shown)
        assertEquals(0, stack.overflow)
    }

    @Test
    fun `exactly max names have no overflow`() {
        val stack = avatarStack(listOf("Amani", "Faith", "Mwangi"), max = 3)
        assertEquals(3, stack.shown.size)
        assertEquals(0, stack.overflow)
    }

    @Test
    fun `no names show nothing`() {
        val stack = avatarStack(emptyList())
        assertEquals(emptyList(), stack.shown)
        assertEquals(0, stack.overflow)
    }

    @Test
    fun `default max is three`() {
        val stack = avatarStack(listOf("a", "b", "c", "d"))
        assertEquals(3, stack.shown.size)
        assertEquals(1, stack.overflow)
    }

    @Test
    fun `a negative max shows no avatars and counts every name`() {
        val stack = avatarStack(listOf("a", "b"), max = -1)
        assertEquals(emptyList(), stack.shown)
        assertEquals(2, stack.overflow)
    }
}
