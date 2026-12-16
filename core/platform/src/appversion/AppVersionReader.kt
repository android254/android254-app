package ke.kotlinke.android254.core.platform.appversion

import ke.kotlinke.android254.core.domain.result.DomainResult

interface AppVersionReader {
    fun readVersionName(): DomainResult<String>
}
