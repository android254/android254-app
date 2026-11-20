package ke.kotlinke.android254.feature.people.impl

import ke.kotlinke.android254.core.navigation.navKeys
import ke.kotlinke.android254.core.navigation.navigation
import ke.kotlinke.android254.core.ui.components.DetailPlaceholder
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.feature.community.api.CommunityTab
import ke.kotlinke.android254.feature.people.api.MemberProfileKey
import ke.kotlinke.android254.feature.people.api.peopleKeyRegistration
import ke.kotlinke.android254.feature.people.impl.network.DeveloperNetworkViewModel
import ke.kotlinke.android254.feature.people.impl.profile.MemberProfileViewModel
import org.jetbrains.compose.resources.stringResource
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
        // The member ID arrives as a parameter, and the Clock has a default Koin would look up.
        viewModel { params -> MemberProfileViewModel(params.get(), get(), get(), get(), get(), get(), get()) }
        // Temporary until the member profile screen lands.
        navigation<MemberProfileKey> {
            DetailPlaceholder(
                title = stringResource(Android254Strings.PeopleDetailPlaceholderTitle),
                body = stringResource(Android254Strings.PeopleDetailPlaceholderBody),
            )
        }
        navKeys("people", peopleKeyRegistration)
    }
