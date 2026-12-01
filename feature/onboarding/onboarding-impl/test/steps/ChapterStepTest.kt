package ke.kotlinke.android254.feature.onboarding.impl.steps

import kotlin.test.Test
import kotlin.test.assertEquals

class ChapterStepTest {
    @Test
    fun `member counts are grouped in thousands`() {
        assertEquals("140", 140.grouped())
        assertEquals("1,240", 1240.grouped())
        assertEquals("12,345,678", 12345678.grouped())
    }
}
