package ke.kotlinke.android254.feature.people.impl.blockedmembers.viewmodel

import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.FakeConditionsState
import ke.kotlinke.android254.core.testing.fakes.FakeBlockRepository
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
import kotlin.test.assertIs
import kotlin.test.assertNull

class BlockedMembersViewModelTest {
    private val conditions = FakeConditions()
    private val blocks = FakeBlockRepository(FakeSession(), conditions = conditions)

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `blocked members are listed and leave the list when unblocked`() =
        runTest {
            blocks.block(Fixtures.amani.id)
            blocks.block(Fixtures.kevin.id)
            val viewModel = BlockedMembersViewModel(blocks)
            assertEquals(listOf(Fixtures.kevin.displayName, Fixtures.amani.displayName), viewModel.names())

            viewModel.onEvent(BlockedMembersEvent.UnblockClicked(Fixtures.kevin.id))
            viewModel.onEvent(BlockedMembersEvent.UnblockConfirmed)

            assertEquals(BlockedMembersEffect.Unblocked(Fixtures.kevin.displayName.substringBefore(' ')), viewModel.effects.flow.first())
            assertEquals(listOf(Fixtures.amani.displayName), viewModel.names())
            assertNull(viewModel.confirmingId())
        }

    @Test
    fun `unblocking asks first and cancelling keeps the member blocked`() =
        runTest {
            blocks.block(Fixtures.amani.id)
            val viewModel = BlockedMembersViewModel(blocks)

            viewModel.onEvent(BlockedMembersEvent.UnblockClicked(Fixtures.amani.id))
            assertEquals(Fixtures.amani.id, viewModel.confirmingId())

            viewModel.onEvent(BlockedMembersEvent.UnblockDismissed)
            assertNull(viewModel.confirmingId())
            assertEquals(listOf(Fixtures.amani.displayName), viewModel.names())
            assertEquals(setOf(Fixtures.amani.id), blocks.knownBlockedIds.value)
        }

    @Test
    fun `an unblock that fails keeps the member on the list`() =
        runTest {
            blocks.block(Fixtures.amani.id)
            val viewModel = BlockedMembersViewModel(blocks)
            conditions.set(FakeConditionsState(writeFailure = DomainError.Network))

            viewModel.onEvent(BlockedMembersEvent.UnblockClicked(Fixtures.amani.id))
            viewModel.onEvent(BlockedMembersEvent.UnblockConfirmed)

            assertEquals(BlockedMembersEffect.UnblockFailed, viewModel.effects.flow.first())
            assertEquals(listOf(Fixtures.amani.displayName), viewModel.names())
        }

    @Test
    fun `a list that can't load can be tried again`() =
        runTest {
            conditions.set(FakeConditionsState(writeFailure = DomainError.Network))
            val viewModel = BlockedMembersViewModel(blocks)
            assertEquals(BlockedMembersUiState.Error(offline = true), viewModel.state.value)

            conditions.set(FakeConditionsState(writeFailure = DomainError.Unknown(null)))
            viewModel.onEvent(BlockedMembersEvent.Retry)
            assertEquals(BlockedMembersUiState.Error(offline = false), viewModel.state.value)

            conditions.set(FakeConditionsState())
            viewModel.onEvent(BlockedMembersEvent.Retry)

            assertEquals(BlockedMembersUiState.Loaded(emptyList()), viewModel.state.value)
        }

    private fun BlockedMembersViewModel.confirmingId() = assertIs<BlockedMembersUiState.Loaded>(state.value).confirming?.id

    private fun BlockedMembersViewModel.names(): List<String> = assertIs<BlockedMembersUiState.Loaded>(state.value).members.map { it.name }
}
