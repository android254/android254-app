package ke.kotlinke.android254.feature.profile.impl

import ke.kotlinke.android254.core.domain.people.Member
import ke.kotlinke.android254.core.domain.people.ProfileUpdate

internal fun Member.toProfileUpdate(): ProfileUpdate =
    ProfileUpdate(
        displayName = displayName,
        headline = headline,
        bio = bio,
        links = links,
        openToWork = openToWork,
        location = location,
        showInNetwork = showInNetwork,
        openToCollaborate = openToCollaborate,
        acceptsMentees = acceptsMentees,
    )
