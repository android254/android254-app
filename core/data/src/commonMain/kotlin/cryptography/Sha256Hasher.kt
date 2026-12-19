package ke.kotlinke.android254.core.data.cryptography

internal interface Sha256Hasher {
    fun hash(input: ByteArray): ByteArray
}
