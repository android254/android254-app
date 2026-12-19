package ke.kotlinke.android254.core.testing.fakes

import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.domain.theme.ThemeRepository
import ke.kotlinke.android254.core.domain.theme.models.ThemeDomain
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.call
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class FakeThemeRepository(
    theme: ThemeDomain = ThemeDomain.System,
    private val conditions: FakeConditions = FakeConditions(),
) : ThemeRepository {
    private val themeState = MutableStateFlow(theme)

    override val theme: Flow<ThemeDomain> = themeState

    override suspend fun setTheme(theme: ThemeDomain): DomainResult<Boolean> =
        conditions.call {
            themeState.value = theme
            DomainResult.Success(true)
        }
}
