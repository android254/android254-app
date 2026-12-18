package ke.kotlinke.android254.core.testing.fakes

import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.domain.theme.models.ThemeDomain
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.FakeConditionsState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class FakeThemeRepositoryTest {
    @Test
    fun `a new choice is emitted`() =
        runTest {
            val repository = FakeThemeRepository()

            assertEquals(DomainResult.Success(true), repository.setTheme(ThemeDomain.Dark))
            assertEquals(ThemeDomain.Dark, repository.theme.first())
        }

    @Test
    fun `a write failure is returned and keeps the old choice`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(writeFailure = DomainError.Forbidden))
            val repository = FakeThemeRepository(theme = ThemeDomain.Light, conditions = conditions)

            assertEquals(DomainResult.Failure(DomainError.Forbidden), repository.setTheme(ThemeDomain.Dark))
            assertEquals(ThemeDomain.Light, repository.theme.first())
        }
}
