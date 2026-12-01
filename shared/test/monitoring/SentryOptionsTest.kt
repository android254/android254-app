package ke.kotlinke.android254.monitoring

import kotlin.test.Test
import kotlin.test.assertEquals

class SentryOptionsTest {
    @Test
    fun `debug builds report the development environment`() {
        assertEquals("development", sentryEnvironment(true))
    }

    @Test
    fun `release builds report the production environment`() {
        assertEquals("production", sentryEnvironment(false))
    }

    @Test
    fun `debug builds sample every trace`() {
        assertEquals(1.0, sentryTracesSampleRate(true))
    }

    @Test
    fun `release builds sample one trace in five`() {
        assertEquals(0.2, sentryTracesSampleRate(false))
    }

    @Test
    fun `release string combines app id and version name and version code`() {
        assertEquals("ke.kotlinke.android254@0.1.0+1", sentryRelease("0.1.0", "1"))
    }
}
