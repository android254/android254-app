package ke.kotlinke.android254.feature.community.impl

import androidx.compose.runtime.Composable
import ke.kotlinke.android254.feature.community.api.CommunityTab
import kotlin.test.Test
import kotlin.test.assertEquals

private class FakeTab(
    private val name: String,
    override val order: Int,
) : CommunityTab {
    @Composable
    override fun label(): String = name

    @Composable
    override fun Content() = Unit

    @Composable
    override fun DetailPlaceholder() = Unit

    override fun toString(): String = name
}

class CommunityTabsTest {
    @Test
    fun sortsByOrder() {
        val people = FakeTab("People", 20)
        val jobs = FakeTab("Jobs", 10)

        assertEquals(listOf(jobs, people), orderedTabs(listOf(people, jobs)))
    }

    @Test
    fun keepsInputOrderForTies() {
        val a = FakeTab("A", 10)
        val b = FakeTab("B", 10)
        val c = FakeTab("C", 5)

        assertEquals(listOf(c, a, b), orderedTabs(listOf(a, b, c)))
        assertEquals(listOf(c, b, a), orderedTabs(listOf(b, a, c)))
    }

    @Test
    fun findsTheIndexOfTheTabWithAnOrder() {
        val tabs = orderedTabs(listOf(FakeTab("People", 20), FakeTab("Jobs", 10)))

        assertEquals(1, tabIndexForOrder(tabs, 20))
        assertEquals(null, tabIndexForOrder(tabs, 30))
    }
}
