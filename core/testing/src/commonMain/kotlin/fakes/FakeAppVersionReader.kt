package ke.kotlinke.android254.core.testing.fakes

import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.platform.appversion.AppVersionReader

class FakeAppVersionReader(
    private val versionName: String = "0.1.0",
) : AppVersionReader {
    var failWith: DomainError? = null

    override fun readVersionName(): DomainResult<String> = failWith?.let { DomainResult.Failure(it) } ?: DomainResult.Success(versionName)
}
