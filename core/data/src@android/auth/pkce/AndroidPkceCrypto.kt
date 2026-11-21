package ke.kotlinke.android254.core.data.auth.pkce

import java.security.MessageDigest
import java.security.SecureRandom

internal class AndroidPkceCrypto : PkceCrypto {
    private val random = SecureRandom()

    override fun randomBytes(size: Int): ByteArray = ByteArray(size).also(random::nextBytes)

    override fun sha256(input: ByteArray): ByteArray = MessageDigest.getInstance("SHA-256").digest(input)
}
