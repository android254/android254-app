package ke.kotlinke.android254.di

import android.content.Context
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.ids.JobId
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.ids.SessionId
import ke.kotlinke.android254.core.domain.ids.TalkSubmissionId
import ke.kotlinke.android254.feature.quickconnect.api.QuickConnectSource
import org.koin.test.verify.verify
import kotlin.test.Test
import kotlin.time.Clock

class AppModuleVerifyTest {
    @Test
    fun `app module can build every definition`() {
        appModule.verify(
            extraTypes =
                listOf(
                    Boolean::class,
                    Context::class,
                    Clock::class,
                    EventId::class,
                    JobId::class,
                    MemberId::class,
                    QuickConnectSource::class,
                    SessionId::class,
                    TalkSubmissionId::class,
                ),
        )
    }
}
