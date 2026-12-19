package ke.kotlinke.android254.core.domain.theme

import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.domain.theme.models.ThemeDomain
import kotlinx.coroutines.flow.Flow

interface ThemeRepository {
    val theme: Flow<ThemeDomain>

    suspend fun setTheme(theme: ThemeDomain): DomainResult<Boolean>
}
