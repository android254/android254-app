package ke.kotlinke.android254.core.local.secure

import kotlinx.coroutines.test.runTest
import javax.crypto.AEADBadTagException
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals

private const val SECRET = "super-secret-token"
private const val GCM_IV_LENGTH_BYTES = 12

private fun newAesKey(): SecretKey = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()

@OptIn(ExperimentalEncodingApi::class)
class AesGcmCipherTest {
    private val inMemoryKey = newAesKey()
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

    @Test
    fun decryptRejectsCiphertextWithOneByteFlipped() =
        runTest {
            val encrypted = cipher.encrypt(SECRET)
            val bytes = Base64.Default.decode(encrypted)
            bytes[GCM_IV_LENGTH_BYTES] = (bytes[GCM_IV_LENGTH_BYTES].toInt() xor 0x01).toByte()
            val tampered = Base64.Default.encode(bytes)

            assertFailsWith<AEADBadTagException> { cipher.decrypt(tampered) }
        }

    @Test
    fun decryptRejectsValueEncryptedUnderAnotherKey() =
        runTest {
            val otherCipher = AesGcmCipher { newAesKey() }
            val encrypted = otherCipher.encrypt(SECRET)

            assertFailsWith<AEADBadTagException> { cipher.decrypt(encrypted) }
        }
}
