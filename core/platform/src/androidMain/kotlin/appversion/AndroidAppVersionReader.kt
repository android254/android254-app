package ke.kotlinke.android254.core.platform.appversion

import android.content.Context
import android.content.pm.PackageManager
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult

class AndroidAppVersionReader(
    private val context: Context,
) : AppVersionReader {
    override fun readVersionName(): DomainResult<String> =
        try {
            context.packageManager
                .getPackageInfo(context.packageName, 0)
                .versionName
                ?.let { DomainResult.Success(it) }
                ?: DomainResult.Failure(DomainError.NotFound)
        } catch (exception: PackageManager.NameNotFoundException) {
            DomainResult.Failure(DomainError.Unknown(exception.message))
        }
}
