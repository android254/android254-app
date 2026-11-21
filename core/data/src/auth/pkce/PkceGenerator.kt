package ke.kotlinke.android254.core.data.auth.pkce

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
    private val crypto: PkceCrypto,
) : PkceGenerator {
    override fun generate(): Pkce {
        val verifier = base64Url.encode(crypto.randomBytes(VERIFIER_BYTES))
        val challenge = base64Url.encode(crypto.sha256(verifier.encodeToByteArray()))
        return Pkce(verifier = verifier, challenge = challenge)
    }

    private companion object {
        const val VERIFIER_BYTES = 32
        val base64Url = Base64.UrlSafe.withPadding(Base64.PaddingOption.ABSENT)
    }
}
