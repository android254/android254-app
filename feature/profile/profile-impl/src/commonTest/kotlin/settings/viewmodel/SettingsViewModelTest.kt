package ke.kotlinke.android254.feature.profile.impl.settings.viewmodel

import ke.kotlinke.android254.core.domain.people.Member
import ke.kotlinke.android254.core.domain.people.ProfileLink
import ke.kotlinke.android254.core.domain.people.ProfileLinkType
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.getOrNull
import ke.kotlinke.android254.core.domain.theme.models.ThemeDomain
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.FakeConditionsState
import ke.kotlinke.android254.core.testing.fakes.FakeAccountRepository
import ke.kotlinke.android254.core.testing.fakes.FakeAppVersionReader
import ke.kotlinke.android254.core.testing.fakes.FakeChapterRepository
import ke.kotlinke.android254.core.testing.fakes.FakeLegalLinksReader
import ke.kotlinke.android254.core.testing.fakes.FakeMemberRepository
import ke.kotlinke.android254.core.testing.fakes.FakeThemeRepository
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import ke.kotlinke.android254.core.testing.session.FakeSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

class SettingsViewModelTest {
    private val session = FakeSession()
    private val conditions = FakeConditions()
    private val me =
        Fixtures.me.copy(
            bio = "Writes Compose",
            location = "Thika",
            links = listOf(ProfileLink(ProfileLinkType.Website, "https://njeri.dev")),
            openToWork = true,
            openToCollaborate = true,
            showInNetwork = true,
        )
    private val members = FakeMemberRepository(session, members = listOf(me), conditions = conditions)
    private val chapters = FakeChapterRepository(session, chapters = Fixtures.severalChapters, conditions = conditions)
    private val themes = FakeThemeRepository()
    private val accounts = FakeAccountRepository(session, conditions)
    private val version = FakeAppVersionReader("2.4.0")
    private val legalLinks = FakeLegalLinksReader()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `it shows the current settings`() {
        val state = viewModel().state.value

        assertFalse(state.loading)
        assertEquals(SettingsProfile(githubHandle = me.githubHandle, showInNetwork = true), state.profile)
        assertEquals(ThemeDomain.System, state.theme)
        assertEquals("Nairobi", state.homeChapter?.name)
        assertEquals("2.4.0", state.versionName)
    }

    @Test
    fun `an unknown version is left out`() {
        version.failWith = DomainError.NotFound

        assertNull(viewModel().state.value.versionName)
    }

    @Test
    fun `the privacy policy opens on the website`() =
        runTest {
            val viewModel = viewModel()

            viewModel.onEvent(SettingsEvent.PrivacyPolicyClicked)

            assertEquals(SettingsEffect.OpenUrl("https://example.com/privacy"), viewModel.effects.flow.first())
        }

    @Test
    fun `there is no privacy policy link without a website address`() {
        legalLinks.failWith = DomainError.NotFound

        assertNull(viewModel().state.value.privacyPolicyUrl)
    }

    @Test
    fun `only city chapters are offered`() {
        val offered =
            viewModel()
                .state.value.chapters
                .map { it.name }

        assertTrue("Nairobi" in offered)
        assertFalse("Online" in offered)
    }

    @Test
    fun `picking a theme applies it and closes the sheet`() =
        runTest {
            val viewModel = viewModel()
            viewModel.onEvent(SettingsEvent.SheetOpened(SettingsSheet.Theme))

            viewModel.onEvent(SettingsEvent.ThemePicked(ThemeDomain.Dark))

            assertEquals(ThemeDomain.Dark, viewModel.state.value.theme)
            assertEquals(ThemeDomain.Dark, themes.theme.first())
            assertNull(viewModel.state.value.sheet)
        }

    @Test
    fun `a theme that cannot be saved says so`() =
        runTest {
            val full = FakeConditionsState(writeFailure = DomainError.Unknown("disk full"))
            val failing = FakeThemeRepository(conditions = FakeConditions(full))
            val viewModel = SettingsViewModel(members, chapters, failing, accounts, version, legalLinks)

            viewModel.onEvent(SettingsEvent.ThemePicked(ThemeDomain.Dark))

            assertEquals(SettingsEffect.ShowMessage(SettingsMessage.ThemeFailed), viewModel.effects.flow.first())
            assertEquals(ThemeDomain.System, viewModel.state.value.theme)
        }

    @Test
    fun `hiding from search keeps every other profile field`() =
        runTest {
            val viewModel = viewModel()

            viewModel.onEvent(SettingsEvent.NetworkPicked(showInNetwork = false))

            assertEquals(
                false,
                viewModel.state.value.profile
                    ?.showInNetwork,
            )
            assertEquals(me.copy(showInNetwork = false), savedMember().copy(tags = me.tags))
        }

    @Test
    fun `a failed network change keeps the old value and says so`() =
        runTest {
            val viewModel = viewModel()
            conditions.set(FakeConditionsState(offline = true))

            viewModel.onEvent(SettingsEvent.NetworkPicked(showInNetwork = false))

            assertEquals(SettingsEffect.ShowMessage(SettingsMessage.NetworkFailed), viewModel.effects.flow.first())
            assertEquals(
                true,
                viewModel.state.value.profile
                    ?.showInNetwork,
            )
            assertFalse(viewModel.state.value.savingNetwork)
        }

    @Test
    fun `picking a chapter makes it the home chapter`() =
        runTest {
            val viewModel = viewModel()

            viewModel.onEvent(SettingsEvent.ChapterPicked(viewModel.chapter("Mombasa")))

            assertEquals(
                "Mombasa",
                viewModel.state.value.homeChapter
                    ?.name,
            )
            assertEquals(
                "Mombasa",
                chapters
                    .observeHomeChapter()
                    .first()
                    .getOrNull()
                    ?.name,
            )
        }

