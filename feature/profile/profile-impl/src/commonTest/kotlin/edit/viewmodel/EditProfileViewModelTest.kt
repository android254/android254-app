package ke.kotlinke.android254.feature.profile.impl.edit.viewmodel

import ke.kotlinke.android254.core.domain.people.Member
import ke.kotlinke.android254.core.domain.people.ProfileLink
import ke.kotlinke.android254.core.domain.people.ProfileLinkType
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.domain.result.getOrNull
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.FakeConditionsState
import ke.kotlinke.android254.core.testing.fakes.FakeMemberRepository
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import ke.kotlinke.android254.core.testing.session.FakeSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class EditProfileViewModelTest {
    private val conditions = FakeConditions()
    private val website = ProfileLink(ProfileLinkType.Website, "https://njeri.dev")
    private val oldLinkedin = ProfileLink(ProfileLinkType.LinkedIn, "https://linkedin.com/pub/njeri/1/2/3")
    private val me = Fixtures.me.copy(links = listOf(website, oldLinkedin), openToWork = true)
    private val repository = FakeMemberRepository(FakeSession(), members = listOf(me), conditions = conditions)

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `the form starts with the saved profile`() {
        val state = EditProfileViewModel(repository).state.value

        assertFalse(state.loading)
        assertEquals("Njeri Mwangi", state.form.name)
        assertEquals("Android engineer", state.form.role)
        assertEquals("", state.form.location)
        assertEquals("Nairobi", state.chapterCity)
    }

    @Test
    fun `saving updates the shown fields and keeps the hidden ones`() =
        runTest {
            val viewModel = EditProfileViewModel(repository)
            viewModel.type(EditProfileField.Name, " Njeri M. ")
            viewModel.type(EditProfileField.Location, "Thika")
            viewModel.type(EditProfileField.X, "@njeri_dev")
            viewModel.onEvent(EditProfileEvent.ChoiceToggled(EditProfileChoice.Mentor))

            viewModel.onEvent(EditProfileEvent.SaveClicked)

            assertEquals(EditProfileEffect.Saved, viewModel.effects.flow.first())
            val saved = savedMember()
            assertEquals("Njeri M.", saved.displayName)
            assertEquals("Thika", saved.location)
            assertTrue(saved.acceptsMentees)
            assertEquals(me.bio, saved.bio)
            assertTrue(saved.openToWork)
            assertEquals(
                setOf(website, oldLinkedin, ProfileLink(ProfileLinkType.X, "https://x.com/njeri_dev")),
                saved.links.toSet(),
            )
        }

    @Test
    fun `an invalid link shows its error and saves nothing`() =
        runTest {
            val viewModel = EditProfileViewModel(repository)
            viewModel.type(EditProfileField.Name, "Changed")
            viewModel.type(EditProfileField.Linkedin, "njeri")

            viewModel.onEvent(EditProfileEvent.SaveClicked)

            assertTrue(viewModel.state.value.linkedinInvalid)
            assertEquals("Njeri Mwangi", savedMember().displayName)

            viewModel.type(EditProfileField.Linkedin, "linkedin.com/in/njeri")
            assertFalse(viewModel.state.value.linkedinInvalid)
        }

    @Test
    fun `a blank name is not saved`() =
        runTest {
            val viewModel = EditProfileViewModel(repository)
            viewModel.type(EditProfileField.Name, "  ")

            viewModel.onEvent(EditProfileEvent.SaveClicked)

            assertTrue(viewModel.state.value.nameMissing)
            assertEquals("Njeri Mwangi", savedMember().displayName)
        }

    @Test
    fun `clearing a link removes it`() =
        runTest {
            val viewModel = EditProfileViewModel(repository)
            viewModel.type(EditProfileField.Linkedin, "")

            viewModel.onEvent(EditProfileEvent.SaveClicked)

            assertEquals(listOf(website), savedMember().links)
        }

    @Test
    fun `the website and open to work are saved`() =
        runTest {
            val viewModel = EditProfileViewModel(repository)
            assertEquals("njeri.dev", viewModel.state.value.form.website)
            viewModel.type(EditProfileField.Website, "njeri")
            viewModel.onEvent(EditProfileEvent.ChoiceToggled(EditProfileChoice.OpenToWork))

            viewModel.onEvent(EditProfileEvent.SaveClicked)
            assertTrue(viewModel.state.value.websiteInvalid)

            viewModel.type(EditProfileField.Website, "blog.njeri.dev/talks")
            viewModel.onEvent(EditProfileEvent.SaveClicked)

            assertEquals(EditProfileEffect.Saved, viewModel.effects.flow.first())
            assertFalse(savedMember().openToWork)
            assertTrue(ProfileLink(ProfileLinkType.Website, "https://blog.njeri.dev/talks") in savedMember().links)
        }

    @Test
    fun `a new photo is saved at once and the GitHub one can come back`() =
        runTest {
            val viewModel = EditProfileViewModel(repository)
            viewModel.type(EditProfileField.Role, "Designer")
            assertFalse(viewModel.state.value.hasOwnPhoto)

            viewModel.onEvent(EditProfileEvent.PhotoPicked(DomainResult.Success(byteArrayOf(1))))
            assertEquals(EditProfileEffect.PhotoSaved, viewModel.effects.flow.first())
            assertTrue(viewModel.state.value.hasOwnPhoto)
            assertEquals(savedMember().avatarUrl, viewModel.state.value.avatarUrl)
            assertEquals("Designer", viewModel.state.value.form.role)

            viewModel.onEvent(EditProfileEvent.GithubPhotoClicked)
            assertEquals(EditProfileEffect.PhotoSaved, viewModel.effects.flow.first())
            assertFalse(viewModel.state.value.hasOwnPhoto)
        }

    @Test
    fun `a photo that can't be opened or saved says so`() =
        runTest {
            val viewModel = EditProfileViewModel(repository)

            viewModel.onEvent(EditProfileEvent.PhotoPicked(DomainResult.Failure(DomainError.Validation("photo", "unreadable"))))
            assertEquals(EditProfileEffect.PhotoUnreadable, viewModel.effects.flow.first())

            conditions.set(FakeConditionsState(writeFailure = DomainError.Network))
            viewModel.onEvent(EditProfileEvent.PhotoPicked(DomainResult.Success(byteArrayOf(1))))
            assertEquals(EditProfileEffect.PhotoFailed(offline = true), viewModel.effects.flow.first())

            conditions.set(FakeConditionsState(writeFailure = DomainError.Unknown(null)))
            viewModel.onEvent(EditProfileEvent.PhotoPicked(DomainResult.Success(byteArrayOf(1))))
            assertEquals(EditProfileEffect.PhotoFailed(offline = false), viewModel.effects.flow.first())
            assertFalse(viewModel.state.value.savingPhoto)
        }

    @Test
    fun `leaving without changes closes at once`() =
        runTest {
            val viewModel = EditProfileViewModel(repository)

            viewModel.onEvent(EditProfileEvent.BackClicked)

            assertEquals(EditProfileEffect.Close, viewModel.effects.flow.first())
        }

    @Test
    fun `leaving with changes asks first`() =
        runTest {
            val viewModel = EditProfileViewModel(repository)
            viewModel.type(EditProfileField.Role, "Designer")

            viewModel.onEvent(EditProfileEvent.BackClicked)
            assertTrue(viewModel.state.value.confirmDiscard)

            viewModel.onEvent(EditProfileEvent.DiscardDismissed)
            assertFalse(viewModel.state.value.confirmDiscard)
            assertEquals("Designer", viewModel.state.value.form.role)

            viewModel.onEvent(EditProfileEvent.BackClicked)
            viewModel.onEvent(EditProfileEvent.DiscardConfirmed)
            assertEquals(EditProfileEffect.Close, viewModel.effects.flow.first())
        }

    @Test
    fun `a failed save keeps the form`() =
        runTest {
            val viewModel = EditProfileViewModel(repository)
            viewModel.type(EditProfileField.Role, "Designer")
            conditions.set(FakeConditionsState(writeFailure = DomainError.Network))

            viewModel.onEvent(EditProfileEvent.SaveClicked)

            assertEquals(EditProfileEffect.SaveFailed(offline = true), viewModel.effects.flow.first())

            conditions.set(FakeConditionsState(writeFailure = DomainError.Unknown(null)))
            viewModel.onEvent(EditProfileEvent.SaveClicked)
            assertEquals(EditProfileEffect.SaveFailed(offline = false), viewModel.effects.flow.first())
            assertEquals("Designer", viewModel.state.value.form.role)
            assertFalse(viewModel.state.value.saving)
        }

    private fun EditProfileViewModel.type(
        field: EditProfileField,
        text: String,
    ) = onEvent(EditProfileEvent.TextChanged(field, text))

    private suspend fun savedMember(): Member = assertNotNull(repository.observeMe().first().getOrNull())
}
