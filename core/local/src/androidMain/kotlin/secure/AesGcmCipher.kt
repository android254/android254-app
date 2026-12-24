package ke.kotlinke.android254.core.local.secure

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

private const val ANDROID_KEY_STORE = "AndroidKeyStore"
private const val TRANSFORMATION = "AES/GCM/NoPadding"
private const val GCM_TAG_LENGTH_BITS = 128
private const val GCM_IV_LENGTH_BYTES = 12

private fun androidKeystoreSecretKey(keyAlias: String): SecretKey {
    val keyStore = KeyStore.getInstance(ANDROID_KEY_STORE).apply { load(null) }
    (keyStore.getKey(keyAlias, null) as? SecretKey)?.let { return it }

    val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEY_STORE)
    val spec =
        KeyGenParameterSpec
            .Builder(keyAlias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
    keyGenerator.init(spec)
    return keyGenerator.generateKey()
}

/**
 * Encrypts and decrypts a single String with an AES-256/GCM key. In production the key lives in AndroidKeyStore, so
 * its material never leaves the keystore. [encrypt] returns Base64 of a random 12-byte IV followed by the ciphertext,
 * so the result fits in one DataStore string.
 *
 * The key is resolved once, on first use, through `by lazy`. The constructor takes the key provider as `internal` so
 * tests can supply an in-memory AES key, since AndroidKeyStore is not available on the host JVM.
 *
 * @param secretKeyProvider returns the key to use. It is called at most once per instance.
 */
@OptIn(ExperimentalEncodingApi::class)
class AesGcmCipher internal constructor(
    secretKeyProvider: () -> SecretKey,
) {
    /**
     * Creates a cipher backed by the AndroidKeyStore key named [keyAlias], creating the key if it does not exist.
     *
     * @param keyAlias the AndroidKeyStore alias of the AES-256 key, such as `android254.secure`.
     */
    constructor(keyAlias: String) : this({ androidKeystoreSecretKey(keyAlias) })

    private val secretKey: SecretKey by lazy { secretKeyProvider() }

    /**
     * Encrypts [plain] with a fresh random IV.
     *
     * @param plain the text to encrypt.
     * @return Base64 of the IV followed by the ciphertext. The same input gives a different result each time.
     */
    suspend fun encrypt(plain: String): String =
        withContext(Dispatchers.Default) {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, secretKey)
            val ciphertext = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
            Base64.Default.encode(cipher.iv + ciphertext)
        }

    /**
     * Decrypts a value produced by [encrypt].
     *
     * @param value the Base64 IV and ciphertext from [encrypt].
     * @return the original plaintext.
     */
    suspend fun decrypt(value: String): String =
        withContext(Dispatchers.Default) {
            val bytes = Base64.Default.decode(value)
            val iv = bytes.copyOfRange(0, GCM_IV_LENGTH_BYTES)
            val ciphertext = bytes.copyOfRange(GCM_IV_LENGTH_BYTES, bytes.size)

            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv))
            String(cipher.doFinal(ciphertext), Charsets.UTF_8)
        }
}
