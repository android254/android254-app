package ke.kotlinke.android254.core.local.secure

import kotlinx.coroutines.test.runTest
import javax.crypto.KeyGenerator
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals

private const val SECRET = "super-secret-token"

class AesGcmCipherTest {
    private val inMemoryKey = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
    private val cipher = AesGcmCipher { inMemoryKey }

    @Test
    fun decryptReversesEncrypt() =
        runTest {
            val encrypted = cipher.encrypt(SECRET)

            assertEquals(SECRET, cipher.decrypt(encrypted))
        }

    @Test
    fun sameInputEncryptsDifferentlyEachTime() =
        runTest {
            val first = cipher.encrypt(SECRET)
            val second = cipher.encrypt(SECRET)

            assertNotEquals(first, second)
            assertEquals(SECRET, cipher.decrypt(first))
            assertEquals(SECRET, cipher.decrypt(second))
        }

    @Test
    fun encryptedValueDoesNotContainPlaintext() =
        runTest {
            val encrypted = cipher.encrypt(SECRET)

            assertFalse(encrypted.contains(SECRET))
        }

    @Test
    fun secretKeyProviderIsCalledOnlyOnce() =
        runTest {
            var providerCallCount = 0
            val countingCipher =
                AesGcmCipher {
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