    @Test
    fun `a failed chapter change keeps the old one and says so`() =
        runTest {
            val viewModel = viewModel()
            conditions.set(FakeConditionsState(offline = true))

            viewModel.onEvent(SettingsEvent.ChapterPicked(viewModel.chapter("Mombasa")))

            assertEquals(SettingsEffect.ShowMessage(SettingsMessage.ChapterFailed), viewModel.effects.flow.first())
            assertEquals(
                "Nairobi",
                viewModel.state.value.homeChapter
                    ?.name,
            )
            assertFalse(viewModel.state.value.savingChapter)
        }

    @Test
    fun `a change shows as saving until it is saved`() =
        runTest {
            Dispatchers.setMain(StandardTestDispatcher(testScheduler))
            val viewModel = viewModel()
            advanceUntilIdle()
            conditions.set(FakeConditionsState(latency = 1.seconds))

            viewModel.onEvent(SettingsEvent.ChapterPicked(viewModel.chapter("Mombasa")))
            viewModel.onEvent(SettingsEvent.NetworkPicked(showInNetwork = false))

            assertTrue(viewModel.state.value.savingChapter)
            assertTrue(viewModel.state.value.savingNetwork)

            advanceUntilIdle()

            assertFalse(viewModel.state.value.savingChapter)
            assertFalse(viewModel.state.value.savingNetwork)
            assertEquals(
                "Mombasa",
                viewModel.state.value.homeChapter
                    ?.name,
            )
            assertEquals(
                false,
                viewModel.state.value.profile
                    ?.showInNetwork,
            )
        }

    @Test
    fun `with nothing loaded the theme still works and retry loads the rest`() {
        conditions.set(FakeConditionsState(readFailure = DomainError.Network))
        val viewModel = viewModel()

        assertTrue(viewModel.state.value.failed)
        assertTrue(viewModel.state.value.offline)
        assertNull(viewModel.state.value.profile)

        viewModel.onEvent(SettingsEvent.ThemePicked(ThemeDomain.Light))
        assertEquals(ThemeDomain.Light, viewModel.state.value.theme)

        conditions.set(FakeConditionsState())
        viewModel.onEvent(SettingsEvent.RetryClicked)
        assertFalse(viewModel.state.value.failed)
        assertNotNull(viewModel.state.value.profile)
    }

    @Test
    fun `cancelling the confirmation keeps the account`() {
        val viewModel = viewModel()
        viewModel.onEvent(SettingsEvent.DeleteClicked)
        assertTrue(viewModel.state.value.confirmDelete)

        viewModel.onEvent(SettingsEvent.DeleteDismissed)

        assertFalse(viewModel.state.value.confirmDelete)
        assertEquals(me.id, session.signedInMemberId)
    }

    @Test
    fun `confirming deletes the account and signs out`() {
        val viewModel = viewModel()
        viewModel.onEvent(SettingsEvent.DeleteClicked)

        viewModel.onEvent(SettingsEvent.DeleteConfirmed)

        assertFalse(viewModel.state.value.confirmDelete)
        assertNull(session.signedInMemberId)
    }

    @Test
    fun `failures on the server's side are not blamed on the connection`() =
        runTest {
            conditions.set(FakeConditionsState(readFailure = DomainError.Unknown(null)))
            assertFalse(viewModel().state.value.offline)

            conditions.set(FakeConditionsState())
            val viewModel = viewModel()
            conditions.set(FakeConditionsState(writeFailure = DomainError.Unknown(null)))
            val changes =
                listOf(
                    SettingsEvent.NetworkPicked(showInNetwork = false),
                    SettingsEvent.ChapterPicked(viewModel.chapter("Mombasa")),
                    SettingsEvent.DeleteConfirmed,
                )

            changes.forEach { change ->
                viewModel.onEvent(change)

                assertEquals(SettingsEffect.ShowMessage(SettingsMessage.ServerFailed), viewModel.effects.flow.first())
            }
            assertEquals(me.id, session.signedInMemberId)
        }

    @Test
    fun `a failed deletion keeps the member signed in and says so`() =
        runTest {
            val viewModel = viewModel()
            conditions.set(FakeConditionsState(offline = true))

            viewModel.onEvent(SettingsEvent.DeleteConfirmed)

            assertEquals(SettingsEffect.ShowMessage(SettingsMessage.DeleteFailed), viewModel.effects.flow.first())
            assertFalse(viewModel.state.value.deleting)
            assertEquals(me.id, session.signedInMemberId)
        }

    @Test
    fun `confirming twice deletes once`() =
        runTest {
            Dispatchers.setMain(StandardTestDispatcher(testScheduler))
            val viewModel = viewModel()
            advanceUntilIdle()
            conditions.set(FakeConditionsState(latency = 1.seconds))

            viewModel.onEvent(SettingsEvent.DeleteConfirmed)
            viewModel.onEvent(SettingsEvent.DeleteClicked)
            assertTrue(viewModel.state.value.deleting)
            assertFalse(viewModel.state.value.confirmDelete)
            viewModel.onEvent(SettingsEvent.DeleteConfirmed)
            advanceUntilIdle()

            assertNull(session.signedInMemberId)
            assertNull(withTimeoutOrNull(1.seconds) { viewModel.effects.flow.first() })
        }

    private fun viewModel() = SettingsViewModel(members, chapters, themes, accounts, version, legalLinks)

    private fun SettingsViewModel.chapter(name: String): SettingsChapter = state.value.chapters.first { it.name == name }

    private suspend fun savedMember(): Member = assertNotNull(members.observeMe().first().getOrNull())
}
