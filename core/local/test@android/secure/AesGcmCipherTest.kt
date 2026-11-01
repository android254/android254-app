package ke.kotlinke.android254.core.local.secure

import javax.crypto.KeyGenerator
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlinx.coroutines.test.runTest

class AesGcmCipherTest {
    private val inMemoryKey = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
    private val cipher = AesGcmCipher { inMemoryKey }

    @Test
    fun decryptReversesEncrypt() = runTest {
        val encrypted = cipher.encrypt("super-secret-token")

        assertEquals("super-secret-token", cipher.decrypt(encrypted))
    }

    @Test
    fun sameInputEncryptsDifferentlyEachTime() = runTest {
        val first = cipher.encrypt("super-secret-token")
        val second = cipher.encrypt("super-secret-token")

        assertNotEquals(first, second)
        assertEquals("super-secret-token", cipher.decrypt(first))
        assertEquals("super-secret-token", cipher.decrypt(second))
    }

    @Test
    fun encryptedValueDoesNotContainPlaintext() = runTest {
        val encrypted = cipher.encrypt("super-secret-token")

        assertFalse(encrypted.contains("super-secret-token"))
    }

    @Test
    fun secretKeyProviderIsCalledOnlyOnce() = runTest {
        var providerCallCount = 0
        val countingCipher = AesGcmCipher {
            providerCallCount++
            inMemoryKey
        }

        val first = countingCipher.encrypt("first-value")
        val second = countingCipher.encrypt("second-value")
        countingCipher.decrypt(first)
        countingCipher.decrypt(second)

        assertEquals(1, providerCallCount)
    }
}
