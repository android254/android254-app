package ke.kotlinke.android254.core.data.cryptography

import java.security.SecureRandom

internal class AndroidSecureRandomGenerator : SecureRandomGenerator {
    private val random = SecureRandom()

    override fun nextBytes(size: Int): ByteArray = ByteArray(size).also(random::nextBytes)
}
