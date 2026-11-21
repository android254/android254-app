package ke.kotlinke.android254.core.data.auth.pkce

internal interface PkceCrypto {
    fun randomBytes(size: Int): ByteArray

    fun sha256(input: ByteArray): ByteArray
}
