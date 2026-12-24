package ke.kotlinke.android254.core.data.theme

import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.domain.theme.models.ThemeDomain
import ke.kotlinke.android254.core.local.preferences.createAppPreferences
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import okio.FileSystem
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

class ThemeRepositoryImplTest {
    private val preferencesPath = FileSystem.SYSTEM_TEMPORARY_DIRECTORY / "theme-${Random.nextLong()}.preferences_pb"
    private val repository = ThemeRepositoryImpl(createAppPreferences(preferencesPath))

    @AfterTest
    fun tearDown() {
        FileSystem.SYSTEM.delete(preferencesPath, mustExist = false)
    }

    @Test
    fun theThemeFollowsTheSystemAtFirst() =
        runTest {
            assertEquals(ThemeDomain.System, repository.theme.first())
        }

    @Test
    fun everyChoiceIsKept() =
        runTest {
            ThemeDomain.entries.reversed().forEach { choice ->
                val result = repository.setTheme(choice)

                assertEquals(DomainResult.Success(true), result)
                assertEquals(choice, repository.theme.first())
            }
        }
}
