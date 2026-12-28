package ke.kotlinke.android254.theme.viewmodel

import ke.kotlinke.android254.core.domain.theme.models.ThemeDomain
import ke.kotlinke.android254.core.testing.fakes.FakeThemeRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class AppThemeViewModelTest {
    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `the saved theme is loaded`() {
        val viewModel = AppThemeViewModel(FakeThemeRepository(ThemeDomain.Dark))

        assertEquals(AppThemeUiState(loading = false, theme = ThemeDomain.Dark), viewModel.state.value)
    }

    @Test
    fun `a new choice applies at once`() =
        runTest {
            val repository = FakeThemeRepository()
            val viewModel = AppThemeViewModel(repository)

            repository.setTheme(ThemeDomain.Light)

            assertEquals(ThemeDomain.Light, viewModel.state.value.theme)
        }

    @Test
    fun `System follows the device and the other choices ignore it`() {
        assertTrue(ThemeDomain.System.isDark(systemIsDark = true))
        assertFalse(ThemeDomain.System.isDark(systemIsDark = false))
        assertTrue(ThemeDomain.Dark.isDark(systemIsDark = false))
        assertFalse(ThemeDomain.Light.isDark(systemIsDark = true))
    }
}
