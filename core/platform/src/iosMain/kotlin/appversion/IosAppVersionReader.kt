package ke.kotlinke.android254.core.platform.appversion

import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import platform.Foundation.NSBundle

class IosAppVersionReader : AppVersionReader {
    override fun readVersionName(): DomainResult<String> =
        (NSBundle.mainBundle.objectForInfoDictionaryKey("CFBundleShortVersionString") as? String)
            ?.let { DomainResult.Success(it) }
            ?: DomainResult.Failure(DomainError.NotFound)
}
