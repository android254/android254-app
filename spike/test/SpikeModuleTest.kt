package ke.kotlinke.android254.spike

import org.koin.dsl.koinApplication
import kotlin.test.Test
import kotlin.test.assertEquals

class SpikeModuleTest {
    @Test
    fun `spike module provides a string`() {
        val koin = koinApplication { modules(spikeModule) }.koin
        assertEquals("hello", koin.get<String>())
    }
}
