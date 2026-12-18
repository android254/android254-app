package ke.kotlinke.android254.core.platform.appversion

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AndroidAppVersionReaderTest {
    private val context = ApplicationProvider.getApplicationContext<Application>()
    private val reader = AndroidAppVersionReader(context)

    @Test
    fun itReadsTheInstalledVersion() {
        installVersion("2.4.0")

        assertEquals(DomainResult.Success("2.4.0"), reader.readVersionName())
    }

    @Test
    fun anAppWithoutAVersionIsAFailure() {
        installVersion(null)

        assertEquals(DomainResult.Failure(DomainError.NotFound), reader.readVersionName())
    }

    private fun installVersion(name: String?) {
        shadowOf(context.packageManager).getInternalMutablePackageInfo(context.packageName).versionName = name
    }
}
