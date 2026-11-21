package ke.kotlinke.android254.core.data.auth.pkce

import ke.kotlinke.android254.core.data.cryptography.SecureRandomGenerator
import ke.kotlinke.android254.core.data.cryptography.Sha256Hasher
import ke.kotlinke.android254.core.data.di.dataPlatformModule
import org.koin.dsl.koinApplication
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class PkceGeneratorTest {
    private val app = koinApplication { modules(dataPlatformModule) }
    private val random: SecureRandomGenerator = app.koin.get()
    private val hasher: Sha256Hasher = app.koin.get()

    @AfterTest
    fun tearDown() {
        app.close()
    }

    @Test
    fun `the RFC 7636 example bytes give its verifier and S256 challenge`() {
        val rfcBytes =
            intArrayOf(
                116,
                24,
                223,
                180,
                151,
                153,
                224,
                37,
                79,
                250,
                96,
                125,
                216,
                173,
                187,
                186,
                22,
                212,
                37,
                77,
                105,
                214,
                191,
                240,
                91,
                88,
                5,
                88,
                83,
                132,
                141,
                121,
            ).map { it.toByte() }.toByteArray()
        val rfcRandom =
            object : SecureRandomGenerator {
                override fun nextBytes(size: Int): ByteArray = rfcBytes.copyOf(size)
            }

        val pkce = PkceGeneratorImpl(rfcRandom, hasher).generate()

        assertEquals("dBjftJeZ4CVP-mB92K27uhbUJU1p1r_wW1gFWFOEjXk", pkce.verifier)
        assertEquals("E9Melhoa2OwvFrEMTJguCHaoeK1t8URWbuGJSstw-cM", pkce.challenge)
    }

    @Test
    fun `each generated verifier is new and 43 url-safe characters`() {
        val generator = PkceGeneratorImpl(random, hasher)

        val first = generator.generate()
        val second = generator.generate()

        assertNotEquals(first.verifier, second.verifier)
        listOf(first.verifier, first.challenge).forEach { value ->
            assertEquals(43, value.length)
            assertTrue(value.all { it.isLetterOrDigit() || it == '-' || it == '_' }, value)
        }
    }
}
