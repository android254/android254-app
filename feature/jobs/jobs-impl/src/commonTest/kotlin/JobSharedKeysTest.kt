package ke.kotlinke.android254.feature.jobs.impl

import ke.kotlinke.android254.core.domain.ids.JobId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class JobSharedKeysTest {
    @Test
    fun logoAndTitleKeysAreDistinctPerJob() {
        val a = JobId("a")
        val b = JobId("b")
        assertEquals("job-logo-a", jobLogoKey(a))
        assertEquals("job-title-a", jobTitleKey(a))
        assertNotEquals(jobLogoKey(a), jobTitleKey(a))
        assertNotEquals(jobLogoKey(a), jobLogoKey(b))
        assertNotEquals(jobTitleKey(a), jobTitleKey(b))
    }

    @Test
    fun theSameJobHasADifferentCardKeyInEachSection() {
        val id = JobId("a")
        assertNotEquals(forYouCardKey(id), listCardKey(id))
        assertEquals("for-you-a", forYouCardKey(id))
        assertEquals("list-a", listCardKey(id))
    }
}
