package ke.kotlinke.android254.feature.people.impl

import ke.kotlinke.android254.core.navigation.navKeys
import ke.kotlinke.android254.core.navigation.navigation
import ke.kotlinke.android254.feature.community.api.CommunityTab
import ke.kotlinke.android254.feature.people.api.BlockedMembersKey
import ke.kotlinke.android254.feature.people.api.ConnectionRequestsKey
import ke.kotlinke.android254.feature.people.api.ConnectionsKey
import ke.kotlinke.android254.feature.people.api.MemberProfileKey
import ke.kotlinke.android254.feature.people.api.peopleKeyRegistration
import ke.kotlinke.android254.feature.people.impl.blockedmembers.BlockedMembersRoute
import ke.kotlinke.android254.feature.people.impl.blockedmembers.viewmodel.BlockedMembersViewModel
import ke.kotlinke.android254.feature.people.impl.connectionrequests.ConnectionRequestsRoute
import ke.kotlinke.android254.feature.people.impl.connectionrequests.viewmodel.ConnectionRequestsViewModel
import ke.kotlinke.android254.feature.people.impl.connections.ConnectionsRoute
import ke.kotlinke.android254.feature.people.impl.connections.viewmodel.ConnectionsViewModel
import ke.kotlinke.android254.feature.people.impl.network.DeveloperNetworkViewModel
import ke.kotlinke.android254.feature.people.impl.profile.MemberProfileRoute
import ke.kotlinke.android254.feature.people.impl.profile.MemberProfileViewModel
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

/** The people feature's Community tab, entries and saved-state keys. */
val peopleModule =
    module {
        singleOf(::PeopleCommunityTab) { bind<CommunityTab>() }
        viewModelOf(::DeveloperNetworkViewModel)
        viewModelOf(::ConnectionRequestsViewModel)
        viewModelOf(::ConnectionsViewModel)
        viewModelOf(::BlockedMembersViewModel)
        // The member ID arrives as a parameter, and the Clock has a default Koin would look up.
        viewModel { params -> MemberProfileViewModel(params.get(), get(), get(), get(), get(), get(), get(), get(), get(), get()) }
        navigation<MemberProfileKey> { key -> MemberProfileRoute(key.memberId) }
        navigation<ConnectionRequestsKey> { ConnectionRequestsRoute() }
        navigation<ConnectionsKey> { ConnectionsRoute() }
        navigation<BlockedMembersKey> { BlockedMembersRoute() }
        navKeys("people", peopleKeyRegistration)
    }
