package ke.kotlinke.android254.core.data.auth.pkce

import ke.kotlinke.android254.core.data.cryptography.SecureRandomGenerator
import ke.kotlinke.android254.core.data.cryptography.Sha256Hasher
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

internal data class Pkce(
    val verifier: String,
    val challenge: String,
)

internal interface PkceGenerator {
    fun generate(): Pkce
}

@OptIn(ExperimentalEncodingApi::class)
internal class PkceGeneratorImpl(
    private val random: SecureRandomGenerator,
    private val hasher: Sha256Hasher,
) : PkceGenerator {
    override fun generate(): Pkce {
        val verifier = base64Url.encode(random.nextBytes(VERIFIER_BYTES))
        val challenge = base64Url.encode(hasher.hash(verifier.encodeToByteArray()))
        return Pkce(verifier = verifier, challenge = challenge)
    }

    private companion object {
        const val VERIFIER_BYTES = 32
        val base64Url = Base64.UrlSafe.withPadding(Base64.PaddingOption.ABSENT)
    }
}
