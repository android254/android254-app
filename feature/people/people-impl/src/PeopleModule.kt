package ke.kotlinke.android254.feature.people.impl

import ke.kotlinke.android254.core.navigation.navKeys
import ke.kotlinke.android254.core.navigation.navigation
import ke.kotlinke.android254.feature.community.api.CommunityTab
import ke.kotlinke.android254.feature.people.api.MemberProfileKey
import ke.kotlinke.android254.feature.people.api.peopleKeyRegistration
import ke.kotlinke.android254.feature.people.impl.network.DeveloperNetworkViewModel
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

/** The people feature's Community tab, entries and saved-state keys. */
val peopleModule =
    module {
        singleOf(::PeopleCommunityTab) { bind<CommunityTab>() }
        viewModelOf(::DeveloperNetworkViewModel)
        // Temporary until the member profile screen lands.
        navigation<MemberProfileKey> { PeopleTemporaryMessage() }
        navKeys("people", peopleKeyRegistration)
    }
