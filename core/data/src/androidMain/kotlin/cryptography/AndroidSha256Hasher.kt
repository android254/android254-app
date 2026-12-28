package ke.kotlinke.android254.core.data.cryptography

import java.security.MessageDigest

internal class AndroidSha256Hasher : Sha256Hasher {
    override fun hash(input: ByteArray): ByteArray = MessageDigest.getInstance("SHA-256").digest(input)
}
