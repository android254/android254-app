package ke.kotlinke.android254.core.data.theme

import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.domain.theme.ThemeRepository
import ke.kotlinke.android254.core.domain.theme.models.ThemeDomain
import ke.kotlinke.android254.core.local.preferences.AppPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import okio.IOException

internal class ThemeRepositoryImpl(
    private val appPreferences: AppPreferences,
) : ThemeRepository {
    override val theme: Flow<ThemeDomain> =
        appPreferences.theme
            .map { it.toDomain() }
            .catch { error ->
                when (error) {
                    is IOException -> emit(ThemeDomain.System)
                    else -> throw error
                }
            }.distinctUntilChanged()

    override suspend fun setTheme(theme: ThemeDomain): DomainResult<Boolean> =
        try {
            appPreferences.setTheme(theme.toPreference())
            DomainResult.Success(true)
        } catch (e: IOException) {
            DomainResult.Failure(DomainError.Unknown(e.message))
        }
}
