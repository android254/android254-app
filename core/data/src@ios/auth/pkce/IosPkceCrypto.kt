package ke.kotlinke.android254.core.data.auth.pkce

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.convert
import kotlinx.cinterop.usePinned
import platform.CoreCrypto.CC_SHA256
import platform.CoreCrypto.CC_SHA256_DIGEST_LENGTH
import platform.Security.SecRandomCopyBytes
import platform.Security.errSecSuccess
import platform.Security.kSecRandomDefault

@OptIn(ExperimentalForeignApi::class, ExperimentalUnsignedTypes::class)
internal class IosPkceCrypto : PkceCrypto {
    override fun randomBytes(size: Int): ByteArray {
        val bytes = ByteArray(size)
        val status = bytes.usePinned { SecRandomCopyBytes(kSecRandomDefault, size.convert(), it.addressOf(0)) }
        check(status == errSecSuccess) { "SecRandomCopyBytes failed with status $status" }
        return bytes
    }

    override fun sha256(input: ByteArray): ByteArray {
        require(input.isNotEmpty()) { "Nothing to hash" }
        val digest = UByteArray(CC_SHA256_DIGEST_LENGTH)
        input.usePinned { source ->
            digest.usePinned { target -> CC_SHA256(source.addressOf(0), input.size.convert(), target.addressOf(0)) }
        }
        return digest.asByteArray()
    }
}
