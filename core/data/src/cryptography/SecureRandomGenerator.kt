package ke.kotlinke.android254.core.data.cryptography

internal interface SecureRandomGenerator {
    fun nextBytes(size: Int): ByteArray
}
