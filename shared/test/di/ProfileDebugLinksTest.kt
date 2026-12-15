package ke.kotlinke.android254.di

import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import ke.kotlinke.android254.feature.profile.api.ProfileDebugLinks
import ke.kotlinke.android254.feature.talks.api.PanelInviteKey
import ke.kotlinke.android254.navigation.DebugMenuKey
import kotlin.test.Test
import kotlin.test.assertEquals

class ProfileDebugLinksTest {
    @Test
    fun `a release build has no debug links on Profile`() {
        assertEquals(ProfileDebugLinks(), profileDebugLinks(BuildFlags(isDebug = false)))
    }

    @Test
    fun `a debug build links to the debug menu and the panel invite demo`() {
        assertEquals(
            ProfileDebugLinks(
                debugMenu = DebugMenuKey,
                panelInvite = PanelInviteKey(Fixtures.panelInvitationForMe.submissionId.value),
            ),
            profileDebugLinks(BuildFlags(isDebug = true)),
        )
    }
}
