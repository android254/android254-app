package ke.kotlinke.android254.core.data.cryptography

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.convert
import kotlinx.cinterop.usePinned
import platform.CoreCrypto.CC_SHA256
import platform.CoreCrypto.CC_SHA256_DIGEST_LENGTH

@OptIn(ExperimentalForeignApi::class, ExperimentalUnsignedTypes::class)
internal class IosSha256Hasher : Sha256Hasher {
    override fun hash(input: ByteArray): ByteArray {
        require(input.isNotEmpty()) { "Nothing to hash" }
        val digest = UByteArray(CC_SHA256_DIGEST_LENGTH)
        input.usePinned { source ->
            digest.usePinned { target -> CC_SHA256(source.addressOf(0), input.size.convert(), target.addressOf(0)) }
        }
        return digest.asByteArray()
    }
}
