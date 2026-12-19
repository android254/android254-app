package ke.kotlinke.android254.core.local.secure

/**
 * Stores small secrets, such as tokens, by key. Values are encrypted at rest per platform: on Android they are
 * AES-256/GCM ciphertext under an AndroidKeyStore key, and on iOS they are kept in the Keychain.
 */
interface SecureStorage {
    /**
     * Returns the value stored under [key], or `null` when there is none.
     *
     * @param key the name the value was stored under.
     * @return the decrypted value, or `null` when nothing is stored for [key].
     */
    suspend fun get(key: String): String?

    /**
     * Stores [value] under [key], replacing any previous value.
     *
     * @param key the name to store the value under.
     * @param value the plaintext value to encrypt and store.
     */
    suspend fun put(
        key: String,
        value: String,
    )

    /**
     * Removes the value stored under [key]. Does nothing when there is none.
     *
     * @param key the name the value was stored under.
     */
    suspend fun remove(key: String)
}
